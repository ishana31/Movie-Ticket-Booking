# Architecture Documentation

## 1. System Overview
**MovieMatic** is an enterprise-grade, full-stack movie ticket booking application built on **Spring Boot 3.5**, **Spring Data JPA**, and **Thymeleaf + Bootstrap 5**. The platform provides separate portals for **Admin** (movie catalog, show scheduling, system-wide booking audits) and **User** (movie discovery, interactive seat selection, coupon discounts, Razorpay checkout, and ticket PDF generation).

---

## 2. Layering Architecture & Boundaries

The codebase strictly adheres to standard Spring Boot layered architectural conventions:

```
[ HTTP Clients / Browsers ]
         │
         ▼
[ Presentation Layer: Controllers ]
   ├── UserController (Customer browsing, booking, coupon validation)
   ├── AuthController (Login, registration, session management)
   ├── MovieController & ShowController & BookingController (Admin operations)
         │
         ▼
[ Service Layer: Business Logic & Invariants ]
   ├── CouponService (Promotional discount engine, limit tracking)
   ├── BookingService (Seat allocation, PDF generation, revenue calculation)
   ├── MovieService & ShowService (Catalog management)
   ├── UserService (Authentication & profile handling)
         │
         ▼
[ Data Access Layer: Repositories (Spring Data JPA) ]
   ├── CouponRepository (caching, case-insensitive lookup)
   ├── BookingRepository, MovieRepository, ShowRepository, UserRepository
         │
         ▼
[ Database: PostgreSQL / MySQL ]
```

### Layer Responsibilities
- **Controllers (`com.MovieMatic.controller`)**: Expose REST and HTML-rendering endpoints. Deserialize request bodies into DTOs, delegate business logic to services, and format standardized responses (`ResponseEntity`).
- **Services (`com.MovieMatic.service`)**: Encapsulate transaction boundaries (`@Transactional`), domain validations, mathematical computations, and domain invariants.
- **Repositories (`com.MovieMatic.repository`)**: Spring Data JPA interfaces abstracting CRUD operations, derived queries, and custom JPQL.
- **Entities (`com.MovieMatic.model`)**: JPA entities mapping relational tables (`coupons`, `bookings`, `shows`, `movies`, `users`).
- **DTOs (`com.MovieMatic.dto`)**: Strongly-typed request and response contracts decoupled from JPA persistence models.
- **Exceptions (`com.MovieMatic.exception`)**: Domain-specific unchecked exceptions (e.g., `CouponValidationException`).

---

## 3. Coupon & Promotional Discount Engine Design

### Core Requirements
1. **Case-Insensitive Resolution**: Coupon codes are evaluated case-insensitively (e.g., `save20` matches `SAVE20`).
2. **Server-Side Recalculation**: Prices and discounts must never be trusted from the client. Discounts are verified and calculated server-side during both initial validation (`POST /user/coupons/validate`) and booking creation (`POST /user/bookings`).
3. **Discount Strategies**:
   - `PERCENTAGE`: Calculated as `(totalAmount * discountValue) / 100.0`.
   - `FLAT`: Deducted directly as `discountValue`.
   - Capped: Discounts cannot exceed the order total amount. Final payable amounts cannot fall below 0.00.
4. **Usage Limit & Expiration**:
   - Expired coupons (`valid_until < NOW`) are rejected.
   - Exhausted coupons (`used_count >= usage_limit`) are rejected.
   - Deactivated coupons (`is_active = false`) are rejected.
5. **Spend Threshold**: Orders failing to meet `min_order_amount` are rejected with descriptive messages (`Minimum booking amount of ₹XXX.XX required.`).
6. **Usage Counter Tracking**: Successfully applied coupons increment `used_count` upon booking reservation.

---

## 4. HTTP Status Conventions & Error Handling

- **`200 OK`**: Successful validation or booking creation.
  - Coupon Validation: `{ "valid": true, "discountAmount": 100.0, "finalAmount": 400.0 }`
  - Booking Creation: `{ "bookingId": 1, "totalAmount": 400.0, "discountAmount": 100.0 }`
- **`400 Bad Request`**: Validation failures or invalid coupon codes.
  - Expiry or invalid code: `{ "message": "Invalid or expired coupon code" }`
  - Threshold shortfall: `{ "message": "Minimum booking amount of ₹300.00 required." }`
- **`401 Unauthorized`**: Unauthenticated access to protected user/admin routes.
- **`500 Internal Server Error`**: Unexpected system or persistence errors.

---

## 5. Security Architecture

Spring Security (`SecurityConfig.java`) enforces role-based access:
- `/admin/**` requires `ROLE_ADMIN`.
- `/user/**` requires `ROLE_USER`.
- Public paths (`/`, `/login`, `/register`, `/css/**`, `/js/**`, `/reset-password`, `/send-otp`) are permitted to all.
- CSRF is disabled for API endpoints in development environment.

<!-- Last verified by CodeFactoryAgent -->
