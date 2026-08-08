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
import java.util.HashMap;
import java.util.Map;

/** 在当前调用者可见的文章范围内分页搜索。 */
@WebServlet("/api/article/search")
public class SearchArticlesServlet extends HttpServlet {
    private static final int MAX_PAGE_SIZE = 100;
    private final ArticleService articleService = new ArticleServiceImpl();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        Long knowledgeBaseId = null;
        String knowledgeBaseIdValue = req.getParameter("kbId");
        try {
            if (knowledgeBaseIdValue != null && !knowledgeBaseIdValue.isBlank()) {
                knowledgeBaseId = Long.valueOf(knowledgeBaseIdValue);
            }
            int page = parsePositiveInt(req.getParameter("page"), 1);
            int pageSize = parsePositiveInt(req.getParameter("pageSize"), 10);
            if (pageSize > MAX_PAGE_SIZE) {
                writeError(resp, HttpServletResponse.SC_BAD_REQUEST, "pageSize不能超过100");
                return;
            }

            User currentUser = AuthUtil.getCurrentUser(req);
            ArticleService.ArticleListResult searchResult = articleService.searchArticles(
                    currentUser, knowledgeBaseId, req.getParameter("keyword"), page, pageSize);
            switch (searchResult.getAccessResult()) {
                case LOGIN_REQUIRED -> {
                    writeError(resp, HttpServletResponse.SC_UNAUTHORIZED, "请先登录");
                    return;
                }
                case FORBIDDEN -> {
                    writeError(resp, HttpServletResponse.SC_FORBIDDEN, "无权搜索该知识库文章");
                    return;
                }
                case NOT_FOUND -> {
                    writeError(resp, HttpServletResponse.SC_NOT_FOUND, "知识库不存在");
                    return;
                }
                case ALLOWED -> {
                    Map<String, Object> data = new HashMap<>();
                    data.put("total", searchResult.getTotal());
                    data.put("items", searchResult.getArticles());
                    ServletUtil.writeJsonResponse(resp, JsonResponse.success("搜索成功", data));
                }
            }
        } catch (NumberFormatException e) {
            writeError(resp, HttpServletResponse.SC_BAD_REQUEST, "分页参数或知识库ID格式错误");
        } catch (RuntimeException e) {
            writeError(resp, HttpServletResponse.SC_INTERNAL_SERVER_ERROR, "搜索失败");
        }
    }

    private int parsePositiveInt(String value, int defaultValue) {
        if (value == null || value.isBlank()) {
            return defaultValue;
        }
        int parsed = Integer.parseInt(value);
        if (parsed < 1) {
            throw new NumberFormatException("must be positive");
        }
        return parsed;
    }

    private void writeError(HttpServletResponse resp, int status, String message) throws IOException {
        resp.setStatus(status);
        ServletUtil.writeJsonResponse(resp, JsonResponse.error(message));
    }
}
