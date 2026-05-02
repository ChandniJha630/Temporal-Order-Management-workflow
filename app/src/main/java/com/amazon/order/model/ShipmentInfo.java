package com.amazon.order.model;

/**
 * Returned by FulfillmentActivity.createShipment() after a shipment is created.
 * The trackingId is included in the OrderResult and the confirmation notification.
 *
 * @param shipmentId internal shipment identifier
 * @param trackingId customer-facing tracking number
 * @param carrier    shipping carrier (e.g., "UPS", "FedEx", "AMZL")
 */
public record ShipmentInfo(
    String shipmentId,
    String trackingId,
    String carrier
) {}
