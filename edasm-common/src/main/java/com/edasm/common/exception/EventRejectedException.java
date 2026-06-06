package com.edasm.common.exception;

public class EventRejectedException extends RuntimeException {
    private final String reason;
    private final String errorCode;
    public EventRejectedException(String reason, String errorCode) {
        super("Event rejected: [" + errorCode + "] " + reason);
        this.reason = reason;
        this.errorCode = errorCode;
    }
    public String getReason() { return reason; }
    public String getErrorCode() { return errorCode; }
}