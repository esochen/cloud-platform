package com.zja.service.Impl;

import com.zja.dao.Impl.KnowledgeBaseAdminDaoImpl;
import com.zja.dao.Impl.KnowledgeBaseDaoImpl;
import com.zja.dao.KnowledgeBaseAdminDao;
import com.zja.dao.KnowledgeBaseDao;
import com.zja.model.KnowledgeBase;
import com.zja.dao.Impl.UserDaoImpl;
import com.zja.dao.UserDao;
import com.zja.model.User;
import com.zja.service.KnowledgeBaseService;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;


/**
 * @author JA
 * @date: 2025/5/3
 * description:
 */
public class KnowledgeBaseServiceImpl implements KnowledgeBaseService {
    private final KnowledgeBaseDao knowledgeBaseDao;
    private final KnowledgeBaseAdminDao knowledgeBaseAdminDao;
    private final UserDao userDao;

    public KnowledgeBaseServiceImpl() {
        this(new KnowledgeBaseDaoImpl(), new KnowledgeBaseAdminDaoImpl(), new UserDaoImpl());
    }

    KnowledgeBaseServiceImpl(
            KnowledgeBaseDao knowledgeBaseDao,
            KnowledgeBaseAdminDao knowledgeBaseAdminDao,
            UserDao userDao) {
        this.knowledgeBaseDao = knowledgeBaseDao;
        this.knowledgeBaseAdminDao = knowledgeBaseAdminDao;
        this.userDao = userDao;
    }

    @Override
    public List<KnowledgeBase> getAll() {
        return knowledgeBaseDao.selectAll();
    }

    @Override
    public KnowledgeBase getById(Long id) {
        return knowledgeBaseDao.selectById(id);
    }

    @Override
    public boolean create(KnowledgeBase kb) {
        return knowledgeBaseDao.insert(kb);
    }

    @Override
    public boolean update(KnowledgeBase kb) {
        return knowledgeBaseDao.update(kb);
    }

    @Override
    public boolean delete(Long id) {
        return knowledgeBaseDao.deleteById(id);
    }

    @Override
    public List<KnowledgeBase> getByCreatorId(Long creatorId) {
        List<KnowledgeBase> all = knowledgeBaseDao.selectAll();
        List<KnowledgeBase> result = new ArrayList<>();
        for (int i = 0; i < all.size(); i++) {
            KnowledgeBase kb = all.get(i);
            if (kb.getCreatorId() != null && kb.getCreatorId().equals(creatorId)) {
                result.add(kb);
            }
        }
        return result;
    }

    @Override
    public boolean isAlreadyAdmin(Long kbId, Long userId) {
        return knowledgeBaseAdminDao.isUserAdmin(kbId, userId);
    }

    @Override
    public boolean addKnowledgeBaseAdmin(Long kbId, Long userId) {
        return knowledgeBaseAdminDao.addAdmin(kbId, userId);
    }

