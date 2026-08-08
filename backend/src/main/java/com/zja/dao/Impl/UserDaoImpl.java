package com.zja.dao.Impl;

import com.zja.dao.BaseDAO;
import com.zja.dao.UserDao;
import com.zja.model.User;

import java.util.List;

/**
 * @author JA
 */
public class UserDaoImpl extends BaseDAO implements UserDao {
    private static final String USER_COLUMNS =
            "id, username, password, email, avatar, " +
            "create_time AS createTime, update_time AS updateTime, role";

    @Override
    public List<User> selectAll() {
        String sql = "SELECT " + USER_COLUMNS + " FROM user";
        try {
            return executeQuery(User.class, sql, null);
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    @Override
    public User selectById(Long id) {
        try {
            String sql = "SELECT " + USER_COLUMNS + " FROM user WHERE id = ?";
            return executeQueryBean(User.class, sql, id);
        } catch (Exception e) {
            throw new RuntimeException(e);
        }

    }


    @Override
    public boolean insert(User user) {
        try {
            String sql = "INSERT INTO user(username, password, email, avatar, create_time, update_time, role) VALUES(?,?,?,?,?,?,?)";
            return executeUpdate(sql, user.getUsername(), user.getPassword(), user.getEmail(), user.getAvatar(), user.getCreateTime(), user.getUpdateTime(), user.getRole());
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    @Override
    public boolean update(User user) {
        try {
            String sql = "UPDATE user SET username = ?, password = ?, email = ?, avatar = ?, update_time = ?, role = ? WHERE id = ?";
            return executeUpdate(sql, user.getUsername(), user.getPassword(), user.getEmail(), user.getAvatar(), user.getUpdateTime(), user.getRole(), user.getId());
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    @Override
    public boolean deleteById(Long id) {
        try {
            String sql = "DELETE FROM user WHERE id = ?";
            return executeUpdate(sql, id);
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    @Override
    public User selectByUserName(String username) {
        try {
            String sql = "SELECT " + USER_COLUMNS + " FROM user WHERE username = ?";
            return executeQueryBean(User.class, sql, username);
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    @Override
    public User selectByEmail(String email) {
        try {
            String sql = "SELECT " + USER_COLUMNS + " FROM user WHERE email = ?";
            return executeQueryBean(User.class, sql, email);
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    @Override
    public User selectByEmailExcludeUserId(String email, Long userId) {
        try {
            String sql = "SELECT " + USER_COLUMNS + " FROM user WHERE email = ? AND id != ?";
            return executeQueryBean(User.class, sql, email, userId);
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    @Override
    public boolean updateInfo(Long userId, String email, String avatar, java.sql.Timestamp updateTime) {
        try {
            String sql = "UPDATE user SET email = ?, avatar = ?, update_time = ? WHERE id = ?";
            return executeUpdate(sql, email, avatar, updateTime, userId);
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    @Override
    public boolean updatePassword(Long userId, String newPassword, java.sql.Timestamp updateTime) {
        try {
            String sql = "UPDATE user SET password = ?, update_time = ? WHERE id = ?";
            return executeUpdate(sql, newPassword, updateTime, userId);
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

}
