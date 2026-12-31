package ma.enset.securedocs.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.Map;
import java.util.Arrays;
import org.springframework.http.MediaType;
import org.springframework.web.filter.OncePerRequestFilter;

public final class HttpMethodGuardFilter extends OncePerRequestFilter {
    private static final Map<String, String> ALLOWED = Map.of(
            "/health", "GET, HEAD, OPTIONS",
            "/openapi.yaml", "GET, HEAD, OPTIONS",
            "/api/auth/register", "POST, OPTIONS",
            "/api/auth/login", "POST, OPTIONS",
            "/api/resources", "GET, HEAD, POST, OPTIONS",
            "/api/admin/users", "GET, HEAD, OPTIONS");

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        String path = request.getRequestURI();
        String allowed = ALLOWED.get(path);
        if (allowed == null && path.matches("/api/resources/[^/]+")) {
            allowed = "GET, HEAD, PUT, DELETE, OPTIONS";
        }
        if (allowed != null && !Arrays.asList(allowed.split(", ")).contains(request.getMethod())) {
            response.setStatus(HttpServletResponse.SC_METHOD_NOT_ALLOWED);
            response.setHeader("Allow", allowed);
            response.setContentType(MediaType.APPLICATION_JSON_VALUE);
            response.getWriter().write("{\"error\":{\"code\":\"METHOD_NOT_ALLOWED\",\"message\":\"Méthode HTTP non autorisée\"}}");
            return;
        }
        chain.doFilter(request, response);
    }
}
