package com.example.roombooking.exception;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.*;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.*;
import org.springframework.dao.DataIntegrityViolationException;
import java.time.Instant;
import java.util.*;

@RestControllerAdvice
public class GlobalExceptionHandler {

 @ExceptionHandler(MethodArgumentNotValidException.class)
 ResponseEntity<ErrorResponse> validation(MethodArgumentNotValidException e, HttpServletRequest r) {
  Map<String, String> d = new LinkedHashMap<>();
  e.getBindingResult().getFieldErrors().forEach(x -> d.put(x.getField(), x.getDefaultMessage()));
  return build(400, "Validation error", "Invalid request", r, d);
 }

 @ExceptionHandler(NotFoundException.class)
 ResponseEntity<ErrorResponse> nf(NotFoundException e, HttpServletRequest r) {
  return build(404, "Not found", e.getMessage(), r, null);
 }

 @ExceptionHandler({ConflictException.class, DataIntegrityViolationException.class})
 ResponseEntity<ErrorResponse> cf(Exception e, HttpServletRequest r) {
  return build(409, "Conflict", e.getMessage(), r, null);
 }

 @ExceptionHandler(Exception.class)
 ResponseEntity<ErrorResponse> un(Exception e, HttpServletRequest r) {
  return build(500, "Internal error", "Unexpected server error", r, null);
 }

 private ResponseEntity<ErrorResponse> build(int s, String err, String msg, HttpServletRequest r, Map<String, String> d) {
  return ResponseEntity.status(s).body(new ErrorResponse(Instant.now(), s, err, msg, r.getRequestURI(), d));
 }
}