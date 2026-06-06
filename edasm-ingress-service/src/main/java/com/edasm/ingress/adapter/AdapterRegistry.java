package com.edasm.ingress.adapter;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Registry of all available event adapters.
 * Auto-discovers adapters via Spring injection and provides lookup by adapter ID or by source type.
 * Per FR-028: adapter management for external agent frameworks.
 */
@Service
public class AdapterRegistry {

    private static final Logger log = LoggerFactory.getLogger(AdapterRegistry.class);

    private final Map<String, EventAdapter> adaptersById = new ConcurrentHashMap<>();
    private final List<EventAdapter> adapterList;

    public AdapterRegistry(List<EventAdapter> adapterList) {
        this.adapterList = adapterList;
        for (EventAdapter adapter : adapterList) {
            adaptersById.put(adapter.getAdapterId(), adapter);
            log.info("Registered event adapter: {}", adapter.getAdapterId());
        }
    }

    /**
     * Find an adapter by its unique identifier.
     */
    public EventAdapter getById(String adapterId) {
        return adaptersById.get(adapterId);
    }

    /**
     * Find the first adapter that supports the given source object.
     */
    public EventAdapter findAdapter(Object source) {
        return adapterList.stream()
                .filter(adapter -> adapter.supports(source))
                .findFirst()
                .orElse(null);
    }

    /**
     * @return list of all registered adapter IDs
     */
    public List<String> getAvailableAdapterIds() {
        return adapterList.stream()
                .map(EventAdapter::getAdapterId)
                .toList();
    }
}