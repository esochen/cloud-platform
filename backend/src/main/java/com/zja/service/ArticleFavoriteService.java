package com.zja.service;

import com.zja.model.ArticleFavorite;
import com.zja.model.User;

import java.util.List;

public interface ArticleFavoriteService {
    enum OperationResult {
        SUCCESS,
        ARTICLE_NOT_FOUND,
        FORBIDDEN,
        ALREADY_FAVORITED,
        NOT_FAVORITED,
        FAILED
    }

    final class StatusResult {
        private final OperationResult result;
        private final boolean favorited;

        public StatusResult(OperationResult result, boolean favorited) {
            this.result = result;
            this.favorited = favorited;
        }

        public OperationResult getResult() {
            return result;
        }

        public boolean isFavorited() {
            return favorited;
        }
    }

    OperationResult favorite(User currentUser, Long articleId);

    OperationResult unfavorite(User currentUser, Long articleId);

    StatusResult getStatus(User currentUser, Long articleId);

    List<ArticleFavorite> list(User currentUser, int page, int pageSize);

    int count(User currentUser);
}
