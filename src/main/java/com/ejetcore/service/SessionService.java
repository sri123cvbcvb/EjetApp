package com.ejetcore.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseCookie;
import org.springframework.stereotype.Service;

import jakarta.servlet.http.HttpServletResponse;
import java.time.Instant;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

@Service
public class SessionService {

    private final RedisTemplate<String, String> redisTemplate;
    private final ObjectMapper mapper = new ObjectMapper();

    @Value("${app.session.cookie-name}")
    private String sessionCookieName;

    @Value("${app.session.ttl-seconds}")
    private long sessionTtlSeconds;

    public SessionService(RedisTemplate<String, String> redisTemplate) {
        this.redisTemplate = redisTemplate;
    }

    public String createSession(Long userId, String googleSub, Instant accessExpiresAt) {
        try {
            String sessionId = UUID.randomUUID().toString();
            Map<String, Object> payload = new HashMap<>();
            payload.put("userId", userId);
            payload.put("googleSub", googleSub);
            payload.put("accessExpiresAt", accessExpiresAt.toString());
            payload.put("createdAt", Instant.now().toString());
            String json = mapper.writeValueAsString(payload);
            long ttl = Math.min(sessionTtlSeconds, Math.max(60, accessExpiresAt.getEpochSecond() - Instant.now().getEpochSecond()));
            redisTemplate.opsForValue().set("session:" + sessionId, json, ttl, TimeUnit.SECONDS);
            return sessionId;
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    public void setSessionCookie(HttpServletResponse response, String sessionId) {
        ResponseCookie cookie = ResponseCookie.from(sessionCookieName, sessionId)
                .httpOnly(true)
                .secure(true)
                .path("/")
                .maxAge(sessionTtlSeconds)
                .sameSite("Lax")
                .build();
        response.addHeader(HttpHeaders.SET_COOKIE, cookie.toString());
    }

    public String getSessionJson(String sessionId) {
        return redisTemplate.opsForValue().get("session:" + sessionId);
    }

    public void deleteSession(String sessionId) {
        redisTemplate.delete("session:" + sessionId);
    }
}