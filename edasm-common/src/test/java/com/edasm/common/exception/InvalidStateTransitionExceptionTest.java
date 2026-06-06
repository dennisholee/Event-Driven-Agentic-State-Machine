package com.edasm.common.exception;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class InvalidStateTransitionExceptionTest {

    @Test
    void shouldCreateExceptionWithAllFields() {
        InvalidStateTransitionException ex = new InvalidStateTransitionException(
                "session-1", "RECEIVED", "REASONING", 1, 1);

        assertEquals("session-1", ex.getSessionId());
        assertEquals("RECEIVED", ex.getCurrentState());
        assertEquals("REASONING", ex.getAttemptedTransition());
        assertEquals(1, ex.getExpectedVersion());
        assertEquals(1, ex.getActualVersion());
        assertTrue(ex.getMessage().contains("Invalid state transition"));
    }

    @Test
    void shouldCreateExceptionWithNullCurrentState() {
        InvalidStateTransitionException ex = new InvalidStateTransitionException(
                "session-2", null, "ROUTED", 0, 0);

        assertNull(ex.getCurrentState());
        assertTrue(ex.getMessage().contains("session-2"));
    }
}