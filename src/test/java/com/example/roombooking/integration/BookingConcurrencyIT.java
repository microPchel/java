package com.example.roombooking.integration;

import com.example.roombooking.dto.CreateBookingRequest;
import com.example.roombooking.enums.BookingStatus;
import com.example.roombooking.repository.BookingRepository;
import com.example.roombooking.service.BookingService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.time.LocalDateTime;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;

import static org.junit.jupiter.api.Assertions.assertEquals;

@SpringBootTest
@Testcontainers
class BookingConcurrencyIT {
    @Container
    static PostgreSQLContainer<?> pg = new PostgreSQLContainer<>("postgres:16-alpine");

    @DynamicPropertySource
    static void props(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", pg::getJdbcUrl);
        registry.add("spring.datasource.username", pg::getUsername);
        registry.add("spring.datasource.password", pg::getPassword);
    }

    @Autowired BookingService service;
    @Autowired BookingRepository bookings;

    @Test
    void concurrentBookingOnlyOneSucceedsAndOnlyOneActiveBookingRemains() throws Exception {
        var start = LocalDateTime.now().plusDays(10).withNano(0);
        var end = start.plusHours(1);
        var gate = new CountDownLatch(1);
        var executor = Executors.newFixedThreadPool(2);

        Callable<Boolean> task = () -> {
            gate.await();
            try {
                service.createBooking(new CreateBookingRequest(1L, 2L, start, end, "race"));
                return true;
            } catch (Exception ex) {
                return false;
            }
        };

        var first = executor.submit(task);
        var second = executor.submit(task);
        gate.countDown();

        int success = (first.get() ? 1 : 0) + (second.get() ? 1 : 0);
        executor.shutdown();

        assertEquals(1, success);
        assertEquals(1, bookings.countActiveOverlapping(1L, start, end, List.of(BookingStatus.PENDING, BookingStatus.CONFIRMED)));
    }
}
