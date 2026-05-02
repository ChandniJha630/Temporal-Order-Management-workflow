package com.amazon.order.activity;

import com.amazon.order.model.PaymentRequest;
import io.temporal.activity.ActivityInterface;
import io.temporal.activity.ActivityMethod;

import java.math.BigDecimal;

/**
 * Activity interface for payment processing.
 *
 * Handles initiating charges and issuing refunds. InitiateCharge and refund
 * form a compensation pair in the saga — if fulfillment or a later step fails,
 * the workflow calls refund() to reverse the charge.
 *
 * Called at step 3 of the order workflow.
 * Compensation: initiateCharge() is compensated by refund().
 *
 * Note: initiateCharge() only starts the payment. The actual confirmation
 * arrives asynchronously via a signal (updatePaymentStatus) on the workflow.
 */
@ActivityInterface
public interface PaymentActivity {

    /**
     * Initiates a payment charge with the payment gateway.
     *
     * This is an async operation — it submits the charge request but does not
     * wait for the final result. The payment gateway will call back via a webhook,
     * which triggers a signal on the workflow with the PaymentResult.
     *
     * Non-retryable on InsufficientFundsException — retrying won't help if
     * the user doesn't have enough funds.
     *
     * @param request the payment details including orderId, userId, amount, and method
     */
    @ActivityMethod
    void initiateCharge(PaymentRequest request);

    /**
     * Refunds a previously charged payment.
     *
     * This is the compensation action for initiateCharge(). Called during saga
     * rollback if fulfillment or a later step fails, returning the charged
     * amount back to the customer.
     *
     * @param orderId the order identifier
     * @param amount  the amount to refund
     */
    @ActivityMethod
    void refund(String orderId, BigDecimal amount);
}
