package com.zja.service.Impl;

import com.zja.dao.UserDao;
import com.zja.model.User;
import com.zja.util.PasswordUtil;
import org.junit.Test;

import java.sql.Timestamp;
import java.util.Collections;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

public class UserServiceImplTest {
    @Test
    public void successfulLegacyLoginUpgradesStoredPasswordToBcrypt() {
        String legacyPassword = "legacy-test-password";
        FakeUserDao userDao = new FakeUserDao("legacy-user", legacyPassword);
        UserServiceImpl service = new UserServiceImpl(userDao);

        User loggedIn = service.login("legacy-user", legacyPassword);

        assertNotNull(loggedIn);
        assertNull(loggedIn.getPassword());
        assertEquals(1, userDao.passwordUpdateCount);
        assertTrue(PasswordUtil.isBcryptHash(userDao.storedPassword));
        assertTrue(PasswordUtil.matches(legacyPassword, userDao.storedPassword));
    }

    private static final class FakeUserDao implements UserDao {
        private final String username;
        private String storedPassword;
        private int passwordUpdateCount;

        private FakeUserDao(String username, String storedPassword) {
            this.username = username;
            this.storedPassword = storedPassword;
        }

        @Override
        public User selectByUserName(String requestedUsername) {
            if (!username.equals(requestedUsername)) {
                return null;
            }
            User user = new User();
            user.setId(1L);
            user.setUsername(username);
            user.setPassword(storedPassword);
            user.setRole("user");
            return user;
        }

        @Override
        public boolean updatePassword(Long userId, String newPassword, Timestamp updateTime) {
            storedPassword = newPassword;
            passwordUpdateCount++;
            return true;
        }

        @Override
        public List<User> selectAll() {
            return Collections.emptyList();
        }

        @Override
        public User selectById(Long id) {
            return null;
        }

        @Override
        public boolean insert(User user) {
            return false;
        }

        @Override
        public boolean update(User user) {
            return false;
        }

        @Override
        public boolean deleteById(Long id) {
            return false;
        }

        @Override
        public User selectByEmail(String email) {
            return null;
        }

        @Override
        public User selectByEmailExcludeUserId(String email, Long userId) {
            return null;
        }

        @Override
        public boolean updateInfo(Long userId, String email, String avatar, Timestamp updateTime) {
            return false;
        }
    }
}
