package com.carrental.exception;

import com.carrental.domain.CarType;
import com.carrental.domain.RentalPeriod;

/** Thrown when every car of the requested type is booked at some moment of the period. */
public class NoAvailabilityException extends RuntimeException {

    public NoAvailabilityException(CarType carType, RentalPeriod period) {
        super("No " + carType + " available for " + period.start() + " - " + period.end());
    }
}
