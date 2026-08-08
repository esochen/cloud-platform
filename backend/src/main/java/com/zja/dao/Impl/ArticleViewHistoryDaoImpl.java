package com.zja.dao.Impl;

import com.zja.dao.ArticleViewHistoryDao;
import com.zja.model.ArticleViewHistory;
import com.zja.util.DataSourceUtil;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

/** JDBC persistence for a user's own recently viewed articles. */
public class ArticleViewHistoryDaoImpl implements ArticleViewHistoryDao {
    private static final String VISIBLE_TO_VIEWER =
            "(kb.access_level = 'public' OR ? = 1 OR kb.creator_id = ? " +
            "OR EXISTS (SELECT 1 FROM knowledgebase_admin ka " +
            "WHERE ka.knowledge_base_id = kb.id AND ka.user_id = ?))";

    @Override
    public boolean upsertViewRecord(Long viewerId, Long articleId) {
        String sql = "INSERT INTO article_view_history (viewer_id, article_id, view_time) " +
                "VALUES (?, ?, CURRENT_TIMESTAMP) " +
                "ON DUPLICATE KEY UPDATE view_time = CURRENT_TIMESTAMP";
        try (Connection connection = DataSourceUtil.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, viewerId);
            statement.setLong(2, articleId);
            return statement.executeUpdate() > 0;
        } catch (SQLException e) {
            throw new RuntimeException("Unable to record article view", e);
        }
    }

    @Override
    public List<ArticleViewHistory> selectRecentViewRecords(Long viewerId, boolean systemAdmin,
                                                            int offset, int limit) {
        String sql = "SELECT h.id, h.viewer_id, h.article_id, a.title, " +
                "a.knowledge_base_id, h.view_time " +
                "FROM article_view_history h " +
                "JOIN article a ON a.id = h.article_id " +
                "JOIN knowledge_base kb ON kb.id = a.knowledge_base_id " +
                "WHERE h.viewer_id = ? AND " + VISIBLE_TO_VIEWER + " " +
                "ORDER BY h.view_time DESC LIMIT ? OFFSET ?";
        try (Connection connection = DataSourceUtil.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            bindVisibility(statement, viewerId, systemAdmin);
            statement.setInt(5, limit);
            statement.setInt(6, offset);
            try (ResultSet resultSet = statement.executeQuery()) {
                List<ArticleViewHistory> records = new ArrayList<>();
                while (resultSet.next()) {
                    ArticleViewHistory record = new ArticleViewHistory();
                    record.setId(resultSet.getLong("id"));
                    record.setViewerId(resultSet.getLong("viewer_id"));
                    record.setArticleId(resultSet.getLong("article_id"));
                    record.setTitle(resultSet.getString("title"));
                    record.setKnowledgeBaseId(resultSet.getLong("knowledge_base_id"));
                    record.setViewTime(resultSet.getTimestamp("view_time"));
                    records.add(record);
                }
                return records;
            }
        } catch (SQLException e) {
            throw new RuntimeException("Unable to list article view history", e);
        }
    }

    @Override
    public int countRecentViewRecords(Long viewerId, boolean systemAdmin) {
        String sql = "SELECT COUNT(*) FROM article_view_history h " +
                "JOIN article a ON a.id = h.article_id " +
                "JOIN knowledge_base kb ON kb.id = a.knowledge_base_id " +
                "WHERE h.viewer_id = ? AND " + VISIBLE_TO_VIEWER;
        try (Connection connection = DataSourceUtil.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            bindVisibility(statement, viewerId, systemAdmin);
            try (ResultSet resultSet = statement.executeQuery()) {
                return resultSet.next() ? resultSet.getInt(1) : 0;
            }
        } catch (SQLException e) {
            throw new RuntimeException("Unable to count article view history", e);
        }
    }

    @Override
    public boolean deleteViewRecordById(Long recordId, Long viewerId) {
        String sql = "DELETE FROM article_view_history WHERE id = ? AND viewer_id = ?";
        try (Connection connection = DataSourceUtil.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, recordId);
            statement.setLong(2, viewerId);
            return statement.executeUpdate() > 0;
        } catch (SQLException e) {
            throw new RuntimeException("Unable to delete article view history", e);
        }
    }

    @Override
    public int deleteAllViewRecords(Long viewerId) {
        String sql = "DELETE FROM article_view_history WHERE viewer_id = ?";
        try (Connection connection = DataSourceUtil.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, viewerId);
            return statement.executeUpdate();
        } catch (SQLException e) {
            throw new RuntimeException("Unable to clear article view history", e);
        }
    }

    private void bindVisibility(PreparedStatement statement, Long viewerId,
                                boolean systemAdmin) throws SQLException {
        statement.setLong(1, viewerId);
        statement.setInt(2, systemAdmin ? 1 : 0);
        statement.setLong(3, viewerId);
        statement.setLong(4, viewerId);
    }
}
