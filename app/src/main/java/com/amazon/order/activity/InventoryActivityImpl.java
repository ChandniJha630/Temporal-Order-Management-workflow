package com.amazon.order.activity;

import com.amazon.order.model.CartItem;
import com.amazon.order.model.InventoryReservation;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.UUID;

/**
 * Stub implementation of InventoryActivity.
 * Simulates reserve/release/confirm by logging status updates internally.
 */
public class InventoryActivityImpl implements InventoryActivity {

    @Override
    public InventoryReservation reserve(String orderId, List<CartItem> items) {
        System.out.println("[InventoryActivity] Reserving inventory for order: " + orderId);

        for (CartItem item : items) {
            System.out.println("  Reserved " + item.quantity() + "x " + item.sku());
        }

        String reservationId = "res-" + UUID.randomUUID();
        Instant expiresAt = Instant.now().plus(15, ChronoUnit.MINUTES);

        System.out.println("[InventoryActivity] Reservation created: " + reservationId);
        return new InventoryReservation(reservationId, expiresAt);
    }

    @Override
    public void release(String orderId, List<CartItem> items) {
        System.out.println("[InventoryActivity] Releasing inventory for order: " + orderId);

        for (CartItem item : items) {
            System.out.println("  Released " + item.quantity() + "x " + item.sku());
        }

        System.out.println("[InventoryActivity] Inventory released successfully");
    }

    @Override
    public void confirmDeduction(String orderId) {
        System.out.println("[InventoryActivity] Confirming inventory deduction for order: " + orderId);
        System.out.println("[InventoryActivity] Inventory deduction confirmed");
    }
}
