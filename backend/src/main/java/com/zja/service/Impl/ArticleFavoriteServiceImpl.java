package com.zja.service.Impl;

import com.zja.dao.ArticleFavoriteDao;
import com.zja.dao.Impl.ArticleFavoriteDaoImpl;
import com.zja.model.ArticleFavorite;
import com.zja.model.User;
import com.zja.service.ArticleFavoriteService;
import com.zja.service.ArticleService;

import java.util.List;

public class ArticleFavoriteServiceImpl implements ArticleFavoriteService {
    private final ArticleFavoriteDao favoriteDao;
    private final ArticleService articleService;

    public ArticleFavoriteServiceImpl() {
        this(new ArticleFavoriteDaoImpl(), new ArticleServiceImpl());
    }

    ArticleFavoriteServiceImpl(ArticleFavoriteDao favoriteDao, ArticleService articleService) {
        this.favoriteDao = favoriteDao;
        this.articleService = articleService;
    }

    @Override
    public OperationResult favorite(User currentUser, Long articleId) {
        OperationResult accessResult = checkAccess(currentUser, articleId);
        if (accessResult != OperationResult.SUCCESS) {
            return accessResult;
        }
        return favoriteDao.add(currentUser.getId(), articleId) == ArticleFavoriteDao.AddResult.ADDED
                ? OperationResult.SUCCESS : OperationResult.ALREADY_FAVORITED;
    }

    @Override
    public OperationResult unfavorite(User currentUser, Long articleId) {
        OperationResult accessResult = checkAccess(currentUser, articleId);
        if (accessResult != OperationResult.SUCCESS) {
            return accessResult;
        }
        return favoriteDao.remove(currentUser.getId(), articleId)
                ? OperationResult.SUCCESS : OperationResult.NOT_FAVORITED;
    }

    @Override
    public StatusResult getStatus(User currentUser, Long articleId) {
        OperationResult accessResult = checkAccess(currentUser, articleId);
        if (accessResult != OperationResult.SUCCESS) {
            return new StatusResult(accessResult, false);
        }
        return new StatusResult(OperationResult.SUCCESS,
                favoriteDao.exists(currentUser.getId(), articleId));
    }

    @Override
    public List<ArticleFavorite> list(User currentUser, int page, int pageSize) {
        return favoriteDao.selectVisibleFavorites(currentUser.getId(), isSystemAdmin(currentUser),
                (page - 1) * pageSize, pageSize);
    }

    @Override
    public int count(User currentUser) {
        return favoriteDao.countVisibleFavorites(currentUser.getId(), isSystemAdmin(currentUser));
    }

    private OperationResult checkAccess(User currentUser, Long articleId) {
        ArticleService.AccessResult accessResult = articleService.checkReadAccess(currentUser, articleId);
        return switch (accessResult) {
            case ALLOWED -> OperationResult.SUCCESS;
            case NOT_FOUND -> OperationResult.ARTICLE_NOT_FOUND;
            case LOGIN_REQUIRED, FORBIDDEN -> OperationResult.FORBIDDEN;
        };
    }

    private boolean isSystemAdmin(User currentUser) {
        return currentUser != null && "admin".equalsIgnoreCase(currentUser.getRole());
    }
}
