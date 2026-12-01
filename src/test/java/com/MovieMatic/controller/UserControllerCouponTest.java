package com.MovieMatic.controller;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import org.mockito.MockitoAnnotations;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.test.web.servlet.MockMvc;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import com.MovieMatic.dto.BookingRequest;
import com.MovieMatic.dto.BookingResponse;
import com.MovieMatic.dto.CouponValidateResponse;
import com.MovieMatic.exception.CouponValidationException;
import com.MovieMatic.model.Booking;
import com.MovieMatic.model.Coupon;
import com.MovieMatic.model.DiscountType;
import com.MovieMatic.model.Movie;
import com.MovieMatic.model.Show;
import com.MovieMatic.service.BookingService;
import com.MovieMatic.service.CouponService;
import com.MovieMatic.service.EmailService;
import com.MovieMatic.service.MovieService;
import com.MovieMatic.service.ShowService;
import com.MovieMatic.service.UserService;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.Collections;

/**
 * Unit and standalone MockMvc tests verifying REST endpoints for coupon validation
 * and booking creation under the MovieMatic ticket booking engine.
 *
 * @author CodeFactoryAgent
 */
class UserControllerCouponTest {

    private static final Logger log = LoggerFactory.getLogger(UserControllerCouponTest.class);

    private MockMvc couponMockMvc;

    @Mock
    private CouponService couponService;

    @Mock
    private UserService userService;

    @Mock
    private ShowService showService;

    @Mock
    private BookingService bookingService;

    @Mock
    private EmailService emailService;

    @Mock
    private MovieService movieService;

    @InjectMocks
    private CouponController couponController;

    @InjectMocks
    private UserController userController;

    private com.MovieMatic.model.User domainUser;
    private UserDetails userDetails;
    private Show testShow;

    @BeforeEach
    void setUp() {
        MockitoAnnotations.openMocks(this);
        couponMockMvc = MockMvcBuilders.standaloneSetup(couponController).build();

        domainUser = new com.MovieMatic.model.User();
        domainUser.setId(10L);
        domainUser.setEmail("customer@moviematic.com");
        domainUser.setName("Jane Customer");

        userDetails = new User("customer@moviematic.com", "secret",
                Collections.emptyList());

        Movie movie = new Movie();
        movie.setId(1L);
        movie.setTitle("Interstellar");

        testShow = new Show();
        testShow.setId(1L);
        testShow.setMovie(movie);
        testShow.setPrice(250.0);
        testShow.setScreen("Screen IMAX");
        testShow.setShowDate(LocalDate.now().plusDays(1));
        testShow.setShowTime(LocalTime.of(19, 0));

        when(userService.findByEmail("customer@moviematic.com")).thenReturn(domainUser);
        when(showService.getShowById(1L)).thenReturn(testShow);
    }

    @Test
    @DisplayName("POST /user/coupons/validate returns 200 OK with discount calculation for valid SAVE20")
    void testValidateCouponEndpointSuccess() throws Exception {
        log.info("Executing testValidateCouponEndpointSuccess");
        CouponValidateResponse expected = new CouponValidateResponse(true, 100.0, 400.0);
        when(couponService.validateCoupon("SAVE20", 500.0)).thenReturn(expected);

        String jsonRequest = "{\"code\": \"SAVE20\", \"totalAmount\": 500.0}";

        couponMockMvc.perform(post("/user/coupons/validate")
                .contentType(MediaType.APPLICATION_JSON)
                .content(jsonRequest))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.valid").value(true))
                .andExpect(jsonPath("$.discountAmount").value(100.0))
                .andExpect(jsonPath("$.finalAmount").value(400.0));
    }

