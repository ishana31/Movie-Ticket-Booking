# Architecture Specification - MovieMatic

## Overview
MovieMatic is an enterprise-grade movie ticket reservation and management web application constructed on Spring Boot 3, Spring Security, Spring Data JPA, and Thymeleaf + Bootstrap frontend templates.

## Layering Architecture
The system follows a strict layered architectural pattern:
1. **Controller Layer (`com.MovieMatic.controller`)**:
   - `UserController`: Customer-facing endpoints for movie discovery, booking flows, promotional coupon validation, profile management, and ticket downloads.
   - `BookingController`: Administrative booking overviews, auditing, and deletion.
   - `MovieController`: Film catalog CRUD operations and multimedia BLOB streaming.
   - `ShowController`: Screening schedule management and seat occupancy queries.
   - `AuthController`: User authentication, session management, and self-registration.
   - `PasswordResetController`: OTP dispatch and password modification flows.
   - `paymentTransactionController`: Razorpay payment order initiation.
   - `EmailController`: Asynchronous notification dispatch.
2. **Service Layer (`com.MovieMatic.service`)**:
   - `CouponService`: Validates promotional coupon codes, calculates flat and percentage discounts, enforces expiration dates, usage limits, and order spend minimums.
   - `BookingService`: Manages booking transactions, PDF generation, and seat allocation auditing.
   - `MovieService` & `ShowService`: Film and screening domain logic.
   - `UserService`: User account management and profile modifications.
3. **Repository Layer (`com.MovieMatic.repository`)**:
   - Spring Data JPA repositories interfacing with relational storage (H2 in-memory for testing, MySQL/PostgreSQL in production).
4. **Domain Entity Model (`com.MovieMatic.model`)**:
   - `Coupon`: Promotional discount rules, limits, validity windows, and counter.
   - `Booking`: Ticket reservation records linked to users, shows, seats, and discounts.
   - `Movie`, `Show`, `User`, `DiscountType`.

## HTTP Status Conventions & Error Handling
- `200 OK`: Successful resource retrieval, validation, or mutation returning JSON responses.
- `400 Bad Request`: Validation failure (e.g. invalid/expired coupon code or minimum booking spend unmet). Returns `{ "message": "<explanation>" }`.
- `401 Unauthorized`: Unauthenticated access attempt to protected user or admin routes.
- `403 Forbidden`: Authenticated user lacking the required role (`ROLE_ADMIN` vs `ROLE_USER`).
- `404 Not Found`: Target resource (movie, show, booking) does not exist.
- `500 Internal Server Error`: Unhandled infrastructure or database exceptions.

## Security Conventions
- Spring Security filter chain enforcing role-based authorization:
  - `/admin/**` -> `ROLE_ADMIN`
  - `/user/**` -> `ROLE_USER`
  - `/`, `/login`, `/register`, `/reset-password`, `/send-otp`, `/css/**`, `/js/**` -> public access
- Passwords hashed with BCrypt.
