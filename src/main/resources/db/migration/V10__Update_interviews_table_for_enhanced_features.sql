-- Update interviews table for enhanced features

-- Add new columns (idempotent)
ALTER TABLE interviews
  ADD COLUMN IF NOT EXISTS interviewer_persona VARCHAR(50) DEFAULT 'FRIENDLY',
  ADD COLUMN IF NOT EXISTS company VARCHAR(255),
  ADD COLUMN IF NOT EXISTS scheduled_end_at TIMESTAMPTZ;

-- Indexes (idempotent)
CREATE INDEX IF NOT EXISTS idx_interviews_interviewer_persona ON interviews(interviewer_persona);
CREATE INDEX IF NOT EXISTS idx_interviews_company ON interviews(company);
CREATE INDEX IF NOT EXISTS idx_interviews_scheduled_end_at ON interviews(scheduled_end_at);

-- Add check constraint (PostgreSQL has no IF NOT EXISTS for ADD CONSTRAINT)
DO $$
BEGIN
  IF NOT EXISTS (
    SELECT 1
    FROM pg_constraint c
    JOIN pg_class t ON t.oid = c.conrelid
    JOIN pg_namespace n ON n.oid = t.relnamespace
    WHERE c.conname = 'chk_interviews_interviewer_persona'
      AND t.relname = 'interviews'
      AND n.nspname = 'public'
  ) THEN
    ALTER TABLE interviews
      ADD CONSTRAINT chk_interviews_interviewer_persona
      CHECK (interviewer_persona IN ('FRIENDLY','STRICT','TECHNICAL','BEHAVIORAL'))
      NOT VALID;

    -- Validate separately to avoid long exclusive locks
    ALTER TABLE interviews VALIDATE CONSTRAINT chk_interviews_interviewer_persona;
  END IF;
END
$$;

-- Column comments
COMMENT ON COLUMN interviews.interviewer_persona IS 'Interviewer persona type: FRIENDLY, STRICT, TECHNICAL, BEHAVIORAL';
COMMENT ON COLUMN interviews.company IS 'Company name for company-specific interview tracks';
COMMENT ON COLUMN interviews.scheduled_end_at IS 'Scheduled end time for the interview';

