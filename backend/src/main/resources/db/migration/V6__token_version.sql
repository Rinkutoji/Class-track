-- Access tokens carry this number. Raising it ends every token issued before.
ALTER TABLE users ADD COLUMN token_version INT NOT NULL DEFAULT 0;
