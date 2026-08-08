package com.zja.servlet;

import com.zja.model.JsonResponse;
import com.zja.util.ServletUtil;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import javax.mail.Authenticator;
import javax.mail.AuthenticationFailedException;
import javax.mail.Message;
import javax.mail.MessagingException;
import javax.mail.PasswordAuthentication;
import javax.mail.Session;
import javax.mail.Transport;
import javax.mail.internet.InternetAddress;
import javax.mail.internet.MimeMessage;
import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.net.ConnectException;
import java.net.NoRouteToHostException;
import java.net.SocketTimeoutException;
import java.net.UnknownHostException;
import java.security.SecureRandom;
import java.security.cert.CertificateException;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Deque;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import javax.net.ssl.SSLException;

@WebServlet("/api/auth/sendEmailCode")
public class SendEmailCodeServlet extends HttpServlet {
    private static final Logger LOGGER = LoggerFactory.getLogger(SendEmailCodeServlet.class);
    private static final SecureRandom SECURE_RANDOM = new SecureRandom();
    private static final int HTTP_TOO_MANY_REQUESTS = 429;
    private static final String SMTP_TIMEOUT_MILLIS = "10000";

    private static final ConcurrentMap<String, String> CODE_MAP = new ConcurrentHashMap<>();
    private static final ConcurrentMap<String, Long> CODE_TIME_MAP = new ConcurrentHashMap<>();
    private static final ConcurrentMap<String, Long> LAST_SEND_TIME_MAP = new ConcurrentHashMap<>();

    private static final long CODE_EXPIRE_MILLIS = 5 * 60 * 1000L;
    private static final long SEND_INTERVAL_MILLIS = 60 * 1000L;

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        request.setCharacterEncoding("UTF-8");

        Map<String, String> body = ServletUtil.readJsonBody(request, Map.class);
        String recipientEmail = body.get("email");
        if (recipientEmail == null || !recipientEmail.matches("^[\\w.-]+@[\\w.-]+\\.[a-zA-Z]{2,}$")) {
            ServletUtil.writeJsonResponse(response, JsonResponse.error("邮箱格式不正确"));
            return;
        }

        String fromEmail = System.getenv("MAIL_FROM_EMAIL");
        String authCode = System.getenv("MAIL_AUTH_CODE");
        String smtpHost = System.getenv("MAIL_SMTP_HOST");
        if (isBlank(fromEmail) || isBlank(authCode) || isBlank(smtpHost)) {
            LOGGER.error("Mail service configuration is incomplete");
            response.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
            ServletUtil.writeJsonResponse(response, JsonResponse.error("邮件服务暂不可用"));
            return;
        }

        long now = System.currentTimeMillis();
        Long lastSendTime = LAST_SEND_TIME_MAP.get(recipientEmail);
        if (lastSendTime != null && now - lastSendTime < SEND_INTERVAL_MILLIS) {
            response.setStatus(HTTP_TOO_MANY_REQUESTS);
            ServletUtil.writeJsonResponse(response, JsonResponse.error("验证码发送太频繁，请稍后再试"));
            return;
        }

        String code = String.valueOf(SECURE_RANDOM.nextInt(900000) + 100000);
        Properties properties = new Properties();
        properties.put("mail.smtp.auth", "true");
        properties.put("mail.smtp.host", smtpHost);
        properties.put("mail.smtp.port", "587");
        properties.put("mail.smtp.starttls.enable", "true");
        properties.put("mail.smtp.starttls.required", "true");
        properties.put("mail.smtp.connectiontimeout", SMTP_TIMEOUT_MILLIS);
        properties.put("mail.smtp.timeout", SMTP_TIMEOUT_MILLIS);
        properties.put("mail.smtp.writetimeout", SMTP_TIMEOUT_MILLIS);

        Session mailSession = Session.getInstance(properties, new Authenticator() {
            @Override
            protected PasswordAuthentication getPasswordAuthentication() {
                return new PasswordAuthentication(fromEmail, authCode);
            }
        });

