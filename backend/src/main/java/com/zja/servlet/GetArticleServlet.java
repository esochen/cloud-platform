package com.zja.servlet;

import com.zja.model.JsonResponse;
import com.zja.model.User;
import com.zja.service.ArticleService;
import com.zja.service.ArticleViewHistoryService;
import com.zja.service.Impl.ArticleServiceImpl;
import com.zja.service.Impl.ArticleViewHistoryServiceImpl;
import com.zja.util.AuthUtil;
import com.zja.util.ServletUtil;

import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** 按文章所属知识库的可见性读取单篇文章。 */
@WebServlet("/api/article/get")
public class GetArticleServlet extends HttpServlet {
    private static final Logger LOGGER = LoggerFactory.getLogger(GetArticleServlet.class);
    private final ArticleService articleService;
    private final ArticleViewHistoryService viewHistoryService;

    public GetArticleServlet() {
        this(new ArticleServiceImpl(), new ArticleViewHistoryServiceImpl());
    }

    GetArticleServlet(ArticleService articleService,
                      ArticleViewHistoryService viewHistoryService) {
        this.articleService = articleService;
        this.viewHistoryService = viewHistoryService;
    }

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        Long id;
        try {
            id = Long.valueOf(req.getParameter("id"));
        } catch (NumberFormatException | NullPointerException e) {
            writeError(resp, HttpServletResponse.SC_BAD_REQUEST, "文章ID格式错误");
            return;
        }

        try {
            User currentUser = AuthUtil.getCurrentUser(req);
            ArticleService.ArticleReadResult result = articleService.readArticle(currentUser, id);
            switch (result.getAccessResult()) {
                case ALLOWED -> {
                    recordViewSafely(currentUser, id);
                    ServletUtil.writeJsonResponse(
                            resp, JsonResponse.success("查询成功", result.getArticle()));
                }
                case LOGIN_REQUIRED -> writeError(resp, HttpServletResponse.SC_UNAUTHORIZED, "请先登录");
                case FORBIDDEN -> writeError(resp, HttpServletResponse.SC_FORBIDDEN, "无权读取该文章");
                case NOT_FOUND -> writeError(resp, HttpServletResponse.SC_NOT_FOUND, "文章不存在");
            }
        } catch (RuntimeException e) {
            writeError(resp, HttpServletResponse.SC_INTERNAL_SERVER_ERROR, "读取文章失败");
        }
    }

    private void recordViewSafely(User currentUser, Long articleId) {
        if (currentUser == null || currentUser.getId() == null) {
            return;
        }
        try {
            viewHistoryService.recordView(currentUser.getId(), articleId);
        } catch (RuntimeException e) {
            LOGGER.warn("Unable to record article view exceptionType={}",
                    e.getClass().getSimpleName());
        }
    }

    private void writeError(HttpServletResponse resp, int status, String message) throws IOException {
        resp.setStatus(status);
        ServletUtil.writeJsonResponse(resp, JsonResponse.error(message));
    }
}
