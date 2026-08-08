package com.zja.service;

import com.zja.model.ArticleViewHistory;

import java.util.List;

public interface ArticleViewHistoryService {
    boolean recordView(Long viewerId, Long articleId);

    List<ArticleViewHistory> getRecentViewRecords(Long viewerId, boolean systemAdmin,
                                                  int page, int pageSize);

    int countRecentViewRecords(Long viewerId, boolean systemAdmin);

    boolean deleteViewRecordById(Long recordId, Long viewerId);

    int deleteAllViewRecords(Long viewerId);
}
