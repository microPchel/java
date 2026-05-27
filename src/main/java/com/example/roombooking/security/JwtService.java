package com.example.roombooking.security;

import io.jsonwebtoken.*;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import java.nio.charset.StandardCharsets;
import java.util.*;
import javax.crypto.SecretKey;

@Service
public class JwtService {

 @Value("${app.jwt.secret}")
 String secret;

 @Value("${app.jwt.expiration-minutes}")
 long exp;

 private SecretKey key() {
  return Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
 }

 public String generate(String email, String role) {
  Date now = new Date();
  return Jwts.builder()
          .subject(email)
          .claim("role", role)
          .issuedAt(now)
          .expiration(new Date(now.getTime() + exp * 60000))
          .signWith(key())
          .compact();
 }

 public String email(String token) {
  return Jwts.parser()
          .verifyWith(key())
          .build()
          .parseSignedClaims(token)
          .getPayload()
          .getSubject();
 }

 public String role(String token) {
  return String.valueOf(Jwts.parser()
          .verifyWith(key())
          .build()
          .parseSignedClaims(token)
          .getPayload()
          .get("role"));
 }
}