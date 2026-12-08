package com.MovieMatic;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import java.time.LocalDateTime;
import java.util.Collections;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.core.MethodParameter;
import org.springframework.http.MediaType;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.bind.support.WebDataBinderFactory;
import org.springframework.web.context.request.NativeWebRequest;
import org.springframework.web.method.support.HandlerMethodArgumentResolver;
import org.springframework.web.method.support.ModelAndViewContainer;

import com.MovieMatic.controller.UserController;
import com.MovieMatic.model.*;
import com.MovieMatic.repository.*;
import com.MovieMatic.service.*;

@ExtendWith(MockitoExtension.class)
class CouponServiceTest {

    @Mock private CouponRepository couponRepository;
    @Mock private BookingRepository bookingRepository;
    @Mock private CouponService bookingCouponService;
    @Mock private UserService userService;
    @Mock private ShowService showService;
    @Mock private BookingService controllerBookingService;
    @Mock private EmailService emailService;
    @Mock private CouponService controllerCouponService;

    private CouponService couponService;
    private BookingService bookingService;
    private UserDetails authenticatedPrincipal;
    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        couponService = new CouponService(couponRepository);
        bookingService = new BookingService();
        ReflectionTestUtils.setField(bookingService, "bookingRepository", bookingRepository);
        ReflectionTestUtils.setField(bookingService, "couponService", bookingCouponService);

        UserController userController = new UserController();
        ReflectionTestUtils.setField(userController, "userService", userService);
        ReflectionTestUtils.setField(userController, "showService", showService);
        ReflectionTestUtils.setField(userController, "bookingService", controllerBookingService);
        ReflectionTestUtils.setField(userController, "emailService", emailService);
        ReflectionTestUtils.setField(userController, "couponService", controllerCouponService);

