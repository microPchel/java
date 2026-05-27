package com.example.roombooking.service;

import com.example.roombooking.dto.*;
import com.example.roombooking.security.JwtService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.*;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class AuthService {

    private final AuthenticationManager auth;
    private final JwtService jwt;

    public AuthResponse login(AuthRequest r) {
        var a = auth.authenticate(new UsernamePasswordAuthenticationToken(r.email(), r.password()));
        String role = a.getAuthorities().iterator().next().getAuthority().replace("ROLE_", "");
        return new AuthResponse(jwt.generate(r.email(), role));
    }
}