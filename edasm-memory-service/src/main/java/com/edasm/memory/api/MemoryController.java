package com.edasm.memory.api;

import com.edasm.memory.config.MemoryConfig;
import com.edasm.memory.model.MemoryItem;
import com.edasm.memory.model.MemorySearchRequest;
import com.edasm.memory.model.MemorySearchResult;
import com.edasm.memory.service.EpisodicMemoryService;
import com.edasm.memory.service.SemanticMemoryService;
import com.edasm.memory.service.WorkingMemoryService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/v1/memory")
public class MemoryController {

    private final WorkingMemoryService workingMemoryService;
    private final EpisodicMemoryService episodicMemoryService;
    private final SemanticMemoryService semanticMemoryService;
    private final MemoryConfig memoryConfig;

    public MemoryController(WorkingMemoryService workingMemoryService,
                            EpisodicMemoryService episodicMemoryService,
                            SemanticMemoryService semanticMemoryService,
                            MemoryConfig memoryConfig) {
        this.workingMemoryService = workingMemoryService;
        this.episodicMemoryService = episodicMemoryService;
        this.semanticMemoryService = semanticMemoryService;
        this.memoryConfig = memoryConfig;
    }

    // === Working Memory ===

    @PostMapping("/working/{sessionId}")
    public ResponseEntity<MemoryItem> storeWorking(@PathVariable String sessionId,
                                                    @RequestBody Map<String, Object> body) {
        String content = (String) body.getOrDefault("content", "");
        @SuppressWarnings("unchecked")
        Map<String, Object> metadata = (Map<String, Object>) body.getOrDefault("metadata", Map.of());
        MemoryItem item = workingMemoryService.store(sessionId, content, metadata,
                memoryConfig.getWorkingMemoryDefaultTtl());
        return ResponseEntity.status(HttpStatus.CREATED).body(item);
    }

    @GetMapping("/working/{sessionId}")
    public ResponseEntity<List<MemoryItem>> listWorking(@PathVariable String sessionId) {
        return ResponseEntity.ok(workingMemoryService.listBySession(sessionId));
    }

    @DeleteMapping("/working/{sessionId}/{itemId}")
    public ResponseEntity<Void> deleteWorking(@PathVariable String sessionId,
                                               @PathVariable String itemId) {
        boolean deleted = workingMemoryService.delete(sessionId, itemId);
        return deleted ? ResponseEntity.noContent().build() : ResponseEntity.notFound().build();
    }

    // === Episodic Memory ===

    @PostMapping("/episodic/{sessionId}")
    public ResponseEntity<MemoryItem> appendEpisodic(@PathVariable String sessionId,
                                                      @RequestBody Map<String, Object> body) {
        String eventType = (String) body.getOrDefault("eventType", "unknown");
        String content = (String) body.getOrDefault("content", "");
        @SuppressWarnings("unchecked")
        Map<String, Object> metadata = (Map<String, Object>) body.getOrDefault("metadata", Map.of());
        MemoryItem item = episodicMemoryService.append(sessionId, eventType, content, metadata);
        return ResponseEntity.status(HttpStatus.CREATED).body(item);
    }

    @GetMapping("/episodic/{sessionId}")
    public ResponseEntity<List<MemoryItem>> getEpisodic(@PathVariable String sessionId,
                                                         @RequestParam(defaultValue = "1") int page,
                                                         @RequestParam(defaultValue = "20") int size) {
        return ResponseEntity.ok(episodicMemoryService.getBySession(sessionId, page, size));
    }

    // === Semantic Memory ===

    @PostMapping("/semantic/search")
    public ResponseEntity<MemorySearchResult> searchSemantic(@RequestBody MemorySearchRequest request) {
        String query = request.getQuery();
        String sessionId = request.getSessionId();
        int topK = request.getTopK() > 0 ? request.getTopK() : memoryConfig.getSemanticDefaultTopK();
        MemorySearchResult result = semanticMemoryService.search(query, sessionId, topK,
                request.getMetadataFilters());
        return ResponseEntity.ok(result);
    }

    @PostMapping("/semantic/index/{sessionId}")
    public ResponseEntity<MemoryItem> indexSemantic(@PathVariable String sessionId,
                                                     @RequestBody Map<String, Object> body) {
        String content = (String) body.getOrDefault("content", "");
        @SuppressWarnings("unchecked")
        Map<String, Object> metadata = (Map<String, Object>) body.getOrDefault("metadata", Map.of());
        MemoryItem item = semanticMemoryService.index(sessionId, content, metadata);
        return ResponseEntity.status(HttpStatus.CREATED).body(item);
    }
}