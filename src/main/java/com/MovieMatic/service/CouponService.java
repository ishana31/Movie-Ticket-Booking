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
 * Service orchestrating promotional coupon validation, discount computation,
 * and usage limit tracking.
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
     * Validates a coupon code against an order total and computes the prospective discount.
     *
     * @param code promotional code entered by the user
     * @param totalAmount booking order total before discounts
     * @return validation response containing valid flag, discount amount, and payable total
     * @throws CouponValidationException if the coupon is invalid, expired, inactive, or fails minimum spend
     */
    public CouponValidateResponse validateCoupon(String code, Double totalAmount) {
        log.info("Validating coupon code='{}' for order total amount={}", code, totalAmount);
        double orderTotal = (totalAmount != null) ? totalAmount : 0.0;

        Coupon coupon = findAndValidateEligibleCoupon(code, orderTotal);
        double discountAmount = calculateDiscount(coupon, orderTotal);
        double finalAmount = Math.max(0.0, Math.round((orderTotal - discountAmount) * 100.0) / 100.0);

        log.info("Coupon '{}' successfully validated: discountAmount={}, finalAmount={}",
                coupon.getCode(), discountAmount, finalAmount);
        return new CouponValidateResponse(true, discountAmount, finalAmount);
    }

    /**
     * Applies a coupon for an order during booking creation.
     * Recalculates discounts server-side and increments the coupon's usedCount.
     *
     * @param code promotional code
     * @param totalAmount order total
     * @return persisted Coupon with incremented usage counter
     * @throws CouponValidationException if validation fails
     */
    @Transactional
    public Coupon applyCouponForBooking(String code, Double totalAmount) {
        log.info("Applying coupon '{}' for confirmed booking with order total={}", code, totalAmount);
        double orderTotal = (totalAmount != null) ? totalAmount : 0.0;

        Coupon coupon = findAndValidateEligibleCoupon(code, orderTotal);
        coupon.setUsedCount(coupon.getUsedCount() + 1);
        Coupon updatedCoupon = couponRepository.save(coupon);

        log.info("Incremented usage count for coupon '{}'. New usedCount={}",
                updatedCoupon.getCode(), updatedCoupon.getUsedCount());
        return updatedCoupon;
    }

    /**
     * Core validation logic ensuring coupon exists, is active, has not expired,
     * has not exceeded usage limits, and satisfies the minimum spend threshold.
     *
     * @param code promotional code string
     * @param orderTotal gross order amount
     * @return validated {@link Coupon}
     * @throws CouponValidationException on validation violation
     */
    public Coupon findAndValidateEligibleCoupon(String code, double orderTotal) {
        if (code == null || code.trim().isEmpty()) {
            log.warn("Coupon validation rejected: code is blank or null");
            throw new CouponValidationException("Invalid or expired coupon code");
        }

        String normalizedCode = code.trim();
        Optional<Coupon> couponOpt = couponRepository.findByCodeIgnoreCaseAndIsActiveTrue(normalizedCode);

        if (couponOpt.isEmpty()) {
            log.warn("Coupon validation rejected: no active coupon found with code='{}'", normalizedCode);
            throw new CouponValidationException("Invalid or expired coupon code");
        }

        Coupon coupon = couponOpt.get();

        if (!coupon.isActive()) {
            log.warn("Coupon validation rejected: coupon '{}' is marked inactive", coupon.getCode());
            throw new CouponValidationException("Invalid or expired coupon code");
        }

        // Expiration check
        if (coupon.getValidUntil() != null && coupon.getValidUntil().isBefore(LocalDateTime.now())) {
            log.warn("Coupon validation rejected: coupon '{}' expired at {}", coupon.getCode(), coupon.getValidUntil());
            throw new CouponValidationException("Invalid or expired coupon code");
        }

        // Usage limit check
        if (coupon.getUsageLimit() != null && coupon.getUsedCount() >= coupon.getUsageLimit()) {
            log.warn("Coupon validation rejected: coupon '{}' reached limit (used={}/limit={})",
                    coupon.getCode(), coupon.getUsedCount(), coupon.getUsageLimit());
            throw new CouponValidationException("Invalid or expired coupon code");
        }

        // Minimum order spend check
        if (coupon.getMinOrderAmount() != null && orderTotal < coupon.getMinOrderAmount()) {
            String formattedMin = String.format(Locale.US, "%.2f", coupon.getMinOrderAmount());
            String errorMessage = "Minimum booking amount of ₹" + formattedMin + " required.";
            log.warn("Coupon validation rejected: orderTotal={} is below minimum required spend of ₹{}",
                    orderTotal, formattedMin);
            throw new CouponValidationException(errorMessage);
        }

        return coupon;
    }

    /**
     * Computes the numerical discount amount according to the coupon discount strategy.
     *
     * @param coupon the coupon entity
     * @param totalAmount original order total
     * @return calculated discount amount, capped at the totalAmount
     */
    public double calculateDiscount(Coupon coupon, double totalAmount) {
        if (coupon == null || totalAmount <= 0.0) {
            return 0.0;
        }

        double discount = 0.0;
        if (coupon.getDiscountType() == DiscountType.PERCENTAGE) {
            discount = (totalAmount * coupon.getDiscountValue()) / 100.0;
        } else if (coupon.getDiscountType() == DiscountType.FLAT) {
            discount = coupon.getDiscountValue();
        }

        // Discount cannot exceed the total order amount
        if (discount > totalAmount) {
            discount = totalAmount;
        }

        // Round to two decimal places
        return Math.round(discount * 100.0) / 100.0;
    }

    /**
     * Saves or updates a coupon in the repository.
     *
     * @param coupon coupon instance to persist
     * @return persisted coupon
     */
    @Transactional
    public Coupon saveCoupon(Coupon coupon) {
        log.info("Saving coupon '{}'", coupon.getCode());
        return couponRepository.save(coupon);
    }

    /**
     * Finds a coupon by code ignoring case.
     *
     * @param code coupon code string
     * @return Optional containing the Coupon if present
     */
    public Optional<Coupon> getCouponByCode(String code) {
        return couponRepository.findByCodeIgnoreCase(code);
    }
}
