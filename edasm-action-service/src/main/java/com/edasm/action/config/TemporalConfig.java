package com.edasm.action.config;

import com.edasm.action.workflow.ActionExecutionWorkflowImpl;
import io.temporal.client.WorkflowClient;
import io.temporal.client.WorkflowClientOptions;
import io.temporal.serviceclient.WorkflowServiceStubs;
import io.temporal.serviceclient.WorkflowServiceStubsOptions;
import io.temporal.worker.Worker;
import io.temporal.worker.WorkerFactory;
import io.temporal.worker.WorkerFactoryOptions;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Temporal workflow engine configuration.
 * Configures the Temporal client, worker factory, and action task worker.
 */
@Configuration
public class TemporalConfig {

    private static final Logger log = LoggerFactory.getLogger(TemporalConfig.class);

    @Value("${edasm.temporal.target:localhost:7233}")
    private String temporalTarget;

    @Value("${edasm.temporal.namespace:default}")
    private String temporalNamespace;

    @Value("${edasm.temporal.task-queue:edasm-action-tasks}")
    private String taskQueue;

    @Value("${edasm.temporal.worker-count:5}")
    private int workerCount;

    @Bean
    public WorkflowServiceStubs workflowServiceStubs() {
        log.info("Connecting to Temporal at {}", temporalTarget);
        return WorkflowServiceStubs.newServiceStubs(
                WorkflowServiceStubsOptions.newBuilder()
                        .setTarget(temporalTarget)
                        .build()
        );
    }

    @Bean
    public WorkflowClient workflowClient(WorkflowServiceStubs serviceStubs) {
        return WorkflowClient.newInstance(serviceStubs,
                WorkflowClientOptions.newBuilder()
                        .setNamespace(temporalNamespace)
                        .build());
    }

    @Bean
    public WorkerFactory workerFactory(WorkflowClient workflowClient) {
        WorkerFactoryOptions factoryOptions = WorkerFactoryOptions.newBuilder()
                .setWorkflowHostLocalPollThreadCount(workerCount)
                .build();

        WorkerFactory factory = WorkerFactory.newInstance(workflowClient, factoryOptions);

        Worker worker = factory.newWorker(taskQueue);
        worker.registerWorkflowImplementationTypes(ActionExecutionWorkflowImpl.class);

        log.info("Registered Temporal worker for task queue: {}", taskQueue);
        return factory;
    }
}