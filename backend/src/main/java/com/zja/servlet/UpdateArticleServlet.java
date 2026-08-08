package com.zja.servlet;

import com.zja.model.Article;
import com.zja.model.JsonResponse;
import com.zja.model.User;
import com.zja.service.ArticleService;
import com.zja.service.Impl.ArticleServiceImpl;
import com.zja.util.AuthUtil;
import com.zja.util.ServletUtil;
import com.zja.util.UploadReferenceUtil;

import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;

/** 更新文章。授权校验由 ArticleService 在读取数据库原记录后完成。 */
@WebServlet("/api/article/update")
public class UpdateArticleServlet extends HttpServlet {
    private final ArticleService articleService = new ArticleServiceImpl();

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        User currentUser = AuthUtil.requireLogin(req, resp);
        if (currentUser == null) {
            return;
        }

        Article inputArticle;
        try {
            inputArticle = ServletUtil.readJsonBody(req, Article.class);
        } catch (IOException e) {
            writeError(resp, HttpServletResponse.SC_BAD_REQUEST, "请求参数格式错误");
            return;
        }

        if (inputArticle.getId() == null || inputArticle.getKnowledgeBaseId() == null) {
            writeError(resp, HttpServletResponse.SC_BAD_REQUEST, "文章ID和知识库ID不能为空");
            return;
        }

        try {
            ArticleService.OperationResult result = articleService.updateArticle(
                    currentUser,
                    inputArticle.getId(),
                    inputArticle.getTitle(),
                    UploadReferenceUtil.normalizeMarkdownImageReferences(inputArticle.getContent()),
                    inputArticle.getKnowledgeBaseId());
            switch (result) {
                case SUCCESS -> ServletUtil.writeJsonResponse(resp, JsonResponse.success("更新成功"));
                case NOT_FOUND -> writeError(resp, HttpServletResponse.SC_NOT_FOUND, "文章不存在");
                case FORBIDDEN -> writeError(resp, HttpServletResponse.SC_FORBIDDEN, "无权修改该文章");
                case INVALID_TARGET -> writeError(resp, HttpServletResponse.SC_BAD_REQUEST, "目标知识库不存在");
                case FAILED -> writeError(resp, HttpServletResponse.SC_INTERNAL_SERVER_ERROR, "更新失败");
            }
        } catch (RuntimeException e) {
            writeError(resp, HttpServletResponse.SC_INTERNAL_SERVER_ERROR, "更新失败");
        }
    }

    private void writeError(HttpServletResponse resp, int status, String message) throws IOException {
        resp.setStatus(status);
        ServletUtil.writeJsonResponse(resp, JsonResponse.error(message));
    }
}
