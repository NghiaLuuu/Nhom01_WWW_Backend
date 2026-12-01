-- Preserve existing requests while allowing a new request after rejection.
ALTER TABLE cancel_requests ADD COLUMN IF NOT EXISTS reason TEXT;

DO $$
DECLARE old_constraint RECORD;
BEGIN
    FOR old_constraint IN
        SELECT c.conname
        FROM pg_constraint c
        JOIN pg_attribute a ON a.attrelid = c.conrelid AND a.attnum = c.conkey[1]
        WHERE c.conrelid = 'cancel_requests'::regclass AND c.contype = 'u'
          AND cardinality(c.conkey) = 1 AND a.attname = 'booking_id'
    LOOP
        EXECUTE format('ALTER TABLE cancel_requests DROP CONSTRAINT %I', old_constraint.conname);
    END LOOP;
END $$;

UPDATE cancel_requests SET reason = reject_reason
WHERE reason IS NULL AND status IN ('PENDING', 'APPROVED') AND reject_reason IS NOT NULL;

CREATE UNIQUE INDEX IF NOT EXISTS ux_cancel_requests_pending_booking
    ON cancel_requests(booking_id) WHERE status = 'PENDING';
CREATE INDEX IF NOT EXISTS idx_cancel_requests_status_created
    ON cancel_requests(status, created_at DESC);
