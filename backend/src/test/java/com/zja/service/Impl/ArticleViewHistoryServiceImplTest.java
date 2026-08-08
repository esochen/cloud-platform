package com.zja.service.Impl;

import com.zja.dao.ArticleViewHistoryDao;
import com.zja.model.ArticleViewHistory;
import org.junit.Before;
import org.junit.Test;

import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class ArticleViewHistoryServiceImplTest {
    private FakeArticleViewHistoryDao dao;
    private ArticleViewHistoryServiceImpl service;

    @Before
    public void setUp() {
        dao = new FakeArticleViewHistoryDao();
        service = new ArticleViewHistoryServiceImpl(dao);
    }

    @Test
    public void repeatedViewKeepsOneRecordAndUpdatesViewTime() {
        assertTrue(service.recordView(1L, 20L));
        Timestamp firstViewTime = dao.find(1L, 20L).getViewTime();

        assertTrue(service.recordView(1L, 20L));
        Timestamp secondViewTime = dao.find(1L, 20L).getViewTime();

        assertEquals(1, dao.records.size());
        assertTrue(secondViewTime.after(firstViewTime));
    }

    @Test
    public void userCannotDeleteAnotherUsersHistory() {
        service.recordView(2L, 20L);
        Long recordId = dao.find(2L, 20L).getId();

        assertFalse(service.deleteViewRecordById(recordId, 1L));
        assertEquals(1, dao.records.size());
    }

    private static final class FakeArticleViewHistoryDao implements ArticleViewHistoryDao {
        private final Map<String, ArticleViewHistory> records = new HashMap<>();
        private long nextId = 1;
        private long logicalTime = 1_000;

        @Override
        public boolean upsertViewRecord(Long viewerId, Long articleId) {
            String key = key(viewerId, articleId);
            ArticleViewHistory record = records.get(key);
            if (record == null) {
                record = new ArticleViewHistory();
                record.setId(nextId++);
                record.setViewerId(viewerId);
                record.setArticleId(articleId);
                records.put(key, record);
            }
            record.setViewTime(new Timestamp(logicalTime++));
            return true;
        }

        @Override
        public List<ArticleViewHistory> selectRecentViewRecords(Long viewerId, boolean systemAdmin,
                                                                int offset, int limit) {
            List<ArticleViewHistory> result = new ArrayList<>();
            for (ArticleViewHistory record : records.values()) {
                if (viewerId.equals(record.getViewerId())) {
                    result.add(record);
                }
            }
            result.sort(Comparator.comparing(ArticleViewHistory::getViewTime).reversed());
            return result.subList(Math.min(offset, result.size()),
                    Math.min(offset + limit, result.size()));
        }

        @Override
        public int countRecentViewRecords(Long viewerId, boolean systemAdmin) {
            return (int) records.values().stream()
                    .filter(record -> viewerId.equals(record.getViewerId())).count();
        }

        @Override
        public boolean deleteViewRecordById(Long recordId, Long viewerId) {
            String ownedKey = records.entrySet().stream()
                    .filter(entry -> recordId.equals(entry.getValue().getId())
                            && viewerId.equals(entry.getValue().getViewerId()))
                    .map(Map.Entry::getKey)
                    .findFirst().orElse(null);
            return ownedKey != null && records.remove(ownedKey) != null;
        }

        @Override
        public int deleteAllViewRecords(Long viewerId) {
            int before = records.size();
            records.entrySet().removeIf(entry -> viewerId.equals(entry.getValue().getViewerId()));
            return before - records.size();
        }

        private ArticleViewHistory find(Long viewerId, Long articleId) {
            return records.get(key(viewerId, articleId));
        }

        private String key(Long viewerId, Long articleId) {
            return viewerId + ":" + articleId;
        }
    }
}
