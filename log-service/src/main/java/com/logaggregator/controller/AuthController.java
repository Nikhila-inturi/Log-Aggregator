package com.logaggregator.controller;

import com.logaggregator.config.JwtService;
import lombok.*;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.*;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthenticationManager authManager;
    private final UserDetailsService userDetailsService;
    private final JwtService jwtService;

    @PostMapping("/login")
    public ResponseEntity<?> login(@RequestBody LoginRequest request) {
        authManager.authenticate(new UsernamePasswordAuthenticationToken(request.username(), request.password()));
        var userDetails = userDetailsService.loadUserByUsername(request.username());
        String token = jwtService.generateToken(request.username());
        return ResponseEntity.ok(new LoginResponse(token, request.username(), jwtService.getExpiration()));
    }

    record LoginRequest(String username, String password) {}
    record LoginResponse(String token, String username, long expiresIn) {}
}
