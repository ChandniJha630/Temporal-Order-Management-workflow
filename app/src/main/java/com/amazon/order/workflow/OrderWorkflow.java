package com.amazon.order.workflow;

import com.amazon.order.model.OrderRequest;
import com.amazon.order.model.OrderResult;
import com.amazon.order.model.OrderStatus;
import com.amazon.order.model.PaymentResult;
import io.temporal.workflow.QueryMethod;
import io.temporal.workflow.SignalMethod;
import io.temporal.workflow.WorkflowInterface;
import io.temporal.workflow.WorkflowMethod;

/**
 * Temporal workflow interface for orchestrating the full order processing lifecycle.
 *
 * This workflow coordinates cart validation, inventory reservation, payment processing,
 * fulfillment, and notification — with saga-based compensation for automatic rollback
 * on failure at any step.
 *
 * Workflow ID convention: "order-{orderId}"
 * Task queue: "order-tasks"
 */
@WorkflowInterface
public interface OrderWorkflow {

    /**
     * Entry point for the order processing workflow.
     *
     * This is the main orchestration method that executes the full purchase saga:
     *   1. Validate cart
     *   2. Reserve inventory (compensate: release)
     *   3. Initiate payment (compensate: refund)
     *   4. Await payment confirmation via signal
     *   5. Confirm inventory deduction
     *   6. Create shipment
     *   7. Send order confirmation notification
     *
     * If any step fails, the saga compensates in reverse order — releasing inventory
     * and refunding payment as needed.
     *
     * Called once when the workflow is started:
     *   WorkflowClient.start(workflow::processOrder, request);
     *
     * @param request the order details including userId, items, amount, and payment method
     * @return the final order result with status and tracking info
     */
    @WorkflowMethod
    OrderResult processOrder(OrderRequest request);

    /**
     * Signal method to push payment status into the running workflow.
     *
     * Signals are asynchronous, fire-and-forget messages from external systems.
     * This method is called by the payment webhook handler after the payment gateway
     * responds. The workflow blocks at step 4 until this signal arrives.
     *
     * Usage from webhook handler:
     *   OrderWorkflow stub = client.newWorkflowStub(OrderWorkflow.class, "order-" + orderId);
     *   stub.updatePaymentStatus(new PaymentResult(true, "txn_123", null));
     *
     * Key behavior:
     * - Does not return a value (fire-and-forget from the caller's perspective)
     * - Mutates workflow state (unblocks the payment wait and stores the result)
     * - Delivery is guaranteed by Temporal even if the worker is temporarily down
     *
     * @param result the payment outcome from the payment gateway
     */
    @SignalMethod
    void updatePaymentStatus(PaymentResult result);

    /**
     * Query method to read the current order status without affecting the workflow.
     *
     * Queries are synchronous, read-only inspections of workflow state. This method
     * lets the API layer return real-time order status to clients (e.g., a GET /orders/{id}/status
     * endpoint) without side effects.
     *
     * Usage from API controller:
     *   OrderWorkflow stub = client.newWorkflowStub(OrderWorkflow.class, "order-" + orderId);
     *   OrderStatus status = stub.getStatus();
     *
     * Key behavior:
     * - Returns the current status synchronously to the caller
     * - Must NOT mutate workflow state or trigger side effects
     * - Reflects the workflow's state at the moment the query is handled
     *
     * @return the current order status (e.g., PROCESSING_PAYMENT, FULFILLING, COMPLETED)
     */
    @QueryMethod
    OrderStatus getStatus();
}
