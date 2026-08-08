package com.zja.servlet;


import com.zja.model.JsonResponse;
import com.zja.model.User;
import com.zja.service.Impl.UserServiceImpl;
import com.zja.service.UserService;
import com.zja.util.ServletUtil;

import javax.servlet.*;
import javax.servlet.http.*;
import javax.servlet.annotation.*;
import java.io.IOException;
import java.sql.Timestamp;
/**
 * @author JA
 * @date: 2025/5/2
 * description:注册
 */
@WebServlet("/api/auth/register")
public class RegisterServlet extends HttpServlet {
    private final UserService userService = new UserServiceImpl();

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        //设置请求和响应的编码格式，防止中文乱码
        req.setCharacterEncoding("UTF-8");
        resp.setContentType("application/json;charset=UTF-8");


        RegisterRequest request;
        try {
            request = ServletUtil.readJsonBody(req, RegisterRequest.class);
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
        String email = request.getEmail();
        String code = request.getCode();

        if (isBlank(username)) {
            ServletUtil.writeJsonResponse(resp, JsonResponse.error("用户名不能为空"));
            return;
        }
        if (isBlank(password)) {
            ServletUtil.writeJsonResponse(resp, JsonResponse.error("密码不能为空"));
            return;
        }
        if (isBlank(email)) {
            ServletUtil.writeJsonResponse(resp, JsonResponse.error("邮箱不能为空"));
            return;
        }
        if (isBlank(code)) {
            ServletUtil.writeJsonResponse(resp, JsonResponse.error("验证码不能为空"));
            return;
        }

        // 校验验证码
        if (!SendEmailCodeServlet.verifyCode(email, code)) {
            ServletUtil.writeJsonResponse(resp, JsonResponse.error("验证码错误！"));
            return;
        }

        // 判断用户名是否存在
        if (userService.findByUsername(username) != null) {
            ServletUtil.writeJsonResponse(resp, JsonResponse.error("用户名已存在！"));
            return;
        }

        // 构建用户对象
        User user = new User();
        user.setUsername(username);
        user.setEmail(email);
        user.setRole("user");
        user.setCreateTime(new Timestamp(System.currentTimeMillis()));
        user.setUpdateTime(new Timestamp(System.currentTimeMillis()));

        // 注册逻辑
        boolean success = userService.register(user, password);
        if (success) {
            ServletUtil.writeJsonResponse(resp, JsonResponse.success("注册成功！"));
        } else {
            ServletUtil.writeJsonResponse(resp, JsonResponse.error("注册失败，请重试！"));
        }
    }

    private static boolean isBlank(String value) {
        return value == null || value.isBlank();
    }

    public static class RegisterRequest {
        private String username;
        private String password;
        private String email;
        private String code;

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

        public String getEmail() {
            return email;
        }

        public void setEmail(String email) {
            this.email = email;
        }

        public String getCode() {
            return code;
        }

        public void setCode(String code) {
            this.code = code;
        }
    }

}
