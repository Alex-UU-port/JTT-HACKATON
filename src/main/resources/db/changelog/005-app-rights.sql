CREATE FUNCTION public.lock_participants(first_id integer, second_id integer)
RETURNS SETOF integer
LANGUAGE sql
SECURITY DEFINER
SET search_path = pg_catalog, pg_temp
AS $$
    SELECT id FROM public.users
    WHERE id IN (first_id, second_id)
    ORDER BY id
    FOR NO KEY UPDATE
$$;

REVOKE ALL ON FUNCTION public.lock_participants(integer, integer) FROM PUBLIC;
GRANT EXECUTE ON FUNCTION public.lock_participants(integer, integer) TO "${appRole}";
GRANT SELECT, INSERT (login, referral_code, invited_by_id) ON users TO "${appRole}";
GRANT SELECT, INSERT (sender_id, recipient_id), UPDATE (status, closed_at, friendship_active)
    ON friend_requests TO "${appRole}";
GRANT USAGE ON SEQUENCE users_id_seq, friend_requests_id_seq TO "${appRole}";
