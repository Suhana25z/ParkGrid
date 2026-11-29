package parkgrid.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Set;

/**
 * Gateway-level JWT check (Spring Cloud Gateway Server Web MVC).
 *
 * Runs as a servlet filter BEFORE the request is routed, so every route is covered:
 *  - /api/auth/register and /api/auth/login are public
 *  - everything else needs "Authorization: Bearer <valid JWT>", otherwise 401 JSON
 *
 * The Authorization header is left untouched, so it is forwarded downstream as-is
 * (parkgrid-auth still validates the token on its own).
 */
@Component
public class GatewayJwtFilter extends OncePerRequestFilter {

    private static final Set<String> PUBLIC_PATHS = Set.of(
            "/api/auth/register",
            "/api/auth/login",
            "/api/auth/admin/login",
            "/actuator/health"
    );

    private final JwtTokenValidator jwtTokenValidator;

    public GatewayJwtFilter(JwtTokenValidator jwtTokenValidator) {
        this.jwtTokenValidator = jwtTokenValidator;
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {

        // CORS pre-flight requests carry no Authorization header
        if ("OPTIONS".equalsIgnoreCase(request.getMethod())) {
            return true;
        }

        return PUBLIC_PATHS.contains(request.getRequestURI());
    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain)
            throws ServletException, IOException {

        String authHeader = request.getHeader("Authorization");

        if (authHeader == null || !authHeader.startsWith("Bearer ")) {
            unauthorized(response, "Missing or malformed Authorization header");
            return;
        }

        String token = authHeader.substring(7).trim();

        try {
            Claims claims = jwtTokenValidator.validate(token);

            if (claims.getSubject() == null || claims.getSubject().isBlank()) {
                unauthorized(response, "Invalid token");
                return;
            }

        } catch (JwtException | IllegalArgumentException e) {
            // bad signature, expired, malformed, empty ... never a 500
            unauthorized(response, "Invalid or expired token");
            return;
        }

        filterChain.doFilter(request, response);
    }

    private void unauthorized(HttpServletResponse response, String message)
            throws IOException {

        response.setStatus(HttpStatus.UNAUTHORIZED.value());
        response.setHeader("WWW-Authenticate", "Bearer");
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());
        response.getWriter().write(
                "{\"status\":401,\"error\":\"Unauthorized\",\"message\":\"" + message + "\"}");
    }
}
