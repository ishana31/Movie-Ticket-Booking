package com.MovieMatic.service;

import java.time.LocalDateTime;
import java.util.Locale;
import java.util.Optional;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.MovieMatic.dto.CouponValidateResponse;
import com.MovieMatic.exception.CouponValidationException;
import com.MovieMatic.model.Coupon;
import com.MovieMatic.model.DiscountType;
import com.MovieMatic.repository.CouponRepository;

/**
 * Service managing promotional coupon validation, business constraint checks,
 * server-side discount calculations, and redemption lifecycle tracking.
 *
 * @author CodeFactoryAgent
 */
@Service
public class CouponService {

    private static final Logger log = LoggerFactory.getLogger(CouponService.class);

    private final CouponRepository couponRepository;

    @Autowired
    public CouponService(CouponRepository couponRepository) {
        this.couponRepository = couponRepository;
    }

    /**
     * Validates a promotional coupon against an order amount without incrementing redemption count.
     * Checks code existence, active status, expiration timestamp, usage caps, and minimum order threshold.
     *
     * @param couponCode the promotional code submitted by customer
     * @param totalAmount the gross pre-discount order total
     * @return {@link CouponValidateResponse} containing calculated discount and final payable total
     * @throws CouponValidationException if coupon is invalid, expired, depleted, or below spend threshold
     */
    public CouponValidateResponse validateCoupon(String couponCode, double totalAmount) {
        log.info("Validating coupon code '{}' for order total ₹{}", couponCode, totalAmount);

        Coupon coupon = getValidCouponEntity(couponCode, totalAmount);
        double discountAmount = calculateDiscountAmount(coupon, totalAmount);
        double finalAmount = Math.max(0.0, totalAmount - discountAmount);

        log.info("Coupon '{}' valid: discount=₹{}, finalAmount=₹{}", coupon.getCode(), discountAmount, finalAmount);
        return new CouponValidateResponse(true, discountAmount, finalAmount);
    }

    /**
     * Validates and redeems a promotional coupon for an order, incrementing its usage count.
     * Must be invoked during checkout transaction to enforce server-side price integrity.
     *
     * @param couponCode the promotional code applied to the booking
     * @param totalAmount the gross pre-discount order total
     * @return the verified and updated {@link Coupon} entity
     * @throws CouponValidationException if coupon validation constraints fail
     */
    @Transactional
    public Coupon applyAndRedeemCoupon(String couponCode, double totalAmount) {
        log.info("Applying and redeeming coupon code '{}' for booking total ₹{}", couponCode, totalAmount);

        Coupon coupon = getValidCouponEntity(couponCode, totalAmount);
        coupon.setUsedCount(coupon.getUsedCount() + 1);
        Coupon updatedCoupon = couponRepository.save(coupon);

        log.info("Coupon '{}' redeemed successfully. Updated usedCount={}", updatedCoupon.getCode(), updatedCoupon.getUsedCount());
        return updatedCoupon;
    }

    /**
     * Calculates the exact monetary discount amount according to coupon discount type and limits.
     *
     * @param coupon the validated coupon entity
     * @param totalAmount gross order amount
     * @return calculated monetary discount amount capped at gross order value
     */
    public double calculateDiscountAmount(Coupon coupon, double totalAmount) {
        if (coupon == null || totalAmount <= 0.0) {
            return 0.0;
        }

        double calculatedDiscount;
        if (coupon.getDiscountType() == DiscountType.PERCENTAGE) {
            calculatedDiscount = (totalAmount * coupon.getDiscountValue()) / 100.0;
        } else if (coupon.getDiscountType() == DiscountType.FLAT) {
            calculatedDiscount = coupon.getDiscountValue();
        } else {
            calculatedDiscount = 0.0;
        }

        // Discount cannot exceed total booking price
        double cappedDiscount = Math.min(calculatedDiscount, totalAmount);
        // Round to 2 decimal places
        return Math.round(cappedDiscount * 100.0) / 100.0;
    }

    /**
     * Retrieves an active coupon entity by code and validates all business constraints.
     *
     * @param couponCode raw coupon code string
     * @param totalAmount booking order gross monetary amount
     * @return valid {@link Coupon} entity
     * @throws CouponValidationException if any business invariant is violated
     */
    public Coupon getValidCouponEntity(String couponCode, double totalAmount) {
        if (couponCode == null || couponCode.trim().isEmpty()) {
            log.warn("Coupon validation rejected: code is empty or null");
            throw new CouponValidationException("Invalid or expired coupon code");
        }

        String normalizedCode = couponCode.trim();
        Optional<Coupon> couponOptional = couponRepository.findByCodeIgnoreCaseAndIsActiveTrue(normalizedCode);

        if (couponOptional.isEmpty()) {
            log.warn("Coupon validation failed: code '{}' not found or inactive", normalizedCode);
            throw new CouponValidationException("Invalid or expired coupon code");
        }

        Coupon coupon = couponOptional.get();

        // Check expiration date
        if (coupon.getValidUntil() != null && LocalDateTime.now().isAfter(coupon.getValidUntil())) {
            log.warn("Coupon '{}' rejected: expired on {}", normalizedCode, coupon.getValidUntil());
            throw new CouponValidationException("Invalid or expired coupon code");
        }

        // Check cumulative usage limit
        if (coupon.getUsageLimit() != null && coupon.getUsedCount() >= coupon.getUsageLimit()) {
            log.warn("Coupon '{}' rejected: usage limit {} reached (used: {})",
                    normalizedCode, coupon.getUsageLimit(), coupon.getUsedCount());
            throw new CouponValidationException("Invalid or expired coupon code");
        }

        // Check minimum booking order spend threshold
        if (totalAmount < coupon.getMinOrderAmount()) {
            String formattedMin = String.format(Locale.US, "%.2f", coupon.getMinOrderAmount());
            String errorMessage = String.format("Minimum booking amount of ₹%s required.", formattedMin);
            log.warn("Coupon '{}' rejected: order amount ₹{} below required threshold ₹{}",
                    normalizedCode, totalAmount, formattedMin);
            throw new CouponValidationException(errorMessage);
        }

        return coupon;
    }

    /**
     * Looks up a coupon by code ignoring case.
     *
     * @param code coupon code string
     * @return optional coupon entity
     */
    public Optional<Coupon> findByCode(String code) {
        if (code == null || code.trim().isEmpty()) {
            return Optional.empty();
        }
        return couponRepository.findByCodeIgnoreCase(code.trim());
    }
}
