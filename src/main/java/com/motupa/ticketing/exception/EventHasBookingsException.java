package com.motupa.ticketing.exception;

public class EventHasBookingsException extends RuntimeException {
    public EventHasBookingsException(Long id) {
        super("Event " + id + " has bookings and cannot be deleted");
    }
}
