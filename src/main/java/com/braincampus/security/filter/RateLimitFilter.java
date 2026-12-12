package com.braincampus.security.filter;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.List;

/**
 * Redis-backed rate limiting, shared across all app instances.
 *  - Auth endpoints (login, forgot password, ...): limited per client IP.
 *  - All other endpoints: limited per authenticated user (NOT per IP, because
 *    a whole school usually shares one public IP behind NAT).
 *
 * Uses a fixed-window counter: INCR a key, set its expiry on first hit.
 * The Lua script makes INCR + EXPIRE atomic.
 *
 * Register it AFTER your JWT filter so the SecurityContext is already populated.
 * If Redis is unreachable the filter fails open (requests are allowed, a warning is logged).
 */
@Slf4j
@Component
public class RateLimitFilter extends OncePerRequestFilter {

    private static final String AUTH_PATH_PREFIX = "/api/v1/auth/";

    private static final int AUTH_LIMIT = 20;    // requests per window, per IP
    private static final int USER_LIMIT = 120;   // requests per window, per user
    private static final int WINDOW_SECONDS = 60;

    private static final String KEY_PREFIX = "braincampus:ratelimit:";

    private static final DefaultRedisScript<List> INCR_SCRIPT = new DefaultRedisScript<>(
            """
            local current = redis.call('INCR', KEYS[1])
            if current == 1 then
              redis.call('EXPIRE', KEYS[1], ARGV[1])
            end
            local ttl = redis.call('TTL', KEYS[1])
            return {current, ttl}
            """,
            List.class
    );

    private final StringRedisTemplate redis;

    public RateLimitFilter(StringRedisTemplate redis) {
        this.redis = redis;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain chain) throws ServletException, IOException {

        String key;
        int limit;

        if (request.getRequestURI().startsWith(AUTH_PATH_PREFIX)) {
            key = KEY_PREFIX + "auth:" + request.getRemoteAddr();
            limit = AUTH_LIMIT;
        } else {
            Authentication auth = SecurityContextHolder.getContext().getAuthentication();
            if (auth == null || !auth.isAuthenticated() || auth instanceof AnonymousAuthenticationToken) {
                // Not logged in: Spring Security will reject it anyway
                chain.doFilter(request, response);
                return;
            }
            key = KEY_PREFIX + "user:" + auth.getName();
            limit = USER_LIMIT;
        }

        long count;
        long ttl;
        try {
            List<?> result = redis.execute(INCR_SCRIPT, List.of(key), String.valueOf(WINDOW_SECONDS));
            if (result == null || result.size() < 2) {
                chain.doFilter(request, response);
                return;
            }
            count = ((Number) result.get(0)).longValue();
            ttl = ((Number) result.get(1)).longValue();
        } catch (Exception e) {
            // Fail open: a Redis outage must not take the whole API down
            log.warn("Rate limiter unavailable, allowing request: {}", e.getMessage());
            chain.doFilter(request, response);
            return;
        }

        if (count <= limit) {
            response.setHeader("X-RateLimit-Limit", String.valueOf(limit));
            response.setHeader("X-RateLimit-Remaining", String.valueOf(limit - count));
            chain.doFilter(request, response);
            return;
        }

        long retryAfter = ttl > 0 ? ttl : WINDOW_SECONDS;
        response.setStatus(429);
        response.setHeader("Retry-After", String.valueOf(retryAfter));
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.getWriter().write(
                "{\"status\":429,\"error\":\"Too Many Requests\","
                        + "\"message\":\"Rate limit exceeded. Try again in " + retryAfter + " seconds.\"}"
        );
    }
}