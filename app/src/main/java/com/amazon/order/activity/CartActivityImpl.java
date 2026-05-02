package com.amazon.order.activity;

import com.amazon.order.model.CartItem;

import java.util.List;

/**
 * Stub implementation of CartActivity.
 * Logs the validation step internally — no external service calls.
 */
public class CartActivityImpl implements CartActivity {

    @Override
    public void validateCart(String userId, List<CartItem> items) {
        System.out.println("[CartActivity] Validating cart for user: " + userId
                + " with " + items.size() + " item(s)");

        if (items == null || items.isEmpty()) {
            throw new IllegalArgumentException("Cart is empty");
        }

        for (CartItem item : items) {
            if (item.quantity() <= 0) {
                throw new IllegalArgumentException("Invalid quantity for SKU: " + item.sku());
            }
        }

        System.out.println("[CartActivity] Cart validation passed");
    }
}
