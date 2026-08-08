package com.zja.service.Impl;

import com.zja.dao.CommentDao;
import com.zja.dao.Impl.CommentDaoImpl;
import com.zja.model.Article;
import com.zja.model.Comment;
import com.zja.model.User;
import com.zja.service.ArticleService;
import com.zja.service.CommentService;

import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * @author JA
 * @date: 2025/5/5
 * description:
 */
public class CommentServiceImpl implements CommentService {
    private final CommentDao commentDao = new CommentDaoImpl();
    private final ArticleService articleService = new ArticleServiceImpl();

    @Override
    public OperationResult addComment(User currentUser, Long articleId,
                                      Long parentCommentId, String content) {
        if (currentUser == null || currentUser.getId() == null) {
            return OperationResult.FORBIDDEN;
        }
        ArticleService.AccessResult accessResult = articleService.checkReadAccess(currentUser, articleId);
        if (accessResult == ArticleService.AccessResult.NOT_FOUND) {
            return OperationResult.NOT_FOUND;
        }
        if (accessResult != ArticleService.AccessResult.ALLOWED) {
            return OperationResult.FORBIDDEN;
        }

        if (parentCommentId != null) {
            Comment parent = commentDao.selectById(parentCommentId);
            if (parent == null || !articleId.equals(parent.getArticleId())) {
                return OperationResult.INVALID_PARENT;
            }
        }

        Comment comment = new Comment();
        comment.setContent(content);
        comment.setArticleId(articleId);
        comment.setUserId(currentUser.getId());
        comment.setParentCommentId(parentCommentId);
        comment.setCreatedAt(new Timestamp(System.currentTimeMillis()));
        comment.setUpdatedAt(comment.getCreatedAt());
        return commentDao.insert(comment) ? OperationResult.SUCCESS : OperationResult.FAILED;
    }

    @Override
    public List<Comment> getCommentsByArticleId(Long articleId) {
        return commentDao.selectAll()
                .stream()
                .filter(c -> c.getArticleId().equals(articleId))
                .toList();
    }

    @Override
    public OperationResult deleteComment(User currentUser, Long commentId) {
        Comment comment = commentDao.selectById(commentId);
        if (comment == null) {
            return OperationResult.NOT_FOUND;
        }
        Article article = articleService.getArticleById(comment.getArticleId());
        if (article == null) {
            return OperationResult.NOT_FOUND;
        }
        boolean isCommentAuthor = currentUser != null
                && currentUser.getId() != null
                && currentUser.getId().equals(comment.getUserId());
        if (!isCommentAuthor && !articleService.canManageArticle(currentUser, article)) {
            return OperationResult.FORBIDDEN;
        }
        return commentDao.deleteById(commentId) ? OperationResult.SUCCESS : OperationResult.FAILED;
    }

    @Override
    public boolean updateComment(Comment comment) {
        comment.setUpdatedAt(new Timestamp(System.currentTimeMillis()));
        return commentDao.update(comment);
    }

    @Override
    public Comment getCommentById(Long id) {
        return commentDao.selectById(id);
    }

    /**
     * 构造指定文章的评论树
     */
    @Override
    public List<Comment> getCommentTreeByArticleId(Long articleId) {
        List<Comment> allComments = commentDao.selectAllByArticleId(articleId);
        Map<Long, Comment> commentMap = new HashMap<>();
        List<Comment> roots = new ArrayList<>();

        // 建立 ID -> Comment 映射
        for (Comment comment : allComments) {
            // 初始化 replies 列表
            comment.setReplies(new ArrayList<>());
            commentMap.put(comment.getId(), comment);
        }

        // 构建树结构
        for (Comment comment : allComments) {
            if (comment.getParentCommentId() == null) {
                // 顶级评论
                roots.add(comment);
            } else {
                Comment parent = commentMap.get(comment.getParentCommentId());
                if (parent != null) {
                    // 添加到父评论的 replies 中
                    parent.getReplies().add(comment);
                }
            }
        }

        return roots;
    }

    @Override
    public ArticleService.AccessResult checkReadAccess(User currentUser, Long articleId) {
        return articleService.checkReadAccess(currentUser, articleId);
    }
}
