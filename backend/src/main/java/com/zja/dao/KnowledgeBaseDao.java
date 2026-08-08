package com.zja.dao;

import com.zja.model.KnowledgeBase;

import java.util.List;


/**
 * @author JA
 */
public interface KnowledgeBaseDao {
    List<KnowledgeBase> selectAll();

    KnowledgeBase selectById(Long id);

    boolean insert(KnowledgeBase knowledgeBase);

    boolean update(KnowledgeBase knowledgeBase);

    boolean deleteById(Long id);

    List<Long> selectAdminIdsByKbId(Long kbId);

    //查询用户作为管理员的知识库列表
    List<KnowledgeBase> selectByAdminUserId(Long userId);
    //查询用户作为管理员和创建者的知识库列表
    List<KnowledgeBase> selectAllByAdminUserId(Long userId);
}
