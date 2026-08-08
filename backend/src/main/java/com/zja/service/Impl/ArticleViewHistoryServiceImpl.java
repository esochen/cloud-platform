package com.zja.service.Impl;

import com.zja.dao.ArticleViewHistoryDao;
import com.zja.dao.Impl.ArticleViewHistoryDaoImpl;
import com.zja.model.ArticleViewHistory;
import com.zja.service.ArticleViewHistoryService;

import java.util.List;

public class ArticleViewHistoryServiceImpl implements ArticleViewHistoryService {
    private final ArticleViewHistoryDao viewHistoryDao;

    public ArticleViewHistoryServiceImpl() {
        this(new ArticleViewHistoryDaoImpl());
    }

    ArticleViewHistoryServiceImpl(ArticleViewHistoryDao viewHistoryDao) {
        this.viewHistoryDao = viewHistoryDao;
    }

    @Override
    public boolean recordView(Long viewerId, Long articleId) {
        if (viewerId == null || articleId == null) {
            return false;
        }
        return viewHistoryDao.upsertViewRecord(viewerId, articleId);
    }

    @Override
    public List<ArticleViewHistory> getRecentViewRecords(Long viewerId, boolean systemAdmin,
                                                         int page, int pageSize) {
        return viewHistoryDao.selectRecentViewRecords(
                viewerId, systemAdmin, (page - 1) * pageSize, pageSize);
    }

    @Override
    public int countRecentViewRecords(Long viewerId, boolean systemAdmin) {
        return viewHistoryDao.countRecentViewRecords(viewerId, systemAdmin);
    }

    @Override
    public boolean deleteViewRecordById(Long recordId, Long viewerId) {
        return viewHistoryDao.deleteViewRecordById(recordId, viewerId);
    }

    @Override
    public int deleteAllViewRecords(Long viewerId) {
        return viewHistoryDao.deleteAllViewRecords(viewerId);
    }
}
