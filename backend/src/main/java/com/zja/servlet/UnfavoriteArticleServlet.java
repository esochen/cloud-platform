package com.zja.servlet;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.zja.model.JsonResponse;
import com.zja.model.User;
import com.zja.service.ArticleFavoriteService;
import com.zja.service.Impl.ArticleFavoriteServiceImpl;
import com.zja.util.AuthUtil;
import com.zja.util.ServletUtil;

import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;

@WebServlet("/api/article/unfavorite")
public class UnfavoriteArticleServlet extends HttpServlet {
    private final ArticleFavoriteService favoriteService;

    public UnfavoriteArticleServlet() {
        this(new ArticleFavoriteServiceImpl());
    }

    UnfavoriteArticleServlet(ArticleFavoriteService favoriteService) {
        this.favoriteService = favoriteService;
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        User currentUser = AuthUtil.requireLogin(req, resp);
        if (currentUser == null) {
            return;
        }

        FavoriteRequest request;
        try {
            request = ServletUtil.readJsonBody(req, FavoriteRequest.class);
        } catch (IOException e) {
            writeError(resp, HttpServletResponse.SC_BAD_REQUEST, "请求格式错误");
            return;
        }
        if (request == null || request.articleId == null || request.articleId <= 0) {
            writeError(resp, HttpServletResponse.SC_BAD_REQUEST, "文章 ID 无效");
            return;
        }

        try {
            ArticleFavoriteService.OperationResult result =
                    favoriteService.unfavorite(currentUser, request.articleId);
            switch (result) {
                case SUCCESS -> ServletUtil.writeJsonResponse(resp, JsonResponse.success("已取消收藏"));
                case ARTICLE_NOT_FOUND -> writeError(resp, HttpServletResponse.SC_NOT_FOUND, "文章不存在");
                case FORBIDDEN -> writeError(resp, HttpServletResponse.SC_FORBIDDEN, "无权读取该文章");
                case NOT_FAVORITED -> writeError(resp, HttpServletResponse.SC_NOT_FOUND, "该文章尚未收藏");
                default -> writeError(resp, HttpServletResponse.SC_INTERNAL_SERVER_ERROR, "取消收藏失败");
            }
        } catch (RuntimeException e) {
            writeError(resp, HttpServletResponse.SC_INTERNAL_SERVER_ERROR, "取消收藏失败");
        }
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class FavoriteRequest {
        public Long articleId;
    }

    private void writeError(HttpServletResponse resp, int status, String message) throws IOException {
        resp.setStatus(status);
        ServletUtil.writeJsonResponse(resp, JsonResponse.error(message));
    }
}
