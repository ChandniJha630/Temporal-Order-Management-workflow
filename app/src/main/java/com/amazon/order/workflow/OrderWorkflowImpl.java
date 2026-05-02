package com.amazon.order.workflow;

import com.amazon.order.activity.CartActivity;
import com.amazon.order.activity.FulfillmentActivity;
import com.amazon.order.activity.InventoryActivity;
import com.amazon.order.activity.NotificationActivity;
import com.amazon.order.activity.PaymentActivity;
import com.amazon.order.model.InventoryReservation;
import com.amazon.order.model.OrderRequest;
import com.amazon.order.model.OrderResult;
import com.amazon.order.model.OrderStatus;
import com.amazon.order.model.PaymentRequest;
import com.amazon.order.model.PaymentResult;
import com.amazon.order.model.ShipmentInfo;
import io.temporal.activity.ActivityOptions;
import io.temporal.common.RetryOptions;
import io.temporal.workflow.Saga;
import io.temporal.workflow.Workflow;

import java.time.Duration;

/**
 * Orchestrates the full order processing lifecycle with saga-based compensation.
 *
 * Steps:
 *   1. Validate cart
 *   2. Reserve inventory     (compensate: release)
 *   3. Initiate payment      (compensate: refund)
 *   4. Await payment signal   (webhook -> signal)
 *   5. Confirm inventory
 *   6. Create shipment
 *   7. Send confirmation
 *
 * On failure at any step, the saga compensates in reverse order.
 */
public class OrderWorkflowImpl implements OrderWorkflow {

    // Current workflow status, exposed via @QueryMethod
    private OrderStatus status = OrderStatus.CREATED;

    // Payment result received via @SignalMethod
    private PaymentResult paymentResult = null;

    // Activity stubs with retry policies matching the design doc

    private final CartActivity cartActivity = Workflow.newActivityStub(
            CartActivity.class,
            ActivityOptions.newBuilder()
                    .setStartToCloseTimeout(Duration.ofSeconds(10))
                    .setRetryOptions(RetryOptions.newBuilder()
                            .setMaximumAttempts(3)
                            .build())
                    .build());

    private final InventoryActivity inventoryActivity = Workflow.newActivityStub(
            InventoryActivity.class,
            ActivityOptions.newBuilder()
                    .setStartToCloseTimeout(Duration.ofSeconds(10))
                    .setRetryOptions(RetryOptions.newBuilder()
                            .setMaximumAttempts(5)
                            .setInitialInterval(Duration.ofMillis(500))
                            .build())
                    .build());

    private final PaymentActivity paymentActivity = Workflow.newActivityStub(
            PaymentActivity.class,
            ActivityOptions.newBuilder()
                    .setStartToCloseTimeout(Duration.ofSeconds(30))
                    .setRetryOptions(RetryOptions.newBuilder()
                            .setMaximumAttempts(3)
                            .setBackoffCoefficient(2.0)
                            .setDoNotRetry("com.amazon.order.exception.InsufficientFundsException")
                            .build())
                    .build());

    private final FulfillmentActivity fulfillmentActivity = Workflow.newActivityStub(
            FulfillmentActivity.class,
            ActivityOptions.newBuilder()
                    .setStartToCloseTimeout(Duration.ofSeconds(30))
                    .setRetryOptions(RetryOptions.newBuilder()
                            .setMaximumAttempts(3)
                            .build())
                    .build());

    private final NotificationActivity notificationActivity = Workflow.newActivityStub(
            NotificationActivity.class,
            ActivityOptions.newBuilder()
                    .setStartToCloseTimeout(Duration.ofSeconds(10))
                    .setRetryOptions(RetryOptions.newBuilder()
                            .setMaximumAttempts(3)
                            .build())
                    .build());

    @Override
    public OrderResult processOrder(OrderRequest request) {
        Saga saga = new Saga(new Saga.Options.Builder().build());

        try {
            // Step 1: Validate cart
            status = OrderStatus.VALIDATING;
            cartActivity.validateCart(request.userId(), request.items());

            // Step 2: Reserve inventory + register compensation
            status = OrderStatus.RESERVING_INVENTORY;
            InventoryReservation reservation = inventoryActivity.reserve(
                    request.orderId(), request.items());
            saga.addCompensation(() ->
                    inventoryActivity.release(request.orderId(), request.items()));

            // Step 3: Initiate payment + register compensation
            status = OrderStatus.PROCESSING_PAYMENT;
            PaymentRequest paymentRequest = new PaymentRequest(
                    request.orderId(), request.userId(),
                    request.totalAmount(), request.paymentMethod());
            paymentActivity.initiateCharge(paymentRequest);
            saga.addCompensation(() ->
                    paymentActivity.refund(request.orderId(), request.totalAmount()));

            // Step 4: Await payment confirmation via signal
            Workflow.await(() -> paymentResult != null);

            if (!paymentResult.success()) {
                throw new RuntimeException("Payment failed: " + paymentResult.reason());
            }

            // Step 5: Confirm inventory deduction
            status = OrderStatus.CONFIRMING_INVENTORY;
            inventoryActivity.confirmDeduction(request.orderId());

            // Step 6: Create shipment
            status = OrderStatus.FULFILLING;
            ShipmentInfo shipment = fulfillmentActivity.createShipment(
                    request.orderId(), request.userId(), request.items());

            // Step 7: Send confirmation notification
            status = OrderStatus.NOTIFYING;
            notificationActivity.sendOrderConfirmation(
                    request.userId(), request.orderId(), shipment.trackingId());

            // Done
            status = OrderStatus.COMPLETED;
            return new OrderResult(request.orderId(), OrderStatus.COMPLETED, shipment.trackingId());

        } catch (Exception e) {
            // Saga compensates in reverse order
            status = OrderStatus.FAILED;
            saga.compensate();
            notificationActivity.sendOrderFailure(
                    request.userId(), request.orderId(), e.getMessage());
            return new OrderResult(request.orderId(), OrderStatus.FAILED, null);
        }
    }

    @Override
    public void updatePaymentStatus(PaymentResult result) {
        this.paymentResult = result;
    }

    @Override
    public OrderStatus getStatus() {
        return this.status;
    }
}
