package com.zja.servlet;

import com.zja.model.Article;
import com.zja.model.ArticleViewHistory;
import com.zja.model.User;
import com.zja.service.ArticleService;
import com.zja.service.ArticleViewHistoryService;
import com.zja.util.AuthUtil;
import org.junit.Test;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;
import java.io.ByteArrayInputStream;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.lang.reflect.Proxy;
import java.util.Collections;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;

public class ViewHistoryServletTest {
    @Test
    public void unauthenticatedHistoryListReturns401() throws Exception {
        ResponseCapture response = new ResponseCapture();
        ListViewHistoryServlet servlet = new ListViewHistoryServlet(new RecordingHistoryService());

        servlet.doGet(request(null, Collections.emptyMap(), null), response.proxy());

        assertEquals(HttpServletResponse.SC_UNAUTHORIZED, response.status);
    }

    @Test
    public void forbiddenPrivateArticleDoesNotCreateOrLeakHistory() throws Exception {
        User user = new User();
        user.setId(2L);
        RecordingHistoryService historyService = new RecordingHistoryService();
        GetArticleServlet servlet = new GetArticleServlet(
                new ForbiddenArticleService(), historyService);
        ResponseCapture response = new ResponseCapture();

        servlet.doGet(request(user, Collections.singletonMap("id", "99"), null), response.proxy());

        assertEquals(HttpServletResponse.SC_FORBIDDEN, response.status);
        assertEquals(0, historyService.recordCalls);
        assertFalse(response.body.toString().contains("private title"));
    }

    private static HttpServletRequest request(User user, java.util.Map<String, String> parameters,
                                              String body) {
        HttpSession session = user == null ? null : (HttpSession) Proxy.newProxyInstance(
                ViewHistoryServletTest.class.getClassLoader(), new Class[]{HttpSession.class},
                (proxy, method, args) -> "getAttribute".equals(method.getName())
                        && AuthUtil.CURRENT_USER_SESSION_KEY.equals(args[0]) ? user : defaultValue(method.getReturnType()));
        return (HttpServletRequest) Proxy.newProxyInstance(
                ViewHistoryServletTest.class.getClassLoader(), new Class[]{HttpServletRequest.class},
                (proxy, method, args) -> switch (method.getName()) {
                    case "getSession" -> session;
                    case "getParameter" -> parameters.get((String) args[0]);
                    case "getInputStream" -> new TestServletInputStream(
                            (body == null ? "" : body).getBytes(java.nio.charset.StandardCharsets.UTF_8));
                    default -> defaultValue(method.getReturnType());
                });
    }

    private static Object defaultValue(Class<?> type) {
        if (!type.isPrimitive()) return null;
        if (type == boolean.class) return false;
        if (type == int.class) return 0;
        if (type == long.class) return 0L;
        if (type == double.class) return 0D;
        if (type == float.class) return 0F;
        if (type == short.class) return (short) 0;
        if (type == byte.class) return (byte) 0;
        if (type == char.class) return (char) 0;
        return null;
    }

    private static final class ResponseCapture {
        private int status = HttpServletResponse.SC_OK;
        private final StringWriter body = new StringWriter();

        private HttpServletResponse proxy() {
            return (HttpServletResponse) Proxy.newProxyInstance(
                    getClass().getClassLoader(), new Class[]{HttpServletResponse.class},
                    (proxy, method, args) -> switch (method.getName()) {
                        case "setStatus" -> { status = (int) args[0]; yield null; }
                        case "getStatus" -> status;
                        case "getWriter" -> new PrintWriter(body);
                        default -> defaultValue(method.getReturnType());
                    });
        }
    }

    private static final class TestServletInputStream extends javax.servlet.ServletInputStream {
        private final ByteArrayInputStream input;

        private TestServletInputStream(byte[] bytes) {
            input = new ByteArrayInputStream(bytes);
        }

        @Override public int read() { return input.read(); }
        @Override public boolean isFinished() { return input.available() == 0; }
        @Override public boolean isReady() { return true; }
        @Override public void setReadListener(javax.servlet.ReadListener readListener) { }
    }

    private static final class RecordingHistoryService implements ArticleViewHistoryService {
        private int recordCalls;
        @Override public boolean recordView(Long viewerId, Long articleId) { recordCalls++; return true; }
        @Override public List<ArticleViewHistory> getRecentViewRecords(Long viewerId, boolean systemAdmin, int page, int pageSize) { return List.of(); }
        @Override public int countRecentViewRecords(Long viewerId, boolean systemAdmin) { return 0; }
        @Override public boolean deleteViewRecordById(Long recordId, Long viewerId) { return false; }
        @Override public int deleteAllViewRecords(Long viewerId) { return 0; }
    }

    private static final class ForbiddenArticleService implements ArticleService {
        @Override public ArticleReadResult readArticle(User currentUser, Long id) { return new ArticleReadResult(AccessResult.FORBIDDEN, null); }
        @Override public Article getArticleById(Long id) { return null; }
        @Override public boolean createArticle(Article article) { return false; }
        @Override public OperationResult updateArticle(User currentUser, Long articleId, String title, String content, Long targetKnowledgeBaseId) { return OperationResult.FAILED; }
        @Override public OperationResult deleteArticle(User currentUser, Long id) { return OperationResult.FAILED; }
        @Override public boolean canManageArticle(User currentUser, Article article) { return false; }
        @Override public AccessResult checkReadAccess(User currentUser, Long articleId) { return AccessResult.FORBIDDEN; }
        @Override public AccessResult checkKnowledgeBaseReadAccess(User currentUser, Long knowledgeBaseId) { return AccessResult.FORBIDDEN; }
        @Override public ArticleListResult listArticles(User currentUser, Long knowledgeBaseId) { return new ArticleListResult(AccessResult.FORBIDDEN, List.of(), 0); }
        @Override public ArticleListResult searchArticles(User currentUser, Long knowledgeBaseId, String keyword, int page, int pageSize) { return new ArticleListResult(AccessResult.FORBIDDEN, List.of(), 0); }
        @Override public ArticleListResult getPublicArticles(int page, int pageSize) { return new ArticleListResult(AccessResult.ALLOWED, List.of(), 0); }
    }
}
