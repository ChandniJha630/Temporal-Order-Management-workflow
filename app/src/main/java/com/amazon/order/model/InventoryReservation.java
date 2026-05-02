package com.amazon.order.model;

import java.time.Instant;

/**
 * Returned by InventoryActivity.reserve() after a successful hold.
 * The reservation expires automatically if not confirmed within the window.
 *
 * @param reservationId unique ID for this reservation
 * @param expiresAt     when the hold auto-releases if not confirmed
 */
public record InventoryReservation(
    String reservationId,
    Instant expiresAt
) {}
