package com.edasm.common.exception;

/**
 * Exception thrown when an invalid state transition is attempted in the state machine.
 */
public class InvalidStateTransitionException extends RuntimeException {

    private final String sessionId;
    private final String currentState;
    private final String attemptedTransition;
    private final long expectedVersion;
    private final long actualVersion;

    public InvalidStateTransitionException(String sessionId,
                                           String currentState,
                                           String attemptedTransition,
                                           long expectedVersion,
                                           long actualVersion) {
        super(String.format(
                "Invalid state transition for session [%s]: current state='%s', "
                        + "attempted transition='%s', expectedVersion=%d, actualVersion=%d",
                sessionId, currentState, attemptedTransition, expectedVersion, actualVersion));
        this.sessionId = sessionId;
        this.currentState = currentState;
        this.attemptedTransition = attemptedTransition;
        this.expectedVersion = expectedVersion;
        this.actualVersion = actualVersion;
    }

    public String getSessionId() {
        return sessionId;
    }

    public String getCurrentState() {
        return currentState;
    }

    public String getAttemptedTransition() {
        return attemptedTransition;
    }

    public long getExpectedVersion() {
        return expectedVersion;
    }

    public long getActualVersion() {
        return actualVersion;
    }
}
