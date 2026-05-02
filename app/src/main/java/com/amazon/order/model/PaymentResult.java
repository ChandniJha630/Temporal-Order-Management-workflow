package com.amazon.order.model;

/**
 * Result received from the payment gateway via webhook.
 * Delivered to the workflow through the @SignalMethod updatePaymentStatus().
 *
 * @param success       whether the payment was successful
 * @param transactionId gateway transaction ID for tracking
 * @param reason        failure reason, null on success
 */
public record PaymentResult(
    boolean success,
    String transactionId,
    String reason
) {}
