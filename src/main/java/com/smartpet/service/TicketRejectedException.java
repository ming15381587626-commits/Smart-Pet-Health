package com.smartpet.service;

public class TicketRejectedException extends RuntimeException {
    public enum Reason {
        NOT_FOUND, INVALID_INPUT, INVALID_STATE, ARCHIVE_UNAVAILABLE
    }

    private final Reason reason;

    public TicketRejectedException(Reason reason, String message) {
        super(message);
        this.reason = reason;
    }

    public Reason reason() {
        return reason;
    }
}
