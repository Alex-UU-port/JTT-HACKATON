package ru.krug;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class FriendApiTest extends ApiTestBase {
    @Test
    void repeatedAndReverseRequestsLeaveOnlyOnePending() throws Exception {
        var request = api.send(2, 3).ok();
        assertTrue(request.required("id").intValue() > 0);
        assertEquals("pending", request.required("status").textValue());
        assertFalse(request.required("friendshipActive").booleanValue());
        assertEquals(2, request.required("senderId").intValue());
        assertEquals("user2", request.required("senderLogin").textValue());
        assertEquals(3, request.required("recipientId").intValue());
        assertEquals("user3", request.required("recipientLogin").textValue());
        assertEquals(request, api.send(2, 3).ok());
        api.send(3, 2).error(409, "INCOMING_PENDING");
        assertEquals(request, api.incoming(3).items(1).get(0));
        api.incoming(2).items(0);
        assertEquals("1", pg.value("SELECT count(*) FROM friend_requests"));
        assertEquals("1", pg.value("""
                SELECT count(*) FROM friend_requests
                WHERE status = 'pending' AND NOT friendship_active AND closed_at IS NULL
                """));
    }

    @Test
    void incomingOnlyForCurrentUserNewestFirst() {
        var first = api.send(2, 3).ok();
        var second = api.send(1, 3).ok();
        var items = api.incoming(3).items(2);
        assertEquals(second, items.get(0));
        assertEquals(first, items.get(1));
        api.get(4, "/friend-requests/incoming?userId=3").items(0);
    }

    @Test
    void invalidRecipientAndSpoofingDoNotCreateRequests() throws Exception {
        api.send(2, 2).error(400, "SELF_REQUEST");
        api.send(2, 999).error(404, "USER_NOT_FOUND");
        for (String value : List.of("0", "-1", "true", "1.5", "1.0", "\"3\"", "null", "2147483648")) {
            api.call("POST", "/friend-requests", "{\"recipientId\":" + value + "}", "2")
                    .error(400, "INVALID_ID");
        }
        for (String field : List.of("\"senderId\":1", "\"friendshipActive\":true", "\"status\":\"accepted\"")) {
            api.call("POST", "/friend-requests", "{\"recipientId\":3," + field + "}", "2")
                    .error(400, "INVALID_BODY");
        }
        assertEquals("0", pg.value("SELECT count(*) FROM friend_requests"));
    }
}
