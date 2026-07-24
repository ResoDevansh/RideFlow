package com.rideflow.gateway.filter;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.Ordered;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.List;

@Component
public class JwtAuthFilter implements GlobalFilter, Ordered {

    private static final List<String> PUBLIC_PATHS = List.of(
            "/api/auth/register",
            "/api/auth/login",
            "/actuator",
            "/swagger-ui",
            "/v3/api-docs",
            "/api-docs",
            "/webjars"
    );

    private final SecretKey key;

    public JwtAuthFilter(@Value("${rideflow.jwt.secret}") String secret) {
        this.key = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
    }

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        String path = exchange.getRequest().getURI().getPath();

        if (PUBLIC_PATHS.stream().anyMatch(path::startsWith)) {
            return chain.filter(exchange);
        }

        String authHeader = exchange.getRequest().getHeaders().getFirst(HttpHeaders.AUTHORIZATION);
        if (authHeader == null || !authHeader.startsWith("Bearer ")) {
            exchange.getResponse().setStatusCode(HttpStatus.UNAUTHORIZED);
            return exchange.getResponse().setComplete();
        }

        try {
            String token = authHeader.substring(7);
            Claims claims = Jwts.parser()
                    .verifyWith(key)
                    .build()
                    .parseSignedClaims(token)
                    .getPayload();

            String role = claims.get("role", String.class);
            HttpMethod method = exchange.getRequest().getMethod();
            if (!isRoleAllowed(path, method, role)) {
                exchange.getResponse().setStatusCode(HttpStatus.FORBIDDEN);
                return exchange.getResponse().setComplete();
            }

            ServerWebExchange mutated = exchange.mutate()
                    .request(r -> r.header("X-User-Id", claims.getSubject())
                            .header("X-User-Role", role)
                            .header("X-User-Email", claims.get("email", String.class)))
                    .build();

            return chain.filter(mutated);
        } catch (Exception e) {
            exchange.getResponse().setStatusCode(HttpStatus.UNAUTHORIZED);
            return exchange.getResponse().setComplete();
        }
    }

    /**
     * Coarse role checks at the edge. RIDER creates rides; DRIVER owns location + trip progress.
     */
    static boolean isRoleAllowed(String path, HttpMethod method, String role) {
        if (role == null || role.isBlank()) {
            return false;
        }

        boolean isDriver = "DRIVER".equalsIgnoreCase(role);
        boolean isRider = "RIDER".equalsIgnoreCase(role);

        if (path.startsWith("/api/drivers")) {
            return isDriver;
        }
        if (path.startsWith("/api/users")) {
            return isRider;
        }
        if (path.startsWith("/api/locations") && method != null && method != HttpMethod.GET) {
            return isDriver;
        }
        if (path.endsWith("/accept") || path.endsWith("/arrive")
                || path.endsWith("/start") || path.endsWith("/complete")) {
            return isDriver;
        }
        if (method == HttpMethod.POST && "/api/trips".equals(path)) {
            return isRider;
        }
        if (path.startsWith("/api/trips/rider/")) {
            return isRider;
        }
        if (path.startsWith("/api/trips/driver/")) {
            return isDriver;
        }

        return isRider || isDriver;
    }

    @Override
    public int getOrder() {
        return -1;
    }
}
