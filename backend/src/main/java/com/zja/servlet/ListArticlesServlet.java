package com.zja.servlet;

import com.zja.model.JsonResponse;
import com.zja.model.User;
import com.zja.service.ArticleService;
import com.zja.service.Impl.ArticleServiceImpl;
import com.zja.util.AuthUtil;
import com.zja.util.ServletUtil;

import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;

/** 获取指定知识库或当前调用者可见范围内的文章。 */
@WebServlet("/api/article/list")
public class ListArticlesServlet extends HttpServlet {
    private final ArticleService articleService = new ArticleServiceImpl();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        Long knowledgeBaseId = null;
        String knowledgeBaseIdValue = req.getParameter("knowledgeBaseId");
        if (knowledgeBaseIdValue != null && !knowledgeBaseIdValue.isBlank()) {
            try {
                knowledgeBaseId = Long.valueOf(knowledgeBaseIdValue);
            } catch (NumberFormatException e) {
                writeError(resp, HttpServletResponse.SC_BAD_REQUEST, "知识库ID格式错误");
                return;
            }
        }

        try {
            User currentUser = AuthUtil.getCurrentUser(req);
            ArticleService.ArticleListResult result =
                    articleService.listArticles(currentUser, knowledgeBaseId);
            switch (result.getAccessResult()) {
                case ALLOWED -> ServletUtil.writeJsonResponse(
                        resp, JsonResponse.success("查询成功", result.getArticles()));
                case LOGIN_REQUIRED -> writeError(resp, HttpServletResponse.SC_UNAUTHORIZED, "请先登录");
                case FORBIDDEN -> writeError(resp, HttpServletResponse.SC_FORBIDDEN, "无权读取该知识库文章");
                case NOT_FOUND -> writeError(resp, HttpServletResponse.SC_NOT_FOUND, "知识库不存在");
            }
        } catch (RuntimeException e) {
            writeError(resp, HttpServletResponse.SC_INTERNAL_SERVER_ERROR, "获取文章列表失败");
        }
    }

    private void writeError(HttpServletResponse resp, int status, String message) throws IOException {
        resp.setStatus(status);
        ServletUtil.writeJsonResponse(resp, JsonResponse.error(message));
    }
}
