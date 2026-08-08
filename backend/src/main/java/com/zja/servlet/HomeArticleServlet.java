package com.zja.servlet;

import com.zja.model.JsonResponse;
import com.zja.service.ArticleService;
import com.zja.service.Impl.ArticleServiceImpl;
import com.zja.util.ServletUtil;

import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.HashMap;
import java.util.Map;

/** 首页公开文章展示。 */
@WebServlet("/api/home/articles")
public class HomeArticleServlet extends HttpServlet {
    private static final int MAX_PAGE_SIZE = 100;
    private final ArticleService articleService = new ArticleServiceImpl();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        try {
            int page = parsePositiveInt(req.getParameter("page"), 1);
            int pageSize = parsePositiveInt(req.getParameter("pageSize"), 10);
            if (pageSize > MAX_PAGE_SIZE) {
                writeError(resp, HttpServletResponse.SC_BAD_REQUEST, "pageSize不能超过100");
                return;
            }

            ArticleService.ArticleListResult result =
                    articleService.getPublicArticles(page, pageSize);
            Map<String, Object> data = new HashMap<>();
            data.put("total", result.getTotal());
            data.put("articles", result.getArticles());
            ServletUtil.writeJsonResponse(resp, JsonResponse.success("获取成功", data));
        } catch (NumberFormatException e) {
            writeError(resp, HttpServletResponse.SC_BAD_REQUEST, "分页参数格式错误");
        } catch (RuntimeException e) {
            writeError(resp, HttpServletResponse.SC_INTERNAL_SERVER_ERROR, "获取首页文章失败");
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
