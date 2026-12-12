package com.taskplanner.controller;

import com.taskplanner.service.AuthService;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseCookie;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

@RestController
@RequestMapping("/api/auth")
@CrossOrigin(origins = "*")
public class AuthController {

    public static final String SESSION_COOKIE_NAME = "PS_SESSION";

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @GetMapping("/me")
    public ResponseEntity<Map<String, Object>> currentUser(HttpServletRequest request) {
        String token = extractToken(request);
        Optional<AuthService.UserView> userOpt = authService.getUserForToken(token);
        if (userOpt.isEmpty()) {
            Map<String, Object> body = new HashMap<>();
            body.put("authenticated", false);
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(body);
        }
        Map<String, Object> body = new HashMap<>();
        body.put("authenticated", true);
        body.put("user", userOpt.get());
        return ResponseEntity.ok(body);
    }

    @PostMapping("/login")
    public ResponseEntity<Map<String, Object>> login(
            @RequestBody Map<String, String> payload,
            HttpServletResponse response) {
        String identifier = payload.get("identifier");
        String password = payload.get("password");

        AuthService.AuthResult result = authService.login(identifier, password);
        Map<String, Object> body = new HashMap<>();

        switch (result.getStatus()) {
            case SUCCESS:
                setSessionCookie(response, result.getToken(), 60L * 60L * 24L * 30L);
                body.put("authenticated", true);
                body.put("token", result.getToken());
                body.put("user", result.getUser());
                body.put("message", result.getMessage());
                return ResponseEntity.ok(body);
            case USER_NOT_FOUND:
                body.put("authenticated", false);
                body.put("userExists", false);
                body.put("error", "USER_NOT_FOUND");
                body.put("identifier", result.getIdentifier());
                body.put("message", result.getMessage());
                return ResponseEntity.status(HttpStatus.NOT_FOUND).body(body);
            case INVALID_PASSWORD:
                body.put("authenticated", false);
                body.put("userExists", true);
                body.put("error", "INVALID_PASSWORD");
                body.put("message", result.getMessage());
                return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(body);
            default:
                body.put("authenticated", false);
                body.put("error", result.getStatus().name());
                body.put("message", result.getMessage());
                return ResponseEntity.badRequest().body(body);
        }
    }

    @PostMapping("/register")
    public ResponseEntity<Map<String, Object>> register(
            @RequestBody Map<String, String> payload,
            HttpServletResponse response) {
        String username = payload.get("username");
        String email = payload.get("email");
        String fullName = payload.get("fullName");
        String password = payload.get("password");

        AuthService.AuthResult result = authService.register(username, email, fullName, password);
        Map<String, Object> body = new HashMap<>();

        if (result.getStatus() == AuthService.AuthStatus.SUCCESS) {
            setSessionCookie(response, result.getToken(), 60L * 60L * 24L * 30L);
            body.put("authenticated", true);
            body.put("token", result.getToken());
            body.put("user", result.getUser());
            body.put("message", result.getMessage());
            return ResponseEntity.status(HttpStatus.CREATED).body(body);
        }

        HttpStatus status = result.getStatus() == AuthService.AuthStatus.USER_EXISTS
                ? HttpStatus.CONFLICT
                : HttpStatus.BAD_REQUEST;
        body.put("authenticated", false);
        body.put("error", result.getStatus().name());
        body.put("message", result.getMessage());
        return ResponseEntity.status(status).body(body);
    }

    @PostMapping("/logout")
    public ResponseEntity<Map<String, Object>> logout(
            HttpServletRequest request,
            HttpServletResponse response) {
        String token = extractToken(request);
        if (token != null) {
            authService.logout(token);
        }
        setSessionCookie(response, "", 0);
        Map<String, Object> body = new HashMap<>();
        body.put("authenticated", false);
        body.put("message", "Signed out.");
        return ResponseEntity.ok(body);
    }

    public static String extractToken(HttpServletRequest request) {
        String headerToken = request.getHeader("X-Auth-Token");
        if (headerToken != null && !headerToken.isBlank()) {
            return headerToken.trim();
        }
        String authHeader = request.getHeader(HttpHeaders.AUTHORIZATION);
        if (authHeader != null && authHeader.startsWith("Bearer ")) {
            return authHeader.substring(7).trim();
        }
        Cookie[] cookies = request.getCookies();
        if (cookies != null) {
            for (Cookie c : cookies) {
                if (SESSION_COOKIE_NAME.equals(c.getName()) && c.getValue() != null && !c.getValue().isBlank()) {
                    return c.getValue().trim();
                }
            }
        }
        return null;
    }

    private void setSessionCookie(HttpServletResponse response, String value, long maxAgeSeconds) {
        ResponseCookie cookie = ResponseCookie.from(SESSION_COOKIE_NAME, value)
                .httpOnly(true)
                .path("/")
                .maxAge(maxAgeSeconds)
                .sameSite("Lax")
                .build();
        response.addHeader(HttpHeaders.SET_COOKIE, cookie.toString());
    }
}
