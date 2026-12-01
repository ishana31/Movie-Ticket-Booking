# Domain Specification - MovieMatic

## Coupon & Promotional Discount Engine

### Entity: `Coupon`
- **Table**: `coupons`
- **Attributes**:
  - `id` (Long, PK, Auto-increment)
  - `code` (String, Unique, Case-Insensitive promotional code, e.g. "SAVE20")
  - `discount_type` (Enum: `PERCENTAGE`, `FLAT`)
  - `discount_value` (Double, numerical rate, e.g. 20.0 for 20% or 50.0 for ₹50 off)
  - `min_order_amount` (Double, minimum booking spend threshold required to redeem)
  - `valid_until` (LocalDateTime, expiration timestamp beyond which code cannot be used)
  - `usage_limit` (Integer, maximum lifetime redemption count across all users; null = unlimited)
  - `used_count` (int, cumulative count of completed bookings using this coupon)
  - `is_active` (boolean, operational toggle for enabling or disabling coupons)

### Entity: `Booking`
- **Table**: `bookings`
- **Promotional Attributes**:
  - `coupon_code` (String, optional promo code applied to the order)
  - `discount_amount` (double, calculated discount deducted from gross ticket price)
  - `total_amount` (double, net payable total after discount deduction)

### Business Rules & Invariants
1. **Case-Insensitive Code Resolution**:
   - Promo codes are queried ignoring case (`findByCodeIgnoreCaseAndIsActiveTrue`). Entering `save20` is equivalent to `SAVE20`.
2. **Server-Side Discount Recalculation**:
   - Discounts must always be calculated server-side during checkout (`POST /user/bookings`) to prevent client-side price tampering.
3. **Discount Strategies**:
   - `PERCENTAGE`: Calculated as `(grossAmount * discountValue) / 100.0`.
   - `FLAT`: Calculated as `discountValue`.
   - In all cases, discount is capped at gross order value (`Math.min(discount, grossAmount)`).
4. **Minimum Order Spend Threshold**:
   - If `totalAmount < coupon.minOrderAmount`, coupon rejection occurs with error message:
     `Minimum booking amount of ₹<formattedMin> required.`
5. **Expiration Enforcement**:
   - If `LocalDateTime.now().isAfter(coupon.validUntil)`, validation fails with:
     `Invalid or expired coupon code`.
6. **Usage Quota Cap**:
   - If `coupon.usageLimit != null && coupon.usedCount >= coupon.usageLimit`, validation fails with:
     `Invalid or expired coupon code`.
7. **Single Coupon Redemption**:
   - Exactly one promotional coupon may be applied per booking order.
