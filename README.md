# 🎬 MovieMatic – Movie Ticket Booking Application

**MovieMatic** is a full-stack movie ticket booking web application built using **Spring Boot (Java)** for the backend and **Thymeleaf + Bootstrap** for the frontend. The platform supports two separate portals for **Admin** and **User**, each with customized dashboards, functionalities, and workflows.

---

## 🚀 Features at a Glance

- Role-based authentication: Admin & User
- Movie and Show management (CRUD) for Admin
- Dynamic Admin Dashboard with revenue, booking stats
- User dashboard with carousels and movie discovery
- Interactive seat selection and Razorpay integration
- **Promotional Coupon & Discount Engine (KAN-12)**:
  - Real-time coupon validation (`POST /user/coupons/validate`)
  - Percentage and flat rate discounts
  - Minimum order spend threshold enforcement
  - Expiry date and redemption limit tracking
  - Server-side price recalculation during booking (`POST /user/bookings`)
  - Real-time interactive UI updates in checkout modal
- Email ticket confirmation and PDF download
- Responsive UI with Bootstrap
- Secure login and password reset via OTP

---

## 🛠️ Technologies Used

- **Backend:** Spring Boot, Java, Spring Security
- **Frontend:** Thymeleaf, HTML5, CSS3, Bootstrap 5
- **Database:** MySQL/PostgreSQL (H2 for automated testing)
- **Email & PDF:** JavaMailSender, iText/Apache PDFBox, ZXing for QR Code
- **Payment:** Razorpay integration
- **Security:** Role-based login, OTP password reset

---

## 🎟️ Coupon & Promotional Discount Engine (KAN-12)

MovieMatic features an automated promotional discount system that guarantees server-side price integrity:
- **Coupons Table**: Stores codes (`code` UNIQUE, case-insensitive), discount type (`PERCENTAGE`, `FLAT`), discount values, minimum booking thresholds, validity dates, and usage limits.
- **REST Endpoints**:
  - `POST /user/coupons/validate`: Validates code against gross cart total and returns calculated discount and final amount.
  - `POST /user/bookings`: Accepts `showId`, `seatNumbers`, and optional `couponCode`. Recalculates final price server-side, increments redemption count, and saves `coupon_code` and `discount_amount` on the `Booking` entity.
- **User Checkout Flow**:
  - Select seats on `/user/book?showId={id}` or `/user/movie-details/shows/{id}/book`.
  - Open Checkout modal, enter coupon code (e.g. `SAVE20`), and click "Apply".
  - Modal provides real-time discount line item and updated total amount.
  - Alerts user if code is expired, invalid, depleted, or below minimum spend.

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

### 🎫 Booking Flow
- Interactive seat layout: select, view price, and pay
- Promo code entry with instant validation and discount computation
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
| **Coupons**         | Pre-seeded / managed promotional discounts            | Apply promo codes, view discount savings               |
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
- Server-side validation of promotional discounts preventing client manipulation
