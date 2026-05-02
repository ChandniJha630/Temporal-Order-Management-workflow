package com.amazon.order.model;

/**
 * Output of the order workflow. Returned when the workflow completes.
 *
 * @param orderId    the order identifier
 * @param status     final order status (COMPLETED or FAILED)
 * @param trackingId shipment tracking ID, null if order failed
 */
public record OrderResult(
    String orderId,
    OrderStatus status,
    String trackingId
) {}
