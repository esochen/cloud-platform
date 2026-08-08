package com.zja.servlet;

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

@WebServlet("/api/article/favorite/status")
public class GetArticleFavoriteStatusServlet extends HttpServlet {
    private final ArticleFavoriteService favoriteService;

    public GetArticleFavoriteStatusServlet() {
        this(new ArticleFavoriteServiceImpl());
    }

    GetArticleFavoriteStatusServlet(ArticleFavoriteService favoriteService) {
        this.favoriteService = favoriteService;
    }

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        User currentUser = AuthUtil.requireLogin(req, resp);
        if (currentUser == null) {
            return;
        }

        Long articleId;
        try {
            articleId = Long.valueOf(req.getParameter("articleId"));
            if (articleId <= 0) {
                throw new NumberFormatException();
            }
        } catch (NumberFormatException | NullPointerException e) {
            writeError(resp, HttpServletResponse.SC_BAD_REQUEST, "文章 ID 无效");
            return;
        }

        try {
            ArticleFavoriteService.StatusResult result =
                    favoriteService.getStatus(currentUser, articleId);
            switch (result.getResult()) {
                case SUCCESS -> ServletUtil.writeJsonResponse(
                        resp, JsonResponse.success(result.isFavorited()));
                case ARTICLE_NOT_FOUND -> writeError(resp, HttpServletResponse.SC_NOT_FOUND, "文章不存在");
                case FORBIDDEN -> writeError(resp, HttpServletResponse.SC_FORBIDDEN, "无权读取该文章");
                default -> writeError(resp, HttpServletResponse.SC_INTERNAL_SERVER_ERROR, "获取收藏状态失败");
            }
        } catch (RuntimeException e) {
            writeError(resp, HttpServletResponse.SC_INTERNAL_SERVER_ERROR, "获取收藏状态失败");
        }
    }

    private void writeError(HttpServletResponse resp, int status, String message) throws IOException {
        resp.setStatus(status);
        ServletUtil.writeJsonResponse(resp, JsonResponse.error(message));
    }
}
