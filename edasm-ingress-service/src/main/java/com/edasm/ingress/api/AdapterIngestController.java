package com.edasm.ingress.api;

import com.edasm.common.model.CanonicalEventEnvelope;
import com.edasm.ingress.adapter.AdapterRegistry;
import com.edasm.ingress.adapter.EventAdapter;
import com.edasm.ingress.model.IngestResponse;
import com.edasm.ingress.service.EventPublisherService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/**
 * REST controller for adapter-based event ingestion.
 * Per FR-028: external agent frameworks publish via adapters.
 * Accepts payloads via adapter ID or auto-detection.
 */
@RestController
@RequestMapping("/v1/adapter")
public class AdapterIngestController {

    private static final Logger log = LoggerFactory.getLogger(AdapterIngestController.class);

    private final AdapterRegistry adapterRegistry;
    private final EventPublisherService eventPublisherService;

    public AdapterIngestController(AdapterRegistry adapterRegistry,
                                   EventPublisherService eventPublisherService) {
        this.adapterRegistry = adapterRegistry;
        this.eventPublisherService = eventPublisherService;
    }

    /**
     * POST /v1/adapter/{adapterId}
     * Ingest an event using a specific adapter.
     */
    @PostMapping("/{adapterId}")
    public ResponseEntity<?> ingestViaAdapter(
            @PathVariable String adapterId,
            @RequestParam(defaultValue = "default") String tenantId,
            @RequestBody Object payload) {

        EventAdapter adapter = adapterRegistry.getById(adapterId);
        if (adapter == null) {
            return ResponseEntity.badRequest().body(Map.of(
                    "error", "ADAPTER_NOT_FOUND",
                    "message", "No adapter found for id: " + adapterId,
                    "available", adapterRegistry.getAvailableAdapterIds()
            ));
        }

        CanonicalEventEnvelope envelope = adapter.transform(payload, tenantId, Map.of());
        String topic = eventPublisherService.publish(envelope);

        IngestResponse response = new IngestResponse(
                envelope.getEventId(),
                envelope.getSessionId(),
                topic,
                "ACCEPTED"
        );

        log.info("Adapter ingest adapterId={} eventId={} sessionId={}", adapterId,
                envelope.getEventId(), envelope.getSessionId());
        return ResponseEntity.status(HttpStatus.ACCEPTED).body(response);
    }

    /**
     * POST /v1/adapter/auto
     * Auto-detect the appropriate adapter for the incoming payload.
     */
    @PostMapping("/auto")
    public ResponseEntity<?> ingestAutoDetect(
            @RequestParam(defaultValue = "default") String tenantId,
            @RequestBody Object payload) {

        EventAdapter adapter = adapterRegistry.findAdapter(payload);
        if (adapter == null) {
            return ResponseEntity.badRequest().body(Map.of(
                    "error", "NO_ADAPTER_FOUND",
                    "message", "No adapter supports the given payload type",
                    "available", adapterRegistry.getAvailableAdapterIds()
            ));
        }

        CanonicalEventEnvelope envelope = adapter.transform(payload, tenantId, Map.of());
        String topic = eventPublisherService.publish(envelope);

        IngestResponse response = new IngestResponse(
                envelope.getEventId(),
                envelope.getSessionId(),
                topic,
                "ACCEPTED"
        );

        log.info("Auto-adapter ingest adapterId={} eventId={} sessionId={}",
                adapter.getAdapterId(), envelope.getEventId(), envelope.getSessionId());
        return ResponseEntity.status(HttpStatus.ACCEPTED).body(response);
    }

    /**
     * GET /v1/adapter/adapters
     * List all registered adapters.
     */
    @GetMapping("/adapters")
    public ResponseEntity<List<String>> listAdapters() {
        return ResponseEntity.ok(adapterRegistry.getAvailableAdapterIds());
    }
}