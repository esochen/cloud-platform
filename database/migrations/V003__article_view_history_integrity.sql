-- Add cascading foreign keys for derived browsing-history data.
-- This migration deliberately aborts when orphan rows exist. It does not delete,
-- rewrite, or otherwise repair old data, and it preserves the existing
-- UNIQUE (viewer_id, article_id) constraint.

DROP PROCEDURE IF EXISTS validate_article_view_history_integrity;

DELIMITER $$

CREATE PROCEDURE validate_article_view_history_integrity()
BEGIN
    IF EXISTS (
        SELECT 1
        FROM article_view_history h
        LEFT JOIN user u ON u.id = h.viewer_id
        WHERE u.id IS NULL
        LIMIT 1
    ) THEN
        SIGNAL SQLSTATE '45000'
            SET MESSAGE_TEXT = 'V003 aborted: orphan article_view_history.viewer_id rows exist';
    END IF;

    IF EXISTS (
        SELECT 1
        FROM article_view_history h
        LEFT JOIN article a ON a.id = h.article_id
        WHERE a.id IS NULL
        LIMIT 1
    ) THEN
        SIGNAL SQLSTATE '45000'
            SET MESSAGE_TEXT = 'V003 aborted: orphan article_view_history.article_id rows exist';
    END IF;
END$$

DELIMITER ;

CALL validate_article_view_history_integrity();
DROP PROCEDURE validate_article_view_history_integrity;

ALTER TABLE article_view_history
    ADD CONSTRAINT fk_article_view_history_viewer
        FOREIGN KEY (viewer_id) REFERENCES user (id)
        ON DELETE CASCADE ON UPDATE RESTRICT,
    ADD CONSTRAINT fk_article_view_history_article
        FOREIGN KEY (article_id) REFERENCES article (id)
        ON DELETE CASCADE ON UPDATE RESTRICT;
