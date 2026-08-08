package com.zja.dao;

import com.zja.model.User;

import java.sql.Timestamp;
import java.util.List;

public interface UserDao {
    List<User> selectAll() ;

    User selectById(Long id);

    boolean insert(User user) ;

    boolean update(User user) ;

    boolean deleteById(Long id) ;

    User selectByUserName(String username) ;

    User selectByEmail(String email) ;

    //查重邮箱
    User selectByEmailExcludeUserId(String email, Long userId);

    boolean updateInfo(Long userId, String email, String avatar, Timestamp updateTime);

    boolean updatePassword(Long userId, String newPassword, Timestamp updateTime);




}
