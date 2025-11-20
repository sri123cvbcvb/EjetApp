package com.ejetcore.controller;

import com.ejetcore.service.SessionService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import jakarta.servlet.http.HttpServletResponse;

@RestController
@RequestMapping("/auth")
public class AuthController {

    private final SessionService sessionService;

    @Value("${app.session.cookie-name}")
    private String sessionCookieName;

    public AuthController(SessionService sessionService) {
        this.sessionService = sessionService;
    }

    @PostMapping("/logout")
    public ResponseEntity<?> logout(@RequestHeader(value = "Cookie", required = false) String cookieHeader, HttpServletResponse response) {
        if (cookieHeader != null && cookieHeader.contains(sessionCookieName)) {
            String[] parts = cookieHeader.split(";");
            for (String p : parts) {
                p = p.trim();
                if (p.startsWith(sessionCookieName + "=")) {
                    String sid = p.substring((sessionCookieName + "=").length());
                    sessionService.deleteSession(sid);
                }
            }
        }
        // clear cookie
        jakarta.servlet.http.Cookie c = new jakarta.servlet.http.Cookie(sessionCookieName, "");
        c.setHttpOnly(true);
        c.setSecure(true);
        c.setPath("/");
        c.setMaxAge(0);
        response.addCookie(c);
        return ResponseEntity.ok().body("Logged out");
    }
}
