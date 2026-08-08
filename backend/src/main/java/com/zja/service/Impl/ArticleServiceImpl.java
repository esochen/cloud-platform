package com.zja.service.Impl;

import com.zja.dao.ArticleDao;
import com.zja.dao.Impl.ArticleDaoImpl;
import com.zja.model.Article;
import com.zja.model.KnowledgeBase;
import com.zja.model.User;
import com.zja.service.ArticleService;
import com.zja.service.KnowledgeBaseService;

import java.sql.Timestamp;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

/**
 * @author JA
 * @date: 2025/5/4
 * description:
 */
public class ArticleServiceImpl implements ArticleService {
    private final ArticleDao articleDao = new ArticleDaoImpl();
    private final KnowledgeBaseService knowledgeBaseService = new KnowledgeBaseServiceImpl();

    @Override
    public Article getArticleById(Long id) {
        return articleDao.selectById(id);
    }

    @Override
    public ArticleReadResult readArticle(User currentUser, Long id) {
        Article article = articleDao.selectById(id);
        if (article == null) {
            return new ArticleReadResult(AccessResult.NOT_FOUND, null);
        }
        AccessResult accessResult = checkKnowledgeBaseReadAccess(
                currentUser, article.getKnowledgeBaseId());
        return new ArticleReadResult(accessResult,
                accessResult == AccessResult.ALLOWED ? article : null);
    }

    @Override
    public boolean createArticle(Article article) {
        return articleDao.insert(article);
    }

    @Override
    public OperationResult updateArticle(User currentUser, Long articleId, String title,
                                         String content, Long targetKnowledgeBaseId) {
        Article article = articleDao.selectById(articleId);
        if (article == null) {
            return OperationResult.NOT_FOUND;
        }
        if (!canManageArticle(currentUser, article)) {
            return OperationResult.FORBIDDEN;
        }

        KnowledgeBase targetKnowledgeBase = knowledgeBaseService.getById(targetKnowledgeBaseId);
        if (targetKnowledgeBase == null) {
            return OperationResult.INVALID_TARGET;
        }

        Long originalKnowledgeBaseId = article.getKnowledgeBaseId();
        if (!Objects.equals(originalKnowledgeBaseId, targetKnowledgeBaseId)
                && (!canManageKnowledgeBase(currentUser, originalKnowledgeBaseId)
                || !canManageKnowledgeBase(currentUser, targetKnowledgeBaseId))) {
            return OperationResult.FORBIDDEN;
        }

        article.setTitle(title);
        article.setContent(content);
        article.setKnowledgeBaseId(targetKnowledgeBaseId);
        article.setUpdatedAt(new Timestamp(System.currentTimeMillis()));
        return articleDao.update(article) ? OperationResult.SUCCESS : OperationResult.FAILED;
    }

    @Override
    public OperationResult deleteArticle(User currentUser, Long id) {
        Article article = articleDao.selectById(id);
        if (article == null) {
            return OperationResult.NOT_FOUND;
        }
        if (!canManageArticle(currentUser, article)) {
            return OperationResult.FORBIDDEN;
        }
        return articleDao.deleteById(id) ? OperationResult.SUCCESS : OperationResult.FAILED;
    }

    @Override
    public boolean canManageArticle(User currentUser, Article article) {
        if (currentUser == null || currentUser.getId() == null || article == null) {
            return false;
        }
        if (isSystemAdmin(currentUser)) {
            return true;
        }
        if (currentUser.getId().equals(article.getAuthorId())) {
            return true;
        }
        return canManageKnowledgeBase(currentUser, article.getKnowledgeBaseId());
    }

    @Override
    public AccessResult checkReadAccess(User currentUser, Long articleId) {
        Article article = articleDao.selectById(articleId);
        if (article == null) {
            return AccessResult.NOT_FOUND;
        }
        return checkKnowledgeBaseReadAccess(currentUser, article.getKnowledgeBaseId());
    }

    @Override
    public AccessResult checkKnowledgeBaseReadAccess(User currentUser, Long knowledgeBaseId) {
        KnowledgeBase knowledgeBase = knowledgeBaseService.getById(knowledgeBaseId);
        if (knowledgeBase == null) {
            return AccessResult.NOT_FOUND;
        }
        if ("public".equalsIgnoreCase(knowledgeBase.getAccessLevel())) {
            return AccessResult.ALLOWED;
        }
        if (currentUser == null) {
            return AccessResult.LOGIN_REQUIRED;
        }
        return canManageKnowledgeBase(currentUser, knowledgeBaseId)
                ? AccessResult.ALLOWED : AccessResult.FORBIDDEN;
    }

    @Override
    public ArticleListResult listArticles(User currentUser, Long knowledgeBaseId) {
        if (knowledgeBaseId == null) {
            List<Article> articles = articleDao.selectAccessibleArticles(
                    currentUser == null ? null : currentUser.getId(), isSystemAdmin(currentUser));
            return new ArticleListResult(AccessResult.ALLOWED, articles, articles.size());
        }

        AccessResult accessResult = checkKnowledgeBaseReadAccess(currentUser, knowledgeBaseId);
        if (accessResult != AccessResult.ALLOWED) {
            return new ArticleListResult(accessResult, Collections.emptyList(), 0);
        }
        List<Article> articles = articleDao.selectByKnowledgeBaseId(knowledgeBaseId);
        return new ArticleListResult(AccessResult.ALLOWED, articles, articles.size());
    }

    @Override
    public ArticleListResult searchArticles(User currentUser, Long knowledgeBaseId,
                                            String keyword, int page, int pageSize) {
        int offset = (page - 1) * pageSize;
        String safeKeyword = keyword == null ? "" : keyword;

        if (knowledgeBaseId != null) {
            AccessResult accessResult = checkKnowledgeBaseReadAccess(currentUser, knowledgeBaseId);
            if (accessResult != AccessResult.ALLOWED) {
                return new ArticleListResult(accessResult, Collections.emptyList(), 0);
            }
            List<Article> articles = articleDao.searchArticles(
                    knowledgeBaseId, safeKeyword, offset, pageSize);
            int total = articleDao.countArticles(knowledgeBaseId, safeKeyword);
            return new ArticleListResult(AccessResult.ALLOWED, articles, total);
        }

        Long userId = currentUser == null ? null : currentUser.getId();
        boolean systemAdmin = isSystemAdmin(currentUser);
        List<Article> articles = articleDao.searchAccessibleArticles(
                userId, systemAdmin, safeKeyword, offset, pageSize);
        int total = articleDao.countAccessibleArticles(userId, systemAdmin, safeKeyword);
        return new ArticleListResult(AccessResult.ALLOWED, articles, total);
    }

    @Override
    public ArticleListResult getPublicArticles(int page, int pageSize) {
        int offset = (page - 1) * pageSize;
        List<Article> articles = articleDao.selectPublicArticles(offset, pageSize);
        return new ArticleListResult(
                AccessResult.ALLOWED, articles, articleDao.countPublicArticles());
    }

    private boolean canManageKnowledgeBase(User currentUser, Long knowledgeBaseId) {
        return currentUser != null
                && currentUser.getId() != null
                && knowledgeBaseId != null
                && (isSystemAdmin(currentUser)
                || knowledgeBaseService.userHasManagePermission(currentUser.getId(), knowledgeBaseId));
    }

    private boolean isSystemAdmin(User currentUser) {
        return currentUser != null && "admin".equalsIgnoreCase(currentUser.getRole());
    }

}
