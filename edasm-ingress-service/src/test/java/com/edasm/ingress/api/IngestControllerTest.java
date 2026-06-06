package com.edasm.ingress.api;

import com.edasm.common.model.CanonicalEventEnvelope;
import com.edasm.ingress.model.IngestRequest;
import com.edasm.ingress.model.IngestResponse;
import com.edasm.ingress.service.EventPublisherService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.ResponseEntity;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class IngestControllerTest {

    private IngestController controller;
    private EventPublisherService eventPublisherService;
    private Clock clock;

    @BeforeEach
    void setUp() {
        eventPublisherService = mock(EventPublisherService.class);
        clock = Clock.fixed(Instant.parse("2026-06-01T12:00:00Z"), ZoneId.of("UTC"));
        controller = new IngestController(eventPublisherService, clock);
    }

    @Test
    void ingestAcceptsValidRequest() {
        IngestRequest request = new IngestRequest();
        request.setEventType("user.message.received");
        request.setSessionId("session-123");
        request.setTenantId("tenant-a");
        request.setPayload(Map.of("text", "hello"));
        request.setMetadata(Map.of("channel", "web"));

        when(eventPublisherService.publish(any(CanonicalEventEnvelope.class))).thenReturn("edasm.ingress.events");

        ResponseEntity<IngestResponse> response = controller.ingestEvent(request);

        assertNotNull(response);
        assertEquals(202, response.getStatusCodeValue());
        assertNotNull(response.getBody());
        assertNotNull(response.getBody().getEventId());
        assertEquals("session-123", response.getBody().getSessionId());
        assertEquals("ACCEPTED", response.getBody().getStatus());

        verify(eventPublisherService).publish(any(CanonicalEventEnvelope.class));
    }
}
