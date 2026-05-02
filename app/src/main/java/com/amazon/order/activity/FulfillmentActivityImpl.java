package com.amazon.order.activity;

import com.amazon.order.model.CartItem;
import com.amazon.order.model.ShipmentInfo;

import java.util.List;
import java.util.UUID;

/**
 * Stub implementation of FulfillmentActivity.
 * Simulates shipment creation by logging status updates internally.
 */
public class FulfillmentActivityImpl implements FulfillmentActivity {

    @Override
    public ShipmentInfo createShipment(String orderId, String userId, List<CartItem> items) {
        System.out.println("[FulfillmentActivity] Creating shipment for order: " + orderId);
        System.out.println("  User: " + userId);
        System.out.println("  Items: " + items.size());

        String shipmentId = "ship-" + UUID.randomUUID();
        String trackingId = "TRK-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
        String carrier = "AMZL";

        System.out.println("[FulfillmentActivity] Shipment created: " + shipmentId
                + " | Tracking: " + trackingId + " | Carrier: " + carrier);

        return new ShipmentInfo(shipmentId, trackingId, carrier);
    }
}
