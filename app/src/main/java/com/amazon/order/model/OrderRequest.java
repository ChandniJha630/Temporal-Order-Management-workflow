package com.amazon.order.model;

import java.math.BigDecimal;
import java.util.List;

/**
 * Input to the order workflow. Contains everything needed to start processing an order.
 *
 * @param orderId       unique identifier for this order
 * @param userId        the user placing the order
 * @param items         the cart items being purchased
 * @param totalAmount   the total charge amount
 * @param paymentMethod payment method identifier (e.g., "credit_card", "gift_card")
 */
public record OrderRequest(
    String orderId,
    String userId,
    List<CartItem> items,
    BigDecimal totalAmount,
    String paymentMethod
) {}
