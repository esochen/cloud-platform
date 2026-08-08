package com.zja.service.Impl;

import com.zja.dao.KnowledgeBaseAdminDao;
import com.zja.dao.KnowledgeBaseDao;
import com.zja.dao.UserDao;
import com.zja.model.KnowledgeBase;
import com.zja.model.User;
import com.zja.service.KnowledgeBaseService;
import org.junit.Before;
import org.junit.Test;

import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

public class KnowledgeBaseServiceImplTest {
    private static final Long KNOWLEDGE_BASE_ID = 10L;
    private static final Long CREATOR_ID = 1L;
    private static final Long ADMIN_ID = 2L;
    private static final Long OTHER_USER_ID = 3L;

    private FakeKnowledgeBaseAdminDao adminDao;
    private KnowledgeBaseServiceImpl service;
    private User creator;
    private User otherUser;

    @Before
    public void setUp() {
        KnowledgeBase knowledgeBase = new KnowledgeBase();
        knowledgeBase.setId(KNOWLEDGE_BASE_ID);
        knowledgeBase.setCreatorId(CREATOR_ID);

        creator = user(CREATOR_ID, "creator", "creator@example.test", "user");
        User targetAdmin = user(ADMIN_ID, "invited-admin", "admin@example.test", "user");
        otherUser = user(OTHER_USER_ID, "other-user", "other@example.test", "user");

        FakeUserDao userDao = new FakeUserDao(List.of(creator, targetAdmin, otherUser));
        adminDao = new FakeKnowledgeBaseAdminDao();
        service = new KnowledgeBaseServiceImpl(
                new FakeKnowledgeBaseDao(knowledgeBase), adminDao, userDao);
    }

    @Test
    public void creatorCanInviteAdministrator() {
        KnowledgeBaseService.AdminOperationResult result =
                service.inviteAdministrator(creator, KNOWLEDGE_BASE_ID, "invited-admin");

        assertEquals(KnowledgeBaseService.AdminOperationResult.SUCCESS, result);
        assertTrue(adminDao.isUserAdmin(KNOWLEDGE_BASE_ID, ADMIN_ID));
    }

    @Test
    public void nonCreatorCannotInviteAdministrator() {
        KnowledgeBaseService.AdminOperationResult result =
                service.inviteAdministrator(otherUser, KNOWLEDGE_BASE_ID, "invited-admin");

        assertEquals(KnowledgeBaseService.AdminOperationResult.FORBIDDEN, result);
    }

    @Test
    public void duplicateInvitationIsRejected() {
        adminDao.addAdmin(KNOWLEDGE_BASE_ID, ADMIN_ID);

        KnowledgeBaseService.AdminOperationResult result =
                service.inviteAdministrator(creator, KNOWLEDGE_BASE_ID, "admin@example.test");

        assertEquals(KnowledgeBaseService.AdminOperationResult.ALREADY_ADMIN, result);
    }

    @Test
    public void creatorCannotBeRemovedEvenWhenNotInRelationshipTable() {
        KnowledgeBaseService.AdminOperationResult result =
                service.removeAdministrator(creator, KNOWLEDGE_BASE_ID, CREATOR_ID);

        assertEquals(KnowledgeBaseService.AdminOperationResult.CREATOR_CANNOT_BE_REMOVED, result);
    }

    private static User user(Long id, String username, String email, String role) {
        User user = new User();
        user.setId(id);
        user.setUsername(username);
        user.setEmail(email);
        user.setRole(role);
        return user;
    }

    private static final class FakeKnowledgeBaseDao implements KnowledgeBaseDao {
        private final KnowledgeBase knowledgeBase;

        private FakeKnowledgeBaseDao(KnowledgeBase knowledgeBase) {
            this.knowledgeBase = knowledgeBase;
        }

        @Override
        public KnowledgeBase selectById(Long id) {
            return knowledgeBase.getId().equals(id) ? knowledgeBase : null;
        }

        @Override public List<KnowledgeBase> selectAll() { return List.of(knowledgeBase); }
        @Override public boolean insert(KnowledgeBase value) { return false; }
        @Override public boolean update(KnowledgeBase value) { return false; }
        @Override public boolean deleteById(Long id) { return false; }
        @Override public List<Long> selectAdminIdsByKbId(Long kbId) { return List.of(); }
        @Override public List<KnowledgeBase> selectByAdminUserId(Long userId) { return List.of(); }
        @Override public List<KnowledgeBase> selectAllByAdminUserId(Long userId) { return List.of(); }
    }

    private static final class FakeKnowledgeBaseAdminDao implements KnowledgeBaseAdminDao {
        private final Map<Long, Set<Long>> administrators = new HashMap<>();

        @Override
        public boolean addAdmin(Long knowledgeBaseId, Long userId) {
            return administrators.computeIfAbsent(knowledgeBaseId, ignored -> new HashSet<>()).add(userId);
        }

        @Override
        public boolean removeAdmin(Long knowledgeBaseId, Long userId) {
            Set<Long> userIds = administrators.get(knowledgeBaseId);
            return userIds != null && userIds.remove(userId);
        }

        @Override
        public List<Long> findAdminIdsByKnowledgeBaseId(Long knowledgeBaseId) {
            return new ArrayList<>(administrators.getOrDefault(knowledgeBaseId, Set.of()));
        }

        @Override
        public boolean isUserAdmin(Long knowledgeBaseId, Long userId) {
            return administrators.getOrDefault(knowledgeBaseId, Set.of()).contains(userId);
        }
    }

    private static final class FakeUserDao implements UserDao {
        private final Map<Long, User> usersById = new HashMap<>();

        private FakeUserDao(List<User> users) {
            for (User user : users) {
                usersById.put(user.getId(), user);
            }
        }

        @Override
        public User selectById(Long id) {
            return usersById.get(id);
        }

        @Override
        public User selectByUserName(String username) {
            return usersById.values().stream()
                    .filter(user -> username.equals(user.getUsername()))
                    .findFirst().orElse(null);
        }

        @Override
        public User selectByEmail(String email) {
            return usersById.values().stream()
                    .filter(user -> email.equals(user.getEmail()))
                    .findFirst().orElse(null);
        }

        @Override public List<User> selectAll() { return new ArrayList<>(usersById.values()); }
        @Override public boolean insert(User user) { return false; }
        @Override public boolean update(User user) { return false; }
        @Override public boolean deleteById(Long id) { return false; }
        @Override public User selectByEmailExcludeUserId(String email, Long userId) { return null; }
        @Override public boolean updateInfo(Long userId, String email, String avatar, Timestamp time) { return false; }
        @Override public boolean updatePassword(Long userId, String password, Timestamp time) { return false; }
    }
}
