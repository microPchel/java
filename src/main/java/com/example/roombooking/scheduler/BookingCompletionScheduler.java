package com.example.roombooking.scheduler;

import com.example.roombooking.enums.BookingStatus;
import com.example.roombooking.repository.BookingRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import java.time.LocalDateTime;

@Slf4j @Component @RequiredArgsConstructor
public class BookingCompletionScheduler {
 private final BookingRepository bookings;
 @Scheduled(fixedDelayString = "${app.scheduler.complete-delay-ms:60000}")
 @Transactional
 public void completePastBookings(){ var list=bookings.findByEndTimeBeforeAndStatus(LocalDateTime.now(), BookingStatus.CONFIRMED); list.forEach(b->b.setStatus(BookingStatus.COMPLETED)); if(!list.isEmpty()) log.info("Completed {} past bookings", list.size()); }
}
