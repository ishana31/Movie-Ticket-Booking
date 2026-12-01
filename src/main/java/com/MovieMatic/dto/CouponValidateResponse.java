package com.MovieMatic.dto;

/**
 * Data transfer object representing the validation result and calculated discount
 * for a promotional coupon.
 *
 * @author CodeFactoryAgent
 */
public class CouponValidateResponse {

    /**
     * Whether the coupon is valid and eligible for application.
     */
    private boolean valid;

    /**
     * Calculated discount amount in currency units.
     */
    private double discountAmount;

    /**
     * Calculated final payable amount after deducting the discount.
     */
    private double finalAmount;

    public CouponValidateResponse() {
    }

    public CouponValidateResponse(boolean valid, double discountAmount, double finalAmount) {
        this.valid = valid;
        this.discountAmount = discountAmount;
        this.finalAmount = finalAmount;
    }

    public boolean isValid() {
        return valid;
    }

    public void setValid(boolean valid) {
        this.valid = valid;
    }

    public double getDiscountAmount() {
        return discountAmount;
    }

    public void setDiscountAmount(double discountAmount) {
        this.discountAmount = discountAmount;
    }

    public double getFinalAmount() {
        return finalAmount;
    }

    public void setFinalAmount(double finalAmount) {
        this.finalAmount = finalAmount;
    }
}
