package com.carrental.exception;

/** Thrown when a booking request breaks a business rule (see {@code com.carrental.policy}). */
public class BookingRuleViolationException extends RuntimeException {

    public BookingRuleViolationException(String message) {
        super(message);
    }
}
