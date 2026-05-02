# Learning Notes

## 1. Factory Pattern

The Factory pattern is a creational design pattern that provides an interface for creating objects without specifying their exact class. Instead of calling `new` directly, you delegate object creation to a factory method or class.

### Variants

**Simple Factory (Static Factory)**
A single class with a method that returns different types based on input. Straightforward but less extensible.

```java
class NotificationFactory {
    public static Notification create(String type) {
        return switch (type) {
            case "email" -> new EmailNotification();
            case "sms"   -> new SmsNotification();
            default      -> throw new IllegalArgumentException("Unknown type: " + type);
        };
    }
}
```

**Factory Method**
Defines a method in a base class/interface that subclasses override to create different types of objects.

```java
interface NotificationFactory {
    Notification createNotification();
}

class EmailNotificationFactory implements NotificationFactory {
    public Notification createNotification() {
        return new EmailNotification();
    }
}
```

**Abstract Factory**
A factory of factories. Groups multiple factory methods that produce families of related objects.

```java
interface I {
    Product create();
}

class A implements I { public Product create() { return new ProductA(); } }
class B implements I { public Product create() { return new ProductB(); } }
class C implements I { public Product create() { return new ProductC(); } }

// Abstract factory — groups the factories together
interface J {
    I getFactoryA();
    I getFactoryB();
    I getFactoryC();
}

class JImpl implements J {
    public I getFactoryA() { return new A(); }
    public I getFactoryB() { return new B(); }
    public I getFactoryC() { return new C(); }
}
```

### When to Use

- You don't know ahead of time which concrete class you need
- You want to decouple client code from specific implementations
- Object creation logic is complex or involves configuration
- You want to make it easy to add new types without modifying existing code (Open/Closed Principle)

### Tradeoffs

- Adds indirection — more classes/interfaces to maintain
- For simple cases, direct instantiation is fine; the pattern shines when creation logic grows or varies

---

## 2. ASCF — Real-World Factory Method Example

The `ASCF` implements the **Factory Method** pattern (interface-based variant).

### Structure

- `SC` is the factory interface — defines the contract for creating/providing `ASC` objects
- `ASCF` is a concrete implementation that decides which checkers to instantiate and how to configure them
- Factory methods: `getShallowCheckers()`, `getLowComplexityShallowCheckers()`, `getHighComplexityShallowCheckers()` — each returns a curated list

### Why Factory Method and Not Others

- **Not Simple Factory** — not a static method with a switch/if-else picking one type based on a parameter
- **Not Abstract Factory** — doesn't produce families of different product types. It produces variations of the same product type (`ASC`)
- **Is Factory Method** — an interface defines the creation contract, and the concrete class decides the implementation details

### Notable Characteristics

1. **Composition-heavy** — the constructor wires up a complex dependency graph (config → credentials → DynamoDB client → DAOs → mappers → handler → checkers). Acts as both a factory and a lightweight dependency injection container.
2. **Mixed lifecycle** — some checkers are `static` (shared singletons) while others are instance-level because they depend on the DynamoDB handler. Stateless checkers are shared, stateful ones are per-factory-instance.
3. **Complexity tiers** — the three getter methods return mostly the same checkers but swap out the `FFProbeChecker` configuration (low/medium/high complexity).

---

## 3. Signal Method and Query Method (Temporal Workflows)

### Signal Method (`@SignalMethod`)

A signal is an **asynchronous, fire-and-forget message sent into a running workflow** from the outside. It's how external systems push data or events into a workflow that's already executing.

**Key characteristics:**
- **Asynchronous** — the caller sends it and moves on, no return value
- **Mutates workflow state** — the workflow receives the signal and can update internal variables, unblock waiting logic, etc.
- **Durable** — Temporal guarantees delivery even if the worker is temporarily down

**Example — payment webhook pushes result into the order workflow:**

```java
@SignalMethod
void updatePaymentStatus(PaymentResult result);

// Called from webhook handler:
existing.updatePaymentStatus(new PaymentResult(true, "txn_123", null));
```

### Query Method (`@QueryMethod`)

