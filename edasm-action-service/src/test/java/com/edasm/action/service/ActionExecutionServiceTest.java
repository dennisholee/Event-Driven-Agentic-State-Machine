package com.edasm.action.service;

import com.edasm.action.config.EdasmTopicsProperties;
import com.edasm.action.model.ActionCommand;
import com.edasm.action.model.ActionResult;
import com.edasm.action.workflow.ActionActivitiesImpl;
import com.edasm.action.workflow.ActionExecutionWorkflowImpl;
import io.temporal.client.WorkflowClient;
import io.temporal.testing.TestWorkflowEnvironment;
import io.temporal.worker.Worker;
import io.temporal.worker.WorkerFactory;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.kafka.core.KafkaTemplate;

import java.util.UUID;
import java.util.concurrent.CompletableFuture;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class ActionExecutionServiceTest {

    @Mock
    private KafkaTemplate<String, Object> kafkaTemplate;

    private EdasmTopicsProperties topicsProperties;
    private ActionExecutionService actionExecutionService;
    private TestWorkflowEnvironment testEnv;

    @BeforeEach
    void setUp() {
        topicsProperties = new EdasmTopicsProperties();
        topicsProperties.setActionCommandsTopic("edasm.actions.commands");
        topicsProperties.setActionObservationsTopic("edasm.actions.observations");
        topicsProperties.setDlqTopic("edasm.dlq");

        // Set up test Temporal environment
        testEnv = TestWorkflowEnvironment.newInstance();

        Worker worker = testEnv.newWorker("edasm-action-tasks");
        worker.registerWorkflowImplementationTypes(ActionExecutionWorkflowImpl.class);
        worker.registerActivitiesImplementations(new ActionActivitiesImpl());
        testEnv.start();

        WorkflowClient workflowClient = testEnv.getWorkflowClient();
        WorkerFactory workerFactory = testEnv.getWorkerFactory();

        when(kafkaTemplate.send(anyString(), anyString(), any()))
                .thenReturn(CompletableFuture.completedFuture(null));

        actionExecutionService = new ActionExecutionService(
                workflowClient, workerFactory, kafkaTemplate, topicsProperties);
    }

    @AfterEach
    void tearDown() {
        if (testEnv != null) {
            testEnv.close();
        }
    }

    private ActionCommand createActionCommand(String actionId, String actionType, String sessionId) {
        ActionCommand command = new ActionCommand();
        command.setActionId(actionId);
        command.setActionType(actionType);
        command.setSessionId(sessionId);
        command.setCorrelationId(UUID.randomUUID().toString());
        command.setTenantId("tenant-a");
        return command;
    }

    @Test
    void shouldExecuteActionSuccessfully() {
        ActionCommand command = createActionCommand(
                UUID.randomUUID().toString(), "order.process", "session-1");

        CompletableFuture<ActionResult> future = actionExecutionService.executeAction(command);
        ActionResult result = future.join();

        assertNotNull(result);
        assertEquals("COMPLETED", result.getStatus());
        assertEquals(command.getActionId(), result.getActionId());
        assertTrue(result.getMessage().contains("order.process"));
    }

    @Test
    void shouldReturnPendingForInFlightAction() {
        ActionCommand command = createActionCommand(
                UUID.randomUUID().toString(), "slow.action", "session-1");

        actionExecutionService.executeAction(command);
        ActionResult result = actionExecutionService.getActionResult(command.getActionId());
        // May be PENDING or COMPLETED depending on timing
        assertTrue(result.getStatus().equals("PENDING") || result.getStatus().equals("COMPLETED"));
    }

    @Test
    void shouldReturnNotFoundForUnknownAction() {
        ActionResult result = actionExecutionService.getActionResult("nonexistent");
        assertEquals("NOT_FOUND", result.getStatus());
    }

    @Test
    void shouldReturnCompletedAfterExecution() {
        ActionCommand command = createActionCommand(
                UUID.randomUUID().toString(), "test.action", "session-1");

        CompletableFuture<ActionResult> future = actionExecutionService.executeAction(command);
        ActionResult result = future.join();
        assertNotNull(result);
        assertEquals("COMPLETED", result.getStatus());

        ActionResult fromStore = actionExecutionService.getActionResult(command.getActionId());
        assertEquals("COMPLETED", fromStore.getStatus());
    }

    @Test
    void shouldEmitObservationEventOnCompletion() {
        ActionCommand command = createActionCommand(
                UUID.randomUUID().toString(), "emit.test", "session-1");

        actionExecutionService.executeAction(command).join();

        // Verify observation was emitted to Kafka
        verify(kafkaTemplate, atLeast(1)).send(
                eq("edasm.actions.observations"), anyString(), any());
    }
}