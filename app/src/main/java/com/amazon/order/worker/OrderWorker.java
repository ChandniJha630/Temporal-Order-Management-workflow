package com.amazon.order.worker;

import com.amazon.order.activity.CartActivityImpl;
import com.amazon.order.activity.FulfillmentActivityImpl;
import com.amazon.order.activity.InventoryActivityImpl;
import com.amazon.order.activity.NotificationActivityImpl;
import com.amazon.order.activity.PaymentActivityImpl;
import com.amazon.order.workflow.OrderWorkflowImpl;
import io.temporal.client.WorkflowClient;
import io.temporal.serviceclient.WorkflowServiceStubs;
import io.temporal.worker.Worker;
import io.temporal.worker.WorkerFactory;

/**
 * Bootstraps the Temporal worker that polls the "order-tasks" task queue.
 *
 * Registers the workflow implementation and all activity implementations.
 * Run this before starting any workflows — it must be running to process tasks.
 *
 * Usage: java com.amazon.order.worker.OrderWorker
 */
public class OrderWorker {

    public static final String TASK_QUEUE = "order-tasks";

    public static void main(String[] args) {
        // Connect to the local Temporal server
        WorkflowServiceStubs service = WorkflowServiceStubs.newLocalServiceStubs();
        WorkflowClient client = WorkflowClient.newInstance(service);
        WorkerFactory factory = WorkerFactory.newInstance(client);

        // Create a worker that polls the order-tasks queue
        Worker worker = factory.newWorker(TASK_QUEUE);

        // Register workflow implementation
        worker.registerWorkflowImplementationTypes(OrderWorkflowImpl.class);

        // Register all activity implementations
        worker.registerActivitiesImplementations(
                new CartActivityImpl(),
                new InventoryActivityImpl(),
                new PaymentActivityImpl(),
                new FulfillmentActivityImpl(),
                new NotificationActivityImpl()
        );

        // Start polling
        factory.start();
        System.out.println("Order worker started. Listening on task queue: " + TASK_QUEUE);
    }
}
