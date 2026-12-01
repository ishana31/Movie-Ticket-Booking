package com.MovieMatic.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.LocalDateTime;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.MovieMatic.dto.CouponValidateResponse;
import com.MovieMatic.exception.CouponValidationException;
import com.MovieMatic.model.Coupon;
import com.MovieMatic.model.DiscountType;
import com.MovieMatic.repository.CouponRepository;

/**
 * Unit test suite verifying core business rules of the promotional discount engine:
 * percentage & flat discount math, spend thresholds, expiration, usage quotas, and case-insensitivity.
 *
 * @author CodeFactoryAgent
 */
@ExtendWith(MockitoExtension.class)
public class CouponServiceTest {

    private static final Logger log = LoggerFactory.getLogger(CouponServiceTest.class);

    @Mock
    private CouponRepository couponRepository;

    @InjectMocks
    private CouponService couponService;

    private Coupon percentageCoupon;
    private Coupon flatCoupon;

    @BeforeEach
    void setUp() {
        percentageCoupon = new Coupon(
                "SAVE20",
                DiscountType.PERCENTAGE,
                20.0,
                300.0,
                LocalDateTime.now().plusDays(30),
                100,
                true
        );

        flatCoupon = new Coupon(
                "FLAT50",
                DiscountType.FLAT,
                50.0,
                200.0,
                LocalDateTime.now().plusDays(15),
                50,
                true
        );
    }

    @Test
    @DisplayName("Should successfully calculate percentage discount when order exceeds minimum spend")
    void testPercentageDiscountCalculation() {
        log.info("Running testPercentageDiscountCalculation");
        when(couponRepository.findByCodeIgnoreCaseAndIsActiveTrue(eq("SAVE20")))
                .thenReturn(Optional.of(percentageCoupon));

        CouponValidateResponse response = couponService.validateCoupon("SAVE20", 500.0);

        assertNotNull(response);
        assertTrue(response.isValid());
        assertEquals(100.0, response.getDiscountAmount(), 0.001);
        assertEquals(400.0, response.getFinalAmount(), 0.001);
    }

    @Test
    @DisplayName("Should successfully calculate flat discount when order meets minimum spend")
    void testFlatDiscountCalculation() {
        log.info("Running testFlatDiscountCalculation");
        when(couponRepository.findByCodeIgnoreCaseAndIsActiveTrue(eq("FLAT50")))
                .thenReturn(Optional.of(flatCoupon));

        CouponValidateResponse response = couponService.validateCoupon("FLAT50", 250.0);

        assertNotNull(response);
        assertTrue(response.isValid());
        assertEquals(50.0, response.getDiscountAmount(), 0.001);
        assertEquals(200.0, response.getFinalAmount(), 0.001);
    }

    @Test
    @DisplayName("Should match coupon codes in a case-insensitive manner (e.g. save20 matches SAVE20)")
    void testCaseInsensitiveCouponMatching() {
        log.info("Running testCaseInsensitiveCouponMatching");
        when(couponRepository.findByCodeIgnoreCaseAndIsActiveTrue(eq("save20")))
                .thenReturn(Optional.of(percentageCoupon));

        CouponValidateResponse response = couponService.validateCoupon("save20", 500.0);

        assertNotNull(response);
        assertTrue(response.isValid());
        assertEquals(100.0, response.getDiscountAmount(), 0.001);
        assertEquals(400.0, response.getFinalAmount(), 0.001);
    }

    @Test
    @DisplayName("Should reject validation when order amount is strictly below minimum spend threshold")
    void testMinimumSpendRequirementBelowThreshold() {
        log.info("Running testMinimumSpendRequirementBelowThreshold");
        when(couponRepository.findByCodeIgnoreCaseAndIsActiveTrue(eq("SAVE20")))
                .thenReturn(Optional.of(percentageCoupon));

        CouponValidationException exception = assertThrows(CouponValidationException.class, () ->
                couponService.validateCoupon("SAVE20", 250.0)
        );

        assertEquals("Minimum booking amount of ₹300.00 required.", exception.getMessage());
    }

