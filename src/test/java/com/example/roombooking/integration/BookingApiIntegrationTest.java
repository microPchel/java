package com.example.roombooking.integration;

import com.example.roombooking.enums.BookingStatus;
import com.example.roombooking.repository.BookingRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Testcontainers
class BookingApiIntegrationTest {
    @Container
    static PostgreSQLContainer<?> pg = new PostgreSQLContainer<>("postgres:16-alpine");

    @DynamicPropertySource
    static void props(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", pg::getJdbcUrl);
        registry.add("spring.datasource.username", pg::getUsername);
        registry.add("spring.datasource.password", pg::getPassword);
    }

    @Autowired TestRestTemplate rest;
    @Autowired BookingRepository bookings;

    @Test
    void createRoomReturnsCreated() {
        HttpHeaders headers = authHeaders("admin@example.com", "password");
        String body = """
                {"name":"IT-900","description":"Integration test room","capacity":12,"location":"Test building","status":"AVAILABLE"}
                """;

        ResponseEntity<String> response = rest.exchange("/api/v1/rooms", HttpMethod.POST, json(headers, body), String.class);

        assertEquals(HttpStatus.CREATED, response.getStatusCode());
        assertTrue(response.getBody().contains("IT-900"));
    }

    @Test
    void invalidRoomPayloadReturnsBadRequest() {
        HttpHeaders headers = authHeaders("admin@example.com", "password");
        String body = """
                {"name":"","capacity":0,"location":"","status":"AVAILABLE"}
                """;

        ResponseEntity<String> response = rest.exchange("/api/v1/rooms", HttpMethod.POST, json(headers, body), String.class);

        assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
    }

    @Test
    void concurrentBookingRequestsReturnOneCreatedAndOneConflict() throws Exception {
        HttpHeaders headers = authHeaders("user@example.com", "password");
        var start = LocalDateTime.now().plusDays(20).withNano(0);
        var end = start.plusHours(1);
        String body = """
                {"roomId":1,"userId":2,"startTime":"%s","endTime":"%s","comment":"race via API"}
                """.formatted(start, end);

        var gate = new CountDownLatch(1);
        var executor = Executors.newFixedThreadPool(2);
        Callable<Integer> task = () -> {
            gate.await();
            return rest.exchange("/api/v1/bookings", HttpMethod.POST, json(headers, body), String.class).getStatusCode().value();
        };

        var first = executor.submit(task);
        var second = executor.submit(task);
        gate.countDown();

        List<Integer> statuses = List.of(first.get(), second.get());
        executor.shutdown();

        assertTrue(statuses.contains(HttpStatus.CREATED.value()));
        assertTrue(statuses.contains(HttpStatus.CONFLICT.value()));
        assertEquals(1, bookings.countActiveOverlapping(1L, start, end, List.of(BookingStatus.PENDING, BookingStatus.CONFIRMED)));
    }

    private HttpHeaders authHeaders(String email, String password) {
        HttpHeaders loginHeaders = new HttpHeaders();
        loginHeaders.setContentType(MediaType.APPLICATION_JSON);
        String loginBody = """
                {"email":"%s","password":"%s"}
                """.formatted(email, password);
        ResponseEntity<Map> response = rest.postForEntity("/api/v1/auth/login", new HttpEntity<>(loginBody, loginHeaders), Map.class);
        assertEquals(HttpStatus.OK, response.getStatusCode());
        String token = String.valueOf(response.getBody().get("token"));

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        headers.setBearerAuth(token);
        return headers;
    }

    private HttpEntity<String> json(HttpHeaders headers, String body) {
        return new HttpEntity<>(body, headers);
    }
}
