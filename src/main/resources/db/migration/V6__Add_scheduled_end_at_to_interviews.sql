-- Add scheduled_end_at column to interviews table
ALTER TABLE interviews
ADD COLUMN scheduled_end_at TIMESTAMP WITH TIME ZONE;

-- Create index on scheduled_end_at for scheduled task queries
CREATE INDEX idx_interviews_scheduled_end_at ON interviews(scheduled_end_at);

-- Add comment to column
COMMENT ON COLUMN interviews.scheduled_end_at IS 'Scheduled time when interview should automatically end';
