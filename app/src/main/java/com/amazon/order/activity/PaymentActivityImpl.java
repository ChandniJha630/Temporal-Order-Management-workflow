package com.amazon.order.activity;

import com.amazon.order.model.PaymentRequest;

import java.math.BigDecimal;

/**
 * Stub implementation of PaymentActivity.
 * Simulates charge initiation and refund by logging status updates internally.
 */
public class PaymentActivityImpl implements PaymentActivity {

    @Override
    public void initiateCharge(PaymentRequest request) {
        System.out.println("[PaymentActivity] Initiating charge for order: " + request.orderId());
        System.out.println("  User: " + request.userId());
        System.out.println("  Amount: $" + request.amount());
        System.out.println("  Method: " + request.method());
        System.out.println("[PaymentActivity] Charge initiated — awaiting webhook confirmation");
    }

    @Override
    public void refund(String orderId, BigDecimal amount) {
        System.out.println("[PaymentActivity] Refunding $" + amount + " for order: " + orderId);
        System.out.println("[PaymentActivity] Refund processed successfully");
    }
}
