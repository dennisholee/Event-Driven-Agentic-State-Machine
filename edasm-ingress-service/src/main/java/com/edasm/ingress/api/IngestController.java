package com.edasm.ingress.api;

import com.edasm.common.model.CanonicalEventEnvelope;
import com.edasm.ingress.model.IngestRequest;
import com.edasm.ingress.model.IngestResponse;
import com.edasm.ingress.service.EventPublisherService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.Clock;
import java.time.Instant;
import java.util.UUID;

@RestController
@RequestMapping("/v1")
public class IngestController {

    private final EventPublisherService eventPublisherService;
    private final Clock clock;

    public IngestController(EventPublisherService eventPublisherService, Clock clock) {
        this.eventPublisherService = eventPublisherService;
        this.clock = clock;
    }

    @PostMapping("/events")
    public ResponseEntity<IngestResponse> ingestEvent(@Valid @RequestBody IngestRequest request) {
        String eventId = UUID.randomUUID().toString();
        Instant now = clock.instant();

        CanonicalEventEnvelope envelope = CanonicalEventEnvelope.builder()
                .eventId(eventId)
                .eventType(request.getEventType())
                .sessionId(request.getSessionId())
                .tenantId(request.getTenantId())
                .occurredAt(now)
                .payload(request.getPayload())
                .metadata(request.getMetadata())
                .build();

        String topic = eventPublisherService.publish(envelope);

        IngestResponse response = new IngestResponse(
                eventId,
                request.getSessionId(),
                topic,
                "ACCEPTED"
        );

        return ResponseEntity.status(HttpStatus.ACCEPTED).body(response);
    }
}
