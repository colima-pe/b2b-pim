package com.colima.pim.exception;

public class ReservationRejectedException extends RuntimeException {

    public enum Reason {
        INSUFFICIENT_STOCK, BELOW_MIN_QUANTITY, PRODUCT_UNAVAILABLE, INVALID_STATE
    }

    private final Reason reason;

    public ReservationRejectedException(Reason reason) {
        super("Reservation rejected: " + reason);
        this.reason = reason;
    }

    public Reason reason() {
        return reason;
    }
}
