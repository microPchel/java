package com.example.roombooking.event;

import lombok.extern.slf4j.Slf4j;
import org.springframework.context.event.EventListener;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;

@Slf4j
@Component
public class BookingEventListener {
    @Async
    @EventListener
    public void created(BookingCreatedEvent e) {
        log.info("Async notification for created booking {} user {}", e.bookingId(), e.userId());
    }

    @EventListener
    public void cancelled(BookingCancelledEvent e) {
        log.info("Booking cancelled event: {}", e.bookingId());
    }
}