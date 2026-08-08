package com.zja.dao.Impl;

import com.zja.dao.ArticleDao;
import com.zja.dao.BaseDAO;
import com.zja.model.Article;

import java.util.List;

/**
 * @author JA
 * @date: 2025/4/28
 */
public class ArticleDaoImpl extends BaseDAO implements ArticleDao {
    private static final String ARTICLE_COLUMNS =
            "id, title, content, author_id AS authorId, " +
            "knowledge_base_id AS knowledgeBaseId, created_at AS createdAt, updated_at AS updatedAt";
    private static final String ALIASED_ARTICLE_COLUMNS =
            "a.id, a.title, a.content, a.author_id AS authorId, " +
            "a.knowledge_base_id AS knowledgeBaseId, a.created_at AS createdAt, a.updated_at AS updatedAt";

    @Override
    public List<Article> selectAll() {
        String sql = "SELECT " + ARTICLE_COLUMNS + " FROM article";
        try {
            return executeQuery(Article.class, sql);
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    @Override
    public List<Article> selectByKnowledgeBaseId(Long kbId) {
        String sql = "SELECT " + ARTICLE_COLUMNS + " FROM article WHERE knowledge_base_id = ?";
        try {
            return executeQuery(Article.class, sql, kbId);
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    @Override
    public List<Article> selectAccessibleArticles(Long userId, boolean systemAdmin) {
        String sql;
        Object[] params;
        if (systemAdmin) {
            sql = "SELECT " + ALIASED_ARTICLE_COLUMNS + " FROM article a " +
                    "ORDER BY a.updated_at DESC";
            params = new Object[0];
        } else if (userId == null) {
            sql = "SELECT " + ALIASED_ARTICLE_COLUMNS + " FROM article a " +
                    "JOIN knowledge_base k ON a.knowledge_base_id = k.id " +
                    "WHERE k.access_level = 'public' ORDER BY a.updated_at DESC";
            params = new Object[0];
        } else {
            sql = "SELECT DISTINCT " + ALIASED_ARTICLE_COLUMNS + " FROM article a " +
                    "JOIN knowledge_base k ON a.knowledge_base_id = k.id " +
                    "LEFT JOIN knowledgebase_admin ka ON k.id = ka.knowledge_base_id " +
                    "WHERE k.access_level = 'public' OR k.creator_id = ? OR ka.user_id = ? " +
                    "ORDER BY a.updated_at DESC";
            params = new Object[]{userId, userId};
        }
        try {
            return executeQuery(Article.class, sql, params);
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }


    @Override
    public Article selectById(Long id) {
        try {
            String sql = "SELECT " + ARTICLE_COLUMNS + " FROM article WHERE id = ?";
            return executeQueryBean(Article.class, sql, id);
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    @Override
    public boolean insert(Article article) {
        try {
            String sql = "INSERT INTO article (title, content, author_id, knowledge_base_id, created_at, updated_at) VALUES (?, ?, ?, ?, ?, ?)";
            return executeUpdate(sql, article.getTitle(), article.getContent(), article.getAuthorId(), article.getKnowledgeBaseId(), article.getCreatedAt(), article.getUpdatedAt());
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    @Override
    public boolean update(Article article) {
        try {
            String sql = "UPDATE article SET title = ?, content = ?, knowledge_base_id = ?, updated_at = ? WHERE id = ?";
            return executeUpdate(sql, article.getTitle(), article.getContent(), article.getKnowledgeBaseId(), article.getUpdatedAt(), article.getId());
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    @Override
    public boolean deleteById(Long id) {
        try {
            String sql = "DELETE FROM article WHERE id = ?";
            return executeUpdate(sql, id);
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    @Override
    public List<Article> searchArticles(Long kbId, String keyword, int offset, int limit) {
        String sql = "SELECT " + ARTICLE_COLUMNS + " FROM article WHERE knowledge_base_id = ? AND (title LIKE ? OR content LIKE ?) ORDER BY updated_at DESC LIMIT ? OFFSET ?";
        String likeKeyword = "%" + keyword + "%";
        try {
            return executeQuery(Article.class, sql, kbId, likeKeyword, likeKeyword, limit, offset);
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    @Override
    public int countArticles(Long kbId, String keyword) {
        String sql = "SELECT COUNT(*) FROM article WHERE knowledge_base_id = ? AND (title LIKE ? OR content LIKE ?)";
        String likeKeyword = "%" + keyword + "%";
        try {
            Number count = (Number) executeScalar(sql, kbId, likeKeyword, likeKeyword);
            return count.intValue();
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    @Override
    public List<Article> searchAccessibleArticles(Long userId, boolean systemAdmin,
                                                  String keyword, int offset, int limit) {
        String likeKeyword = "%" + keyword + "%";
        String sql;
        Object[] params;
        if (systemAdmin) {
            sql = "SELECT " + ALIASED_ARTICLE_COLUMNS + " FROM article a " +
                    "WHERE a.title LIKE ? OR a.content LIKE ? " +
                    "ORDER BY a.updated_at DESC LIMIT ? OFFSET ?";
            params = new Object[]{likeKeyword, likeKeyword, limit, offset};
        } else if (userId == null) {
            sql = "SELECT " + ALIASED_ARTICLE_COLUMNS + " FROM article a " +
                    "JOIN knowledge_base k ON a.knowledge_base_id = k.id " +
                    "WHERE k.access_level = 'public' AND (a.title LIKE ? OR a.content LIKE ?) " +
                    "ORDER BY a.updated_at DESC LIMIT ? OFFSET ?";
            params = new Object[]{likeKeyword, likeKeyword, limit, offset};
        } else {
            sql = "SELECT DISTINCT " + ALIASED_ARTICLE_COLUMNS + " FROM article a " +
                    "JOIN knowledge_base k ON a.knowledge_base_id = k.id " +
                    "LEFT JOIN knowledgebase_admin ka ON k.id = ka.knowledge_base_id " +
                    "WHERE (k.access_level = 'public' OR k.creator_id = ? OR ka.user_id = ?) " +
                    "AND (a.title LIKE ? OR a.content LIKE ?) " +
                    "ORDER BY a.updated_at DESC LIMIT ? OFFSET ?";
            params = new Object[]{userId, userId, likeKeyword, likeKeyword, limit, offset};
        }
        try {
            return executeQuery(Article.class, sql, params);
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    @Override
    public int countAccessibleArticles(Long userId, boolean systemAdmin, String keyword) {
        String likeKeyword = "%" + keyword + "%";
        String sql;
        Object[] params;
        if (systemAdmin) {
            sql = "SELECT COUNT(*) FROM article a WHERE a.title LIKE ? OR a.content LIKE ?";
            params = new Object[]{likeKeyword, likeKeyword};
        } else if (userId == null) {
            sql = "SELECT COUNT(*) FROM article a " +
                    "JOIN knowledge_base k ON a.knowledge_base_id = k.id " +
                    "WHERE k.access_level = 'public' AND (a.title LIKE ? OR a.content LIKE ?)";
            params = new Object[]{likeKeyword, likeKeyword};
        } else {
            sql = "SELECT COUNT(DISTINCT a.id) FROM article a " +
                    "JOIN knowledge_base k ON a.knowledge_base_id = k.id " +
                    "LEFT JOIN knowledgebase_admin ka ON k.id = ka.knowledge_base_id " +
                    "WHERE (k.access_level = 'public' OR k.creator_id = ? OR ka.user_id = ?) " +
                    "AND (a.title LIKE ? OR a.content LIKE ?)";
            params = new Object[]{userId, userId, likeKeyword, likeKeyword};
        }
        try {
            Number count = (Number) executeScalar(sql, params);
            return count.intValue();
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    @Override
    public List<Article> selectPublicArticles(int offset, int limit) {
        String sql = "SELECT " + ALIASED_ARTICLE_COLUMNS + " FROM article a " +
                "JOIN knowledge_base k ON a.knowledge_base_id = k.id " +
                "WHERE k.access_level = 'public' " +
                "ORDER BY a.updated_at DESC LIMIT ? OFFSET ?";
        try {
            return executeQuery(Article.class, sql, limit, offset);
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }


    @Override
    public int countPublicArticles() {
        String sql = "SELECT COUNT(*) FROM article a " +
                "JOIN knowledge_base k ON a.knowledge_base_id = k.id " +
                "WHERE k.access_level = 'public'";
        try {
            Number result = (Number) executeScalar(sql);
            return result.intValue();
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

}
