# Saga Pattern — Compensation in Temporal

## The Problem

In a distributed system you can't use a single database transaction across multiple services. The saga pattern solves this: each step has a **compensating action** (an undo) that runs if a later step fails.

## How It Works

Think of it as a stack:

```
Step 1: Reserve inventory     → push compensation: Release inventory
Step 2: Charge payment        → push compensation: Refund payment
Step 3: Create shipment       → FAILS ❌

Compensation runs in reverse:
  pop → Refund payment
  pop → Release inventory
```

Each successful step registers its undo. On failure, Temporal pops the stack and executes compensations in reverse order — most recent first.

## In Code

```java
Saga saga = new Saga(new Saga.Options.Builder()
    .setParallelCompensation(false)  // run compensations sequentially, in reverse
    .build());

try {
    // Step 1
    inventoryActivity.reserve(orderId, items);
    saga.addCompensation(() -> inventoryActivity.release(orderId, items));

    // Step 2
    paymentActivity.charge(orderId, amount);
    saga.addCompensation(() -> paymentActivity.refund(orderId, amount));

    // Step 3 — fails
    fulfillmentActivity.createShipment(orderId);
    // never reached: saga.addCompensation(...)

} catch (Exception e) {
    saga.compensate();  // runs refund, then release
    throw e;
}
```

## Why Reverse Order Matters

```
Forward:   Reserve → Charge → Ship
Reverse:   Refund  → Release
```

You refund *before* releasing inventory because:
1. If you release inventory first, another order could grab it
2. Then if the refund fails, the customer lost both money and product
3. By refunding first, the worst case is you hold inventory a bit longer (harmless)

## Saga vs Traditional Transactions

| | DB Transaction | Saga |
|---|---|---|
| Scope | Single database | Multiple services |
| Rollback | Automatic, atomic | Manual compensations |
| Isolation | Full | None — intermediate states are visible |
| Consistency | Immediate | Eventual |

## Key Gotcha: Compensations Must Be Idempotent

A compensation might run more than once (network retry, worker crash). Your `release()` and `refund()` must handle being called twice for the same orderId without double-releasing or double-refunding. Check current state before acting:

```java
public void refund(String orderId, BigDecimal amount) {
    Payment payment = db.findByOrderId(orderId);
    if (payment.getStatus() == REFUNDED) {
        return;  // already compensated, skip
    }
    paymentProvider.refund(payment.getTransactionId(), amount);
    payment.setStatus(REFUNDED);
    db.save(payment);
}
```

## Parallel vs Sequential Compensation

```java
// Sequential (default, safer) — one at a time, reverse order
new Saga.Options.Builder().setParallelCompensation(false)

// Parallel — all compensations fire at once, faster but no ordering guarantee
new Saga.Options.Builder().setParallelCompensation(true)
```

Use parallel only when compensations are truly independent of each other.

## What Temporal Adds Over a Hand-Rolled Saga

Without Temporal, you'd need to:
- Persist the compensation stack yourself
- Handle worker crashes mid-compensation
- Build retry logic for each compensation step

Temporal gives you all of that for free — if a worker dies mid-compensation, Temporal replays the workflow and continues where it left off. The `Saga` class is a convenience wrapper; the durability comes from Temporal's workflow execution model.
