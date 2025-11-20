package com.ejetcore.config;

import com.ejetcore.model.User;
import com.ejetcore.service.SessionService;
import com.ejetcore.service.UserService;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.time.Instant;
import java.util.Optional;

@Component
public class SessionValidationFilter extends OncePerRequestFilter {

    private final SessionService sessionService;
    private final UserService userService;
    private final ObjectMapper mapper = new ObjectMapper();

    @Value("${app.session.cookie-name}")
    private String sessionCookieName;

    public SessionValidationFilter(SessionService sessionService, UserService userService) {
        this.sessionService = sessionService;
        this.userService = userService;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain) throws ServletException, IOException {
        String path = request.getRequestURI();
        // skip public endpoints
        if (path.startsWith("/oauth2") || path.startsWith("/login") || path.startsWith("/public") || path.equals("/")) {
            filterChain.doFilter(request, response);
            return;
        }

        String sessionId = null;
        if (request.getCookies() != null) {
            for (Cookie c : request.getCookies()) {
                System.out.println(sessionCookieName);
                if (sessionCookieName.equals(c.getName())) {
                    sessionId = c.getValue();
                }
            }
        }

        if (sessionId == null) {
            response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
            return;
        }

        String json = sessionService.getSessionJson(sessionId);
        if (json == null) {
            response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
            return;
        }

        try {
            JsonNode node = mapper.readTree(json);
            long userId = node.get("userId").asLong();
            String expiresAtStr = node.get("accessExpiresAt").asText();
            Instant expiresAt = Instant.parse(expiresAtStr);
            if (Instant.now().isAfter(expiresAt)) {
                // access token expired and we don't have a refresh token flow
                sessionService.deleteSession(sessionId);
                response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
                return;
            }

            // optional: load user for downstream handlers
            Optional<User> opt = userService.findById(userId);
            if (opt.isEmpty()) {
                response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
                return;
            }

            // In production populate SecurityContext with Authentication built from user
            filterChain.doFilter(request, response);
        } catch (Exception ex) {
            response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
        }
    }
}
