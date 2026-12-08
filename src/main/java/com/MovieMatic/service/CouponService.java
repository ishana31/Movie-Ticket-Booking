package com.MovieMatic.service;

import java.time.LocalDateTime;
import java.util.Locale;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.MovieMatic.model.Coupon;
import com.MovieMatic.repository.CouponRepository;

@Service
public class CouponService {

    public static final String INVALID_OR_EXPIRED_MESSAGE = "Invalid or expired coupon code.";

    public record DiscountResult(String couponCode, double discountAmount, double finalAmount) {}

    private final CouponRepository couponRepository;

    @Autowired
    public CouponService(CouponRepository couponRepository) {
        this.couponRepository = couponRepository;
    }

    public DiscountResult validateCoupon(String code, double bookingAmount) {
        return buildResult(resolveAndValidateCoupon(code, bookingAmount), bookingAmount);
    }

    @Transactional
    public DiscountResult redeemCoupon(String code, double bookingAmount) {
        Coupon coupon = resolveAndValidateCoupon(code, bookingAmount);
        DiscountResult result = buildResult(coupon, bookingAmount);
        coupon.setUsedCount(coupon.getUsedCount() + 1);
        couponRepository.save(coupon);
        return result;
    }

    public double calculateDiscount(Coupon coupon, double bookingAmount) {
        if (bookingAmount <= 0) return 0.0;
        double discount;
        if (Coupon.TYPE_PERCENTAGE.equalsIgnoreCase(coupon.getDiscountType())) {
            discount = bookingAmount * (coupon.getDiscountValue() / 100.0);
        } else if (Coupon.TYPE_FIXED.equalsIgnoreCase(coupon.getDiscountType())) {
            discount = coupon.getDiscountValue();
        } else {
            throw new IllegalArgumentException(INVALID_OR_EXPIRED_MESSAGE);
        }
        if (coupon.getMaxDiscountAmount() != null) discount = Math.min(discount, coupon.getMaxDiscountAmount());
        return round(Math.max(0.0, Math.min(discount, bookingAmount)));
    }

    private DiscountResult buildResult(Coupon coupon, double bookingAmount) {
        double discount = calculateDiscount(coupon, bookingAmount);
        return new DiscountResult(coupon.getCode(), discount, round(Math.max(0.0, bookingAmount - discount)));
    }

    private Coupon resolveAndValidateCoupon(String code, double bookingAmount) {
        if (code == null || code.trim().isEmpty()) throw new IllegalArgumentException(INVALID_OR_EXPIRED_MESSAGE);
        Coupon coupon = couponRepository.findByCodeIgnoreCaseAndIsActiveTrue(code.trim())
                .orElseThrow(() -> new IllegalArgumentException(INVALID_OR_EXPIRED_MESSAGE));
        boolean expired = coupon.getExpiryDate() != null && coupon.getExpiryDate().isBefore(LocalDateTime.now());
        boolean exhausted = coupon.getUsageLimit() != null && coupon.getUsedCount() >= coupon.getUsageLimit();
        if (!coupon.getIsActive() || expired || exhausted) throw new IllegalArgumentException(INVALID_OR_EXPIRED_MESSAGE);
        if (coupon.getMinBookingAmount() != null && bookingAmount < coupon.getMinBookingAmount()) {
            throw new IllegalArgumentException(
                    String.format(Locale.US, "Minimum booking amount of %.2f required.", coupon.getMinBookingAmount()));
        }
        return coupon;
    }

    private double round(double value) { return Math.round(value * 100.0) / 100.0; }
}
