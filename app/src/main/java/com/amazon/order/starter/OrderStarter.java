package com.amazon.order.starter;

import com.amazon.order.model.CartItem;
import com.amazon.order.model.OrderRequest;
import com.amazon.order.model.OrderResult;
import com.amazon.order.model.OrderStatus;
import com.amazon.order.model.PaymentResult;
import com.amazon.order.worker.OrderWorker;
import com.amazon.order.workflow.OrderWorkflow;
import io.temporal.client.WorkflowClient;
import io.temporal.client.WorkflowOptions;
import io.temporal.serviceclient.WorkflowServiceStubs;

import java.math.BigDecimal;
import java.time.Duration;
import java.util.List;
import java.util.UUID;

/**
 * Starts an order workflow, sends a payment signal, and waits for the result.
 *
 * This simulates the full order lifecycle:
 *   1. Start the workflow with a sample order
 *   2. Query the status while it's running
 *   3. Send a payment success signal (simulating a webhook)
 *   4. Wait for the workflow to complete and print the result
 *
 * Usage: java com.amazon.order.starter.OrderStarter
 */
public class OrderStarter {

    public static void main(String[] args) throws InterruptedException {
        // Connect to the local Temporal server
        WorkflowServiceStubs service = WorkflowServiceStubs.newLocalServiceStubs();
        WorkflowClient client = WorkflowClient.newInstance(service);

        String orderId = "order-" + UUID.randomUUID().toString().substring(0, 8);

        // Build a sample order request
        OrderRequest request = new OrderRequest(
                orderId,
                "user-123",
                List.of(
                        new CartItem("SKU-001", 2, new BigDecimal("29.99")),
                        new CartItem("SKU-002", 1, new BigDecimal("49.99"))
                ),
                new BigDecimal("109.97"),
                "credit_card"
        );

        // Configure and start the workflow
        WorkflowOptions options = WorkflowOptions.newBuilder()
                .setWorkflowId(orderId)
                .setTaskQueue(OrderWorker.TASK_QUEUE)
                .setWorkflowExecutionTimeout(Duration.ofHours(1))
                .build();

        OrderWorkflow workflow = client.newWorkflowStub(OrderWorkflow.class, options);

        System.out.println("Starting order workflow: " + orderId);
        WorkflowClient.start(workflow::processOrder, request);

        // Give the workflow a moment to reach the payment wait step
        Thread.sleep(2000);

        // Query current status
        OrderWorkflow existingStub = client.newWorkflowStub(OrderWorkflow.class, orderId);
        OrderStatus status = existingStub.getStatus();
        System.out.println("Current order status: " + status);

        // Simulate payment webhook — send a success signal
        System.out.println("Sending payment success signal...");
        existingStub.updatePaymentStatus(
                new PaymentResult(true, "txn-" + UUID.randomUUID().toString().substring(0, 8), null));

        // Wait for the workflow to complete and get the result
        OrderResult result = client.newUntypedWorkflowStub(orderId)
                .getResult(OrderResult.class);

        System.out.println("\n=== Order Complete ===");
        System.out.println("Order ID:   " + result.orderId());
        System.out.println("Status:     " + result.status());
        System.out.println("Tracking:   " + result.trackingId());
    }
}
