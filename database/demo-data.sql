-- Optional, sanitized CloudPlatform demo content.
--
-- No user, password, email, avatar, or other personal data is included.
-- First register a local account through the application, find that account's
-- local numeric ID, then run `SET @demo_user_id = <local ID>;` in the same
-- MySQL session before sourcing this file.

DROP PROCEDURE IF EXISTS load_cloudplatform_demo_data;

DELIMITER $$

CREATE PROCEDURE load_cloudplatform_demo_data()
BEGIN
    DECLARE demo_knowledge_base_id BIGINT;

    IF @demo_user_id IS NULL OR NOT EXISTS (
        SELECT 1 FROM user WHERE id = @demo_user_id
    ) THEN
        SIGNAL SQLSTATE '45000'
            SET MESSAGE_TEXT = 'Set @demo_user_id to an existing locally registered user ID';
    END IF;

    INSERT INTO knowledge_base (
        name, description, creator_id, access_level, created_at, updated_at
    ) VALUES (
        'CloudPlatform 演示知识库',
        '仅包含脱敏公开内容，用于展示知识库与 Markdown 文章功能。',
        @demo_user_id,
        'public',
        CURRENT_TIMESTAMP,
        CURRENT_TIMESTAMP
    );

    SET demo_knowledge_base_id = LAST_INSERT_ID();

    INSERT INTO article (
        title, content, author_id, knowledge_base_id, created_at, updated_at
    ) VALUES (
        '欢迎使用 CloudPlatform',
        '# 欢迎使用 CloudPlatform\n\n这是一个公开的演示文档。\n\n- 支持 Markdown\n- 支持知识库协作\n- 支持评论、点赞、收藏与最近浏览',
        @demo_user_id,
        demo_knowledge_base_id,
        CURRENT_TIMESTAMP,
        CURRENT_TIMESTAMP
    );
END$$

DELIMITER ;

CALL load_cloudplatform_demo_data();
DROP PROCEDURE load_cloudplatform_demo_data;
