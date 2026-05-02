# Order Processing — Temporal Workflow (Java)

## Overview

Multi-user e-commerce order processing backend built with Temporal. The OrderWorkflow orchestrates the full purchase lifecycle with saga-based compensation for automatic rollback on failure.

## Workflow Steps

```
API POST /orders
  └─► OrderWorkflow("order-{id}")
        ├── 1. Validate cart
        ├── 2. Reserve inventory     ← compensation: release
        ├── 3. Initiate payment      ← compensation: refund
        ├── 4. Await payment signal  ← webhook → signal endpoint
        ├── 5. Confirm inventory
        ├── 6. Create shipment
        ├── 7. Send confirmation
        └── return OrderResult

On failure → saga.compensate() runs in reverse order
```

## File Structure

```
src/main/java/com/ecommerce/order/
├── workflow/
│   ├── OrderWorkflow.java              # @WorkflowInterface
│   └── OrderWorkflowImpl.java          # orchestration + saga
├── activity/
│   ├── CartActivity.java               # validateCart
│   ├── CartActivityImpl.java
│   ├── InventoryActivity.java          # reserve, release, confirmDeduction
│   ├── InventoryActivityImpl.java
│   ├── PaymentActivity.java            # initiateCharge, refund
│   ├── PaymentActivityImpl.java
│   ├── FulfillmentActivity.java        # createShipment
│   ├── FulfillmentActivityImpl.java
│   ├── NotificationActivity.java       # sendOrderConfirmation, sendOrderFailure
│   └── NotificationActivityImpl.java
├── model/
│   ├── OrderRequest.java
│   ├── OrderResult.java
│   ├── OrderStatus.java
│   ├── CartItem.java
│   ├── PaymentRequest.java
│   ├── PaymentResult.java
│   ├── InventoryReservation.java
│   └── ShipmentInfo.java
└── worker/
    └── OrderWorker.java                # worker bootstrap
```

## Workflow Interface

```java
@WorkflowInterface
public interface OrderWorkflow {

    @WorkflowMethod
    OrderResult processOrder(OrderRequest request);

    @SignalMethod
    void updatePaymentStatus(PaymentResult result);

    @QueryMethod
    OrderStatus getStatus();
}
```

## Activity Interfaces

```java
@ActivityInterface
public interface CartActivity {
    void validateCart(String userId, List<CartItem> items);
}

@ActivityInterface
public interface InventoryActivity {
    InventoryReservation reserve(String orderId, List<CartItem> items);
    void release(String orderId, List<CartItem> items);
    void confirmDeduction(String orderId);
}

@ActivityInterface
public interface PaymentActivity {
    void initiateCharge(PaymentRequest request);
    void refund(String orderId, BigDecimal amount);
}

@ActivityInterface
public interface FulfillmentActivity {
    ShipmentInfo createShipment(String orderId, String userId, List<CartItem> items);
}

@ActivityInterface
public interface NotificationActivity {
    void sendOrderConfirmation(String userId, String orderId, String trackingId);
    void sendOrderFailure(String userId, String orderId, String reason);
}
```

## Models

```java
public record OrderRequest(
    String orderId, String userId, List<CartItem> items,
    BigDecimal totalAmount, String paymentMethod
) {}

public record OrderResult(String orderId, OrderStatus status, String trackingId) {}

public record CartItem(String sku, int quantity, BigDecimal price) {}

public record PaymentRequest(String orderId, String userId, BigDecimal amount, String method) {}

public record PaymentResult(boolean success, String transactionId, String reason) {}

public record InventoryReservation(String reservationId, Instant expiresAt) {}

public record ShipmentInfo(String shipmentId, String trackingId, String carrier) {}

public enum OrderStatus {
    CREATED, VALIDATING, RESERVING_INVENTORY, PROCESSING_PAYMENT,
    CONFIRMING_INVENTORY, FULFILLING, NOTIFYING, COMPLETED, FAILED
}
```

## Retry Policies

| Activity | Max Attempts | Backoff | Timeout | Non-Retryable |
|---|---|---|---|---|
| Cart validation | 3 | default | 10s | — |
| Inventory | 5 | fixed 500ms | 10s | — |
| Payment | 3 | exponential | 30s | `InsufficientFundsException` |
| Fulfillment | 3 | default | 30s | — |
| Notification | 3 | default | 10s | — |

## Starting a Workflow (API Layer)

```java
WorkflowOptions options = WorkflowOptions.newBuilder()
    .setWorkflowId("order-" + orderId)
    .setTaskQueue("order-tasks")
    .setWorkflowExecutionTimeout(Duration.ofHours(1))
    .build();

OrderWorkflow workflow = client.newWorkflowStub(OrderWorkflow.class, options);
WorkflowClient.start(workflow::processOrder, request);
```

## Querying & Signaling

```java
OrderWorkflow existing = client.newWorkflowStub(OrderWorkflow.class, "order-" + orderId);

// query
OrderStatus status = existing.getStatus();

// signal (e.g., from payment webhook handler)
existing.updatePaymentStatus(new PaymentResult(true, "txn_123", null));
```

## Worker Bootstrap

```java
WorkflowServiceStubs service = WorkflowServiceStubs.newLocalServiceStubs();
WorkflowClient client = WorkflowClient.newInstance(service);
WorkerFactory factory = WorkerFactory.newInstance(client);
Worker worker = factory.newWorker("order-tasks");

worker.registerWorkflowImplementationTypes(OrderWorkflowImpl.class);
worker.registerActivitiesImplementations(
    new CartActivityImpl(),
    new InventoryActivityImpl(),
    new PaymentActivityImpl(),
    new FulfillmentActivityImpl(),
    new NotificationActivityImpl()
);

factory.start();
```

## Future Extraction Points

| When | Extract |
|---|---|
| Payment becomes async with webhooks | `PaymentWorkflow` (child workflow) |
| Shipping needs its own lifecycle tracking | `FulfillmentWorkflow` (child workflow) |
| Need durable server-side carts | `CartWorkflow` (entity workflow per user) |
| Inventory contention at scale | `InventoryWorkflow` (entity workflow per SKU) |
| Complex multi-channel notifications | `NotificationWorkflow` (child workflow) |
