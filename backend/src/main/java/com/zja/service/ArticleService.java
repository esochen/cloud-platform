package com.zja.service;

import com.zja.model.Article;
import com.zja.model.User;

import java.util.List;

/**
 * @author JA
 * @date: 2025/5/4
 * description:
 */
public interface ArticleService {
    enum OperationResult {
        SUCCESS,
        NOT_FOUND,
        FORBIDDEN,
        INVALID_TARGET,
        FAILED
    }

    enum AccessResult {
        ALLOWED,
        NOT_FOUND,
        LOGIN_REQUIRED,
        FORBIDDEN
    }

    class ArticleReadResult {
        private final AccessResult accessResult;
        private final Article article;

        public ArticleReadResult(AccessResult accessResult, Article article) {
            this.accessResult = accessResult;
            this.article = article;
        }

        public AccessResult getAccessResult() {
            return accessResult;
        }

        public Article getArticle() {
            return article;
        }
    }

    class ArticleListResult {
        private final AccessResult accessResult;
        private final List<Article> articles;
        private final int total;

        public ArticleListResult(AccessResult accessResult, List<Article> articles, int total) {
            this.accessResult = accessResult;
            this.articles = articles;
            this.total = total;
        }

        public AccessResult getAccessResult() {
            return accessResult;
        }

        public List<Article> getArticles() {
            return articles;
        }

        public int getTotal() {
            return total;
        }
    }

    Article getArticleById(Long id);

    ArticleReadResult readArticle(User currentUser, Long id);

    boolean createArticle(Article article);

    OperationResult updateArticle(User currentUser, Long articleId, String title,
                                  String content, Long targetKnowledgeBaseId);

    OperationResult deleteArticle(User currentUser, Long id);

    boolean canManageArticle(User currentUser, Article article);

    AccessResult checkReadAccess(User currentUser, Long articleId);

    AccessResult checkKnowledgeBaseReadAccess(User currentUser, Long knowledgeBaseId);

    ArticleListResult listArticles(User currentUser, Long knowledgeBaseId);

    ArticleListResult searchArticles(User currentUser, Long knowledgeBaseId,
                                     String keyword, int page, int pageSize);

    ArticleListResult getPublicArticles(int page, int pageSize);
}