    @Override
    public boolean userHasManagePermission(Long userId, Long kbId) {
        try {
            // 查询 knowledge_base 表
            KnowledgeBase kb = knowledgeBaseDao.selectById(kbId);
            if (kb == null) {
                return false;
            }
            if (kb.getCreatorId() != null && kb.getCreatorId().equals(userId)) {
                return true;
            }

            // 查询 knowledgebase_admin
            List<Long> adminIds = knowledgeBaseDao.selectAdminIdsByKbId(kbId);
            return adminIds.contains(userId);
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    @Override
    public List<KnowledgeBase> getAllManagedKnowledgeBases(Long userId) {
        return knowledgeBaseDao.selectAllByAdminUserId(userId);
    }

    @Override
    public AdminListResult getAdministrators(User operator, Long knowledgeBaseId) {
        KnowledgeBase knowledgeBase = knowledgeBaseDao.selectById(knowledgeBaseId);
        if (knowledgeBase == null) {
            return new AdminListResult(AdminOperationResult.KNOWLEDGE_BASE_NOT_FOUND, List.of());
        }
        if (!canManageAdministrators(operator, knowledgeBase)) {
            return new AdminListResult(AdminOperationResult.FORBIDDEN, List.of());
        }

        List<AdminView> administrators = new ArrayList<>();
        Set<Long> includedUserIds = new HashSet<>();
        addAdminView(administrators, includedUserIds, knowledgeBase.getCreatorId(), true);
        for (Long adminUserId : knowledgeBaseAdminDao.findAdminIdsByKnowledgeBaseId(knowledgeBaseId)) {
            if (!knowledgeBase.getCreatorId().equals(adminUserId)) {
                addAdminView(administrators, includedUserIds, adminUserId, false);
            }
        }
        return new AdminListResult(AdminOperationResult.SUCCESS, administrators);
    }

    @Override
    public AdminOperationResult inviteAdministrator(
            User operator, Long knowledgeBaseId, String usernameOrEmail) {
        KnowledgeBase knowledgeBase = knowledgeBaseDao.selectById(knowledgeBaseId);
        if (knowledgeBase == null) {
            return AdminOperationResult.KNOWLEDGE_BASE_NOT_FOUND;
        }
        if (!canManageAdministrators(operator, knowledgeBase)) {
            return AdminOperationResult.FORBIDDEN;
        }

        String identifier = usernameOrEmail == null ? "" : usernameOrEmail.trim();
        if (identifier.isEmpty()) {
            return AdminOperationResult.USER_NOT_FOUND;
        }
        User targetUser = userDao.selectByUserName(identifier);
        if (targetUser == null) {
            targetUser = userDao.selectByEmail(identifier);
        }
        if (targetUser == null) {
            return AdminOperationResult.USER_NOT_FOUND;
        }
        if (knowledgeBase.getCreatorId().equals(targetUser.getId())) {
            return AdminOperationResult.CREATOR_CANNOT_BE_INVITED;
        }
        if (knowledgeBaseAdminDao.isUserAdmin(knowledgeBaseId, targetUser.getId())) {
            return AdminOperationResult.ALREADY_ADMIN;
        }

        try {
            return knowledgeBaseAdminDao.addAdmin(knowledgeBaseId, targetUser.getId())
                    ? AdminOperationResult.SUCCESS : AdminOperationResult.FAILED;
        } catch (RuntimeException e) {
            if (knowledgeBaseAdminDao.isUserAdmin(knowledgeBaseId, targetUser.getId())) {
                return AdminOperationResult.ALREADY_ADMIN;
            }
            return AdminOperationResult.FAILED;
        }
    }

    @Override
    public AdminOperationResult removeAdministrator(User operator, Long knowledgeBaseId, Long userId) {
        KnowledgeBase knowledgeBase = knowledgeBaseDao.selectById(knowledgeBaseId);
        if (knowledgeBase == null) {
            return AdminOperationResult.KNOWLEDGE_BASE_NOT_FOUND;
        }
        if (!canManageAdministrators(operator, knowledgeBase)) {
            return AdminOperationResult.FORBIDDEN;
        }
        if (knowledgeBase.getCreatorId().equals(userId)) {
            return AdminOperationResult.CREATOR_CANNOT_BE_REMOVED;
        }
        if (!knowledgeBaseAdminDao.isUserAdmin(knowledgeBaseId, userId)) {
            return AdminOperationResult.NOT_ADMIN;
        }
        try {
            return knowledgeBaseAdminDao.removeAdmin(knowledgeBaseId, userId)
                    ? AdminOperationResult.SUCCESS : AdminOperationResult.FAILED;
        } catch (RuntimeException e) {
            return AdminOperationResult.FAILED;
        }
    }

    private boolean canManageAdministrators(User operator, KnowledgeBase knowledgeBase) {
        return operator != null && (knowledgeBase.getCreatorId().equals(operator.getId())
                || "admin".equalsIgnoreCase(operator.getRole()));
    }

    private void addAdminView(
            List<AdminView> administrators, Set<Long> includedUserIds, Long userId, boolean creator) {
        if (userId == null || !includedUserIds.add(userId)) {
            return;
        }
        User user = userDao.selectById(userId);
        if (user != null) {
            administrators.add(new AdminView(
                    user.getId(), user.getUsername(), user.getEmail(), user.getAvatar(), creator));
        }
    }
}
