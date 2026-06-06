package com.edasm.action.service;

import com.edasm.action.model.ActionCommand;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Service;

/**
 * Kafka listener for action commands from the reasoning service.
 * Per FR-018: Execute tool actions through durable workflows.
 * Consumes from edasm.actions.commands topic.
 */
@Service
public class ActionCommandListener {

    private static final Logger log = LoggerFactory.getLogger(ActionCommandListener.class);

    private final ActionExecutionService actionExecutionService;

    public ActionCommandListener(ActionExecutionService actionExecutionService) {
        this.actionExecutionService = actionExecutionService;
    }

    @KafkaListener(
            topics = "#{@edasmTopicsProperties.getActionCommandsTopic()}",
            groupId = "edasm-action-service",
            containerFactory = "actionCommandListenerContainerFactory")
    public void onActionCommand(ActionCommand command) {
        log.info("Received action command actionId={} type={} sessionId={}",
                command.getActionId(), command.getActionType(), command.getSessionId());

        try {
            actionExecutionService.executeAction(command)
                    .whenComplete((result, ex) -> {
                        if (ex != null) {
                            log.error("Action execution failed actionId={}: {}",
                                    command.getActionId(), ex.getMessage());
                        } else {
                            log.info("Action execution completed actionId={} status={}",
                                    command.getActionId(), result.getStatus());
                        }
                    });
        } catch (Exception e) {
            log.error("Failed to submit action command actionId={}: {}",
                    command.getActionId(), e.getMessage());
        }
    }
}