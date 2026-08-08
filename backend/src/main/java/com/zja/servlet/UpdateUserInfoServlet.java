package com.zja.servlet;


import com.zja.model.JsonResponse;
import com.zja.model.User;
import com.zja.service.Impl.UserServiceImpl;
import com.zja.service.UserService;
import com.zja.util.AuthUtil;
import com.zja.util.ServletUtil;
import com.zja.util.UploadReferenceUtil;

import javax.servlet.*;
import javax.servlet.http.*;
import javax.servlet.annotation.*;
import java.io.IOException;
/**
 * @author JA
 * @date: 2025/5/5
 * description: 修改用户基本信息
 */
@WebServlet("/api/user/updateInfo")
public class UpdateUserInfoServlet extends HttpServlet {
    private final UserService userService = new UserServiceImpl();

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        User currentUser = AuthUtil.requireLogin(req, resp);
        if (currentUser == null) {
            return;
        }

        UpdateInfoRequest input;
        try {
            input = ServletUtil.readJsonBody(req, UpdateInfoRequest.class);
        } catch (IOException e) {
            resp.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            ServletUtil.writeJsonResponse(resp, JsonResponse.error("请求参数格式错误"));
            return;
        }
        if (input == null || isBlank(input.getEmail())) {
            resp.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            ServletUtil.writeJsonResponse(resp, JsonResponse.error("邮箱不能为空"));
            return;
        }

        //查重邮箱
        User existing = userService.getUserByEmailExcludeId(input.getEmail(), currentUser.getId());
        if (existing != null) {
            resp.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            ServletUtil.writeJsonResponse(resp, JsonResponse.error("该邮箱已被注册"));
            return;
        }

        String avatar = UploadReferenceUtil.normalizeImageReference(input.getAvatar());
        boolean success = userService.updateInfo(currentUser.getId(), input.getEmail(), avatar);
        if (!success) {
            ServletUtil.writeJsonResponse(resp, JsonResponse.error("更新失败"));
            return;
        }

        User refreshedUser = userService.findById(currentUser.getId());
        if (refreshedUser == null) {
            ServletUtil.writeJsonResponse(resp, JsonResponse.error("更新失败"));
            return;
        }
        refreshedUser.setPassword(null);
        req.getSession(false).setAttribute(AuthUtil.CURRENT_USER_SESSION_KEY, refreshedUser);
        ServletUtil.writeJsonResponse(resp, JsonResponse.success("更新成功"));
    }

    private static boolean isBlank(String value) {
        return value == null || value.isBlank();
    }

    public static class UpdateInfoRequest {
        private String email;
        private String avatar;

        public String getEmail() {
            return email;
        }

        public void setEmail(String email) {
            this.email = email;
        }

        public String getAvatar() {
            return avatar;
        }

        public void setAvatar(String avatar) {
            this.avatar = avatar;
        }
    }
}
