ALTER TABLE project_tool_resources
    DROP CHECK chk_project_tool_resources_type,
    ADD COLUMN version VARCHAR(30) NOT NULL DEFAULT '1.0' AFTER mime_type,
    ADD CONSTRAINT chk_project_tool_resources_type CHECK (type IN ('VIDEO', 'DOCUMENT'));
