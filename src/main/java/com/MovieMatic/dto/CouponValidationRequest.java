package com.MovieMatic.dto;

/**
 * Data transfer object encapsulating coupon validation requests from the checkout UI.
 *
 * @author CodeFactoryAgent
 */
public class CouponValidationRequest {

    private String code;
    private Double totalAmount;

    public CouponValidationRequest() {
    }

    public CouponValidationRequest(String code, Double totalAmount) {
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
