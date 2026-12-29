-- Set when a token was swapped for a newer one, as opposed to revoked by logout
-- or a password change. Only a swapped token that comes back suggests theft.
ALTER TABLE refresh_tokens
    ADD COLUMN replaced_by_id BIGINT NULL AFTER revoked_at,
    ADD CONSTRAINT fk_refresh_tokens_replaced_by
        FOREIGN KEY (replaced_by_id) REFERENCES refresh_tokens (id);
