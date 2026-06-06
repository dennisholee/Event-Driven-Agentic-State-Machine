package com.edasm.action.workflow;

import com.edasm.action.model.ActionCommand;
import com.edasm.action.model.ActionResult;
import io.temporal.workflow.WorkflowInterface;
import io.temporal.workflow.WorkflowMethod;

/**
 * Temporal workflow interface for durable action execution.
 * Per FR-018: Execute tool actions through durable workflows.
 * Per FR-019: Support retries, timeout policies, and compensation paths.
 */
@WorkflowInterface
public interface ActionExecutionWorkflow {

    /**
     * Execute an action command through the durable workflow.
     * Returns the result once execution completes or fails after retries.
     */
    @WorkflowMethod
    ActionResult executeAction(ActionCommand command);
}
