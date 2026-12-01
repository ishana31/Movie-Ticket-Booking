package com.MovieMatic.dto;

/**
 * Data transfer object encapsulating coupon validation request payload.
 *
 * @author CodeFactoryAgent
 */
public class CouponValidateRequest {

    /**
     * Promotional coupon code string entered by the user.
     */
    private String code;

    /**
     * Gross pre-discount order total amount.
     */
    private Double totalAmount;

    public CouponValidateRequest() {
    }

    public CouponValidateRequest(String code, Double totalAmount) {
        this.code = code;
        this.totalAmount = totalAmount;
    }

    public String getCode() {
        return code;
    }

    public void setCode(String code) {
        this.code = code;
    }

    public Double getTotalAmount() {
        return totalAmount;
    }

    public void setTotalAmount(Double totalAmount) {
        this.totalAmount = totalAmount;
    }
}