    @Test
    @DisplayName("POST /user/coupons/validate returns 400 Bad Request when coupon is expired or invalid")
    void testValidateCouponEndpointInvalidOrExpired() throws Exception {
        log.info("Executing testValidateCouponEndpointInvalidOrExpired");
        when(couponService.validateCoupon("EXPIRED10", 500.0))
                .thenThrow(new CouponValidationException("Invalid or expired coupon code"));

        String jsonRequest = "{\"code\": \"EXPIRED10\", \"totalAmount\": 500.0}";

        couponMockMvc.perform(post("/user/coupons/validate")
                .contentType(MediaType.APPLICATION_JSON)
                .content(jsonRequest))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Invalid or expired coupon code"));
    }

    @Test
    @DisplayName("POST /user/coupons/validate returns 400 Bad Request when minimum spend threshold is unmet")
    void testValidateCouponEndpointThresholdUnmet() throws Exception {
        log.info("Executing testValidateCouponEndpointThresholdUnmet");
        when(couponService.validateCoupon("SAVE20", 200.0))
                .thenThrow(new CouponValidationException("Minimum booking amount of ₹300.00 required."));

        String jsonRequest = "{\"code\": \"SAVE20\", \"totalAmount\": 200.0}";

        couponMockMvc.perform(post("/user/coupons/validate")
                .contentType(MediaType.APPLICATION_JSON)
                .content(jsonRequest))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Minimum booking amount of ₹300.00 required."));
    }

    @Test
    @DisplayName("createBooking with valid coupon recalculates discount, increments redemption, and returns 200")
    void testCreateBookingWithValidCouponDirect() {
        log.info("Executing testCreateBookingWithValidCouponDirect");
        Coupon coupon = new Coupon("SAVE20", DiscountType.PERCENTAGE, 20.0, 300.0,
                LocalDateTime.now().plusMonths(1), 100, 1, true);

        // 2 seats * 250 = 500 gross; 20% = 100 discount; final = 400
        when(couponService.applyAndRedeemCoupon("SAVE20", 500.0)).thenReturn(coupon);
        when(couponService.calculateDiscountAmount(coupon, 500.0)).thenReturn(100.0);

        BookingRequest request = new BookingRequest(1L, "A1,A2", "SAVE20");
        ResponseEntity<?> response = userController.createBooking(request, userDetails);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertTrue(response.getBody() instanceof BookingResponse);
        BookingResponse bookingResponse = (BookingResponse) response.getBody();
        assertNotNull(bookingResponse);
        assertEquals(400.0, bookingResponse.getTotalAmount());
        assertEquals(100.0, bookingResponse.getDiscountAmount());

        verify(bookingService).saveBooking(any(Booking.class));
        verify(emailService).sendBookingConfirmationEmail(any(), eq("customer@moviematic.com"));
    }

    @Test
    @DisplayName("createBooking without coupon applies full price and returns 200")
    void testCreateBookingWithoutCouponDirect() {
        log.info("Executing testCreateBookingWithoutCouponDirect");
        BookingRequest request = new BookingRequest(1L, "A1,A2", null);
        ResponseEntity<?> response = userController.createBooking(request, userDetails);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertTrue(response.getBody() instanceof BookingResponse);
        BookingResponse bookingResponse = (BookingResponse) response.getBody();
        assertNotNull(bookingResponse);
        assertEquals(500.0, bookingResponse.getTotalAmount());
        assertEquals(0.0, bookingResponse.getDiscountAmount());

        verify(bookingService).saveBooking(any(Booking.class));
    }

    @Test
    @DisplayName("createBooking with invalid coupon returns 400 Bad Request")
    void testCreateBookingWithInvalidCouponDirect() {
        log.info("Executing testCreateBookingWithInvalidCouponDirect");
        when(couponService.applyAndRedeemCoupon("INVALID", 500.0))
                .thenThrow(new CouponValidationException("Invalid or expired coupon code"));

        BookingRequest request = new BookingRequest(1L, "A1,A2", "INVALID");
        ResponseEntity<?> response = userController.createBooking(request, userDetails);

        assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
    }
}
