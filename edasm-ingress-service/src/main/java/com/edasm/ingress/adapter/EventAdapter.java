package com.edasm.ingress.adapter;

import com.edasm.common.model.CanonicalEventEnvelope;

import java.util.Map;

/**
 * Interface for external integration adapters.
 * Per FR-028: adapters normalize external events to canonical ingress format.
 * Implementations handle protocol-specific transforms, auth, and metadata mapping.
 */
public interface EventAdapter {

    /**
     * @return unique adapter identifier (e.g., "slack", "webhook")
     */
    String getAdapterId();

    /**
     * Transform an external payload into a canonical event envelope.
     *
     * @param source      the raw external payload
     * @param tenantId    the tenant context
     * @param metadata    additional routing metadata from the adapter context
     * @return fully populated CanonicalEventEnvelope
     */
    CanonicalEventEnvelope transform(Object source, String tenantId, Map<String, Object> metadata);

    /**
     * @return true if this adapter can handle the given source type
     */
    boolean supports(Object source);
}