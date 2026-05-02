package com.amazon.order.model;

import java.math.BigDecimal;

/**
 * Request sent to the payment gateway to initiate a charge.
 *
 * @param orderId the order this payment is for
 * @param userId  the user being charged
 * @param amount  the charge amount
 * @param method  payment method (e.g., "credit_card", "gift_card")
 */
public record PaymentRequest(
    String orderId,
    String userId,
    BigDecimal amount,
    String method
) {}
