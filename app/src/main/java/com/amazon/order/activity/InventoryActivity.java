package com.amazon.order.activity;

import com.amazon.order.model.CartItem;
import com.amazon.order.model.InventoryReservation;
import io.temporal.activity.ActivityInterface;
import io.temporal.activity.ActivityMethod;

import java.util.List;

/**
 * Activity interface for inventory management.
 *
 * Handles reserving, releasing, and confirming inventory deductions.
 * Reserve and release form a compensation pair in the saga — if a later
 * step fails, the workflow calls release() to undo the reservation.
 *
 * Called at steps 2 and 5 of the order workflow.
 * Compensation: reserve() is compensated by release().
 */
@ActivityInterface
public interface InventoryActivity {

    /**
     * Reserves inventory for the given order items.
     *
     * Places a temporary hold on the requested quantities. The reservation
     * has an expiration time — if not confirmed, it auto-releases.
     * This is the forward action in the saga's inventory step.
     *
     * @param orderId the order identifier
     * @param items   the items to reserve
     * @return reservation details including ID and expiration time
     */
    @ActivityMethod
    InventoryReservation reserve(String orderId, List<CartItem> items);

    /**
     * Releases a previously held inventory reservation.
     *
     * This is the compensation action for reserve(). Called during saga
     * rollback if payment or a later step fails, returning the reserved
     * quantities back to available stock.
     *
     * @param orderId the order identifier
     * @param items   the items to release
     */
    @ActivityMethod
    void release(String orderId, List<CartItem> items);

    /**
     * Confirms the inventory deduction after successful payment.
     *
     * Converts the temporary reservation into a permanent deduction.
     * Called at step 5, after payment is confirmed. Once confirmed,
     * the inventory is no longer reversible through this activity.
     *
     * @param orderId the order identifier
     */
    @ActivityMethod
    void confirmDeduction(String orderId);
}
