package com.amazon.order.activity;

import com.amazon.order.model.CartItem;
import io.temporal.activity.ActivityInterface;
import io.temporal.activity.ActivityMethod;

import java.util.List;

/**
 * Activity interface for cart validation.
 *
 * Responsible for verifying that the cart contents are valid before
 * proceeding with the order. This includes checking that items exist,
 * quantities are within allowed limits, and prices match current catalog values.
 *
 * Called at step 1 of the order workflow.
 * No compensation needed — validation is a read-only check with no side effects.
 */
@ActivityInterface
public interface CartActivity {

    /**
     * Validates the cart contents for a given user.
     *
     * Throws an exception if validation fails (e.g., invalid SKU, price mismatch,
     * quantity exceeds stock), which causes the workflow to fail immediately
     * before any reservations or charges are made.
     *
     * @param userId the user placing the order
     * @param items  the list of items in the cart
     */
    @ActivityMethod
    void validateCart(String userId, List<CartItem> items);
}
