package io.muzoo.ssc.resolve.security;

public final class SecurityBudget {
    private SecurityBudget() {
    }

    public static int rejectionCode(String method, String path, long contentLength,
            String transferEncoding, String contentType) {
        if (method == null || path == null || !path.startsWith("/api/")) {
            return 0;
        }
        if (!method.equals("POST") && !method.equals("PUT") && !method.equals("PATCH")
                && !method.equals("DELETE")) {
            return 0;
        }
        long maximum = path.equals("/api/auth/login") || path.matches("/api/tickets/[^/]+/(notes|start)")
                ? 4096 : 2097152;
        if (contentLength > maximum) {
            return 413;
        }
        if (contentLength < 0 && ((transferEncoding != null && !transferEncoding.isBlank())
                || (contentType != null && !contentType.isBlank()))) {
            return 411;
        }
        return 0;
    }
}
