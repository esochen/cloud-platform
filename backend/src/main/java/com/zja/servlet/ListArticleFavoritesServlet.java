package com.zja.servlet;

import com.zja.model.ArticleFavorite;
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
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@WebServlet("/api/article/favorites")
public class ListArticleFavoritesServlet extends HttpServlet {
    private final ArticleFavoriteService favoriteService;

    public ListArticleFavoritesServlet() {
        this(new ArticleFavoriteServiceImpl());
    }

    ListArticleFavoritesServlet(ArticleFavoriteService favoriteService) {
        this.favoriteService = favoriteService;
    }

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        User currentUser = AuthUtil.requireLogin(req, resp);
        if (currentUser == null) {
            return;
        }

        int page;
        int pageSize;
        try {
            page = parseInt(req.getParameter("page"), 1);
            pageSize = parseInt(req.getParameter("pageSize"), 10);
        } catch (NumberFormatException e) {
            writeError(resp, HttpServletResponse.SC_BAD_REQUEST, "分页参数格式错误");
            return;
        }
        if (page < 1 || pageSize < 1 || pageSize > 100
                || (long) (page - 1) * pageSize > Integer.MAX_VALUE) {
            writeError(resp, HttpServletResponse.SC_BAD_REQUEST,
                    "page 必须大于等于 1，pageSize 必须在 1 到 100 之间");
            return;
        }

        try {
            List<ArticleFavorite> records = favoriteService.list(currentUser, page, pageSize);
            int total = favoriteService.count(currentUser);
            Map<String, Object> data = new LinkedHashMap<>();
            data.put("records", records);
            data.put("total", total);
            data.put("page", page);
            data.put("pageSize", pageSize);
            ServletUtil.writeJsonResponse(resp, JsonResponse.success(data));
        } catch (RuntimeException e) {
            writeError(resp, HttpServletResponse.SC_INTERNAL_SERVER_ERROR, "加载收藏列表失败");
        }
    }

    private int parseInt(String value, int defaultValue) {
        return value == null || value.isBlank() ? defaultValue : Integer.parseInt(value);
    }

    private void writeError(HttpServletResponse resp, int status, String message) throws IOException {
        resp.setStatus(status);
        ServletUtil.writeJsonResponse(resp, JsonResponse.error(message));
    }
}
