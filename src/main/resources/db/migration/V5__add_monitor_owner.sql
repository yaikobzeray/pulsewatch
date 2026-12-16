-- Add owner column
ALTER TABLE monitor
        ADD COLUMN owner_id BIGINT;

-- Remove existing development monitors.
-- Their check results are deleted through ON DELETE CASCADE.
DELETE FROM monitor;

--every monitor must have an owner
ALTER TABLE monitor
        ALTER COLUMN owner_id SET NOT NULL;

--add foreign key to app_user.
ALTER TABLE monitor
    ADD CONSTRAINT fk_monitor_owner
        FOREIGN KEY (owner_id)
            REFERENCES app_user (id)
            ON DELETE CASCADE;

-- Index for owner-based queries.
CREATE INDEX idx_monitor_owner_id
    ON monitor (owner_id);
