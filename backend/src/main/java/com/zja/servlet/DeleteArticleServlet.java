package com.zja.servlet;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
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

/** 删除文章。删除前必须由服务端读取原文章并完成授权。 */
@WebServlet("/api/article/delete")
public class DeleteArticleServlet extends HttpServlet {
    private final ArticleService articleService = new ArticleServiceImpl();
    private final ObjectMapper mapper = new ObjectMapper();

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        User currentUser = AuthUtil.requireLogin(req, resp);
        if (currentUser == null) {
            return;
        }

        Long id;
        try {
            JsonNode jsonNode = mapper.readTree(req.getReader());
            if (jsonNode == null || !jsonNode.hasNonNull("id") || !jsonNode.get("id").canConvertToLong()) {
                writeError(resp, HttpServletResponse.SC_BAD_REQUEST, "缺少或无效的文章ID");
                return;
            }
            id = jsonNode.get("id").longValue();
        } catch (IOException e) {
            writeError(resp, HttpServletResponse.SC_BAD_REQUEST, "请求参数格式错误");
            return;
        }

        try {
            ArticleService.OperationResult result = articleService.deleteArticle(currentUser, id);
            switch (result) {
                case SUCCESS -> ServletUtil.writeJsonResponse(resp, JsonResponse.success("删除成功"));
                case NOT_FOUND -> writeError(resp, HttpServletResponse.SC_NOT_FOUND, "文章不存在");
                case FORBIDDEN -> writeError(resp, HttpServletResponse.SC_FORBIDDEN, "无权删除该文章");
                case INVALID_TARGET, FAILED ->
                        writeError(resp, HttpServletResponse.SC_INTERNAL_SERVER_ERROR, "删除失败");
            }
        } catch (RuntimeException e) {
            writeError(resp, HttpServletResponse.SC_INTERNAL_SERVER_ERROR, "删除失败");
        }
    }

    private void writeError(HttpServletResponse resp, int status, String message) throws IOException {
        resp.setStatus(status);
        ServletUtil.writeJsonResponse(resp, JsonResponse.error(message));
    }
}
