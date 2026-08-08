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
 *@author JA
 *@date: 2025/5/2
 *description:登录
 */
@WebServlet("/api/auth/login")
public class LoginServlet extends HttpServlet {
    private static final int SESSION_TIMEOUT_SECONDS = 30 * 60;
    private final UserService userService = new UserServiceImpl();

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        // 设置编码，防止乱码
        req.setCharacterEncoding("UTF-8");
        resp.setContentType("application/json;charset=UTF-8");


        LoginRequest request;
        try {
            request = ServletUtil.readJsonBody(req, LoginRequest.class);
        } catch (IOException e) {
            ServletUtil.writeJsonResponse(resp, JsonResponse.error("请求参数格式错误"));
            return;
        }
        if (request == null) {
            ServletUtil.writeJsonResponse(resp, JsonResponse.error("请求参数格式错误"));
            return;
        }

        String username = request.getUsername();
        String password = request.getPassword();

        if (isBlank(username) || isBlank(password)) {
            ServletUtil.writeJsonResponse(resp, JsonResponse.error("用户名或密码错误"));
            return;
        }

        User user;
        try {
            user = userService.login(username, password);
        } catch (RuntimeException e) {
            ServletUtil.writeJsonResponse(resp, JsonResponse.error("用户名或密码错误"));
            return;
        }

        // 登录成功，设置 session
        if (user != null) {
            HttpSession session = req.getSession();
            req.changeSessionId();
            session.setMaxInactiveInterval(SESSION_TIMEOUT_SECONDS);
            session.setAttribute(AuthUtil.CURRENT_USER_SESSION_KEY, user);
            ServletUtil.writeJsonResponse(resp, JsonResponse.success("登录成功", user.getRole()));
        } else {
            // 登录失败
            ServletUtil.writeJsonResponse(resp, JsonResponse.error("用户名或密码错误"));
        }
    }

    private static boolean isBlank(String value) {
        return value == null || value.isBlank();
    }

    public static class LoginRequest {
        private String username;
        private String password;

        public String getUsername() {
            return username;
        }

        public void setUsername(String username) {
            this.username = username;
        }

        public String getPassword() {
            return password;
        }

        public void setPassword(String password) {
            this.password = password;
        }
    }
}
