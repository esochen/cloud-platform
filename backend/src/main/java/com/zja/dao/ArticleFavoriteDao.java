package com.zja.dao;

import com.zja.model.ArticleFavorite;

import java.util.List;

public interface ArticleFavoriteDao {
    enum AddResult {
        ADDED,
        DUPLICATE
    }

    AddResult add(Long userId, Long articleId);

    boolean remove(Long userId, Long articleId);

    boolean exists(Long userId, Long articleId);

    List<ArticleFavorite> selectVisibleFavorites(Long userId, boolean systemAdmin,
                                                 int offset, int limit);

    int countVisibleFavorites(Long userId, boolean systemAdmin);
}
