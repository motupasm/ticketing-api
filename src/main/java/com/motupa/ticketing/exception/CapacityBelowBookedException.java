package com.motupa.ticketing.exception;

public class CapacityBelowBookedException extends RuntimeException {
    public CapacityBelowBookedException(long booked, int requested) {
        super("Capacity " + requested + " is below the " + booked + " tickets already booked");
    }
}
