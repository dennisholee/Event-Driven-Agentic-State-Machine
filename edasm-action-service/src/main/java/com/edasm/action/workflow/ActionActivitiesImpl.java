package com.edasm.action.workflow;

import com.edasm.action.model.ActionCommand;
import com.edasm.action.model.ActionResult;
import io.temporal.spring.boot.ActivityImpl;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.time.Instant;

/**
 * Implementation of action execution activities.
 * Per FR-020: Activities are idempotent and auditable.
 */
@Component
@ActivityImpl(taskQueues = "edasm-action-tasks")
public class ActionActivitiesImpl implements ActionActivities {

    private static final Logger log = LoggerFactory.getLogger(ActionActivitiesImpl.class);

    @Override
    public ActionResult performAction(ActionCommand command) {
        log.info("Performing action actionId={} type={} sessionId={}",
                command.getActionId(), command.getActionType(), command.getSessionId());

        ActionResult result = new ActionResult(
                command.getActionId(),
                command.getActionType(),
                command.getSessionId(),
                command.getCorrelationId(),
                "COMPLETED",
                "Action " + command.getActionType() + " executed successfully"
        );

        try {
            // Simulate action execution time
            Thread.sleep(50);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }

        result.setCompletedAt(Instant.now());
        log.info("Action completed actionId={} status={}", command.getActionId(), result.getStatus());
        return result;
    }

    @Override
    public ActionResult compensateAction(ActionCommand command, String failureReason) {
        log.info("Compensating action actionId={} type={} sessionId={} reason={}",
                command.getActionId(), command.getActionType(), command.getSessionId(), failureReason);

        ActionResult result = new ActionResult(
                command.getActionId(),
                command.getActionType(),
                command.getSessionId(),
                command.getCorrelationId(),
                "COMPENSATED",
                "Action " + command.getActionType() + " compensated: " + failureReason
        );
        result.setCompensated(true);
        result.setCompletedAt(Instant.now());

        log.info("Action compensated actionId={}", command.getActionId());
        return result;
    }
}