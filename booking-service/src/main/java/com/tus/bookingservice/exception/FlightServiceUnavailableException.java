package com.tus.bookingservice.exception;

public class FlightServiceUnavailableException extends RuntimeException {

    public FlightServiceUnavailableException(String message) {
        super(message);
    }
}