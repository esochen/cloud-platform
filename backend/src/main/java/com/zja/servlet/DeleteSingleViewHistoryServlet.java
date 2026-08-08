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

@WebServlet("/api/viewHistory/delete")
public class DeleteSingleViewHistoryServlet extends HttpServlet {
    private final ArticleViewHistoryService viewHistoryService;

    public DeleteSingleViewHistoryServlet() {
        this(new ArticleViewHistoryServiceImpl());
    }

    DeleteSingleViewHistoryServlet(ArticleViewHistoryService viewHistoryService) {
        this.viewHistoryService = viewHistoryService;
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        User currentUser = AuthUtil.requireLogin(req, resp);
        if (currentUser == null) {
            return;
        }

        DeleteRequest request;
        try {
            request = ServletUtil.readJsonBody(req, DeleteRequest.class);
        } catch (IOException e) {
            writeError(resp, HttpServletResponse.SC_BAD_REQUEST, "请求格式错误");
            return;
        }
        if (request == null || request.id == null || request.id <= 0) {
            writeError(resp, HttpServletResponse.SC_BAD_REQUEST, "浏览记录 ID 无效");
            return;
        }

        try {
            if (!viewHistoryService.deleteViewRecordById(request.id, currentUser.getId())) {
                writeError(resp, HttpServletResponse.SC_NOT_FOUND, "浏览记录不存在");
                return;
            }
            ServletUtil.writeJsonResponse(resp, JsonResponse.success("删除成功"));
        } catch (RuntimeException e) {
            writeError(resp, HttpServletResponse.SC_INTERNAL_SERVER_ERROR, "删除浏览记录失败");
        }
    }

    public static class DeleteRequest {
        public Long id;
    }

    private void writeError(HttpServletResponse resp, int status, String message) throws IOException {
        resp.setStatus(status);
        ServletUtil.writeJsonResponse(resp, JsonResponse.error(message));
    }
}
