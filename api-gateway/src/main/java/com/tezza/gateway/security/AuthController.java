package com.tezza.gateway.security;

import org.springframework.web.bind.annotation.*;

import java.util.Map;

/**
 * Dev-only token mint. In production this is replaced by a real identity
 * provider; for local testing it hands out a signed JWT for any username.
 */
@RestController
@RequestMapping("/auth")
public class AuthController {

    private final JwtService jwt;

    public AuthController(JwtService jwt) {
        this.jwt = jwt;
    }

    public record LoginRequest(String username, String roles) {}

    @PostMapping("/login")
    public Map<String, String> login(@RequestBody LoginRequest req) {
        String roles = req.roles() == null ? "USER" : req.roles();
        return Map.of("token", jwt.issue(req.username(), roles));
    }
}
