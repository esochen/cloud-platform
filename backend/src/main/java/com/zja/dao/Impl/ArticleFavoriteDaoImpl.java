package com.zja.dao.Impl;

import com.zja.dao.ArticleFavoriteDao;
import com.zja.model.ArticleFavorite;
import com.zja.util.DataSourceUtil;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

/** HikariCP-backed persistence for the dedicated article_favorite table. */
public class ArticleFavoriteDaoImpl implements ArticleFavoriteDao {
    private static final int MYSQL_DUPLICATE_KEY = 1062;
    private static final String VISIBLE_TO_USER =
            "(kb.access_level = 'public' OR ? = 1 OR kb.creator_id = ? " +
            "OR EXISTS (SELECT 1 FROM knowledgebase_admin ka " +
            "WHERE ka.knowledge_base_id = kb.id AND ka.user_id = ?))";

    @Override
    public AddResult add(Long userId, Long articleId) {
        String sql = "INSERT INTO article_favorite (user_id, article_id) VALUES (?, ?)";
        try (Connection connection = DataSourceUtil.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, userId);
            statement.setLong(2, articleId);
            statement.executeUpdate();
            return AddResult.ADDED;
        } catch (SQLException e) {
            if (e.getErrorCode() == MYSQL_DUPLICATE_KEY) {
                return AddResult.DUPLICATE;
            }
            throw new RuntimeException("Unable to add article favorite", e);
        }
    }

    @Override
    public boolean remove(Long userId, Long articleId) {
        String sql = "DELETE FROM article_favorite WHERE user_id = ? AND article_id = ?";
        try (Connection connection = DataSourceUtil.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, userId);
            statement.setLong(2, articleId);
            return statement.executeUpdate() > 0;
        } catch (SQLException e) {
            throw new RuntimeException("Unable to remove article favorite", e);
        }
    }

    @Override
    public boolean exists(Long userId, Long articleId) {
        String sql = "SELECT 1 FROM article_favorite WHERE user_id = ? AND article_id = ? LIMIT 1";
        try (Connection connection = DataSourceUtil.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, userId);
            statement.setLong(2, articleId);
            try (ResultSet resultSet = statement.executeQuery()) {
                return resultSet.next();
            }
        } catch (SQLException e) {
            throw new RuntimeException("Unable to query article favorite status", e);
        }
    }

    @Override
    public List<ArticleFavorite> selectVisibleFavorites(Long userId, boolean systemAdmin,
                                                        int offset, int limit) {
        String sql = "SELECT af.id, af.article_id, a.title, a.knowledge_base_id, " +
                "kb.name AS knowledge_base_name, af.created_at " +
                "FROM article_favorite af " +
                "JOIN article a ON a.id = af.article_id " +
                "JOIN knowledge_base kb ON kb.id = a.knowledge_base_id " +
                "WHERE af.user_id = ? AND " + VISIBLE_TO_USER + " " +
                "ORDER BY af.created_at DESC, af.id DESC LIMIT ? OFFSET ?";
        try (Connection connection = DataSourceUtil.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            bindVisibility(statement, userId, systemAdmin);
            statement.setInt(5, limit);
            statement.setInt(6, offset);
            try (ResultSet resultSet = statement.executeQuery()) {
                List<ArticleFavorite> favorites = new ArrayList<>();
                while (resultSet.next()) {
                    ArticleFavorite favorite = new ArticleFavorite();
                    favorite.setId(resultSet.getLong("id"));
                    favorite.setArticleId(resultSet.getLong("article_id"));
                    favorite.setTitle(resultSet.getString("title"));
                    favorite.setKnowledgeBaseId(resultSet.getLong("knowledge_base_id"));
                    favorite.setKnowledgeBaseName(resultSet.getString("knowledge_base_name"));
                    favorite.setCreatedAt(resultSet.getTimestamp("created_at"));
                    favorites.add(favorite);
                }
                return favorites;
            }
        } catch (SQLException e) {
            throw new RuntimeException("Unable to list article favorites", e);
        }
    }

    @Override
    public int countVisibleFavorites(Long userId, boolean systemAdmin) {
        String sql = "SELECT COUNT(*) FROM article_favorite af " +
                "JOIN article a ON a.id = af.article_id " +
                "JOIN knowledge_base kb ON kb.id = a.knowledge_base_id " +
                "WHERE af.user_id = ? AND " + VISIBLE_TO_USER;
        try (Connection connection = DataSourceUtil.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            bindVisibility(statement, userId, systemAdmin);
            try (ResultSet resultSet = statement.executeQuery()) {
                return resultSet.next() ? resultSet.getInt(1) : 0;
            }
        } catch (SQLException e) {
            throw new RuntimeException("Unable to count article favorites", e);
        }
    }

    private void bindVisibility(PreparedStatement statement, Long userId,
                                boolean systemAdmin) throws SQLException {
        statement.setLong(1, userId);
        statement.setInt(2, systemAdmin ? 1 : 0);
        statement.setLong(3, userId);
        statement.setLong(4, userId);
    }
}
