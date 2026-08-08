package com.zja.servlet;

import com.zja.model.JsonResponse;
import com.zja.model.User;
import com.zja.service.Impl.LikesServiceImpl;
import com.zja.service.LikesService;
import com.zja.util.AuthUtil;
import com.zja.util.ServletUtil;

import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;

/** Returns whether the current session user has liked an article. */
@WebServlet("/api/article/like/status")
public class GetLikeStatusServlet extends HttpServlet {
    private final LikesService likesService = new LikesServiceImpl();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        User currentUser = AuthUtil.requireLogin(req, resp);
        if (currentUser == null) {
            return;
        }

        String articleIdValue = req.getParameter("articleId");
        if (articleIdValue == null || articleIdValue.isBlank()) {
            writeError(resp, HttpServletResponse.SC_BAD_REQUEST, "缺少参数articleId");
            return;
        }

        try {
            Long articleId = Long.parseLong(articleIdValue);
            if (articleId <= 0) {
                throw new NumberFormatException("articleId must be positive");
            }
            boolean liked = likesService.hasUserLiked(currentUser.getId(), articleId);
            ServletUtil.writeJsonResponse(resp, JsonResponse.success("获取点赞状态成功", liked));
        } catch (NumberFormatException e) {
            writeError(resp, HttpServletResponse.SC_BAD_REQUEST, "articleId格式错误");
        } catch (RuntimeException e) {
            writeError(resp, HttpServletResponse.SC_INTERNAL_SERVER_ERROR, "获取点赞状态失败");
        }
    }

    private void writeError(HttpServletResponse resp, int status, String message) throws IOException {
        resp.setStatus(status);
        ServletUtil.writeJsonResponse(resp, JsonResponse.error(message));
    }
}
