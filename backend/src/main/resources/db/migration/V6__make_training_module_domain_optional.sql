-- Keep every existing domain relationship while allowing independent technology modules.
ALTER TABLE training_modules
    MODIFY COLUMN domain_id BIGINT NULL;
