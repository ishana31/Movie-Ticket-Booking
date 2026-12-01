# 🎬 MovieMatic – Movie Ticket Booking Application

**MovieMatic** is a full-stack movie ticket booking web application built using **Spring Boot (Java)** for the backend and **Thymeleaf + Bootstrap** for the frontend. The platform supports two separate portals for **Admin** and **User**, each with customized dashboards, functionalities, and workflows.

---

## 🚀 Features at a Glance

- Role-based authentication: Admin & User
- Movie and Show management (CRUD) for Admin
- Dynamic Admin Dashboard with revenue, booking stats
- User dashboard with carousels and movie discovery
- Interactive seat selection and Razorpay integration
- **Promotional Discount & Coupon Engine** (Percentage & Flat discounts, minimum spend thresholds, usage limits, case-insensitive codes)
- Email ticket confirmation and PDF download
- Responsive UI with Bootstrap
- Secure login and password reset via OTP

---

## 🎟️ Coupon & Promotional Discount Engine

MovieMatic supports promotional discounts during checkout:
- **Coupon Types**: Percentage-based (e.g. 20% off) and Flat-rate (e.g. ₹50 off).
- **Validation Engine**: Real-time server-side validation ensuring:
  - Case-insensitive promo code resolution (e.g. `save20` matches `SAVE20`).
  - Active status verification (`is_active = true`).
  - Expiry checks against current timestamp (`valid_until`).
  - Usage quota enforcement (`used_count < usage_limit`).
  - Minimum booking spend threshold validation (e.g., minimum ₹300.00 required).
- **Anti-Tampering Price Calculation**: Total amounts and discounts are recomputed server-side during booking persistence.
- **Interactive Checkout Modal**: Real-time discount line-item breakdown and updated payable total.

---

## 🛠️ Technologies Used

- **Backend:** Spring Boot, Java, Spring Security, Spring Data JPA
- **Frontend:** Thymeleaf, HTML5, CSS3, Bootstrap 5, jQuery
- **Database:** MySQL/PostgreSQL
- **Email & PDF:** JavaMailSender, OpenPDF, iText/Apache PDFBox, ZXing for QR Code
- **Payment:** Razorpay integration
- **Security:** Role-based login, OTP password reset

---

## 👤 Admin Role: Features and Flow

The **Admin** is responsible for managing all data and monitoring platform usage.

### Dashboard
- Displays total bookings, revenue, movies, and shows
- Shows recent activity: latest movies/shows/bookings

### 🎞️ Movie Management
- Add/Edit/Delete/Search movies
- Upload poster and background images (stored as BLOBs)

### 📅 Show Management
- Add/Edit/Delete shows
- Set show time, screen, date, price, and linked movie

### 🎟️ Booking Management
- View all bookings, search/filter by user/movie/date
- View user info and delete bookings if needed

### 🔒 Security
- Role-based access and secure session management
- Sidebar navigation for quick access to all sections

---

## 🙋‍♂️ User Role: Features and Flow

The **User** experiences a smooth, engaging interface to explore and book movie tickets.

### 🏠 Dashboard
- Scrollable carousels for featured, top, and upcoming movies
- Visual UI encouraging movie discovery

### 🔍 Movie Discovery
- Browse All Movies page
- Filter by genre or search by name
- View detailed movie pages with cast, synopsis, shows

### 🎫 Booking & Coupon Flow
- Direct access via `/user/book?showId={id}` or show details
- Interactive seat layout: select, view price, and confirm
- Checkout modal with promo code entry (e.g., `SAVE20`)
- Real-time discount calculation and updated total
- Razorpay integration for secure transactions
- Booking summary with selected seats and total amount

### 📧 Email + PDF Ticket
- Booking confirmation sent via email
- PDF ticket available for download anytime

### 👤 Profile Management
- Update personal details and password
- “Forgot Password” with OTP email verification

### 📱 Fully Responsive UI
- Works smoothly across mobile, tablet, and desktop devices

---

## 🧾 Summary Table – Admin vs. User

| Feature/Section     | Admin Capabilities                                    | User Capabilities                                      |
|---------------------|--------------------------------------------------------|--------------------------------------------------------|
| **Dashboard**       | View stats, recent movies/shows/bookings              | View carousels, top movies, upcoming releases         |
| **Movie Management**| Add, edit, delete, search movies                      | Browse, search, filter movies                         |
| **Show Management** | Add, edit, delete shows                               | View shows, book tickets                              |
| **Coupons & Promos**| Configure & monitor discount coupons                   | Apply promo codes, view real-time savings             |
| **Booking Management**| View all bookings, delete, view user info          | View, delete own bookings, download PDF               |
| **Profile Management**| (Optional)                                          | Update profile, change password, OTP reset            |
| **Payments**        | View revenue stats                                    | Razorpay checkout for booking                         |
| **Email Integration**| Optional for alerts                                  | Confirmation emails for bookings & reset              |
| **Security**        | Role-based control, session handling                  | Secure login, OTP reset                               |

---

## 🔐 Security Highlights

- JWT or session-based login
- Passwords encrypted using BCrypt
- OTP-based password recovery
- Admin features protected by role-based access control
