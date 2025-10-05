-- Create performance_reports table
CREATE TABLE performance_reports (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    interview_id BIGINT NOT NULL,
    report_data JSONB NOT NULL,
    generated_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW()
);

-- Create foreign key constraint to interviews table
ALTER TABLE performance_reports 
ADD CONSTRAINT fk_performance_reports_interview_id 
FOREIGN KEY (interview_id) REFERENCES interviews(id) ON DELETE CASCADE;

-- Create index on interview_id for faster lookups
CREATE INDEX idx_performance_reports_interview_id ON performance_reports(interview_id);

-- Create index on generated_at for time-based queries
CREATE INDEX idx_performance_reports_generated_at ON performance_reports(generated_at);

-- Add comments to table and columns
COMMENT ON TABLE performance_reports IS 'AI-generated performance reports for completed interviews';
COMMENT ON COLUMN performance_reports.id IS 'Primary key - UUID for performance report';
COMMENT ON COLUMN performance_reports.interview_id IS 'Foreign key reference to interviews table';
COMMENT ON COLUMN performance_reports.report_data IS 'JSON structured report data from AI analysis';
COMMENT ON COLUMN performance_reports.generated_at IS 'Report generation timestamp';


