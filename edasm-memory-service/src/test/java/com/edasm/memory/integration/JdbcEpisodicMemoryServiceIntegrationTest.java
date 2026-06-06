package com.edasm.memory.integration;

import com.edasm.memory.model.MemoryItem;
import com.edasm.memory.service.JdbcEpisodicMemoryService;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.springframework.jdbc.core.JdbcTemplate;

import javax.sql.DataSource;
import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;

import java.time.Instant;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Integration test for JdbcEpisodicMemoryService using Testcontainers PostgreSQL.
 * Per FR-010: persist episodic interaction history (append-only, session-queryable).
 */
@Testcontainers
@Tag("integration")
class JdbcEpisodicMemoryServiceIntegrationTest {

    @Container
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("pgvector/pgvector:pg16")
            .withDatabaseName("edasm_test")
            .withUsername("edasm")
            .withPassword("edasm");

    private JdbcEpisodicMemoryService service;
    private DataSource dataSource;

    @BeforeEach
    void setUp() {
        HikariConfig hikariConfig = new HikariConfig();
        hikariConfig.setJdbcUrl(postgres.getJdbcUrl());
        hikariConfig.setUsername(postgres.getUsername());
        hikariConfig.setPassword(postgres.getPassword());
        dataSource = new HikariDataSource(hikariConfig);

        // Run Flyway migrations to set up tables
        Flyway.configure()
                .dataSource(dataSource)
                .locations("classpath:db/migration")
                .load()
                .migrate();

        JdbcTemplate jdbcTemplate = new JdbcTemplate(dataSource);
        service = new JdbcEpisodicMemoryService(jdbcTemplate);

        // Clean table before each test
        jdbcTemplate.execute("DELETE FROM episodic_memory");
    }

    @Test
    void shouldAppendAndRetrieveRecords() {
        MemoryItem item = service.append("session-1", "user.message", "hello", Map.of());
        assertEquals("session-1", item.getSessionId());
        assertEquals(1L, item.getSequenceNumber());
        assertEquals("user.message", item.getEventType());
    }

    @Test
    void shouldAutoIncrementSequenceNumber() {
        service.append("session-1", "msg.1", "first", Map.of());
        service.append("session-1", "msg.2", "second", Map.of());
        MemoryItem third = service.append("session-1", "msg.3", "third", Map.of());
        assertEquals(3L, third.getSequenceNumber());
    }

    @Test
    void shouldPaginateResults() {
        for (int i = 1; i <= 10; i++) {
            service.append("session-1", "msg", "item-" + i, Map.of());
        }
        List<MemoryItem> page1 = service.getBySession("session-1", 1, 3);
        assertEquals(3, page1.size());
        assertEquals("item-1", page1.get(0).getContent());

        List<MemoryItem> page4 = service.getBySession("session-1", 4, 3);
        assertEquals(1, page4.size());
        assertEquals("item-10", page4.get(0).getContent());
    }

    @Test
    void shouldCountBySession() {
        service.append("session-1", "msg", "a", Map.of());
        service.append("session-1", "msg", "b", Map.of());
        assertEquals(2, service.countBySession("session-1"));
        assertEquals(0, service.countBySession("other"));
    }

    @Test
    void shouldQueryByTimeRange() {
        MemoryItem early = service.append("session-1", "msg", "early", Map.of());
        Instant mid = Instant.now();
        service.append("session-1", "msg", "middle", Map.of());
        Instant after = Instant.now().plusSeconds(1);

        List<MemoryItem> results = service.getBySessionAndTimeRange("session-1", mid, after);
        assertEquals(1, results.size());
        assertEquals("middle", results.get(0).getContent());
    }

    @Test
    void shouldStoreAndRetrieveMetadata() {
        MemoryItem item = service.append("session-1", "ticket.created",
                "Ticket #1234 opened", Map.of("priority", "high", "department", "support"));
        assertEquals("high", item.getMetadata().get("priority"));
        assertEquals("support", item.getMetadata().get("department"));

        // Retrieve and verify metadata persistence
        List<MemoryItem> items = service.getBySession("session-1", 1, 10);
        assertEquals(1, items.size());
        assertEquals("high", items.get(0).getMetadata().get("priority"));
    }
}