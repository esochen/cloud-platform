package com.zja.servlet;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.zja.model.JsonResponse;
import com.zja.model.User;
import com.zja.service.Impl.LikesServiceImpl;
import com.zja.service.LikesService;
import com.zja.util.AuthUtil;
import com.zja.util.ServletUtil;

import javax.servlet.*;
import javax.servlet.http.*;
import javax.servlet.annotation.*;
import java.io.IOException;
/**
 * @author JA
 * @date: 2025/5/5
 * description:取消点赞
 */
@WebServlet("/api/article/unlike")
public class UnlikeArticleServlet extends HttpServlet {
    private final LikesService likesService = new LikesServiceImpl();

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        User currentUser = AuthUtil.requireLogin(req, resp);
        if (currentUser == null) {
            return;
        }

        try {
            ObjectMapper mapper = new ObjectMapper();
            JsonNode jsonNode = mapper.readTree(req.getReader());

            if (!jsonNode.has("articleId")) {
                ServletUtil.writeJsonResponse(resp, JsonResponse.error("缺少参数 articleId"));
                return;
            }

            Long articleId = jsonNode.get("articleId").asLong();
            boolean success = likesService.unlikeArticle(currentUser.getId(), articleId);


            if (success) {
                ServletUtil.writeJsonResponse(resp, JsonResponse.success("取消点赞成功"));
            } else {
                ServletUtil.writeJsonResponse(resp, JsonResponse.error("你还未点赞该文章"));
            }
        } catch (Exception e) {
            e.printStackTrace();
            ServletUtil.writeJsonResponse(resp, JsonResponse.error("取消点赞失败: " + e.getMessage()));
        }
    }
}
