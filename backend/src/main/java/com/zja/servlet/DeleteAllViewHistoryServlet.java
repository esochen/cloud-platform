package com.zja.servlet;

import com.zja.model.JsonResponse;
import com.zja.model.User;
import com.zja.service.ArticleViewHistoryService;
import com.zja.service.Impl.ArticleViewHistoryServiceImpl;
import com.zja.util.AuthUtil;
import com.zja.util.ServletUtil;

import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.Map;

@WebServlet("/api/viewHistory/deleteAll")
public class DeleteAllViewHistoryServlet extends HttpServlet {
    private final ArticleViewHistoryService viewHistoryService;

    public DeleteAllViewHistoryServlet() {
        this(new ArticleViewHistoryServiceImpl());
    }

    DeleteAllViewHistoryServlet(ArticleViewHistoryService viewHistoryService) {
        this.viewHistoryService = viewHistoryService;
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        User currentUser = AuthUtil.requireLogin(req, resp);
        if (currentUser == null) {
            return;
        }

        try {
            int deletedCount = viewHistoryService.deleteAllViewRecords(currentUser.getId());
            ServletUtil.writeJsonResponse(resp, JsonResponse.success(
                    "浏览记录已清空", Map.of("deletedCount", deletedCount)));
        } catch (RuntimeException e) {
            resp.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
            ServletUtil.writeJsonResponse(resp, JsonResponse.error("清空浏览历史失败"));
        }
    }
}
