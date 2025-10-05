-- Create coding_submissions table
CREATE TABLE coding_submissions (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    question_id BIGINT NOT NULL,
    user_code TEXT NOT NULL,
    language VARCHAR(50) NOT NULL,
    judge0_results JSONB,
    status VARCHAR(50) NOT NULL DEFAULT 'PENDING',
    submitted_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW()
);

-- Create foreign key constraint to chat_messages table (questions)
ALTER TABLE coding_submissions 
ADD CONSTRAINT fk_coding_submissions_question_id 
FOREIGN KEY (question_id) REFERENCES chat_messages(id) ON DELETE CASCADE;

-- Create index on question_id for faster lookups
CREATE INDEX idx_coding_submissions_question_id ON coding_submissions(question_id);

-- Create index on status for filtering
CREATE INDEX idx_coding_submissions_status ON coding_submissions(status);

-- Create index on submitted_at for time-based queries
CREATE INDEX idx_coding_submissions_submitted_at ON coding_submissions(submitted_at);

-- Create index on language for filtering
CREATE INDEX idx_coding_submissions_language ON coding_submissions(language);

-- Add check constraint for status values
ALTER TABLE coding_submissions 
ADD CONSTRAINT chk_coding_submissions_status 
CHECK (status IN ('PENDING', 'PROCESSING', 'COMPLETED', 'FAILED', 'TIMEOUT'));

-- Add comments to table and columns
COMMENT ON TABLE coding_submissions IS 'Coding challenge submissions and their results';
COMMENT ON COLUMN coding_submissions.id IS 'Primary key - UUID for coding submission';
COMMENT ON COLUMN coding_submissions.question_id IS 'Foreign key reference to chat_messages table (the coding question)';
COMMENT ON COLUMN coding_submissions.user_code IS 'User submitted code';
COMMENT ON COLUMN coding_submissions.language IS 'Programming language used';
COMMENT ON COLUMN coding_submissions.judge0_results IS 'JSON results from Judge0 API';
COMMENT ON COLUMN coding_submissions.status IS 'Current status of the submission';
COMMENT ON COLUMN coding_submissions.submitted_at IS 'Submission timestamp';


