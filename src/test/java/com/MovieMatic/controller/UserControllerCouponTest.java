package com.MovieMatic.controller;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyDouble;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.HashMap;
import java.util.Map;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.userdetails.UserDetails;

import com.MovieMatic.dto.BookingResponse;
import com.MovieMatic.dto.CouponValidateRequest;
import com.MovieMatic.dto.CouponValidateResponse;
import com.MovieMatic.exception.CouponValidationException;
import com.MovieMatic.model.Booking;
import com.MovieMatic.model.Coupon;
import com.MovieMatic.model.DiscountType;
import com.MovieMatic.model.Movie;
import com.MovieMatic.model.Show;
import com.MovieMatic.model.User;
import com.MovieMatic.service.BookingService;
import com.MovieMatic.service.CouponService;
import com.MovieMatic.service.EmailService;
import com.MovieMatic.service.MovieService;
import com.MovieMatic.service.ShowService;
import com.MovieMatic.service.UserService;

/**
 * Controller unit tests verifying REST API contracts for coupon validation
 * and booking reservations with discount handling.
 *
 * @author CodeFactoryAgent
 */
@ExtendWith(MockitoExtension.class)
public class UserControllerCouponTest {

    private static final Logger log = LoggerFactory.getLogger(UserControllerCouponTest.class);

    @Mock
    private MovieService movieService;

    @Mock
    private ShowService showService;

    @Mock
    private UserService userService;

    @Mock
    private BookingService bookingService;

    @Mock
    private EmailService emailService;

    @Mock
    private CouponService couponService;

    @Mock
    private UserDetails userDetails;

    @InjectMocks
    private UserController userController;

    private User testUser;
    private Show testShow;
    private Movie testMovie;

    @BeforeEach
    void setUp() {
        testUser = new User();
        testUser.setId(1L);
        testUser.setName("Alice");
        testUser.setEmail("alice@example.com");

        testMovie = new Movie();
        testMovie.setId(1L);
        testMovie.setTitle("Inception");

        testShow = new Show();
        testShow.setId(1L);
        testShow.setMovie(testMovie);
        testShow.setPrice(250.0);
        testShow.setScreen("Screen 1");
        testShow.setShowDate(LocalDate.now().plusDays(1));
        testShow.setShowTime(LocalTime.of(18, 30));
    }

    @Test
    @DisplayName("POST /user/coupons/validate: returns 200 OK with discount details on valid coupon")
    void testValidateCoupon_Success() {
        log.info("Running testValidateCoupon_Success");
        CouponValidateResponse expected = new CouponValidateResponse(true, 100.0, 400.0);
        when(couponService.validateCoupon("SAVE20", 500.0)).thenReturn(expected);

        CouponValidateRequest request = new CouponValidateRequest("SAVE20", 500.0);
        ResponseEntity<?> responseEntity = userController.validateCoupon(request);

        assertEquals(HttpStatus.OK, responseEntity.getStatusCode());
        assertNotNull(responseEntity.getBody());
        CouponValidateResponse actual = (CouponValidateResponse) responseEntity.getBody();
        assertEquals(true, actual.isValid());
        assertEquals(100.0, actual.getDiscountAmount(), 0.001);
        assertEquals(400.0, actual.getFinalAmount(), 0.001);
    }

    @Test
    @DisplayName("POST /user/coupons/validate: returns 400 Bad Request with message on expired or invalid coupon")
    void testValidateCoupon_ExpiredOrInvalid() {
        log.info("Running testValidateCoupon_ExpiredOrInvalid");
        when(couponService.validateCoupon("EXPIRED", 500.0))
                .thenThrow(new CouponValidationException("Invalid or expired coupon code"));

        CouponValidateRequest request = new CouponValidateRequest("EXPIRED", 500.0);
        ResponseEntity<?> responseEntity = userController.validateCoupon(request);

        assertEquals(HttpStatus.BAD_REQUEST, responseEntity.getStatusCode());
        @SuppressWarnings("unchecked")
        Map<String, String> body = (Map<String, String>) responseEntity.getBody();
        assertNotNull(body);
        assertEquals("Invalid or expired coupon code", body.get("message"));
    }

