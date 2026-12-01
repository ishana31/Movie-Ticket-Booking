package com.MovieMatic.dto;

/**
 * Data transfer object representing a coupon validation request.
 *
 * @author CodeFactoryAgent
 */
public class CouponValidateRequest {

    /**
     * Promotional coupon code to validate.
     */
    private String code;

    /**
     * Order / booking total amount prior to discount application.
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
