-- CloudPlatform fresh-install schema for MySQL 8.
--
-- Use this file only for a brand-new, empty database. It already represents
-- the final core schema after the historical V001-V004 upgrade path.
-- Do not run schema.sql and the versioned migrations against the same fresh
-- database. Existing installations must keep their original baseline schema
-- and apply database/migrations/V001...V004 in order instead.
--
-- This schema intentionally excludes seed users and all legacy/unimplemented
-- tables, including favorite, message, chat, organization, and department.

SET NAMES utf8mb4;

CREATE TABLE user (
    id BIGINT NOT NULL AUTO_INCREMENT,
    username VARCHAR(255) NOT NULL,
    password VARCHAR(255) NOT NULL,
    email VARCHAR(255) NOT NULL,
    avatar VARCHAR(255) NULL,
    create_time TIMESTAMP NULL DEFAULT CURRENT_TIMESTAMP,
    update_time TIMESTAMP NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    role ENUM('user', 'admin', 'moderator') NULL DEFAULT 'user',
    PRIMARY KEY (id),
    CONSTRAINT uk_user_username UNIQUE (username),
    CONSTRAINT uk_user_email UNIQUE (email)
) ENGINE = InnoDB DEFAULT CHARACTER SET = utf8mb4 COLLATE = utf8mb4_unicode_ci;

CREATE TABLE knowledge_base (
    id BIGINT NOT NULL AUTO_INCREMENT,
    name VARCHAR(255) NOT NULL,
    description TEXT NULL,
    creator_id BIGINT NOT NULL,
    access_level ENUM('private', 'public') NOT NULL DEFAULT 'public',
    created_at TIMESTAMP NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    INDEX idx_knowledge_base_creator (creator_id),
    CONSTRAINT fk_knowledge_base_creator
        FOREIGN KEY (creator_id) REFERENCES user (id)
        ON DELETE RESTRICT ON UPDATE RESTRICT
) ENGINE = InnoDB DEFAULT CHARACTER SET = utf8mb4 COLLATE = utf8mb4_unicode_ci;

CREATE TABLE knowledgebase_admin (
    id BIGINT NOT NULL AUTO_INCREMENT,
    knowledge_base_id BIGINT NOT NULL,
    user_id BIGINT NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_knowledgebase_admin_kb_user
        UNIQUE (knowledge_base_id, user_id),
    INDEX idx_knowledgebase_admin_user (user_id),
    CONSTRAINT fk_knowledgebase_admin_knowledge_base
        FOREIGN KEY (knowledge_base_id) REFERENCES knowledge_base (id)
        ON DELETE CASCADE ON UPDATE RESTRICT,
    CONSTRAINT fk_knowledgebase_admin_user
        FOREIGN KEY (user_id) REFERENCES user (id)
        ON DELETE CASCADE ON UPDATE RESTRICT
) ENGINE = InnoDB DEFAULT CHARACTER SET = utf8mb4 COLLATE = utf8mb4_unicode_ci;

CREATE TABLE article (
    id BIGINT NOT NULL AUTO_INCREMENT,
    title VARCHAR(255) NOT NULL,
    content TEXT NOT NULL,
    author_id BIGINT NOT NULL,
    knowledge_base_id BIGINT NOT NULL,
    created_at TIMESTAMP NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    INDEX idx_article_author (author_id),
    INDEX idx_article_knowledge_base (knowledge_base_id),
    CONSTRAINT fk_article_author
        FOREIGN KEY (author_id) REFERENCES user (id)
        ON DELETE RESTRICT ON UPDATE RESTRICT,
    CONSTRAINT fk_article_knowledge_base
        FOREIGN KEY (knowledge_base_id) REFERENCES knowledge_base (id)
        ON DELETE RESTRICT ON UPDATE RESTRICT
) ENGINE = InnoDB DEFAULT CHARACTER SET = utf8mb4 COLLATE = utf8mb4_unicode_ci;

CREATE TABLE comment (
    id BIGINT NOT NULL AUTO_INCREMENT,
    content TEXT NOT NULL,
    article_id BIGINT NOT NULL,
    user_id BIGINT NOT NULL,
    parent_comment_id BIGINT NULL,
    created_at TIMESTAMP NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    INDEX idx_comment_article (article_id),
    INDEX idx_comment_user (user_id),
    INDEX idx_comment_parent (parent_comment_id),
    CONSTRAINT fk_comment_article
        FOREIGN KEY (article_id) REFERENCES article (id)
        ON DELETE RESTRICT ON UPDATE RESTRICT,
    CONSTRAINT fk_comment_user
        FOREIGN KEY (user_id) REFERENCES user (id)
        ON DELETE RESTRICT ON UPDATE RESTRICT,
    CONSTRAINT fk_comment_parent
        FOREIGN KEY (parent_comment_id) REFERENCES comment (id)
        ON DELETE RESTRICT ON UPDATE RESTRICT
) ENGINE = InnoDB DEFAULT CHARACTER SET = utf8mb4 COLLATE = utf8mb4_unicode_ci;

CREATE TABLE likes (
    id BIGINT NOT NULL AUTO_INCREMENT,
    user_id BIGINT NOT NULL,
    article_id BIGINT NOT NULL,
    created_at TIMESTAMP NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    CONSTRAINT uk_likes_user_article UNIQUE (user_id, article_id),
    INDEX idx_likes_article (article_id),
    CONSTRAINT fk_likes_user
        FOREIGN KEY (user_id) REFERENCES user (id)
        ON DELETE RESTRICT ON UPDATE RESTRICT,
    CONSTRAINT fk_likes_article
        FOREIGN KEY (article_id) REFERENCES article (id)
        ON DELETE RESTRICT ON UPDATE RESTRICT
) ENGINE = InnoDB DEFAULT CHARACTER SET = utf8mb4 COLLATE = utf8mb4_unicode_ci;

CREATE TABLE article_view_history (
    id BIGINT NOT NULL AUTO_INCREMENT,
    viewer_id BIGINT NOT NULL,
    article_id BIGINT NOT NULL,
    view_time DATETIME NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_article_view_history_viewer_article
        UNIQUE (viewer_id, article_id),
    INDEX idx_article_view_history_article (article_id),
    CONSTRAINT fk_article_view_history_viewer
        FOREIGN KEY (viewer_id) REFERENCES user (id)
        ON DELETE CASCADE ON UPDATE RESTRICT,
    CONSTRAINT fk_article_view_history_article
        FOREIGN KEY (article_id) REFERENCES article (id)
        ON DELETE CASCADE ON UPDATE RESTRICT
) ENGINE = InnoDB DEFAULT CHARACTER SET = utf8mb4 COLLATE = utf8mb4_unicode_ci;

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
