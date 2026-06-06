package com.edasm.common.exception;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class EventRejectedExceptionTest {

    @Test
    void shouldCreateExceptionWithReasonAndCode() {
        EventRejectedException ex = new EventRejectedException("Missing required metadata", "INVALID_EVENT");

        assertEquals("Missing required metadata", ex.getReason());
        assertEquals("INVALID_EVENT", ex.getErrorCode());
        assertTrue(ex.getMessage().contains("INVALID_EVENT"));
    }
}