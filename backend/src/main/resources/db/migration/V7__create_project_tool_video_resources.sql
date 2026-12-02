CREATE TABLE project_tool_resources (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    tool_id VARCHAR(100) NOT NULL,
    type VARCHAR(20) NOT NULL DEFAULT 'VIDEO',
    title VARCHAR(200) NOT NULL,
    description VARCHAR(1000),
    original_filename VARCHAR(255) NOT NULL,
    storage_key VARCHAR(160) NOT NULL,
    mime_type VARCHAR(100) NOT NULL DEFAULT 'video/mp4',
    size_bytes BIGINT NOT NULL,
    uploaded_by BIGINT NOT NULL,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_project_tool_resources_uploaded_by FOREIGN KEY (uploaded_by) REFERENCES users(id)
        ON DELETE RESTRICT ON UPDATE CASCADE,
    CONSTRAINT uk_project_tool_resources_storage_key UNIQUE (storage_key),
    CONSTRAINT chk_project_tool_resources_type CHECK (type IN ('VIDEO')),
    CONSTRAINT chk_project_tool_resources_size CHECK (size_bytes > 0),
    KEY idx_project_tool_resources_tool_created (tool_id, created_at, id)
) ENGINE=InnoDB;
