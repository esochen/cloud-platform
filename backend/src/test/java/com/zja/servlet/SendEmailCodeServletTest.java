package com.zja.servlet;

import org.junit.Test;

import javax.mail.AuthenticationFailedException;
import javax.mail.MessagingException;
import javax.net.ssl.SSLHandshakeException;
import java.net.ConnectException;
import java.net.SocketTimeoutException;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class SendEmailCodeServletTest {
    @Test
    public void authenticationFailureIsClassifiedWithoutLoggingMessages() {
        MessagingException root = new MessagingException("sensitive SMTP response");
        root.setNextException(new AuthenticationFailedException("sensitive account detail"));

        SendEmailCodeServlet.MailFailureDiagnostic diagnostic =
                SendEmailCodeServlet.diagnoseMailFailure(root);

        assertEquals(SendEmailCodeServlet.MailFailureCategory.AUTH, diagnostic.category());
        assertEquals("MessagingException", diagnostic.exceptionTypes().get(0));
        assertTrue(diagnostic.exceptionTypes().contains("AuthenticationFailedException"));
        assertFalse(diagnostic.toString().contains("sensitive"));
    }

    @Test
    public void timeoutFailureIncludesEveryExceptionTypeInTheChain() {
        MessagingException root = new MessagingException(
                "server detail",
                new IllegalStateException("wrapper detail", new SocketTimeoutException("timeout detail")));

        SendEmailCodeServlet.MailFailureDiagnostic diagnostic =
                SendEmailCodeServlet.diagnoseMailFailure(root);

        assertEquals(SendEmailCodeServlet.MailFailureCategory.TIMEOUT, diagnostic.category());
        assertTrue(diagnostic.exceptionTypes().contains("MessagingException"));
        assertTrue(diagnostic.exceptionTypes().contains("IllegalStateException"));
        assertTrue(diagnostic.exceptionTypes().contains("SocketTimeoutException"));
        assertFalse(diagnostic.toString().contains("detail"));
    }

    @Test
    public void tlsFailureIsClassifiedFromNestedCause() {
        MessagingException root = new MessagingException(
                "hidden", new SSLHandshakeException("certificate detail"));

        SendEmailCodeServlet.MailFailureDiagnostic diagnostic =
                SendEmailCodeServlet.diagnoseMailFailure(root);

        assertEquals(SendEmailCodeServlet.MailFailureCategory.TLS, diagnostic.category());
        assertTrue(diagnostic.exceptionTypes().contains("SSLHandshakeException"));
    }

    @Test
    public void connectionFailureIsClassifiedFromNestedCause() {
        MessagingException root = new MessagingException(
                "hidden", new ConnectException("network detail"));

        SendEmailCodeServlet.MailFailureDiagnostic diagnostic =
                SendEmailCodeServlet.diagnoseMailFailure(root);

        assertEquals(SendEmailCodeServlet.MailFailureCategory.CONNECT, diagnostic.category());
        assertTrue(diagnostic.exceptionTypes().contains("ConnectException"));
        assertFalse(diagnostic.toString().contains("network detail"));
    }
}