A query is a **synchronous read of workflow state** from the outside. It lets you peek into a running workflow without affecting it.

**Key characteristics:**
- **Synchronous** — returns a value to the caller
- **Read-only** — must not mutate workflow state or have side effects
- **Runs against current state** — reflects the workflow's state at that moment

**Example — API returns current order status:**

```java
@QueryMethod
OrderStatus getStatus();

// Called from REST controller:
OrderStatus status = existing.getStatus();
```

### Comparison Table

| | Signal | Query |
|---|---|---|
| Direction | External → Workflow | External → Workflow → Response |
| Returns value? | No (void) | Yes |
| Mutates state? | Yes | No (read-only) |
| Use case | Push events/data in | Read current state out |
| Example | Payment webhook result | "What's my order status?" |

### Workflow Method (`@WorkflowMethod`)

The entry point that starts the workflow. The main orchestration method that runs the saga from start to finish.

---

## 4. Activity Methods vs Workflow Methods

### Workflow — Three Method Types

| Annotation | Purpose | Direction |
|---|---|---|
| `@WorkflowMethod` | Entry point, starts the workflow | External → Workflow |
| `@SignalMethod` | Push async events into a running workflow | External → Workflow (fire-and-forget) |
| `@QueryMethod` | Read workflow state without side effects | External → Workflow → Response |

### Activity — One Method Type

| Annotation | Purpose | Direction |
|---|---|---|
| `@ActivityMethod` | Execute a single unit of work | Workflow → Activity → Response |

Activities are short-lived, stateless function calls. They do one thing and return. There's no need to signal or query them because they're not long-running.

```java
@ActivityInterface
public interface InventoryActivity {
    InventoryReservation reserve(String orderId, List<CartItem> items);
    void release(String orderId, List<CartItem> items);
    void confirmDeduction(String orderId);
}
```

### Why No Signals or Queries on Activities?

- Activities are called *by* the workflow, not by external systems
- They run, return a result (or throw), and they're done
- If you need to wait for an external event (like a payment webhook), that waiting happens in the *workflow* via a signal — not in the activity
- If you need to check status, you query the *workflow* — the activity doesn't hold state between calls

**Think of it this way:** Workflows are the orchestrators (long-lived, interactive). Activities are the workers (short-lived, do-one-thing). The rich interaction model (signal, query) only makes sense for the orchestrator.


---

## 5. BigDecimal

`BigDecimal` is Java's class for precise decimal arithmetic. `float` and `double` have rounding errors due to binary floating-point representation:

```java
System.out.println(0.1 + 0.2);  // 0.30000000000000004  — wrong!

BigDecimal a = new BigDecimal("0.1");
BigDecimal b = new BigDecimal("0.2");
System.out.println(a.add(b));    // 0.3  — exact
```

Use it whenever precision matters — money, financial calculations, pricing. You never want a customer charged `$9.999999997` instead of `$10.00`.

---

## 6. Java Records

A `record` (Java 16+) is a concise way to define an immutable data class. It auto-generates the constructor, getters, `equals()`, `hashCode()`, and `toString()`.

**Without record (traditional class):**

```java
public class CartItem {
    private final String sku;
    private final int quantity;
    private final BigDecimal price;

    public CartItem(String sku, int quantity, BigDecimal price) {
        this.sku = sku;
        this.quantity = quantity;
        this.price = price;
    }

    public String getSku() { return sku; }
    public int getQuantity() { return quantity; }
    public BigDecimal getPrice() { return price; }

    @Override public boolean equals(Object o) { /* ... */ }
    @Override public int hashCode() { /* ... */ }
    @Override public String toString() { /* ... */ }
}
```

**With record — same thing in 5 lines:**

```java
public record CartItem(
    String sku,
    int quantity,
    BigDecimal price
) {}
```

**Key characteristics:**
- **Immutable** — fields are `final`, no setters
- **Accessor methods** use field names directly: `item.sku()` not `item.getSku()`
- **Transparent** — what you see in the declaration is exactly what the class contains
- Ideal for DTOs, value objects, and model classes
