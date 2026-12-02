package com.motupa.ticketing.service;

import java.time.Instant;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.motupa.ticketing.entity.Booking;
import com.motupa.ticketing.entity.BookingStatus;
import com.motupa.ticketing.entity.Event;
import com.motupa.ticketing.exception.BookingConflictException;
import com.motupa.ticketing.exception.EventNotFoundException;
import com.motupa.ticketing.repository.BookingRepository;
import com.motupa.ticketing.repository.EventRepository;
import com.motupa.ticketing.repository.UserRepository;
import com.motupa.ticketing.request.BookingRequest;
import com.motupa.ticketing.response.BookingResponse;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class BookingService {
    private final BookingRepository bookingRepository;
    private final EventRepository eventRepository;
    private final UserRepository userRepository;

    @Transactional
    public BookingResponse create(Long userId, BookingRequest request) {
        Event event = eventRepository.findByIdForUpdate(request.eventId())
                .orElseThrow(() -> new EventNotFoundException(request.eventId()));

        if (!event.getStartTime().isAfter(Instant.now())) {
            throw new BookingConflictException("This event has already started");
        }
        long booked = bookingRepository.sumQuantityByEventAndStatus(event.getId(), BookingStatus.CONFIRMED);
        if (booked + request.quantity() > event.getCapacity()) {
            throw new BookingConflictException("Not enough tickets left");
        }

        Booking booking = new Booking();
        booking.setEvent(event);
        booking.setUser(userRepository.getReferenceById(userId));
        booking.setQuantity(request.quantity());
        booking.setStatus(BookingStatus.CONFIRMED);
        return BookingResponse.from(bookingRepository.save(booking));
    }

    @Transactional(readOnly = true)
    public List<BookingResponse> findMine(Long userId) {
        return bookingRepository.findingByUserIdWithEvent(userId).stream().map(BookingResponse::from).toList();
    }

    @Transactional
    public void cancel(Long userId, Long bookingId) {
        Booking booking = bookingRepository.findById(bookingId).filter(b -> b.getUser().getId().equals(userId))
                .orElseThrow(() -> new com.motupa.ticketing.exception.BookingNotFoundException(bookingId));

        if (booking.getStatus() == BookingStatus.CANCELLED) {
            throw new BookingConflictException("Booking is already cancelled");
        }
        booking.setStatus(BookingStatus.CANCELLED);
    }
}
