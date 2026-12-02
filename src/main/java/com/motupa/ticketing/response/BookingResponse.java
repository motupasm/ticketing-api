package com.motupa.ticketing.response;

import java.time.Instant;

import com.motupa.ticketing.entity.Booking;
import com.motupa.ticketing.entity.BookingStatus;

public record BookingResponse(
        Long id,
        Long eventId,
        String eventTitle,
        int quantity,
        BookingStatus status,
        Instant createdAt) {
    public static BookingResponse from(Booking b) {
        return new BookingResponse(b.getId(), b.getEvent().getId(), b.getEvent().getTitle(), b.getQuantity(),
                b.getStatus(), b.getCreatedAt());
    }
}
