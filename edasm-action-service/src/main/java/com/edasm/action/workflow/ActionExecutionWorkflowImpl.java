package com.edasm.action.workflow;

import com.edasm.action.model.ActionCommand;
import com.edasm.action.model.ActionResult;
import io.temporal.activity.ActivityOptions;
import io.temporal.common.RetryOptions;
import io.temporal.workflow.Workflow;
import io.temporal.spring.boot.WorkflowImpl;
import org.slf4j.Logger;

import java.time.Duration;

/**
 * Temporal workflow implementation for durable action execution.
 * Per FR-018: Execute tool actions through durable workflows.
 * Per FR-019: Support retries, timeout policies, and compensation paths.
 */
@WorkflowImpl(taskQueues = "edasm-action-tasks")
public class ActionExecutionWorkflowImpl implements ActionExecutionWorkflow {

    private static final Logger log = Workflow.getLogger(ActionExecutionWorkflowImpl.class);

    private final ActionActivities activities;

    public ActionExecutionWorkflowImpl() {
        RetryOptions retryOptions = RetryOptions.newBuilder()
                .setInitialInterval(Duration.ofSeconds(1))
                .setMaximumInterval(Duration.ofSeconds(30))
                .setMaximumAttempts(3)
                .setBackoffCoefficient(2.0)
                .build();

        ActivityOptions activityOptions = ActivityOptions.newBuilder()
                .setStartToCloseTimeout(Duration.ofSeconds(30))
                .setRetryOptions(retryOptions)
                .build();

        this.activities = Workflow.newActivityStub(ActionActivities.class, activityOptions);
    }

    @Override
    public ActionResult executeAction(ActionCommand command) {
        log.info("Workflow started for actionId={} type={} sessionId={}",
                command.getActionId(), command.getActionType(), command.getSessionId());

        ActionResult result;
        try {
            result = activities.performAction(command);
            log.info("Workflow completed successfully for actionId={}", command.getActionId());
        } catch (Exception e) {
            log.error("Workflow failed for actionId={}: {}", command.getActionId(), e.getMessage());

            // Attempt compensation
            try {
                activities.compensateAction(command, e.getMessage());
            } catch (Exception compEx) {
                log.error("Compensation also failed for actionId={}: {}",
                        command.getActionId(), compEx.getMessage());
            }

            result = new ActionResult(
                    command.getActionId(),
                    command.getActionType(),
                    command.getSessionId(),
                    command.getCorrelationId(),
                    "FAILED",
                    "Action failed after retries: " + e.getMessage()
            );
        }

        return result;
    }
}