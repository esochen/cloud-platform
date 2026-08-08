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

/** Lists the creator and assigned administrators for a knowledge base. */
@WebServlet("/api/knowledgebase/admins")
public class ListKnowledgeBaseAdminsServlet extends HttpServlet {
    private final KnowledgeBaseService knowledgeBaseService = new KnowledgeBaseServiceImpl();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        User currentUser = AuthUtil.requireLogin(req, resp);
        if (currentUser == null) {
            return;
        }

        Long knowledgeBaseId;
        try {
            knowledgeBaseId = Long.valueOf(req.getParameter("knowledgeBaseId"));
            if (knowledgeBaseId <= 0) {
                throw new NumberFormatException("knowledgeBaseId must be positive");
            }
        } catch (NumberFormatException e) {
            writeError(resp, HttpServletResponse.SC_BAD_REQUEST, "knowledgeBaseId格式错误");
            return;
        }

        try {
            KnowledgeBaseService.AdminListResult result =
                    knowledgeBaseService.getAdministrators(currentUser, knowledgeBaseId);
            switch (result.result()) {
                case SUCCESS -> ServletUtil.writeJsonResponse(
                        resp, JsonResponse.success("获取管理员列表成功", result.administrators()));
                case KNOWLEDGE_BASE_NOT_FOUND ->
                        writeError(resp, HttpServletResponse.SC_NOT_FOUND, "知识库不存在");
                case FORBIDDEN -> writeError(resp, HttpServletResponse.SC_FORBIDDEN, "无权查看管理员列表");
                default -> writeError(resp, HttpServletResponse.SC_INTERNAL_SERVER_ERROR, "获取管理员列表失败");
            }
        } catch (RuntimeException e) {
            writeError(resp, HttpServletResponse.SC_INTERNAL_SERVER_ERROR, "获取管理员列表失败");
        }
    }

    private void writeError(HttpServletResponse resp, int status, String message) throws IOException {
        resp.setStatus(status);
        ServletUtil.writeJsonResponse(resp, JsonResponse.error(message));
    }
}
