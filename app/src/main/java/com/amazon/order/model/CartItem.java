package com.amazon.order.model;

import java.math.BigDecimal;

/**
 * Represents a single item in the shopping cart.
 *
 * @param sku      stock keeping unit — unique product identifier
 * @param quantity number of units being purchased
 * @param price    unit price at time of order
 */
public record CartItem(
    String sku,
    int quantity,
    BigDecimal price
) {}
