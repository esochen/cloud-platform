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

/** Invites a user, located by username or email, to administer a knowledge base. */
@WebServlet("/api/knowledgebase/inviteAdmin")
public class InviteKnowledgeBaseAdminServlet extends HttpServlet {
    private final KnowledgeBaseService knowledgeBaseService = new KnowledgeBaseServiceImpl();

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        User currentUser = AuthUtil.requireLogin(req, resp);
        if (currentUser == null) {
            return;
        }

        InviteAdminRequest input;
        try {
            input = ServletUtil.readJsonBody(req, InviteAdminRequest.class);
        } catch (IOException e) {
            writeError(resp, HttpServletResponse.SC_BAD_REQUEST, "请求参数格式错误");
            return;
        }
        if (input == null || input.getKnowledgeBaseId() == null
                || input.getKnowledgeBaseId() <= 0
                || input.getIdentifier() == null || input.getIdentifier().isBlank()) {
            writeError(resp, HttpServletResponse.SC_BAD_REQUEST, "知识库ID和用户名或邮箱不能为空");
            return;
        }

        try {
            KnowledgeBaseService.AdminOperationResult result =
                    knowledgeBaseService.inviteAdministrator(
                            currentUser, input.getKnowledgeBaseId(), input.getIdentifier());
            switch (result) {
                case SUCCESS -> ServletUtil.writeJsonResponse(resp, JsonResponse.success("邀请成功"));
                case KNOWLEDGE_BASE_NOT_FOUND ->
                        writeError(resp, HttpServletResponse.SC_NOT_FOUND, "知识库不存在");
                case USER_NOT_FOUND -> writeError(resp, HttpServletResponse.SC_NOT_FOUND, "用户不存在");
                case FORBIDDEN -> writeError(resp, HttpServletResponse.SC_FORBIDDEN, "无权管理该知识库管理员");
                case ALREADY_ADMIN -> writeError(resp, HttpServletResponse.SC_CONFLICT, "该用户已经是管理员");
                case CREATOR_CANNOT_BE_INVITED ->
                        writeError(resp, HttpServletResponse.SC_CONFLICT, "知识库创建者无需加入管理员列表");
                default -> writeError(resp, HttpServletResponse.SC_INTERNAL_SERVER_ERROR, "邀请管理员失败");
            }
        } catch (RuntimeException e) {
            writeError(resp, HttpServletResponse.SC_INTERNAL_SERVER_ERROR, "邀请管理员失败");
        }
    }

    private void writeError(HttpServletResponse resp, int status, String message) throws IOException {
        resp.setStatus(status);
        ServletUtil.writeJsonResponse(resp, JsonResponse.error(message));
    }

    public static class InviteAdminRequest {
        private Long knowledgeBaseId;
        private String identifier;

        public Long getKnowledgeBaseId() {
            return knowledgeBaseId;
        }

        public void setKnowledgeBaseId(Long knowledgeBaseId) {
            this.knowledgeBaseId = knowledgeBaseId;
        }

        public String getIdentifier() {
            return identifier;
        }

        public void setIdentifier(String identifier) {
            this.identifier = identifier;
        }
    }
}
