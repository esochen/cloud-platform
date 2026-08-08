package com.zja.servlet;


import com.zja.model.JsonResponse;
import com.zja.model.User;
import com.zja.service.Impl.UserServiceImpl;
import com.zja.service.UserService;
import com.zja.util.AuthUtil;
import com.zja.util.ServletUtil;

import javax.servlet.*;
import javax.servlet.http.*;
import javax.servlet.annotation.*;
import java.io.IOException;
/**
 * @author JA
 * @date: 2025/5/5
 * description:修改用户密码
 */
@WebServlet("/api/user/updatePassword")
public class UpdateUserPasswordServlet extends HttpServlet {
    private final UserService userService = new UserServiceImpl();

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        User currentUser = AuthUtil.requireLogin(req, resp);
        if (currentUser == null) {
            return;
        }

        UpdatePasswordRequest input;
        try {
            input = ServletUtil.readJsonBody(req, UpdatePasswordRequest.class);
        } catch (IOException e) {
            resp.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            ServletUtil.writeJsonResponse(resp, JsonResponse.error("请求参数格式错误"));
            return;
        }
        if (input == null || isBlank(input.getOldPassword()) || isBlank(input.getNewPassword())) {
            resp.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            ServletUtil.writeJsonResponse(resp, JsonResponse.error("旧密码和新密码不能为空"));
            return;
        }

        UserService.PasswordUpdateResult result = userService.updatePassword(
                currentUser.getId(),
                input.getOldPassword(),
                input.getNewPassword()
        );
        if (result == UserService.PasswordUpdateResult.OLD_PASSWORD_MISMATCH) {
            resp.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            ServletUtil.writeJsonResponse(resp, JsonResponse.error("旧密码错误"));
            return;
        }
        if (result != UserService.PasswordUpdateResult.SUCCESS) {
            ServletUtil.writeJsonResponse(resp, JsonResponse.error("修改失败"));
            return;
        }

        HttpSession session = req.getSession(false);
        if (session != null) {
            session.invalidate();
        }
        ServletUtil.writeJsonResponse(resp, JsonResponse.success("密码修改成功，请重新登录"));
    }

    private static boolean isBlank(String value) {
        return value == null || value.isBlank();
    }

    public static class UpdatePasswordRequest {
        private String oldPassword;
        private String newPassword;

        public String getOldPassword() {
            return oldPassword;
        }

        public void setOldPassword(String oldPassword) {
            this.oldPassword = oldPassword;
        }

        public String getNewPassword() {
            return newPassword;
        }

        public void setNewPassword(String newPassword) {
            this.newPassword = newPassword;
        }
    }
}
