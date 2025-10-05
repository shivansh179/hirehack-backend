-- Add new columns to chat_messages table for coding challenges
ALTER TABLE chat_messages 
ADD COLUMN IF NOT EXISTS is_coding_challenge BOOLEAN DEFAULT FALSE,
ADD COLUMN IF NOT EXISTS turn_number INTEGER,
ADD COLUMN IF NOT EXISTS coding_problem_data JSONB;

-- Create index on is_coding_challenge for filtering
CREATE INDEX IF NOT EXISTS idx_chat_messages_is_coding_challenge ON chat_messages(is_coding_challenge);

-- Create index on turn_number for ordering
CREATE INDEX IF NOT EXISTS idx_chat_messages_turn_number ON chat_messages(turn_number);

-- Create composite index for interview turn ordering
CREATE INDEX IF NOT EXISTS idx_chat_messages_interview_turn ON chat_messages(interview_id, turn_number ASC);

-- Update comments for new columns
COMMENT ON COLUMN chat_messages.is_coding_challenge IS 'Indicates if this message contains a coding challenge';
COMMENT ON COLUMN chat_messages.turn_number IS 'Turn number in the conversation (for ordering)';
COMMENT ON COLUMN chat_messages.coding_problem_data IS 'JSON data for coding challenges (problem statement, test cases, etc.)';


