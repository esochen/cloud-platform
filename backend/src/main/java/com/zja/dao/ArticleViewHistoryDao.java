package com.zja.dao;

import com.zja.model.ArticleViewHistory;

import java.util.List;

public interface ArticleViewHistoryDao {
    boolean upsertViewRecord(Long viewerId, Long articleId);

    List<ArticleViewHistory> selectRecentViewRecords(Long viewerId, boolean systemAdmin,
                                                     int offset, int limit);

    int countRecentViewRecords(Long viewerId, boolean systemAdmin);

    boolean deleteViewRecordById(Long recordId, Long viewerId);

    int deleteAllViewRecords(Long viewerId);
}
