package com.zja.service;

import com.zja.model.KnowledgeBase;
import com.zja.model.User;

import java.util.List;

/**
 * @author JA
 * @date: 2025/5/3
 * description:
 */
public interface KnowledgeBaseService {
    List<KnowledgeBase> getAll();

    KnowledgeBase getById(Long id);

    boolean create(KnowledgeBase kb);

    boolean update(KnowledgeBase kb);

    boolean delete(Long id);

    List<KnowledgeBase> getByCreatorId(Long creatorId);

    boolean isAlreadyAdmin(Long kbId, Long userId);

    boolean addKnowledgeBaseAdmin(Long kbId, Long userId);
    //判断用户是否能管理知识库
    boolean userHasManagePermission(Long userId, Long kbId);

    public List<KnowledgeBase> getAllManagedKnowledgeBases(Long userId);

    AdminListResult getAdministrators(User operator, Long knowledgeBaseId);

    AdminOperationResult inviteAdministrator(User operator, Long knowledgeBaseId, String usernameOrEmail);

    AdminOperationResult removeAdministrator(User operator, Long knowledgeBaseId, Long userId);

    record AdminView(Long userId, String username, String email, String avatar, boolean creator) {
    }

    record AdminListResult(AdminOperationResult result, List<AdminView> administrators) {
    }

    enum AdminOperationResult {
        SUCCESS,
        KNOWLEDGE_BASE_NOT_FOUND,
        USER_NOT_FOUND,
        FORBIDDEN,
        ALREADY_ADMIN,
        CREATOR_CANNOT_BE_INVITED,
        CREATOR_CANNOT_BE_REMOVED,
        NOT_ADMIN,
        FAILED
    }
}
