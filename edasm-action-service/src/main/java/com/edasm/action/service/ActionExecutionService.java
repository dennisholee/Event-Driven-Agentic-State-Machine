package com.edasm.action.service;

import com.edasm.action.config.EdasmTopicsProperties;
import com.edasm.action.model.ActionCommand;
import com.edasm.action.model.ActionResult;
import com.edasm.action.workflow.ActionExecutionWorkflow;
import com.edasm.common.model.CanonicalEventEnvelope;
import io.temporal.client.WorkflowClient;
import io.temporal.client.WorkflowOptions;
import io.temporal.worker.WorkerFactory;
import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Temporal-backed action execution service.
 * Per FR-018: Execute tool actions through durable workflows.
 * Per FR-019: Support retries, timeout policies, and compensation paths.
 * Per FR-020: Side-effecting activities are idempotent and auditable.
 */
@Service
public class ActionExecutionService {

    private static final Logger log = LoggerFactory.getLogger(ActionExecutionService.class);

    private final WorkflowClient workflowClient;
    private final WorkerFactory workerFactory;
    private final KafkaTemplate<String, Object> kafkaTemplate;
    private final EdasmTopicsProperties topicsProperties;

    private final ConcurrentHashMap<String, CompletableFuture<ActionResult>> pendingResults = new ConcurrentHashMap<>();

    public ActionExecutionService(WorkflowClient workflowClient,
                                  WorkerFactory workerFactory,
                                  KafkaTemplate<String, Object> kafkaTemplate,
                                  EdasmTopicsProperties topicsProperties) {
        this.workflowClient = workflowClient;
        this.workerFactory = workerFactory;
        this.kafkaTemplate = kafkaTemplate;
        this.topicsProperties = topicsProperties;
    }

    @PostConstruct
    public void start() {
        workerFactory.start();
        log.info("Action execution worker started");
    }

    @PreDestroy
    public void stop() {
        workerFactory.shutdown();
        log.info("Action execution worker stopped");
    }

    /**
     * Execute an action command via Temporal workflow.
     * Returns a CompletableFuture that completes with the workflow result.
     */
    public CompletableFuture<ActionResult> executeAction(ActionCommand command) {
        log.info("Starting Temporal workflow for actionId={} type={}", command.getActionId(), command.getActionType());

        WorkflowOptions options = WorkflowOptions.newBuilder()
                .setTaskQueue("edasm-action-tasks")
                .setWorkflowId("action-" + command.getActionId())
                .build();

        ActionExecutionWorkflow workflow = workflowClient.newWorkflowStub(
                ActionExecutionWorkflow.class, options);

        CompletableFuture<ActionResult> future = CompletableFuture.supplyAsync(() -> {
            ActionResult result = workflow.executeAction(command);
            emitObservationEvent(result);
            return result;
        });

        pendingResults.put(command.getActionId(), future);
        return future;
    }

    /**
     * Get the result of a previously submitted action.
     */
    public ActionResult getActionResult(String actionId) {
        CompletableFuture<ActionResult> future = pendingResults.get(actionId);
        if (future == null) {
            return new ActionResult(actionId, "unknown", "", "",
                    "NOT_FOUND", "No action found with id: " + actionId);
        }
        if (future.isDone()) {
            try {
                return future.get();
            } catch (Exception e) {
                return new ActionResult(actionId, "unknown", "", "",
                        "FAILED", "Failed to get result: " + e.getMessage());
            }
        }
        return new ActionResult(actionId, "unknown", "", "",
                "PENDING", "Action is still being processed");
    }

    private void emitObservationEvent(ActionResult result) {
        try {
            CanonicalEventEnvelope observation = CanonicalEventEnvelope.builder()
                    .eventId(UUID.randomUUID().toString())
                    .eventType("action." + result.getStatus().toLowerCase())
                    .sessionId(result.getSessionId())
                    .tenantId("")
                    .correlationId(result.getCorrelationId())
                    .causationId(result.getActionId())
                    .occurredAt(Instant.now())
                    .schemaVersion("1.0")
                    .payload(Map.of(
                            "actionId", result.getActionId(),
                            "actionType", result.getActionType(),
                            "status", result.getStatus(),
                            "message", result.getMessage(),
                            "compensated", result.isCompensated(),
                            "retryCount", result.getRetryCount()
                    ))
                    .build();

            kafkaTemplate.send(topicsProperties.getActionObservationsTopic(),
                            result.getSessionId(), observation)
                    .whenComplete((sendResult, ex) -> {
                        if (ex != null) {
                            log.error("Failed to emit observation for actionId={}: {}",
                                    result.getActionId(), ex.getMessage());
                        } else {
                            log.debug("Emitted observation for actionId={} status={}",
                                    result.getActionId(), result.getStatus());
                        }
                    });
        } catch (Exception e) {
            log.error("Failed to emit observation event: {}", e.getMessage());
        }
    }
}