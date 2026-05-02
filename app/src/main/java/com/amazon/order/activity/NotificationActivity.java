package com.amazon.order.activity;

import io.temporal.activity.ActivityInterface;
import io.temporal.activity.ActivityMethod;

/**
 * Activity interface for sending order notifications to the customer.
 *
 * Handles both success and failure notifications. Called at step 7 of the
 * order workflow (success path) or during saga compensation (failure path).
 *
 * No compensation needed — sending a notification is not reversible,
 * and a duplicate notification is acceptable.
 */
@ActivityInterface
public interface NotificationActivity {

    /**
     * Sends an order confirmation notification to the customer.
     *
     * Called on the success path after shipment creation. Includes the
     * tracking ID so the customer can follow their delivery.
     *
     * @param userId     the user to notify
     * @param orderId    the order identifier
     * @param trackingId the shipment tracking ID
     */
    @ActivityMethod
    void sendOrderConfirmation(String userId, String orderId, String trackingId);

    /**
     * Sends an order failure notification to the customer.
     *
     * Called when the saga compensates due to a failure at any step.
     * Explains why the order could not be completed so the customer
     * can take corrective action (e.g., update payment method).
     *
     * @param userId  the user to notify
     * @param orderId the order identifier
     * @param reason  human-readable explanation of the failure
     */
    @ActivityMethod
    void sendOrderFailure(String userId, String orderId, String reason);
}
