package com.zja.service;

import java.util.List;
import com.zja.model.Comment;
import com.zja.model.User;

/**
 * @author JA
 * @date: 2025/5/5
 * description:
 */
public interface CommentService {
    enum OperationResult {
        SUCCESS,
        NOT_FOUND,
        FORBIDDEN,
        INVALID_PARENT,
        FAILED
    }

    OperationResult addComment(User currentUser, Long articleId,
                               Long parentCommentId, String content);

    List<Comment> getCommentsByArticleId(Long articleId);

    OperationResult deleteComment(User currentUser, Long commentId);

    boolean updateComment(Comment comment);

    Comment getCommentById(Long id);

    List<Comment> getCommentTreeByArticleId(Long articleId);

    ArticleService.AccessResult checkReadAccess(User currentUser, Long articleId);
}
