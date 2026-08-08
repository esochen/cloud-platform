-- Rename the historical misspelled relationship column.
ALTER TABLE knowledgebase_admin
    RENAME COLUMN kowlnedge_base_id TO knowledge_base_id;
