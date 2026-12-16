package ru.krug.friends;

import com.fasterxml.jackson.annotation.JsonValue;

import java.util.Locale;

public record FriendRequest(int id, int senderId, String senderLogin, int recipientId,
                            String recipientLogin, Status status, boolean friendshipActive) {
    public enum Status {
        PENDING, ACCEPTED, REJECTED, CANCELLED;

        @JsonValue
        public String value() {
            return name().toLowerCase(Locale.ROOT);
        }
    }
}
