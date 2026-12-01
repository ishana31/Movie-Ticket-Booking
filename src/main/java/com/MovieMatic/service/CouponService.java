package com.MovieMatic.service;

import java.time.LocalDateTime;
import java.util.Locale;
import java.util.Optional;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.MovieMatic.dto.CouponValidationResponse;
import com.MovieMatic.model.Coupon;
import com.MovieMatic.model.DiscountType;
import com.MovieMatic.repository.CouponRepository;

import jakarta.annotation.PostConstruct;

/**
 * Service managing promotional coupon validation, discount calculation, and usage tracking.
 *
 * @author CodeFactoryAgent
 */
@Service
public class CouponService {

    private static final Logger log = LoggerFactory.getLogger(CouponService.class);

    public static final String ERROR_INVALID_OR_EXPIRED = "Invalid or expired coupon code";

    @Autowired
    private CouponRepository couponRepository;

    /**
     * Seeds initial promotional coupons like 'SAVE20' for standard demo and test environments.
     */
    @PostConstruct
    public void initDefaultCoupons() {
        try {
            if (!couponRepository.existsByCodeIgnoreCase("SAVE20")) {
                Coupon save20 = new Coupon(
                        "SAVE20",
                        DiscountType.PERCENTAGE,
                        20.0,
                        300.0,
                        LocalDateTime.now().plusYears(2),
                        1000,
                        true
                );
                couponRepository.save(save20);
                log.info("Initialized default promotional coupon: SAVE20");
            }
        } catch (Exception e) {
            log.warn("Could not seed default coupons (database might be initialized later): {}", e.getMessage());
        }
    }

    /**
     * Validates a promotional coupon against an order subtotal.
     *
     * @param code        the promo code string
     * @param totalAmount the subtotal before discount
     * @return validation response containing discount and final amount or error message
     */
    @Transactional(readOnly = true)
    public CouponValidationResponse validateCoupon(String code, double totalAmount) {
        log.info("Validating coupon code='{}' for totalAmount={}", code, totalAmount);

        if (code == null || code.trim().isEmpty()) {
            return CouponValidationResponse.invalid(ERROR_INVALID_OR_EXPIRED);
        }

        Optional<Coupon> couponOpt = couponRepository.findByCodeIgnoreCaseAndIsActiveTrue(code.trim());
        if (couponOpt.isEmpty()) {
            log.warn("Coupon code '{}' not found or inactive", code);
            return CouponValidationResponse.invalid(ERROR_INVALID_OR_EXPIRED);
        }

        Coupon coupon = couponOpt.get();

        // Check expiration
        if (coupon.isExpired()) {
            log.warn("Coupon code '{}' has expired at {}", coupon.getCode(), coupon.getValidUntil());
            return CouponValidationResponse.invalid(ERROR_INVALID_OR_EXPIRED);
        }

        // Check usage limits
        if (coupon.isUsageLimitReached()) {
            log.warn("Coupon code '{}' has reached usage limit of {}", coupon.getCode(), coupon.getUsageLimit());
            return CouponValidationResponse.invalid(ERROR_INVALID_OR_EXPIRED);
        }

        // Check minimum order amount requirement
        if (coupon.getMinOrderAmount() > 0 && totalAmount < coupon.getMinOrderAmount()) {
            String thresholdMsg = String.format(Locale.US, "Minimum booking amount of ₹%.2f required.", coupon.getMinOrderAmount());
            log.warn("Coupon code '{}' minimum spend unmet. Required={}, provided={}", coupon.getCode(), coupon.getMinOrderAmount(), totalAmount);
            return CouponValidationResponse.invalid(thresholdMsg);
        }

        // Calculate discount
        double discountAmount = calculateDiscountAmount(coupon, totalAmount);
        double finalAmount = Math.max(0.0, totalAmount - discountAmount);

        // Round to two decimal places
        discountAmount = roundToTwoDecimals(discountAmount);
        finalAmount = roundToTwoDecimals(finalAmount);

        log.info("Coupon code '{}' validated successfully. discountAmount={}, finalAmount={}",
                coupon.getCode(), discountAmount, finalAmount);
        return CouponValidationResponse.valid(discountAmount, finalAmount);
    }

    /**
     * Applies a coupon server-side for booking creation, increments usage count,
     * and returns the calculated discount and final amount.
     *
     * @param code        the promo code to apply
     * @param totalAmount the calculated original booking subtotal
     * @return array containing [discountAmount, finalAmount]
     */
    @Transactional
    public double[] applyAndConsumeCoupon(String code, double totalAmount) {
        if (code == null || code.trim().isEmpty()) {
            return new double[]{0.0, roundToTwoDecimals(totalAmount)};
        }

        CouponValidationResponse validation = validateCoupon(code, totalAmount);
        if (!validation.isValid()) {
            log.error("Failed to apply coupon '{}': {}", code, validation.getMessage());
            throw new IllegalArgumentException(validation.getMessage());
        }

        Coupon coupon = couponRepository.findByCodeIgnoreCaseAndIsActiveTrue(code.trim())
                .orElseThrow(() -> new IllegalArgumentException(ERROR_INVALID_OR_EXPIRED));

        coupon.incrementUsedCount();
        couponRepository.save(coupon);
        log.info("Coupon '{}' redeemed. New usedCount={}", coupon.getCode(), coupon.getUsedCount());

        return new double[]{validation.getDiscountAmount(), validation.getFinalAmount()};
    }

    /**
     * Helper to compute discount monetary amount based on discount type.
     *
     * @param coupon      the promotional coupon
     * @param totalAmount the base booking subtotal
     * @return raw discount amount
     */
    public double calculateDiscountAmount(Coupon coupon, double totalAmount) {
        if (coupon == null || totalAmount <= 0) {
            return 0.0;
        }

        double discount = 0.0;
        if (coupon.getDiscountType() == DiscountType.PERCENTAGE) {
            discount = totalAmount * (coupon.getDiscountValue() / 100.0);
        } else if (coupon.getDiscountType() == DiscountType.FLAT) {
            discount = coupon.getDiscountValue();
        }

        // Cap discount so it does not exceed total amount
        return Math.min(discount, totalAmount);
    }

    /**
     * Retrieves an active coupon by code if present.
     *
     * @param code the promo code
     * @return Optional containing Coupon if found and active
     */
    @Transactional(readOnly = true)
    public Optional<Coupon> findActiveByCode(String code) {
        if (code == null) return Optional.empty();
        return couponRepository.findByCodeIgnoreCaseAndIsActiveTrue(code.trim());
    }

    /**
     * Saves or updates a coupon entity.
     *
     * @param coupon the coupon entity
     * @return saved entity
     */
    @Transactional
    public Coupon saveCoupon(Coupon coupon) {
        return couponRepository.save(coupon);
    }

    private double roundToTwoDecimals(double value) {
        return Math.round(value * 100.0) / 100.0;
    }
}
