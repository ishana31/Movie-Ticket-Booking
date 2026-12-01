package com.MovieMatic.model;

import java.time.LocalDateTime;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/**
 * JPA entity representing a promotional coupon or discount code in the MovieMatic platform.
 *
 * @author CodeFactoryAgent
 */
@Entity
@Table(name = "coupons")
public class Coupon {

    private static final Logger log = LoggerFactory.getLogger(Coupon.class);

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "code", unique = true, nullable = false, length = 64)
    private String code;

    @Enumerated(EnumType.STRING)
    @Column(name = "discount_type", nullable = false, length = 32)
    private DiscountType discountType;

    @Column(name = "discount_value", nullable = false)
    private double discountValue;

    @Column(name = "min_order_amount")
    private double minOrderAmount;

    @Column(name = "valid_until")
    private LocalDateTime validUntil;

    @Column(name = "usage_limit")
    private Integer usageLimit;

    @Column(name = "used_count", nullable = false)
    private int usedCount = 0;

    @Column(name = "is_active", nullable = false)
    private boolean isActive = true;

    /**
     * Default constructor for JPA.
     */
    public Coupon() {
    }

    /**
     * Convenience constructor to initialize promotional coupons with validation parameters.
     *
     * @param code           Unique promo code
     * @param discountType   PERCENTAGE or FLAT
     * @param discountValue  Discount rate or flat monetary value
     * @param minOrderAmount Minimum subtotal required to qualify
     * @param validUntil     Expiration date-time
     * @param usageLimit     Maximum allowable redemption count
     * @param isActive       Whether the coupon is currently active
     */
    public Coupon(String code, DiscountType discountType, double discountValue,
                  double minOrderAmount, LocalDateTime validUntil,
                  Integer usageLimit, boolean isActive) {
        this.code = code != null ? code.trim().toUpperCase() : null;
        this.discountType = discountType;
        this.discountValue = discountValue;
        this.minOrderAmount = minOrderAmount;
        this.validUntil = validUntil;
        this.usageLimit = usageLimit;
        this.usedCount = 0;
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
        this.code = code != null ? code.trim().toUpperCase() : null;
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

    public boolean getIsActive() {
        return isActive;
    }

    public void setActive(boolean active) {
        this.isActive = active;
    }

    public void setIsActive(boolean active) {
        this.isActive = active;
    }

    /**
     * Checks if this coupon is expired based on current server time.
     *
     * @return true if validUntil is in the past
     */
    public boolean isExpired() {
        return validUntil != null && LocalDateTime.now().isAfter(validUntil);
    }

    /**
     * Checks if maximum redemption limit has been met or exceeded.
     *
     * @return true if usedCount >= usageLimit
     */
    public boolean isUsageLimitReached() {
        return usageLimit != null && usageLimit > 0 && usedCount >= usageLimit;
    }

    /**
     * Increments the redemption count upon successful checkout.
     */
    public void incrementUsedCount() {
        this.usedCount++;
        log.info("Coupon code={} used count incremented to {}", code, usedCount);
    }
}
