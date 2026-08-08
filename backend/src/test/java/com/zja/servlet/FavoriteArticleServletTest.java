package com.zja.servlet;

import com.zja.model.ArticleFavorite;
import com.zja.model.User;
import com.zja.service.ArticleFavoriteService;
import com.zja.util.AuthUtil;
import org.junit.Test;

import javax.servlet.ReadListener;
import javax.servlet.ServletInputStream;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;
import java.io.ByteArrayInputStream;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.lang.reflect.Proxy;
import java.nio.charset.StandardCharsets;
import java.util.List;

import static org.junit.Assert.assertEquals;

public class FavoriteArticleServletTest {
    @Test
    public void duplicateFavoriteReturns409() throws Exception {
        RecordingFavoriteService service = new RecordingFavoriteService();
        service.favoriteResult = ArticleFavoriteService.OperationResult.ALREADY_FAVORITED;
        ResponseCapture response = new ResponseCapture();

        new FavoriteArticleServlet(service).doPost(
                request(user(1L), "{\"articleId\":10}"), response.proxy());

        assertEquals(HttpServletResponse.SC_CONFLICT, response.status);
    }

    @Test
    public void forgedUserIdCannotFavoriteForAnotherUser() throws Exception {
        RecordingFavoriteService service = new RecordingFavoriteService();
        ResponseCapture response = new ResponseCapture();

        new FavoriteArticleServlet(service).doPost(
                request(user(2L), "{\"articleId\":10,\"userId\":1}"), response.proxy());

        assertEquals(HttpServletResponse.SC_OK, response.status);
        assertEquals(Long.valueOf(2L), service.capturedUserId);
        assertEquals(Long.valueOf(10L), service.capturedArticleId);
    }

    private static User user(Long id) {
        User user = new User();
        user.setId(id);
        return user;
    }

    private static HttpServletRequest request(User user, String body) {
        HttpSession session = (HttpSession) Proxy.newProxyInstance(
                FavoriteArticleServletTest.class.getClassLoader(), new Class[]{HttpSession.class},
                (proxy, method, args) -> "getAttribute".equals(method.getName())
                        && AuthUtil.CURRENT_USER_SESSION_KEY.equals(args[0]) ? user : defaultValue(method.getReturnType()));
        return (HttpServletRequest) Proxy.newProxyInstance(
                FavoriteArticleServletTest.class.getClassLoader(), new Class[]{HttpServletRequest.class},
                (proxy, method, args) -> switch (method.getName()) {
                    case "getSession" -> session;
                    case "getInputStream" -> new TestServletInputStream(body.getBytes(StandardCharsets.UTF_8));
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

    private static final class TestServletInputStream extends ServletInputStream {
        private final ByteArrayInputStream input;

        private TestServletInputStream(byte[] bytes) {
            input = new ByteArrayInputStream(bytes);
        }

        @Override public int read() { return input.read(); }
        @Override public boolean isFinished() { return input.available() == 0; }
        @Override public boolean isReady() { return true; }
        @Override public void setReadListener(ReadListener readListener) { }
    }

    private static final class RecordingFavoriteService implements ArticleFavoriteService {
        private OperationResult favoriteResult = OperationResult.SUCCESS;
        private Long capturedUserId;
        private Long capturedArticleId;

        @Override
        public OperationResult favorite(User currentUser, Long articleId) {
            capturedUserId = currentUser.getId();
            capturedArticleId = articleId;
            return favoriteResult;
        }

        @Override public OperationResult unfavorite(User currentUser, Long articleId) { return OperationResult.FAILED; }
        @Override public StatusResult getStatus(User currentUser, Long articleId) { return new StatusResult(OperationResult.SUCCESS, false); }
        @Override public List<ArticleFavorite> list(User currentUser, int page, int pageSize) { return List.of(); }
        @Override public int count(User currentUser) { return 0; }
    }
}
