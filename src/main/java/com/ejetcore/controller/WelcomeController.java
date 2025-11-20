package com.ejetcore.controller;

import com.ejetcore.service.UserService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.security.Principal;

@RestController
@RequestMapping("/app")
public class WelcomeController {

    private final UserService userService;

    public WelcomeController(UserService userService) {
        this.userService = userService;
    }

    @GetMapping("/home")
    public ResponseEntity<?> home(Principal principal) {
        // principal here is not populated by our session filter — in production you'd set SecurityContext
        return ResponseEntity.ok().body("Welcome to the app home");
    }
}
