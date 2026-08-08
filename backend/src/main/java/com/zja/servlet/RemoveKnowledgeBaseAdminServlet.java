package com.zja.servlet;

import com.zja.model.JsonResponse;
import com.zja.model.User;
import com.zja.service.Impl.KnowledgeBaseServiceImpl;
import com.zja.service.KnowledgeBaseService;
import com.zja.util.AuthUtil;
import com.zja.util.ServletUtil;

import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;

/** Removes an assigned administrator. The acting user always comes from the session. */
@WebServlet("/api/knowledgebase/removeAdmin")
public class RemoveKnowledgeBaseAdminServlet extends HttpServlet {
    private final KnowledgeBaseService knowledgeBaseService = new KnowledgeBaseServiceImpl();

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        User currentUser = AuthUtil.requireLogin(req, resp);
        if (currentUser == null) {
            return;
        }

        RemoveAdminRequest input;
        try {
            input = ServletUtil.readJsonBody(req, RemoveAdminRequest.class);
        } catch (IOException e) {
            writeError(resp, HttpServletResponse.SC_BAD_REQUEST, "请求参数格式错误");
            return;
        }
        if (input == null || input.getKnowledgeBaseId() == null || input.getKnowledgeBaseId() <= 0
                || input.getUserId() == null || input.getUserId() <= 0) {
            writeError(resp, HttpServletResponse.SC_BAD_REQUEST, "knowledgeBaseId和userId不能为空");
            return;
        }

        try {
            KnowledgeBaseService.AdminOperationResult result =
                    knowledgeBaseService.removeAdministrator(
                            currentUser, input.getKnowledgeBaseId(), input.getUserId());
            switch (result) {
                case SUCCESS -> ServletUtil.writeJsonResponse(resp, JsonResponse.success("移除管理员成功"));
                case KNOWLEDGE_BASE_NOT_FOUND ->
                        writeError(resp, HttpServletResponse.SC_NOT_FOUND, "知识库不存在");
                case FORBIDDEN -> writeError(resp, HttpServletResponse.SC_FORBIDDEN, "无权管理该知识库管理员");
                case CREATOR_CANNOT_BE_REMOVED ->
                        writeError(resp, HttpServletResponse.SC_CONFLICT, "知识库创建者不能被移除");
                case NOT_ADMIN -> writeError(resp, HttpServletResponse.SC_CONFLICT, "该用户不是知识库管理员");
                default -> writeError(resp, HttpServletResponse.SC_INTERNAL_SERVER_ERROR, "移除管理员失败");
            }
        } catch (RuntimeException e) {
            writeError(resp, HttpServletResponse.SC_INTERNAL_SERVER_ERROR, "移除管理员失败");
        }
    }

    private void writeError(HttpServletResponse resp, int status, String message) throws IOException {
        resp.setStatus(status);
        ServletUtil.writeJsonResponse(resp, JsonResponse.error(message));
    }

    public static class RemoveAdminRequest {
        private Long knowledgeBaseId;
        private Long userId;

        public Long getKnowledgeBaseId() {
            return knowledgeBaseId;
        }

        public void setKnowledgeBaseId(Long knowledgeBaseId) {
            this.knowledgeBaseId = knowledgeBaseId;
        }

        public Long getUserId() {
            return userId;
        }

        public void setUserId(Long userId) {
            this.userId = userId;
        }
    }
}