        try {
            Message message = new MimeMessage(mailSession);
            message.setFrom(new InternetAddress(fromEmail));
            message.setRecipients(Message.RecipientType.TO, InternetAddress.parse(recipientEmail));
            message.setSubject("【注册验证码】");
            message.setText("您的验证码是：" + code + "，有效期5分钟。");
            Transport.send(message);

            CODE_MAP.put(recipientEmail, code);
            CODE_TIME_MAP.put(recipientEmail, now);
            LAST_SEND_TIME_MAP.put(recipientEmail, now);
            ServletUtil.writeJsonResponse(response, JsonResponse.success("验证码已发送，请查收邮箱！"));
        } catch (MessagingException exception) {
            MailFailureDiagnostic diagnostic = diagnoseMailFailure(exception);
            LOGGER.error(
                    "Mail delivery failed category={} exceptionTypes={}",
                    diagnostic.category(),
                    String.join(" -> ", diagnostic.exceptionTypes()));
            response.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
            ServletUtil.writeJsonResponse(response, JsonResponse.error("邮件发送失败，请稍后再试"));
        }
    }

    public static boolean verifyCode(String email, String code) {
        if (email == null || code == null) {
            return false;
        }

        String savedCode = CODE_MAP.get(email);
        Long sendTime = CODE_TIME_MAP.get(email);
        long now = System.currentTimeMillis();
        boolean valid = savedCode != null
                && savedCode.equals(code)
                && sendTime != null
                && now - sendTime <= CODE_EXPIRE_MILLIS;

        if (valid) {
            CODE_MAP.remove(email, savedCode);
            CODE_TIME_MAP.remove(email, sendTime);
        }
        return valid;
    }

    private static boolean isBlank(String value) {
        return value == null || value.isBlank();
    }

    static MailFailureDiagnostic diagnoseMailFailure(Throwable failure) {
        if (failure == null) {
            return new MailFailureDiagnostic(MailFailureCategory.OTHER, List.of("UnknownFailure"));
        }

        List<String> exceptionTypes = new ArrayList<>();
        Set<Throwable> visited = Collections.newSetFromMap(new IdentityHashMap<>());
        Deque<Throwable> pending = new ArrayDeque<>();
        pending.add(failure);

        boolean authenticationFailure = false;
        boolean connectionFailure = false;
        boolean timeoutFailure = false;
        boolean tlsFailure = false;

        while (!pending.isEmpty()) {
            Throwable current = pending.removeFirst();
            if (current == null || !visited.add(current)) {
                continue;
            }

            String typeName = current.getClass().getSimpleName();
            exceptionTypes.add(typeName.isBlank() ? current.getClass().getName() : typeName);
            authenticationFailure |= current instanceof AuthenticationFailedException
                    || typeName.contains("Authentication");
            timeoutFailure |= current instanceof SocketTimeoutException
                    || typeName.contains("Timeout");
            tlsFailure |= current instanceof SSLException
                    || current instanceof CertificateException
                    || typeName.contains("TLS")
                    || typeName.contains("SSL")
                    || typeName.contains("Certificate");
            connectionFailure |= current instanceof ConnectException
                    || current instanceof UnknownHostException
                    || current instanceof NoRouteToHostException
                    || typeName.contains("Connect");

            if (current.getCause() != null) {
                pending.addLast(current.getCause());
            }
            if (current instanceof MessagingException messagingException
                    && messagingException.getNextException() != null) {
                pending.addLast(messagingException.getNextException());
            }
        }

        MailFailureCategory category;
        if (authenticationFailure) {
            category = MailFailureCategory.AUTH;
        } else if (tlsFailure) {
            category = MailFailureCategory.TLS;
        } else if (timeoutFailure) {
            category = MailFailureCategory.TIMEOUT;
        } else if (connectionFailure) {
            category = MailFailureCategory.CONNECT;
        } else {
            category = MailFailureCategory.OTHER;
        }
        return new MailFailureDiagnostic(category, List.copyOf(exceptionTypes));
    }

    enum MailFailureCategory {
        AUTH,
        CONNECT,
        TIMEOUT,
        TLS,
        OTHER
    }

    record MailFailureDiagnostic(MailFailureCategory category, List<String> exceptionTypes) {
    }
}
