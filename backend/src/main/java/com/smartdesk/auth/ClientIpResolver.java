package com.smartdesk.auth;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.stereotype.Component;

@Component
public class ClientIpResolver {

    public String resolve(HttpServletRequest request) {
        String remote = request.getRemoteAddr();
        if (!isTrustedProxy(remote)) {
            return remote;
        }

        String realIp = request.getHeader("X-Real-IP");
        if (realIp == null || realIp.isBlank()) {
            return remote;
        }

        String first = realIp.split(",", 2)[0].trim();
        return first.isBlank() ? remote : first;
    }

    private boolean isTrustedProxy(String remote) {
        if (remote == null) {
            return false;
        }
        String value = remote.toLowerCase(java.util.Locale.ROOT);
        return value.equals("127.0.0.1")
                || value.equals("::1")
                || value.startsWith("10.")
                || value.startsWith("172.16.")
                || value.startsWith("172.17.")
                || value.startsWith("172.18.")
                || value.startsWith("172.19.")
                || value.startsWith("172.20.")
                || value.startsWith("172.21.")
                || value.startsWith("172.22.")
                || value.startsWith("172.23.")
                || value.startsWith("172.24.")
                || value.startsWith("172.25.")
                || value.startsWith("172.26.")
                || value.startsWith("172.27.")
                || value.startsWith("172.28.")
                || value.startsWith("172.29.")
                || value.startsWith("172.30.")
                || value.startsWith("172.31.")
                || value.startsWith("192.168.");
    }
}
