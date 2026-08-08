package com.zja.service;

import com.zja.model.User;

/**
 * @author JA
 * @date: 2025/5/2
 * description:
 */
public interface UserService {
    enum PasswordUpdateResult {
        SUCCESS,
        OLD_PASSWORD_MISMATCH,
        FAILED
    }

    User login(String username, String password);

    boolean register(User user, String rawPassword);

    User findById(Long id);

    User findByUsername(String username);

    User findByEmail(String email);

    User getUserByEmailExcludeId(String email, Long excludeId);

    boolean updateInfo(Long userId, String email, String avatar);

    PasswordUpdateResult updatePassword(Long userId, String oldPassword, String newPassword);

}