        authenticatedPrincipal = new org.springframework.security.core.userdetails.User(
                "alice@example.com", "secret", Collections.emptyList());
        HandlerMethodArgumentResolver authResolver = new HandlerMethodArgumentResolver() {
            @Override public boolean supportsParameter(MethodParameter p) { return p.hasParameterAnnotation(AuthenticationPrincipal.class); }
            @Override public Object resolveArgument(MethodParameter p, ModelAndViewContainer m, NativeWebRequest w, WebDataBinderFactory b) { return authenticatedPrincipal; }
        };
        mockMvc = MockMvcBuilders.standaloneSetup(userController).setCustomArgumentResolvers(authResolver).build();
    }

    private Coupon coupon(String code, String type, double val, Double min, Double max, LocalDateTime exp, Integer limit, int used) {
        Coupon c = new Coupon();
        c.setId(1L); c.setCode(code); c.setDiscountType(type); c.setDiscountValue(val);
        c.setMinBookingAmount(min); c.setMaxDiscountAmount(max); c.setExpiryDate(exp);
        c.setUsageLimit(limit); c.setUsedCount(used); c.setIsActive(true);
        return c;
    }

    private User sampleUser() { User u = new User(); u.setId(1L); u.setEmail("alice@example.com"); return u; }
    private Show sampleShow() { Show s = new Show(); s.setId(1L); s.setPrice(250.0); return s; }

    @Test
    void validateCoupon_caseInsensitivePercentage_returnsExpectedDiscountAndFinalAmount() {
        when(couponRepository.findByCodeIgnoreCaseAndIsActiveTrue("save20")).thenReturn(Optional.of(
                coupon("SAVE20", Coupon.TYPE_PERCENTAGE, 20.0, 300.0, null, LocalDateTime.now().plusDays(5), 100, 10)));
        CouponService.DiscountResult result = couponService.validateCoupon("save20", 500.0);
        assertEquals("SAVE20", result.couponCode());
        assertEquals(100.0, result.discountAmount());
        assertEquals(400.0, result.finalAmount());
    }

    @Test
    void validateCoupon_percentageWithMaxCap_capsDiscount() {
        when(couponRepository.findByCodeIgnoreCaseAndIsActiveTrue("BIG50")).thenReturn(Optional.of(
                coupon("BIG50", Coupon.TYPE_PERCENTAGE, 50.0, 200.0, 150.0, LocalDateTime.now().plusDays(5), 50, 0)));
        CouponService.DiscountResult result = couponService.validateCoupon("BIG50", 1000.0);
        assertEquals(150.0, result.discountAmount());
        assertEquals(850.0, result.finalAmount());
    }

    @Test
    void validateCoupon_fixedDiscount_clampsToBookingAmount() {
        when(couponRepository.findByCodeIgnoreCaseAndIsActiveTrue("FLAT600")).thenReturn(Optional.of(
                coupon("FLAT600", Coupon.TYPE_FIXED, 600.0, null, null, null, null, 0)));
        CouponService.DiscountResult result = couponService.validateCoupon("FLAT600", 500.0);
        assertEquals(500.0, result.discountAmount());
        assertEquals(0.0, result.finalAmount());
    }

    @Test
    void validateCoupon_expiredCoupon_throwsInvalidOrExpired() {
        when(couponRepository.findByCodeIgnoreCaseAndIsActiveTrue("OLD20")).thenReturn(Optional.of(
                coupon("OLD20", Coupon.TYPE_PERCENTAGE, 20.0, 100.0, null, LocalDateTime.now().minusDays(1), 100, 0)));
        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, () -> couponService.validateCoupon("OLD20", 500.0));
        assertEquals("Invalid or expired coupon code.", ex.getMessage());
    }

    @Test
    void validateCoupon_usageLimitReached_throwsInvalidOrExpired() {
        when(couponRepository.findByCodeIgnoreCaseAndIsActiveTrue("MAXED")).thenReturn(Optional.of(
                coupon("MAXED", Coupon.TYPE_PERCENTAGE, 20.0, 100.0, null, LocalDateTime.now().plusDays(2), 5, 5)));
        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, () -> couponService.validateCoupon("MAXED", 500.0));
        assertEquals("Invalid or expired coupon code.", ex.getMessage());
    }

    @Test
    void validateCoupon_belowMinimumAmount_throwsThresholdMessage() {
        when(couponRepository.findByCodeIgnoreCaseAndIsActiveTrue("SAVE20")).thenReturn(Optional.of(
                coupon("SAVE20", Coupon.TYPE_PERCENTAGE, 20.0, 300.0, null, LocalDateTime.now().plusDays(2), 100, 0)));
        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, () -> couponService.validateCoupon("SAVE20", 250.0));
        assertEquals("Minimum booking amount of 300.00 required.", ex.getMessage());
    }

    @Test
    void redeemCoupon_incrementsUsedCountAndSaves() {
        Coupon c = coupon("SAVE20", Coupon.TYPE_PERCENTAGE, 20.0, 300.0, null, LocalDateTime.now().plusDays(2), 10, 3);
        when(couponRepository.findByCodeIgnoreCaseAndIsActiveTrue("save20")).thenReturn(Optional.of(c));
        when(couponRepository.save(any(Coupon.class))).thenAnswer(inv -> inv.getArgument(0));
        CouponService.DiscountResult result = couponService.redeemCoupon("save20", 500.0);
        assertEquals(4, c.getUsedCount());
        assertEquals(100.0, result.discountAmount());
        assertEquals(400.0, result.finalAmount());
        verify(couponRepository).save(c);
    }

    @Test
    void bookingService_createBooking_appliesServerSideDiscount() {
        when(bookingCouponService.redeemCoupon("SAVE20", 500.0)).thenReturn(new CouponService.DiscountResult("SAVE20", 100.0, 400.0));
        when(bookingRepository.save(any(Booking.class))).thenAnswer(inv -> { Booking b = inv.getArgument(0); b.setId(42L); return b; });
        Booking saved = bookingService.createBooking(sampleUser(), sampleShow(), "A1,A2", "SAVE20");
        assertEquals(42L, saved.getId());
        assertEquals("SAVE20", saved.getCouponCode());
        assertEquals(100.0, saved.getDiscountAmount());
        assertEquals(400.0, saved.getTotalAmount());
    }

    @Test
    void bookingService_createBooking_withoutCoupon_keepsFullAmount() {
        when(bookingRepository.save(any(Booking.class))).thenAnswer(inv -> inv.getArgument(0));
        Booking saved = bookingService.createBooking(sampleUser(), sampleShow(), "A1,A2", null);
        assertNull(saved.getCouponCode());
        assertEquals(0.0, saved.getDiscountAmount());
        assertEquals(500.0, saved.getTotalAmount());
    }

    @Test
    void validateEndpoint_validCoupon_returns200WithDiscountAndFinalAmount() throws Exception {
        when(controllerCouponService.validateCoupon("SAVE20", 500.0)).thenReturn(new CouponService.DiscountResult("SAVE20", 100.0, 400.0));
        mockMvc.perform(post("/user/coupons/validate").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"code\":\"SAVE20\",\"bookingAmount\":500.0}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.valid").value(true))
                .andExpect(jsonPath("$.discountAmount").value(100.0)).andExpect(jsonPath("$.finalAmount").value(400.0))
                .andExpect(jsonPath("$.message").value("Coupon SAVE20 applied! You saved 100.00"));
    }

    @Test
    void validateEndpoint_belowMinimum_returns400WithExactMessage() throws Exception {
        when(controllerCouponService.validateCoupon("SAVE20", 200.0))
                .thenThrow(new IllegalArgumentException("Minimum booking amount of 300.00 required."));
        mockMvc.perform(post("/user/coupons/validate").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"code\":\"SAVE20\",\"bookingAmount\":200.0}"))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.valid").value(false))
                .andExpect(jsonPath("$.message").value("Minimum booking amount of 300.00 required."));
    }

    @Test
    void createBookingEndpoint_validCouponAndEmailFailure_stillReturns200WithDiscountedTotal() throws Exception {
        User user = sampleUser(); Show show = sampleShow();
        Booking saved = new Booking();
        saved.setId(99L); saved.setTotalAmount(400.0); saved.setDiscountAmount(100.0); saved.setCouponCode("SAVE20");
        when(userService.findByEmail("alice@example.com")).thenReturn(user);
        when(showService.getShowById(1L)).thenReturn(show);
        when(controllerBookingService.createBooking(user, show, "A1,A2", "SAVE20")).thenReturn(saved);
        doThrow(new RuntimeException("SMTP unavailable")).when(emailService).sendBookingConfirmationEmail(anyLong(), anyString());
        mockMvc.perform(post("/user/bookings").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"showId\":1,\"seatNumbers\":\"A1,A2\",\"seatCount\":2,\"couponCode\":\"SAVE20\"}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.bookingId").value(99))
                .andExpect(jsonPath("$.totalAmount").value(400.0)).andExpect(jsonPath("$.discountAmount").value(100.0))
                .andExpect(jsonPath("$.couponCode").value("SAVE20"));
    }

    @Test
    void createBookingEndpoint_unauthenticated_returns401InsteadOf500() throws Exception {
        authenticatedPrincipal = null;
        mockMvc.perform(post("/user/bookings").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"showId\":1,\"seatNumbers\":\"A1,A2\"}"))
                .andExpect(status().isUnauthorized()).andExpect(jsonPath("$.message").value("User not authenticated."));
    }
}
