package com.zja.service.Impl;

import com.zja.dao.ArticleFavoriteDao;
import com.zja.model.Article;
import com.zja.model.ArticleFavorite;
import com.zja.model.User;
import com.zja.service.ArticleFavoriteService;
import com.zja.service.ArticleService;
import org.junit.Before;
import org.junit.Test;

import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

public class ArticleFavoriteServiceImplTest {
    private static final Long USER_A = 1L;
    private static final Long PUBLIC_ARTICLE = 10L;
    private static final Long PRIVATE_ARTICLE = 20L;

    private User userA;
    private FakeArticleService articleService;
    private FakeArticleFavoriteDao favoriteDao;
    private ArticleFavoriteServiceImpl service;

    @Before
    public void setUp() {
        userA = user(USER_A);
        articleService = new FakeArticleService();
        favoriteDao = new FakeArticleFavoriteDao(articleService);
        service = new ArticleFavoriteServiceImpl(favoriteDao, articleService);
        articleService.allow(USER_A, PUBLIC_ARTICLE);
    }

    @Test
    public void userCanFavoriteReadablePublicArticle() {
        assertEquals(ArticleFavoriteService.OperationResult.SUCCESS,
                service.favorite(userA, PUBLIC_ARTICLE));
        assertTrue(favoriteDao.exists(USER_A, PUBLIC_ARTICLE));
    }

    @Test
    public void duplicateFavoriteIsRejected() {
        service.favorite(userA, PUBLIC_ARTICLE);

        assertEquals(ArticleFavoriteService.OperationResult.ALREADY_FAVORITED,
                service.favorite(userA, PUBLIC_ARTICLE));
    }

    @Test
    public void userCannotFavoritePrivateArticleWithoutReadPermission() {
        articleService.forbid(USER_A, PRIVATE_ARTICLE);

        assertEquals(ArticleFavoriteService.OperationResult.FORBIDDEN,
                service.favorite(userA, PRIVATE_ARTICLE));
        assertEquals(0, favoriteDao.favorites.size());
    }

    @Test
    public void revokedPrivateArticleDisappearsFromFavoritesList() {
        articleService.allow(USER_A, PRIVATE_ARTICLE);
        service.favorite(userA, PRIVATE_ARTICLE);
        assertEquals(1, service.list(userA, 1, 10).size());

        articleService.forbid(USER_A, PRIVATE_ARTICLE);

        assertTrue(service.list(userA, 1, 10).isEmpty());
        assertEquals(0, service.count(userA));
    }

    @Test
    public void unfavoriteRemovesArticleFromList() {
        service.favorite(userA, PUBLIC_ARTICLE);

        assertEquals(ArticleFavoriteService.OperationResult.SUCCESS,
                service.unfavorite(userA, PUBLIC_ARTICLE));
        assertTrue(service.list(userA, 1, 10).isEmpty());
    }

    private static User user(Long id) {
        User user = new User();
        user.setId(id);
        user.setRole("user");
        return user;
    }

    private static final class FakeArticleFavoriteDao implements ArticleFavoriteDao {
        private final Map<String, ArticleFavorite> favorites = new LinkedHashMap<>();
        private final FakeArticleService articleService;
        private long nextId = 1;

        private FakeArticleFavoriteDao(FakeArticleService articleService) {
            this.articleService = articleService;
        }

        @Override
        public AddResult add(Long userId, Long articleId) {
            String key = key(userId, articleId);
            if (favorites.containsKey(key)) {
                return AddResult.DUPLICATE;
            }
            ArticleFavorite favorite = new ArticleFavorite();
            favorite.setId(nextId++);
            favorite.setArticleId(articleId);
            favorite.setTitle("article-" + articleId);
            favorite.setKnowledgeBaseId(100L);
            favorite.setKnowledgeBaseName("knowledge-base");
            favorite.setCreatedAt(new Timestamp(System.currentTimeMillis()));
            favorites.put(key, favorite);
            return AddResult.ADDED;
        }

        @Override
        public boolean remove(Long userId, Long articleId) {
            return favorites.remove(key(userId, articleId)) != null;
        }

        @Override
        public boolean exists(Long userId, Long articleId) {
            return favorites.containsKey(key(userId, articleId));
        }

        @Override
        public List<ArticleFavorite> selectVisibleFavorites(Long userId, boolean systemAdmin,
                                                            int offset, int limit) {
            List<ArticleFavorite> visible = new ArrayList<>();
            for (Map.Entry<String, ArticleFavorite> entry : favorites.entrySet()) {
                ArticleFavorite favorite = entry.getValue();
                if (entry.getKey().startsWith(userId + ":")
                        && articleService.checkReadAccess(user(userId), favorite.getArticleId())
                        == ArticleService.AccessResult.ALLOWED) {
                    visible.add(favorite);
                }
            }
            return visible.subList(Math.min(offset, visible.size()),
                    Math.min(offset + limit, visible.size()));
        }

        @Override
        public int countVisibleFavorites(Long userId, boolean systemAdmin) {
            return selectVisibleFavorites(userId, systemAdmin, 0, Integer.MAX_VALUE).size();
        }

        private String key(Long userId, Long articleId) {
            return userId + ":" + articleId;
        }
    }

    private static final class FakeArticleService implements ArticleService {
        private final Map<String, AccessResult> access = new HashMap<>();

        private void allow(Long userId, Long articleId) {
            access.put(key(userId, articleId), AccessResult.ALLOWED);
        }

        private void forbid(Long userId, Long articleId) {
            access.put(key(userId, articleId), AccessResult.FORBIDDEN);
        }

        @Override
        public AccessResult checkReadAccess(User currentUser, Long articleId) {
            return access.getOrDefault(key(currentUser.getId(), articleId), AccessResult.NOT_FOUND);
        }

        private String key(Long userId, Long articleId) {
            return userId + ":" + articleId;
        }

        @Override public Article getArticleById(Long id) { return null; }
        @Override public ArticleReadResult readArticle(User currentUser, Long id) { return null; }
        @Override public boolean createArticle(Article article) { return false; }
        @Override public OperationResult updateArticle(User currentUser, Long articleId, String title, String content, Long targetKnowledgeBaseId) { return OperationResult.FAILED; }
        @Override public OperationResult deleteArticle(User currentUser, Long id) { return OperationResult.FAILED; }
        @Override public boolean canManageArticle(User currentUser, Article article) { return false; }
        @Override public AccessResult checkKnowledgeBaseReadAccess(User currentUser, Long knowledgeBaseId) { return AccessResult.FORBIDDEN; }
        @Override public ArticleListResult listArticles(User currentUser, Long knowledgeBaseId) { return new ArticleListResult(AccessResult.FORBIDDEN, List.of(), 0); }
        @Override public ArticleListResult searchArticles(User currentUser, Long knowledgeBaseId, String keyword, int page, int pageSize) { return new ArticleListResult(AccessResult.FORBIDDEN, List.of(), 0); }
        @Override public ArticleListResult getPublicArticles(int page, int pageSize) { return new ArticleListResult(AccessResult.ALLOWED, List.of(), 0); }
    }
}
