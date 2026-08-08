package com.zja.service.Impl;

import com.zja.dao.Impl.UserDaoImpl;
import com.zja.dao.UserDao;
import com.zja.model.User;
import com.zja.service.UserService;
import com.zja.util.PasswordUtil;

import java.sql.Timestamp;


/**
 * @author JA
 * @date: 2025/5/2
 * description:
 */
public class UserServiceImpl implements UserService {

    private final UserDao userDao;

    public UserServiceImpl() {
        this(new UserDaoImpl());
    }

    UserServiceImpl(UserDao userDao) {
        this.userDao = userDao;
    }

    /**
     * 用户登录
     * @param username
     * @param password
     * @return
     */
    @Override
    public User login(String username, String rawPassword) {
        try {
            User user = userDao.selectByUserName(username);
            if (user == null || !PasswordUtil.matches(rawPassword, user.getPassword())) {
                return null;
            }

            if (!PasswordUtil.isBcryptHash(user.getPassword())) {
                String upgradedHash = PasswordUtil.hash(rawPassword);
                boolean upgraded = userDao.updatePassword(
                        user.getId(), upgradedHash, new Timestamp(System.currentTimeMillis()));
                if (!upgraded) {
                    return null;
                }
            }

            user.setPassword(null);
            return user;
        } catch (Exception e) {
            throw new RuntimeException("登录失败",e);
        }
    }

    /**
     * 用户注册
     * @param user
     * @return
     */
    @Override
    public boolean register(User user, String rawPassword) {
        try {
            if (userDao.selectByUserName(user.getUsername()) != null
                    || userDao.selectByEmail(user.getEmail()) != null) {
                return false;
            }
            Timestamp now = new Timestamp(System.currentTimeMillis());
            user.setCreateTime(now);
            user.setUpdateTime(now);
            if(user.getRole() == null){
                user.setRole("user");
                //默认角色
            }
            user.setPassword(PasswordUtil.hash(rawPassword));
            try {
                return userDao.insert(user);
            } finally {
                user.setPassword(null);
            }
        } catch (Exception e) {
            throw new RuntimeException("注册失败",e);
        }
    }

    @Override
    public User findById(Long id) {
        return userDao.selectById(id);
    }

    @Override
    public User findByUsername(String username) {
        return userDao.selectByUserName(username);
    }

    @Override
    public User findByEmail(String email) {
        return userDao.selectByEmail(email);
    }

    @Override
    public User getUserByEmailExcludeId(String email, Long excludeId) {
        return userDao.selectByEmailExcludeUserId(email, excludeId);
    }

    @Override
    public boolean updateInfo(Long userId, String email, String avatar) {
        return userDao.updateInfo(userId, email, avatar, new Timestamp(System.currentTimeMillis()));
    }

    @Override
    public PasswordUpdateResult updatePassword(Long userId, String oldPassword, String newPassword) {
        User user = userDao.selectById(userId);
        if (user == null) {
            return PasswordUpdateResult.FAILED;
        }
        if (!PasswordUtil.matches(oldPassword, user.getPassword())) {
            return PasswordUpdateResult.OLD_PASSWORD_MISMATCH;
        }

        boolean updated = userDao.updatePassword(
                userId,
                PasswordUtil.hash(newPassword),
                new Timestamp(System.currentTimeMillis())
        );
        return updated ? PasswordUpdateResult.SUCCESS : PasswordUpdateResult.FAILED;
    }


}
