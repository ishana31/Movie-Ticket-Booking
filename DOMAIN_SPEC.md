# Domain Specification: MovieMatic

## 1. Domain Entities & Invariants

### 1.1 Coupon Entity (`coupons`)
Represents promotional codes that grant percentage or flat deductions on ticket purchases.

| Field | Type | Invariant / Validation | Description |
|---|---|---|---|
| `id` | `Long` | Primary Key, Auto-increment | Unique identifier |
| `code` | `String` | UNIQUE, NOT NULL, Evaluated case-insensitively | Promotional code (e.g., `SAVE20`) |
| `discount_type` | `DiscountType` (Enum) | NOT NULL, Values: `PERCENTAGE`, `FLAT` | Discount calculation mechanism |
| `discount_value` | `double` | NOT NULL, > 0.0 | Numeric percentage (e.g. 20.0) or flat monetary deduction (e.g. 50.0) |
| `min_order_amount` | `Double` | Nullable, >= 0.0 | Minimum booking spend required to apply coupon |
| `valid_until` | `LocalDateTime` | Nullable | Expiration timestamp; coupon invalid if `valid_until < NOW` |
| `usage_limit` | `Integer` | Nullable, >= 1 | Maximum allowable redemptions across all orders |
| `used_count` | `int` | NOT NULL, Default: 0 | Number of times this coupon has been applied |
| `is_active` | `boolean` | NOT NULL, Default: true | Operational toggle for coupon enablement |

#### Invariants:
1. `code` must be unique across all coupons.
2. If `usage_limit` is set, coupon is rejected when `used_count >= usage_limit`.
3. If `valid_until` is set, coupon is rejected when `valid_until < NOW()`.
4. If `min_order_amount` is set, order gross total must be `>= min_order_amount`.
5. Discounts are capped at the gross total amount (cannot produce negative payable totals).

---

### 1.2 Booking Entity (`bookings` / `booking`)
Represents an individual ticket reservation made by an authenticated user for a specific show.

| Field | Type | Invariant / Validation | Description |
|---|---|---|---|
| `id` | `Long` | Primary Key, Auto-increment | Booking ID |
| `user` | `User` | NOT NULL, ManyToOne | Purchasing user |
| `show` | `Show` | NOT NULL, ManyToOne | Reserved show |
| `seatNumbers` | `String` | NOT NULL, Comma-delimited (e.g. `A1,A2`) | Reserved seat numbers |
| `totalAmount` | `double` | NOT NULL, >= 0.0 | Final payable total amount after discounts |
| `coupon_code` | `String` | Nullable | Applied promotional coupon code |
| `discount_amount` | `double` | NOT NULL, Default: 0.0 | Deducted discount amount |
| `bookingTime` | `LocalDateTime` | NOT NULL | Creation timestamp (populated via `@PrePersist`) |

---

### 1.3 Show Entity (`show`)
Represents an auditorium screening of a movie.

| Field | Type | Description |
|---|---|---|
| `id` | `Long` | Show ID |
| `movie` | `Movie` | Associated Movie |
| `showDate` | `LocalDate` | Date of screening |
| `showTime` | `LocalTime` | Time of screening |
| `screen` | `String` | Screen / Auditorium name |
| `price` | `double` | Price per seat |

---

## 2. Promotional Discount Business Rules

### Rule 1: Case-Insensitivity
All coupon lookups evaluate the input code ignoring casing (`save20` == `SAVE20`). Codes are stored in uppercase for consistency.

### Rule 2: Server-Side Recalculation (Anti-Tampering)
Client-side amounts sent in booking requests are discarded. The server computes:
```
grossTotal = show.price * selectedSeats.length
discountAmount = calculateDiscount(coupon, grossTotal)
finalAmount = grossTotal - discountAmount
```

### Rule 3: Single Coupon Per Order
Each booking reservation allows at most one applied coupon code.

### Rule 4: Usage Limit Tracking
When a booking is confirmed with a valid coupon, `used_count` is incremented and persisted atomically within the booking transaction.
