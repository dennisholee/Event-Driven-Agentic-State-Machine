package com.edasm.action.workflow;

import com.edasm.action.model.ActionCommand;
import com.edasm.action.model.ActionResult;
import io.temporal.activity.ActivityInterface;
import io.temporal.activity.ActivityMethod;

/**
 * Temporal activities for executing individual action steps.
 * Per FR-020: Side-effecting activities shall be idempotent and auditable.
 */
@ActivityInterface
public interface ActionActivities {

    /**
     * Execute the actual action logic.
     * Activities are the unit of retry and compensation.
     */
    @ActivityMethod
    ActionResult performAction(ActionCommand command);

    /**
     * Compensate/rollback a previously executed action.
     * Per FR-019: compensation paths for partial-failure scenarios.
     */
    @ActivityMethod
    ActionResult compensateAction(ActionCommand command, String failureReason);
}