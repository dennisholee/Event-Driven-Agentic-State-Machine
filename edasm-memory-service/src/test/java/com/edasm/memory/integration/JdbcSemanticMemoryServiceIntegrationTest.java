package com.edasm.memory.integration;

import com.edasm.memory.model.MemoryItem;
import com.edasm.memory.model.MemorySearchResult;
import com.edasm.memory.service.JdbcSemanticMemoryService;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.springframework.jdbc.core.JdbcTemplate;

import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Integration test for JdbcSemanticMemoryService using Testcontainers PostgreSQL + pgvector.
 * Per FR-011: maintain semantic memory for long-term retrieval via vector search.
 */
@Testcontainers
@Tag("integration")
class JdbcSemanticMemoryServiceIntegrationTest {

    @Container
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("pgvector/pgvector:pg16")
            .withDatabaseName("edasm_test")
            .withUsername("edasm")
            .withPassword("edasm");

    private JdbcSemanticMemoryService service;
    private JdbcTemplate jdbcTemplate;

    @BeforeEach
    void setUp() {
        HikariConfig hikariConfig = new HikariConfig();
        hikariConfig.setJdbcUrl(postgres.getJdbcUrl());
        hikariConfig.setUsername(postgres.getUsername());
        hikariConfig.setPassword(postgres.getPassword());
        var dataSource = new HikariDataSource(hikariConfig);

        // Run Flyway migrations to set up tables
        Flyway.configure()
                .dataSource(dataSource)
                .locations("classpath:db/migration")
                .load()
                .migrate();

        jdbcTemplate = new JdbcTemplate(dataSource);
        service = new JdbcSemanticMemoryService(jdbcTemplate);

        // Clean table before each test
        jdbcTemplate.execute("DELETE FROM semantic_memory");
    }

    @Test
    void shouldIndexAndRetrieveItems() {
        service.index("session-1", "customer complaint about order", Map.of("type", "complaint"));
        service.index("session-1", "order status update request", Map.of("type", "inquiry"));
        service.index("session-1", "product return request", Map.of("type", "return"));

        MemorySearchResult result = service.search("order problem", "session-1", 5, null);
        assertEquals(3, result.getTotalCount());
        assertTrue(result.getItems().size() <= 3);
    }

    @Test
    void shouldFilterByMetadata() {
        service.index("session-1", "refund request", Map.of("type", "refund", "priority", "high"));
        service.index("session-1", "general question", Map.of("type", "inquiry", "priority", "low"));

        MemorySearchResult result = service.search("question", "session-1", 5,
                Map.of("priority", "low"));
        assertEquals(1, result.getItems().size());
    }

    @Test
    void shouldSearchByMetadataOnly() {
        service.index("session-1", "item a", Map.of("dept", "sales"));
        service.index("session-1", "item b", Map.of("dept", "support"));

        List<MemoryItem> results = service.searchByMetadata("session-1",
                Map.of("dept", "support"));
        assertEquals(1, results.size());
        assertEquals("item b", results.get(0).getContent());
    }

    @Test
    void shouldReturnEmptyForNoMatch() {
        MemorySearchResult result = service.search("nothing", "session-1", 5, null);
        assertEquals(0, result.getItems().size());
    }

    @Test
    void shouldStoreAndRetrieveMetadata() {
        service.index("session-1", "urgent billing issue", Map.of("type", "billing", "priority", "critical"));

        List<MemoryItem> results = service.searchByMetadata("session-1",
                Map.of("type", "billing", "priority", "critical"));
        assertEquals(1, results.size());
        assertEquals("urgent billing issue", results.get(0).getContent());
    }

    @Test
    void shouldScopeBySessionId() {
        service.index("session-1", "session 1 data", Map.of());
        service.index("session-2", "session 2 data", Map.of());

        MemorySearchResult result = service.search("data", "session-1", 10, null);
        assertEquals(1, result.getItems().size());
    }
}