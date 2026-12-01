package com.MovieMatic.service;

import java.time.LocalDateTime;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import static org.mockito.ArgumentMatchers.any;
import org.mockito.Mockito;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.MovieMatic.dto.CouponValidateResponse;
import com.MovieMatic.exception.CouponValidationException;
import com.MovieMatic.model.Coupon;
import com.MovieMatic.model.DiscountType;
import com.MovieMatic.repository.CouponRepository;

/**
 * Unit tests for {@link CouponService} verifying discount calculations,
 * minimum booking spend thresholds, expiration enforcement, and usage limits.
 *
 * @author CodeFactoryAgent
 */
class CouponServiceTest {

    private static final Logger log = LoggerFactory.getLogger(CouponServiceTest.class);

    private CouponRepository couponRepository;
    private CouponService couponService;

    @BeforeEach
    void setUp() {
        couponRepository = Mockito.mock(CouponRepository.class);
        couponService = new CouponService(couponRepository);
    }

    @Test
    @DisplayName("Percentage discount calculation - 20% on 500.0 returns 100.0 discount and 400.0 final")
    void testPercentageDiscountCalculation() {
        log.info("Running testPercentageDiscountCalculation");
        Coupon coupon = new Coupon("SAVE20", DiscountType.PERCENTAGE, 20.0, 300.0,
                LocalDateTime.now().plusMonths(1), 100, 0, true);
        when(couponRepository.findByCodeIgnoreCaseAndIsActiveTrue("SAVE20"))
                .thenReturn(Optional.of(coupon));

        CouponValidateResponse response = couponService.validateCoupon("SAVE20", 500.0);

        assertTrue(response.isValid());
        assertEquals(100.0, response.getDiscountAmount(), 0.001);
        assertEquals(400.0, response.getFinalAmount(), 0.001);
    }

    @Test
    @DisplayName("Flat discount calculation - 50.0 flat on 250.0 returns 50.0 discount and 200.0 final")
    void testFlatDiscountCalculation() {
        log.info("Running testFlatDiscountCalculation");
        Coupon coupon = new Coupon("FLAT50", DiscountType.FLAT, 50.0, 200.0,
                LocalDateTime.now().plusMonths(1), 50, 0, true);
        when(couponRepository.findByCodeIgnoreCaseAndIsActiveTrue("FLAT50"))
                .thenReturn(Optional.of(coupon));

        CouponValidateResponse response = couponService.validateCoupon("FLAT50", 250.0);

        assertTrue(response.isValid());
        assertEquals(50.0, response.getDiscountAmount(), 0.001);
        assertEquals(200.0, response.getFinalAmount(), 0.001);
    }

    @Test
    @DisplayName("Discount cannot exceed gross booking total amount")
    void testDiscountCappedAtOrderTotal() {
        log.info("Running testDiscountCappedAtOrderTotal");
        Coupon coupon = new Coupon("SUPER100", DiscountType.FLAT, 300.0, 50.0,
                LocalDateTime.now().plusMonths(1), 10, 0, true);

        double discount = couponService.calculateDiscountAmount(coupon, 150.0);
        assertEquals(150.0, discount, 0.001);
    }

    @Test
    @DisplayName("Minimum order spend threshold unmet throws CouponValidationException with exact required message")
    void testMinimumBookingAmountRequirement() {
        log.info("Running testMinimumBookingAmountRequirement");
        Coupon coupon = new Coupon("SAVE20", DiscountType.PERCENTAGE, 20.0, 300.0,
                LocalDateTime.now().plusMonths(1), 100, 0, true);
        when(couponRepository.findByCodeIgnoreCaseAndIsActiveTrue("SAVE20"))
                .thenReturn(Optional.of(coupon));

        CouponValidationException ex = assertThrows(CouponValidationException.class, () ->
                couponService.validateCoupon("SAVE20", 250.0));

        assertEquals("Minimum booking amount of ₹300.00 required.", ex.getMessage());
    }

    @Test
    @DisplayName("Expired coupon rejection throws CouponValidationException")
    void testExpiredCouponRejection() {
        log.info("Running testExpiredCouponRejection");
        Coupon coupon = new Coupon("EXPIRED10", DiscountType.PERCENTAGE, 10.0, 100.0,
                LocalDateTime.now().minusDays(2), 50, 0, true);
        when(couponRepository.findByCodeIgnoreCaseAndIsActiveTrue("EXPIRED10"))
                .thenReturn(Optional.of(coupon));

        CouponValidationException ex = assertThrows(CouponValidationException.class, () ->
                couponService.validateCoupon("EXPIRED10", 500.0));

        assertEquals("Invalid or expired coupon code", ex.getMessage());
    }

    @Test
    @DisplayName("Usage limit depleted coupon rejection throws CouponValidationException")
    void testUsageLimitReachedRejection() {
        log.info("Running testUsageLimitReachedRejection");
        Coupon coupon = new Coupon("LIMITREACHED", DiscountType.FLAT, 25.0, 100.0,
                LocalDateTime.now().plusMonths(1), 5, 5, true);
        when(couponRepository.findByCodeIgnoreCaseAndIsActiveTrue("LIMITREACHED"))
                .thenReturn(Optional.of(coupon));

        CouponValidationException ex = assertThrows(CouponValidationException.class, () ->
                couponService.validateCoupon("LIMITREACHED", 500.0));

        assertEquals("Invalid or expired coupon code", ex.getMessage());
    }

    @Test
    @DisplayName("Coupon code search is case-insensitive (e.g. save20 matches SAVE20)")
    void testCaseInsensitiveMatching() {
        log.info("Running testCaseInsensitiveMatching");
        Coupon coupon = new Coupon("SAVE20", DiscountType.PERCENTAGE, 20.0, 300.0,
                LocalDateTime.now().plusMonths(1), 100, 0, true);
        when(couponRepository.findByCodeIgnoreCaseAndIsActiveTrue("save20"))
                .thenReturn(Optional.of(coupon));

        Coupon result = couponService.getValidCouponEntity("save20", 400.0);

        assertNotNull(result);
        assertEquals("SAVE20", result.getCode());
    }

    @Test
    @DisplayName("Redeeming a valid coupon increments used count and saves to repository")
    void testApplyAndRedeemCouponIncrementsCount() {
        log.info("Running testApplyAndRedeemCouponIncrementsCount");
        Coupon coupon = new Coupon("SAVE20", DiscountType.PERCENTAGE, 20.0, 300.0,
                LocalDateTime.now().plusMonths(1), 100, 2, true);
        when(couponRepository.findByCodeIgnoreCaseAndIsActiveTrue("SAVE20"))
                .thenReturn(Optional.of(coupon));
        when(couponRepository.save(any(Coupon.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        Coupon redeemed = couponService.applyAndRedeemCoupon("SAVE20", 500.0);

        assertNotNull(redeemed);
        assertEquals(3, redeemed.getUsedCount());
        verify(couponRepository, times(1)).save(coupon);
    }
}
