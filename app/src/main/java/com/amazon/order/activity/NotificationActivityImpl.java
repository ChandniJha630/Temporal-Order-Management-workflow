package com.amazon.order.activity;

/**
 * Stub implementation of NotificationActivity.
 * Simulates sending notifications by logging status updates internally.
 */
public class NotificationActivityImpl implements NotificationActivity {

    @Override
    public void sendOrderConfirmation(String userId, String orderId, String trackingId) {
        System.out.println("[NotificationActivity] Sending order confirmation");
        System.out.println("  To: " + userId);
        System.out.println("  Order: " + orderId);
        System.out.println("  Tracking: " + trackingId);
        System.out.println("[NotificationActivity] Confirmation sent successfully");
    }

    @Override
    public void sendOrderFailure(String userId, String orderId, String reason) {
        System.out.println("[NotificationActivity] Sending order failure notification");
        System.out.println("  To: " + userId);
        System.out.println("  Order: " + orderId);
        System.out.println("  Reason: " + reason);
        System.out.println("[NotificationActivity] Failure notification sent");
    }
}
