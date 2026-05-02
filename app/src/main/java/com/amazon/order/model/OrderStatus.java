package com.amazon.order.model;

/**
 * Tracks the current stage of the order workflow.
 * Updated as the workflow progresses through each step.
 * Exposed via the @QueryMethod getStatus().
 */
public enum OrderStatus {
    CREATED,
    VALIDATING,
    RESERVING_INVENTORY,
    PROCESSING_PAYMENT,
    CONFIRMING_INVENTORY,
    FULFILLING,
    NOTIFYING,
    COMPLETED,
    FAILED
}