    @Test
    @DisplayName("Should reject expired coupons whose validUntil timestamp is in the past")
    void testExpiredCouponRejection() {
        log.info("Running testExpiredCouponRejection");
        Coupon expiredCoupon = new Coupon(
                "EXPIRED",
                DiscountType.PERCENTAGE,
                15.0,
                100.0,
                LocalDateTime.now().minusMinutes(5),
                50,
                true
        );
        when(couponRepository.findByCodeIgnoreCaseAndIsActiveTrue(eq("EXPIRED")))
                .thenReturn(Optional.of(expiredCoupon));

        CouponValidationException exception = assertThrows(CouponValidationException.class, () ->
                couponService.validateCoupon("EXPIRED", 200.0)
        );

        assertEquals("Invalid or expired coupon code", exception.getMessage());
    }

    @Test
    @DisplayName("Should reject coupon when redemption count reaches or exceeds usage limit")
    void testUsageLimitExceededRejection() {
        log.info("Running testUsageLimitExceededRejection");
        Coupon limitedCoupon = new Coupon(
                "LIMITED",
                DiscountType.FLAT,
                30.0,
                100.0,
                LocalDateTime.now().plusDays(10),
                5,
                true
        );
        limitedCoupon.setUsedCount(5);

        when(couponRepository.findByCodeIgnoreCaseAndIsActiveTrue(eq("LIMITED")))
                .thenReturn(Optional.of(limitedCoupon));

        CouponValidationException exception = assertThrows(CouponValidationException.class, () ->
                couponService.validateCoupon("LIMITED", 150.0)
        );

        assertEquals("Invalid or expired coupon code", exception.getMessage());
    }

    @Test
    @DisplayName("Should reject inactive coupons")
    void testInactiveCouponRejection() {
        log.info("Running testInactiveCouponRejection");
        Coupon inactiveCoupon = new Coupon(
                "INACTIVE",
                DiscountType.PERCENTAGE,
                10.0,
                50.0,
                LocalDateTime.now().plusDays(10),
                50,
                false
        );

        when(couponRepository.findByCodeIgnoreCaseAndIsActiveTrue(eq("INACTIVE")))
                .thenReturn(Optional.empty());

        CouponValidationException exception = assertThrows(CouponValidationException.class, () ->
                couponService.validateCoupon("INACTIVE", 100.0)
        );

        assertEquals("Invalid or expired coupon code", exception.getMessage());
    }

    @Test
    @DisplayName("Should cap discount to total order amount if flat discount exceeds total")
    void testDiscountCappedAtTotalOrderAmount() {
        log.info("Running testDiscountCappedAtTotalOrderAmount");
        Coupon bigFlatCoupon = new Coupon(
                "BIGFLAT",
                DiscountType.FLAT,
                150.0,
                50.0,
                LocalDateTime.now().plusDays(5),
                10,
                true
        );
        when(couponRepository.findByCodeIgnoreCaseAndIsActiveTrue(eq("BIGFLAT")))
                .thenReturn(Optional.of(bigFlatCoupon));

        CouponValidateResponse response = couponService.validateCoupon("BIGFLAT", 100.0);

        assertNotNull(response);
        assertEquals(100.0, response.getDiscountAmount(), 0.001);
        assertEquals(0.0, response.getFinalAmount(), 0.001);
    }

    @Test
    @DisplayName("Should increment usedCount when coupon is applied for confirmed booking")
    void testApplyCouponIncrementsUsedCount() {
        log.info("Running testApplyCouponIncrementsUsedCount");
        assertEquals(0, percentageCoupon.getUsedCount());

        when(couponRepository.findByCodeIgnoreCaseAndIsActiveTrue(eq("SAVE20")))
                .thenReturn(Optional.of(percentageCoupon));
        when(couponRepository.save(any(Coupon.class))).thenAnswer(invocation -> invocation.getArgument(0));

        Coupon applied = couponService.applyCouponForBooking("SAVE20", 500.0);

        assertNotNull(applied);
        assertEquals(1, applied.getUsedCount());
        verify(couponRepository).save(percentageCoupon);
    }

    @Test
    @DisplayName("Should reject null or empty coupon code strings")
    void testNullOrBlankCouponCodeRejection() {
        log.info("Running testNullOrBlankCouponCodeRejection");
        assertThrows(CouponValidationException.class, () -> couponService.validateCoupon(null, 500.0));
        assertThrows(CouponValidationException.class, () -> couponService.validateCoupon("   ", 500.0));
    }
}
