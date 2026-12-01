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
 * Domain entity representing a promotional discount coupon.
 * Stores discount rates, spend thresholds, validity period, and usage limits.
 *
 * @author CodeFactoryAgent
 */
@Entity
@Table(name = "coupons")
public class Coupon {

    private static final Logger log = LoggerFactory.getLogger(Coupon.class);

    /**
     * Unique identifier for the coupon entity.
     */
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /**
     * Promotional coupon code (e.g., "SAVE20"). Evaluated in a case-insensitive manner.
     */
    @Column(nullable = false, unique = true)
    private String code;

    /**
     * Calculation strategy for the discount: PERCENTAGE or FLAT.
     */
    @Enumerated(EnumType.STRING)
    @Column(name = "discount_type", nullable = false)
    private DiscountType discountType;

    /**
     * Numeric discount value. Represents percentage if PERCENTAGE, or flat monetary amount if FLAT.
     */
    @Column(name = "discount_value", nullable = false)
    private double discountValue;

    /**
     * Minimum booking / order amount required before this coupon can be applied.
     */
    @Column(name = "min_order_amount")
    private Double minOrderAmount = 0.0;

    /**
     * Expiration timestamp after which the coupon cannot be redeemed.
     */
    @Column(name = "valid_until")
    private LocalDateTime validUntil;

    /**
     * Maximum allowed redemption limit across all orders. Null indicates unlimited usage.
     */
    @Column(name = "usage_limit")
    private Integer usageLimit;

    /**
     * Counter tracking how many times this coupon has been successfully applied to bookings.
     */
    @Column(name = "used_count", nullable = false)
    private int usedCount = 0;

    /**
     * Operational flag indicating if the coupon is currently active.
     */
    @Column(name = "is_active", nullable = false)
    private boolean isActive = true;

    /**
     * Default no-argument constructor required by JPA.
     */
    public Coupon() {
    }

    /**
     * Convenience constructor to create fully parameterized coupon instances.
     *
     * @param code promotional coupon code
     * @param discountType discount calculation type
     * @param discountValue numeric value of the discount
     * @param minOrderAmount minimum order amount threshold
     * @param validUntil expiration timestamp
     * @param usageLimit maximum redemption limit
     * @param isActive operational status flag
     */
    public Coupon(String code, DiscountType discountType, double discountValue,
                  Double minOrderAmount, LocalDateTime validUntil, Integer usageLimit, boolean isActive) {
        this.code = code != null ? code.trim().toUpperCase() : null;
        this.discountType = discountType;
        this.discountValue = discountValue;
        this.minOrderAmount = minOrderAmount;
        this.validUntil = validUntil;
        this.usageLimit = usageLimit;
        this.isActive = isActive;
        this.usedCount = 0;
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

    public Double getMinOrderAmount() {
        return minOrderAmount;
    }

    public void setMinOrderAmount(Double minOrderAmount) {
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

    public void setIsActive(boolean isActive) {
        this.isActive = isActive;
    }

    @Override
    public String toString() {
        return "Coupon{" +
                "id=" + id +
                ", code='" + code + '\'' +
                ", discountType=" + discountType +
                ", discountValue=" + discountValue +
                ", minOrderAmount=" + minOrderAmount +
                ", validUntil=" + validUntil +
                ", usageLimit=" + usageLimit +
                ", usedCount=" + usedCount +
                ", isActive=" + isActive +
                '}';
    }
}
// End of Coupon domain entity
