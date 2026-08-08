package com.zja.dao.Impl;

import com.zja.dao.KnowledgeBaseAdminDao;
import com.zja.util.DataSourceUtil;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

/**
 * @author JA
 * @date: 2025/5/4
 * description:
 */
public class KnowledgeBaseAdminDaoImpl implements KnowledgeBaseAdminDao {
    @Override
    public boolean addAdmin(Long knowledgeBaseId, Long userId) {
        String sql = "INSERT INTO knowledgebase_admin (knowledge_base_id, user_id) VALUES (?, ?)";
        try (Connection connection = DataSourceUtil.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, knowledgeBaseId);
            statement.setLong(2, userId);
            return statement.executeUpdate() > 0;
        } catch (SQLException e) {
            throw new RuntimeException("Unable to add knowledge base administrator", e);
        }
    }

    @Override
    public boolean removeAdmin(Long knowledgeBaseId, Long userId) {
        String sql = "DELETE FROM knowledgebase_admin WHERE knowledge_base_id = ? AND user_id = ?";
        try (Connection connection = DataSourceUtil.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, knowledgeBaseId);
            statement.setLong(2, userId);
            return statement.executeUpdate() > 0;
        } catch (SQLException e) {
            throw new RuntimeException("Unable to remove knowledge base administrator", e);
        }
    }

    @Override
    public List<Long> findAdminIdsByKnowledgeBaseId(Long knowledgeBaseId) {
        String sql = "SELECT user_id FROM knowledgebase_admin WHERE knowledge_base_id = ?";
        try (Connection connection = DataSourceUtil.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, knowledgeBaseId);
            try (ResultSet resultSet = statement.executeQuery()) {
                List<Long> userIds = new ArrayList<>();
                while (resultSet.next()) {
                    userIds.add(resultSet.getLong(1));
                }
                return userIds;
            }
        } catch (SQLException e) {
            throw new RuntimeException("Unable to list knowledge base administrators", e);
        }
    }

    @Override
    public boolean isUserAdmin(Long knowledgeBaseId, Long userId) {
        String sql = "SELECT COUNT(*) FROM knowledgebase_admin WHERE knowledge_base_id = ? AND user_id = ?";
        try (Connection connection = DataSourceUtil.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, knowledgeBaseId);
            statement.setLong(2, userId);
            try (ResultSet resultSet = statement.executeQuery()) {
                return resultSet.next() && resultSet.getLong(1) > 0;
            }
        } catch (SQLException e) {
            throw new RuntimeException("Unable to check knowledge base administrator", e);
        }
    }
}
