package com.zja.util;

import com.zja.model.JsonResponse;
import com.zja.model.User;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;
import java.io.IOException;

public final class AuthUtil {
    public static final String CURRENT_USER_SESSION_KEY = "currentUser";

    private AuthUtil() {
    }

    public static User getCurrentUser(HttpServletRequest request) {
        HttpSession session = request.getSession(false);
        if (session == null) {
            return null;
        }

        Object value = session.getAttribute(CURRENT_USER_SESSION_KEY);
        return value instanceof User ? (User) value : null;
    }

    public static User requireLogin(HttpServletRequest request, HttpServletResponse response) throws IOException {
        User currentUser = getCurrentUser(request);
        if (currentUser == null) {
            response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
            ServletUtil.writeJsonResponse(response, JsonResponse.error("请先登录"));
        }
        return currentUser;
    }
}
