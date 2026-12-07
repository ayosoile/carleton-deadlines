package com.carletondeadlines.backend.controller;

import java.time.Duration;
import java.time.Instant;
import java.util.Map;

import com.carletondeadlines.backend.dto.LoginRequest;
import com.carletondeadlines.backend.dto.RegisterRequest;
import com.carletondeadlines.backend.model.User;
import com.carletondeadlines.backend.repository.UserRepository;

import jakarta.validation.Valid;

import org.springframework.http.ResponseEntity;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.dao.DuplicateKeyException;

@RestController
public class AuthController {
    private final UserRepository userRepository;
    private final BCryptPasswordEncoder passwordEncoder = new BCryptPasswordEncoder();
    private final JwtEncoder jwtEncoder;

    public AuthController(UserRepository userRepository, JwtEncoder jwtEncoder) {
        this.userRepository = userRepository;
        this.jwtEncoder = jwtEncoder;
    }

    @PostMapping("/login")
    public ResponseEntity<Map<String, String>> login(@RequestBody LoginRequest request) {
        var user = userRepository.findByUsername(request.username());

        if (user.isEmpty() || request.password() == null
                || !passwordEncoder.matches(request.password(), user.get().password())) {
            return ResponseEntity.badRequest()
                    .body(Map.of("message", "Invalid credentials"));
        }

        var account = user.get();
        return ResponseEntity.ok(Map.of("token", issueToken(account)));
    }

    @PostMapping("/register")
    public ResponseEntity<Map<String, String>> register(
            @Valid @RequestBody RegisterRequest request) {
        if (userRepository.findByUsername(request.username()).isPresent()) {
            return ResponseEntity.badRequest()
                    .body(Map.of("message", "User already exists"));
        }

        var passwordHash = passwordEncoder.encode(request.password());
        var account = new User(null, request.username(), passwordHash);

        try {
            var saved = userRepository.insert(account);
            return ResponseEntity.ok(Map.of("token", issueToken(saved)));
        } catch (DuplicateKeyException exception) {
            return ResponseEntity.badRequest()
                    .body(Map.of("message", "User already exists"));
        }
    }

    private String issueToken(User account) {
        Instant now = Instant.now();
        var claims = JwtClaimsSet.builder()
                .issuedAt(now)
                .expiresAt(now.plus(Duration.ofDays(1)))
                .claim("userId", account.id().toHexString())
                .claim("username", account.username())
                .build();

        var header = JwsHeader.with(MacAlgorithm.HS256).build();
        return jwtEncoder.encode(JwtEncoderParameters.from(header, claims))
                .getTokenValue();
    }
}
