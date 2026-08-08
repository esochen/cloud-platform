package com.zja.service;

/**
 * @author JA
 * @date: 2025/5/5
 * description:
 */
public interface LikesService {

    boolean likeArticle(Long userId, Long articleId);

    boolean unlikeArticle(Long userId, Long articleId);

    int getLikeCount(Long articleId);

    boolean hasUserLiked(Long userId, Long articleId);
}