    @Test
    @DisplayName("POST /user/coupons/validate: returns 400 Bad Request when minimum spend threshold not met")
    void testValidateCoupon_BelowMinimumSpend() {
        log.info("Running testValidateCoupon_BelowMinimumSpend");
        when(couponService.validateCoupon("SAVE20", 200.0))
                .thenThrow(new CouponValidationException("Minimum booking amount of ₹300.00 required."));

        CouponValidateRequest request = new CouponValidateRequest("SAVE20", 200.0);
        ResponseEntity<?> responseEntity = userController.validateCoupon(request);

        assertEquals(HttpStatus.BAD_REQUEST, responseEntity.getStatusCode());
        @SuppressWarnings("unchecked")
        Map<String, String> body = (Map<String, String>) responseEntity.getBody();
        assertNotNull(body);
        assertEquals("Minimum booking amount of ₹300.00 required.", body.get("message"));
    }

    @Test
    @DisplayName("POST /user/bookings: returns 200 OK with bookingId, discounted totalAmount, and discountAmount")
    void testCreateBooking_WithValidCoupon() {
        log.info("Running testCreateBooking_WithValidCoupon");
        when(userDetails.getUsername()).thenReturn("alice@example.com");
        when(userService.findByEmail("alice@example.com")).thenReturn(testUser);
        when(showService.getShowById(1L)).thenReturn(testShow);

        Coupon appliedCoupon = new Coupon("SAVE20", DiscountType.PERCENTAGE, 20.0, 300.0, null, 100, true);
        when(couponService.applyCouponForBooking(eq("SAVE20"), anyDouble())).thenReturn(appliedCoupon);
        when(couponService.calculateDiscount(any(Coupon.class), anyDouble())).thenReturn(100.0);

        Map<String, Object> bookingPayload = new HashMap<>();
        bookingPayload.put("showId", 1L);
        bookingPayload.put("seatNumbers", "A1,A2"); // 2 seats * 250 = 500
        bookingPayload.put("couponCode", "SAVE20");

        ResponseEntity<?> responseEntity = userController.createBooking(bookingPayload, userDetails);

        assertEquals(HttpStatus.OK, responseEntity.getStatusCode());
        BookingResponse response = (BookingResponse) responseEntity.getBody();
        assertNotNull(response);
        assertEquals(400.0, response.getTotalAmount(), 0.001);
        assertEquals(100.0, response.getDiscountAmount(), 0.001);
        verify(bookingService).saveBooking(any(Booking.class));
    }

    @Test
    @DisplayName("POST /user/bookings: returns 200 OK with full price when no coupon is applied")
    void testCreateBooking_WithoutCoupon() {
        log.info("Running testCreateBooking_WithoutCoupon");
        when(userDetails.getUsername()).thenReturn("alice@example.com");
        when(userService.findByEmail("alice@example.com")).thenReturn(testUser);
        when(showService.getShowById(1L)).thenReturn(testShow);

        Map<String, Object> bookingPayload = new HashMap<>();
        bookingPayload.put("showId", 1L);
        bookingPayload.put("seatNumbers", "A1,A2");

        ResponseEntity<?> responseEntity = userController.createBooking(bookingPayload, userDetails);

        assertEquals(HttpStatus.OK, responseEntity.getStatusCode());
        BookingResponse response = (BookingResponse) responseEntity.getBody();
        assertNotNull(response);
        assertEquals(500.0, response.getTotalAmount(), 0.001);
        assertEquals(0.0, response.getDiscountAmount(), 0.001);
        verify(bookingService).saveBooking(any(Booking.class));
    }

    @Test
    @DisplayName("POST /user/bookings: returns 400 Bad Request if invalid coupon is passed during booking creation")
    void testCreateBooking_WithInvalidCoupon_Fails() {
        log.info("Running testCreateBooking_WithInvalidCoupon_Fails");
        when(userDetails.getUsername()).thenReturn("alice@example.com");
        when(userService.findByEmail("alice@example.com")).thenReturn(testUser);
        when(showService.getShowById(1L)).thenReturn(testShow);

        when(couponService.applyCouponForBooking(eq("BADCODE"), anyDouble()))
                .thenThrow(new CouponValidationException("Invalid or expired coupon code"));

        Map<String, Object> bookingPayload = new HashMap<>();
        bookingPayload.put("showId", 1L);
        bookingPayload.put("seatNumbers", "A1,A2");
        bookingPayload.put("couponCode", "BADCODE");

        ResponseEntity<?> responseEntity = userController.createBooking(bookingPayload, userDetails);

        assertEquals(HttpStatus.BAD_REQUEST, responseEntity.getStatusCode());
        @SuppressWarnings("unchecked")
        Map<String, String> body = (Map<String, String>) responseEntity.getBody();
        assertNotNull(body);
        assertEquals("Invalid or expired coupon code", body.get("message"));
    }
}
