-- Create a dedicated article-favorites table. The legacy favorite table and
-- its data are intentionally left untouched and are not migrated.

DROP PROCEDURE IF EXISTS validate_article_favorite_absent;

DELIMITER $$

CREATE PROCEDURE validate_article_favorite_absent()
BEGIN
    IF EXISTS (
        SELECT 1
        FROM information_schema.tables
        WHERE table_schema = DATABASE()
          AND table_name = 'article_favorite'
        LIMIT 1
    ) THEN
        SIGNAL SQLSTATE '45000'
            SET MESSAGE_TEXT = 'V004 aborted: article_favorite already exists';
    END IF;
END$$

DELIMITER ;

CALL validate_article_favorite_absent();
DROP PROCEDURE validate_article_favorite_absent;

CREATE TABLE article_favorite (
    id BIGINT NOT NULL AUTO_INCREMENT,
    user_id BIGINT NOT NULL,
    article_id BIGINT NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    CONSTRAINT uk_article_favorite_user_article UNIQUE (user_id, article_id),
    INDEX idx_article_favorite_article (article_id),
    CONSTRAINT fk_article_favorite_user
        FOREIGN KEY (user_id) REFERENCES user (id)
        ON DELETE CASCADE ON UPDATE RESTRICT,
    CONSTRAINT fk_article_favorite_article
        FOREIGN KEY (article_id) REFERENCES article (id)
        ON DELETE CASCADE ON UPDATE RESTRICT
) ENGINE = InnoDB DEFAULT CHARACTER SET = utf8mb4 COLLATE = utf8mb4_unicode_ci;
