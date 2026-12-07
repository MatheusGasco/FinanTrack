
package com.gestaofinanceira.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ReadListener;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletInputStream;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletRequestWrapper;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.BufferedReader;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.ArrayDeque;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.regex.Pattern;

public class SupportProtectionFilter extends OncePerRequestFilter {

    private static final int MAX_REQUESTS = 3;
    private static final long WINDOW_MS = 10 * 60 * 1000L;
    private static final int MAX_TRACKED_IPS = 10000;
    private static final int MAX_BODY_SIZE = 8 * 1024;

    private static final Pattern IP_PATTERN =
            Pattern.compile("[0-9a-fA-F:.]+");

    private static final Map<String, ArrayDeque<Long>> REQUESTS =
            new HashMap<>();

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        return !"/api/support".equals(request.getRequestURI())
                || !"POST".equalsIgnoreCase(request.getMethod());
    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain
    ) throws ServletException, IOException {

        String clientIp = getClientIp(request);

        if (!isAllowed(clientIp)) {
            writeError(
                    response,
                    429,
                    "Limite de solicitações atingido"
            );
            return;
        }

        long contentLength = request.getContentLengthLong();

        if (contentLength > MAX_BODY_SIZE) {
            writeError(
                    response,
                    413,
                    "Corpo da requisição excede o limite permitido"
            );
            return;
        }

        byte[] body = request.getInputStream()
                .readNBytes(MAX_BODY_SIZE + 1);

        if (body.length > MAX_BODY_SIZE) {
            writeError(
                    response,
                    413,
                    "Corpo da requisição excede o limite permitido"
            );
            return;
        }

        HttpServletRequest wrappedRequest =
                new CachedBodyRequest(request, body);

        filterChain.doFilter(wrappedRequest, response);
    }

    private void writeError(
            HttpServletResponse response,
            int status,
            String message
    ) throws IOException {

        response.setStatus(status);
        response.setContentType("application/json");
        response.setCharacterEncoding("UTF-8");

        response.getWriter().write(
                "{\"message\":\"" + message + "\",\"status\":" + status + "}"
        );
    }

    private String getClientIp(HttpServletRequest request) {

        String remoteIp = request.getRemoteAddr();

        if (System.getenv("RENDER_EXTERNAL_URL") != null) {

            String clientIp = request.getHeader("CF-Connecting-IP");

            if (clientIp != null && !clientIp.isBlank()) {

                clientIp = clientIp.trim();

                if (clientIp.length() <= 45
                        && IP_PATTERN.matcher(clientIp).matches()) {
                    return clientIp;
                }
            }
        }

        return remoteIp;
    }

    private boolean isAllowed(String ip) {

        long now = Instant.now().toEpochMilli();
        long expiration = now - WINDOW_MS;

        synchronized (REQUESTS) {

            Iterator<Map.Entry<String, ArrayDeque<Long>>> iterator =
                    REQUESTS.entrySet().iterator();

            while (iterator.hasNext()) {

                Map.Entry<String, ArrayDeque<Long>> entry =
                        iterator.next();

                ArrayDeque<Long> timestamps = entry.getValue();

                while (!timestamps.isEmpty()
                        && timestamps.peekFirst() <= expiration) {
                    timestamps.removeFirst();
                }

                if (timestamps.isEmpty()) {
                    iterator.remove();
                }
            }

            ArrayDeque<Long> timestamps = REQUESTS.get(ip);

            if (timestamps == null) {

                if (REQUESTS.size() >= MAX_TRACKED_IPS) {
                    return false;
                }

                timestamps = new ArrayDeque<>();
                REQUESTS.put(ip, timestamps);
            }

            if (timestamps.size() >= MAX_REQUESTS) {
                return false;
            }

            timestamps.addLast(now);
            return true;
        }
    }

    private static class CachedBodyRequest
            extends HttpServletRequestWrapper {

        private final byte[] body;

        CachedBodyRequest(
                HttpServletRequest request,
                byte[] body
        ) {
            super(request);
            this.body = body;
        }

        @Override
        public ServletInputStream getInputStream() {

            ByteArrayInputStream input =
                    new ByteArrayInputStream(body);

            return new ServletInputStream() {

                @Override
                public int read() {
                    return input.read();
                }

                @Override
                public boolean isFinished() {
                    return input.available() == 0;
                }

                @Override
                public boolean isReady() {
                    return true;
                }

                @Override
                public void setReadListener(ReadListener listener) {
                    try {
                        if (!isFinished()) {
                            listener.onDataAvailable();
                        }

                        if (isFinished()) {
                            listener.onAllDataRead();
                        }
                    } catch (IOException exception) {
                        listener.onError(exception);
                    }
                }
            };
        }

        @Override
        public BufferedReader getReader() {

            Charset charset = getCharacterEncoding() != null
                    ? Charset.forName(getCharacterEncoding())
                    : StandardCharsets.UTF_8;

            return new BufferedReader(
                    new InputStreamReader(getInputStream(), charset)
            );
        }

        @Override
        public int getContentLength() {
            return body.length;
        }

        @Override
        public long getContentLengthLong() {
            return body.length;
        }
    }
}
