-- Create interview_focus_areas table
CREATE TABLE interview_focus_areas (
    id BIGSERIAL PRIMARY KEY,
    interview_id BIGINT NOT NULL,
    area_name VARCHAR(255) NOT NULL,
    weight_percentage INTEGER NOT NULL DEFAULT 0,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW()
);

-- Create foreign key constraint to interviews table
ALTER TABLE interview_focus_areas 
ADD CONSTRAINT fk_interview_focus_areas_interview_id 
FOREIGN KEY (interview_id) REFERENCES interviews(id) ON DELETE CASCADE;

-- Create index on interview_id for faster lookups
CREATE INDEX idx_interview_focus_areas_interview_id ON interview_focus_areas(interview_id);

-- Create index on area_name for filtering
CREATE INDEX idx_interview_focus_areas_area_name ON interview_focus_areas(area_name);

-- Add check constraint for weight_percentage
ALTER TABLE interview_focus_areas 
ADD CONSTRAINT chk_interview_focus_areas_weight 
CHECK (weight_percentage >= 0 AND weight_percentage <= 100);

-- Add comments to table and columns
COMMENT ON TABLE interview_focus_areas IS 'Focus areas and their weights for each interview';
COMMENT ON COLUMN interview_focus_areas.id IS 'Primary key - auto-generated focus area ID';
COMMENT ON COLUMN interview_focus_areas.interview_id IS 'Foreign key reference to interviews table';
COMMENT ON COLUMN interview_focus_areas.area_name IS 'Name of the focus area (e.g., Data Structures, System Design)';
COMMENT ON COLUMN interview_focus_areas.weight_percentage IS 'Weight percentage for this focus area (0-100)';
COMMENT ON COLUMN interview_focus_areas.created_at IS 'Focus area creation timestamp';


