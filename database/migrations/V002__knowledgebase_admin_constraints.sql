-- Add integrity constraints without deleting or silently rewriting existing data.
-- The preflight aborts with a clear error when duplicates or orphan rows exist,
-- so operators can inspect and resolve them deliberately before rerunning V002.

DROP PROCEDURE IF EXISTS validate_knowledgebase_admin_constraints;

DELIMITER $$

CREATE PROCEDURE validate_knowledgebase_admin_constraints()
BEGIN
    IF EXISTS (
        SELECT 1
        FROM knowledgebase_admin
        GROUP BY knowledge_base_id, user_id
        HAVING COUNT(*) > 1
        LIMIT 1
    ) THEN
        SIGNAL SQLSTATE '45000'
            SET MESSAGE_TEXT = 'V002 aborted: duplicate knowledgebase_admin relationships exist';
    END IF;

    IF EXISTS (
        SELECT 1
        FROM knowledgebase_admin ka
        LEFT JOIN knowledge_base kb ON kb.id = ka.knowledge_base_id
        WHERE kb.id IS NULL
        LIMIT 1
    ) THEN
        SIGNAL SQLSTATE '45000'
            SET MESSAGE_TEXT = 'V002 aborted: orphan knowledge_base references exist';
    END IF;

    IF EXISTS (
        SELECT 1
        FROM knowledgebase_admin ka
        LEFT JOIN user u ON u.id = ka.user_id
        WHERE u.id IS NULL
        LIMIT 1
    ) THEN
        SIGNAL SQLSTATE '45000'
            SET MESSAGE_TEXT = 'V002 aborted: orphan user references exist';
    END IF;
END$$

DELIMITER ;

CALL validate_knowledgebase_admin_constraints();
DROP PROCEDURE validate_knowledgebase_admin_constraints;

ALTER TABLE knowledgebase_admin
    ADD CONSTRAINT uk_knowledgebase_admin_kb_user
        UNIQUE (knowledge_base_id, user_id),
    ADD CONSTRAINT fk_knowledgebase_admin_knowledge_base
        FOREIGN KEY (knowledge_base_id) REFERENCES knowledge_base (id)
        ON DELETE CASCADE ON UPDATE RESTRICT,
    ADD CONSTRAINT fk_knowledgebase_admin_user
        FOREIGN KEY (user_id) REFERENCES user (id)
        ON DELETE CASCADE ON UPDATE RESTRICT;
