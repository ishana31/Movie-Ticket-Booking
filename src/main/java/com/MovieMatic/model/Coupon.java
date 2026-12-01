package com.MovieMatic.model;

import java.time.LocalDateTime;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/**
 * Domain entity representing a promotional discount coupon in the MovieMatic system.
 * Governs discount application rules, thresholds, validity windows, and usage caps.
 *
 * @author CodeFactoryAgent
 */
@Entity
@Table(name = "coupons")
public class Coupon {

    /**
     * Unique identifier for the coupon entity.
     */
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /**
     * Unique, case-insensitive promotional coupon code entered by users at checkout.
     */
    @Column(nullable = false, unique = true)
    private String code;

    /**
     * Calculation strategy for the discount: PERCENTAGE or FLAT rate.
     */
    @Enumerated(EnumType.STRING)
    @Column(name = "discount_type", nullable = false)
    private DiscountType discountType;

    /**
     * Numerical discount value (e.g. 20.0 for 20% off, or 50.0 for ₹50 flat off).
     */
    @Column(name = "discount_value", nullable = false)
    private double discountValue;

    /**
     * Minimum booking order monetary amount required before this coupon can be applied.
     */
    @Column(name = "min_order_amount", nullable = false)
    private double minOrderAmount = 0.0;

    /**
     * Expiration timestamp beyond which this coupon cannot be redeemed.
     */
    @Column(name = "valid_until")
    private LocalDateTime validUntil;

    /**
     * Maximum cumulative times this coupon may be used across all bookings. Null indicates unlimited.
     */
    @Column(name = "usage_limit")
    private Integer usageLimit;

    /**
     * Running count of how many times this coupon has been successfully applied to completed bookings.
     */
    @Column(name = "used_count", nullable = false)
    private int usedCount = 0;

    /**
     * Operational flag indicating whether this coupon is currently active.
     */
    @Column(name = "is_active", nullable = false)
    private boolean isActive = true;

    /**
     * Default constructor for JPA persistence provider.
     */
    public Coupon() {
    }

    /**
     * Convenience parameterized constructor for testing and initialization.
     *
     * @param code promotional code
     * @param discountType calculation type (PERCENTAGE or FLAT)
     * @param discountValue value of the discount
     * @param minOrderAmount minimum order amount threshold
     * @param validUntil expiration timestamp
     * @param usageLimit maximum allowed redemptions
     * @param isActive active status flag
     */
    public Coupon(String code, DiscountType discountType, double discountValue,
                  double minOrderAmount, LocalDateTime validUntil, Integer usageLimit, boolean isActive) {
        this.code = code;
        this.discountType = discountType;
        this.discountValue = discountValue;
        this.minOrderAmount = minOrderAmount;
        this.validUntil = validUntil;
        this.usageLimit = usageLimit;
        this.usedCount = 0;
        this.isActive = isActive;
    }

    /**
     * Full parameterized constructor including usedCount.
     *
     * @param code promotional code
     * @param discountType calculation type (PERCENTAGE or FLAT)
     * @param discountValue value of the discount
     * @param minOrderAmount minimum order amount threshold
     * @param validUntil expiration timestamp
     * @param usageLimit maximum allowed redemptions
     * @param usedCount initial redemption count
     * @param isActive active status flag
     */
    public Coupon(String code, DiscountType discountType, double discountValue,
                  double minOrderAmount, LocalDateTime validUntil, Integer usageLimit, int usedCount, boolean isActive) {
        this.code = code;
        this.discountType = discountType;
        this.discountValue = discountValue;
        this.minOrderAmount = minOrderAmount;
        this.validUntil = validUntil;
        this.usageLimit = usageLimit;
        this.usedCount = usedCount;
        this.isActive = isActive;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getCode() {
        return code;
    }

    public void setCode(String code) {
        this.code = code;
    }

    public DiscountType getDiscountType() {
        return discountType;
    }

    public void setDiscountType(DiscountType discountType) {
        this.discountType = discountType;
    }

    public double getDiscountValue() {
        return discountValue;
    }

    public void setDiscountValue(double discountValue) {
        this.discountValue = discountValue;
    }

    public double getMinOrderAmount() {
        return minOrderAmount;
    }

    public void setMinOrderAmount(double minOrderAmount) {
        this.minOrderAmount = minOrderAmount;
    }

    public LocalDateTime getValidUntil() {
        return validUntil;
    }

    public void setValidUntil(LocalDateTime validUntil) {
        this.validUntil = validUntil;
    }

    public Integer getUsageLimit() {
        return usageLimit;
    }

    public void setUsageLimit(Integer usageLimit) {
        this.usageLimit = usageLimit;
    }

    public int getUsedCount() {
        return usedCount;
    }

    public void setUsedCount(int usedCount) {
        this.usedCount = usedCount;
    }

    public boolean isActive() {
        return isActive;
    }

    public void setActive(boolean active) {
        isActive = active;
    }
}
