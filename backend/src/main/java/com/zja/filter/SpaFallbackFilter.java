package com.zja.filter;

import javax.servlet.Filter;
import javax.servlet.FilterChain;
import javax.servlet.FilterConfig;
import javax.servlet.ServletException;
import javax.servlet.ServletRequest;
import javax.servlet.ServletResponse;
import javax.servlet.annotation.WebFilter;
import javax.servlet.http.HttpServletRequest;
import java.io.IOException;
import java.net.URL;

@WebFilter("/*")
public class SpaFallbackFilter implements Filter {
    private FilterConfig filterConfig;

    @Override
    public void init(FilterConfig filterConfig) {
        this.filterConfig = filterConfig;
    }

    @Override
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
            throws IOException, ServletException {
        if (!(request instanceof HttpServletRequest)) {
            chain.doFilter(request, response);
            return;
        }

        HttpServletRequest httpRequest = (HttpServletRequest) request;
        if (!"GET".equalsIgnoreCase(httpRequest.getMethod())) {
            chain.doFilter(request, response);
            return;
        }

        String path = getContextRelativePath(httpRequest);
        if (isBackendOrStaticPath(path) || resourceExists(path)) {
            chain.doFilter(request, response);
            return;
        }

        httpRequest.getRequestDispatcher("/index.html").forward(request, response);
    }

    private String getContextRelativePath(HttpServletRequest request) {
        String requestUri = request.getRequestURI();
        String contextPath = request.getContextPath();
        String path = requestUri.substring(contextPath.length());
        return path.isEmpty() ? "/" : path;
    }

    private boolean isBackendOrStaticPath(String path) {
        return isPathOrChild(path, "/api")
                || isPathOrChild(path, "/assets")
                || isPathOrChild(path, "/upload")
                || "/favicon.ico".equals(path)
                || hasFileExtension(path);
    }

    private boolean isPathOrChild(String path, String prefix) {
        return prefix.equals(path) || path.startsWith(prefix + "/");
    }

    private boolean hasFileExtension(String path) {
        int lastSlash = path.lastIndexOf('/');
        return path.lastIndexOf('.') > lastSlash;
    }

    private boolean resourceExists(String path) throws IOException {
        URL resource = filterConfig.getServletContext().getResource(path);
        return resource != null;
    }
}
