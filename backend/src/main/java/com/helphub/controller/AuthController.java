package com.helphub.controller;

import com.helphub.model.AppUser;
import com.helphub.repository.AppUserRepository;
import com.helphub.security.JwtService;
import com.helphub.validation.InputRules;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.ResponseEntity;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/auth")
@CrossOrigin(origins = "http://localhost:5173")
public class AuthController {
    private final AppUserRepository repo;
    private final PasswordEncoder encoder;
    private final JwtService jwt;

    public AuthController(AppUserRepository repo, PasswordEncoder encoder, JwtService jwt) {
        this.repo = repo;
        this.encoder = encoder;
        this.jwt = jwt;
    }

    @PostMapping("/register")
    public ResponseEntity<?> register(@RequestBody Map<String, String> body) {
        if (body == null) return error(400, "Account details are required.");
        final String name;
        final String email;
        final String role;
        String password = body.get("password");
        try {
            name = InputRules.required(body.get("fullName"), "Full name", 255);
            email = InputRules.email(body.get("email"));
            role = InputRules.publicRole(body.get("role"));
        } catch (IllegalArgumentException invalid) {
            return error(400, invalid.getMessage());
        }
        if (!InputRules.validPassword(password)) {
            return error(400, "Enter a password of at least 8 characters and at most 72 UTF-8 bytes.");
        }
        if (repo.existsByEmail(email)) return error(409, "Email already registered.");
        AppUser account = new AppUser();
        account.setFullName(name);
        account.setEmail(email);
        account.setPassword(encoder.encode(password));
        account.setRole(role);
        try {
            repo.save(account);
        } catch (DataIntegrityViolationException duplicate) {
            return error(409, "Email already registered.");
        }
        return ResponseEntity.ok(result(account));
    }

    @PostMapping("/login")
    public ResponseEntity<?> login(@RequestBody Map<String, String> body) {
        if (body == null) return error(401, "Invalid email or password.");
        String password = body.get("password");
        final String email;
        try {
            email = InputRules.email(body.get("email"));
        } catch (IllegalArgumentException invalid) {
            return error(401, "Invalid email or password.");
        }
        if (!InputRules.validLoginPassword(password)) return error(401, "Invalid email or password.");
        AppUser account = repo.findByEmail(email).orElse(null);
        if (account == null || !encoder.matches(password, account.getPassword())) {
            return error(401, "Invalid email or password.");
        }
        return ResponseEntity.ok(result(account));
    }

    private ResponseEntity<Map<String, String>> error(int status, String message) {
        return ResponseEntity.status(status).body(Map.of("message", message));
    }

    private Map<String, Object> result(AppUser account) {
        return Map.of("token", jwt.create(account.getEmail(), account.getRole()),
                "fullName", account.getFullName(), "email", account.getEmail(), "role", account.getRole());
    }
}
