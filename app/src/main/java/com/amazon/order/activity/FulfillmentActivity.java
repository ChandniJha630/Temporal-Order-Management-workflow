package com.amazon.order.activity;

import com.amazon.order.model.CartItem;
import com.amazon.order.model.ShipmentInfo;
import io.temporal.activity.ActivityInterface;
import io.temporal.activity.ActivityMethod;

import java.util.List;

/**
 * Activity interface for order fulfillment and shipping.
 *
 * Responsible for creating a shipment once payment is confirmed and
 * inventory is deducted. Returns tracking information that gets included
 * in the final OrderResult and the confirmation notification.
 *
 * Called at step 6 of the order workflow.
 * No compensation — once a shipment is created, cancellation would be
 * handled by a separate process (future FulfillmentWorkflow).
 */
@ActivityInterface
public interface FulfillmentActivity {

    /**
     * Creates a shipment for the completed order.
     *
     * Coordinates with the warehouse or shipping provider to generate
     * a shipment with tracking information. This is called after payment
     * confirmation and inventory deduction are both complete.
     *
     * @param orderId the order identifier
     * @param userId  the user who placed the order
     * @param items   the items to ship
     * @return shipment details including shipmentId, trackingId, and carrier
     */
    @ActivityMethod
    ShipmentInfo createShipment(String orderId, String userId, List<CartItem> items);
}
