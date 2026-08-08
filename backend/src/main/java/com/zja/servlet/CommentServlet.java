package com.zja.servlet;

import com.zja.model.Comment;
import com.zja.model.JsonResponse;
import com.zja.model.User;
import com.zja.service.ArticleService;
import com.zja.service.CommentService;
import com.zja.service.Impl.CommentServiceImpl;
import com.zja.util.AuthUtil;
import com.zja.util.ServletUtil;

import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.List;

/** 评论接口：发布、读取评论树和删除评论。 */
@WebServlet("/api/comment")
public class CommentServlet extends HttpServlet {
    private final CommentService commentService = new CommentServiceImpl();

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        User currentUser = AuthUtil.requireLogin(req, resp);
        if (currentUser == null) {
            return;
        }

        CreateCommentRequest input;
        try {
            input = ServletUtil.readJsonBody(req, CreateCommentRequest.class);
        } catch (IOException e) {
            writeError(resp, HttpServletResponse.SC_BAD_REQUEST, "请求参数格式错误");
            return;
        }

        if (input.getArticleId() == null) {
            writeError(resp, HttpServletResponse.SC_BAD_REQUEST, "文章ID不能为空");
            return;
        }
        if (input.getUserId() != null && !currentUser.getId().equals(input.getUserId())) {
            writeError(resp, HttpServletResponse.SC_FORBIDDEN, "不得冒用其他用户发表评论");
            return;
        }
        if (input.getContent() == null || input.getContent().trim().isEmpty()) {
            writeError(resp, HttpServletResponse.SC_BAD_REQUEST, "评论内容不能为空");
            return;
        }
        if (input.getContent().length() > 500) {
            writeError(resp, HttpServletResponse.SC_BAD_REQUEST, "评论内容不能超过500字");
            return;
        }

        try {
            // 请求体中的 userId 永远不会传入服务层，作者固定为 currentUser.id。
            CommentService.OperationResult result = commentService.addComment(
                    currentUser, input.getArticleId(), input.getEffectiveParentCommentId(), input.getContent().trim());
            switch (result) {
                case SUCCESS -> ServletUtil.writeJsonResponse(resp, JsonResponse.success("评论成功"));
                case NOT_FOUND -> writeError(resp, HttpServletResponse.SC_NOT_FOUND, "文章不存在");
                case FORBIDDEN -> writeError(resp, HttpServletResponse.SC_FORBIDDEN, "无权评论该文章");
                case INVALID_PARENT -> writeError(resp, HttpServletResponse.SC_BAD_REQUEST, "父评论不存在或不属于该文章");
                case FAILED -> writeError(resp, HttpServletResponse.SC_INTERNAL_SERVER_ERROR, "评论失败");
            }
        } catch (RuntimeException e) {
            writeError(resp, HttpServletResponse.SC_INTERNAL_SERVER_ERROR, "评论失败");
        }
    }

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        if (!"tree".equals(req.getParameter("action"))) {
            writeError(resp, HttpServletResponse.SC_BAD_REQUEST, "无效的action参数");
            return;
        }

        Long articleId;
        try {
            articleId = Long.valueOf(req.getParameter("articleId"));
        } catch (NumberFormatException | NullPointerException e) {
            writeError(resp, HttpServletResponse.SC_BAD_REQUEST, "articleId参数格式错误");
            return;
        }

        try {
            User currentUser = AuthUtil.getCurrentUser(req);
            ArticleService.AccessResult accessResult = commentService.checkReadAccess(currentUser, articleId);
            switch (accessResult) {
                case LOGIN_REQUIRED -> {
                    writeError(resp, HttpServletResponse.SC_UNAUTHORIZED, "请先登录");
                    return;
                }
                case FORBIDDEN -> {
                    writeError(resp, HttpServletResponse.SC_FORBIDDEN, "无权读取该文章评论");
                    return;
                }
                case NOT_FOUND -> {
                    writeError(resp, HttpServletResponse.SC_NOT_FOUND, "文章不存在");
                    return;
                }
                case ALLOWED -> {
                    List<Comment> commentTree = commentService.getCommentTreeByArticleId(articleId);
                    ServletUtil.writeJsonResponse(resp, JsonResponse.success(commentTree));
                }
            }
        } catch (RuntimeException e) {
            writeError(resp, HttpServletResponse.SC_INTERNAL_SERVER_ERROR, "读取评论失败");
        }
    }

    @Override
    protected void doDelete(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        User currentUser = AuthUtil.requireLogin(req, resp);
        if (currentUser == null) {
            return;
        }

        Long commentId;
        try {
            commentId = Long.valueOf(req.getParameter("commentId"));
        } catch (NumberFormatException | NullPointerException e) {
            writeError(resp, HttpServletResponse.SC_BAD_REQUEST, "commentId参数格式错误");
            return;
        }

        try {
            CommentService.OperationResult result = commentService.deleteComment(currentUser, commentId);
            switch (result) {
                case SUCCESS -> ServletUtil.writeJsonResponse(resp, JsonResponse.success("删除成功"));
                case NOT_FOUND -> writeError(resp, HttpServletResponse.SC_NOT_FOUND, "评论或文章不存在");
                case FORBIDDEN -> writeError(resp, HttpServletResponse.SC_FORBIDDEN, "无权删除该评论");
                case INVALID_PARENT, FAILED ->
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

    public static class CreateCommentRequest {
        private String content;
        private Long articleId;
        private Long parentCommentId;
        private Long parentId;
        private Long userId;

        public String getContent() {
            return content;
        }

        public void setContent(String content) {
            this.content = content;
        }

        public Long getArticleId() {
            return articleId;
        }

        public void setArticleId(Long articleId) {
            this.articleId = articleId;
        }

        public void setParentCommentId(Long parentCommentId) {
            this.parentCommentId = parentCommentId;
        }

        public void setParentId(Long parentId) {
            this.parentId = parentId;
        }

        public void setUserId(Long ignoredUserId) {
            this.userId = ignoredUserId;
        }

        public Long getUserId() {
            return userId;
        }

        public Long getEffectiveParentCommentId() {
            return parentCommentId != null ? parentCommentId : parentId;
        }
    }
}
