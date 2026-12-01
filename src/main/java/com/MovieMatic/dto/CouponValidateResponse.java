package com.MovieMatic.dto;

import com.fasterxml.jackson.annotation.JsonInclude;

/**
 * Data transfer object encapsulating the coupon validation response returned to the client.
 * Provides discount calculation results or business error explanations.
 *
 * @author CodeFactoryAgent
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public class CouponValidateResponse {

    /**
     * Flag indicating whether the submitted coupon code is valid for the specified order total.
     */
    private boolean valid;

    /**
     * Calculated monetary discount amount deducted from the order total.
     */
    private Double discountAmount;

    /**
     * Net payable amount after applying the promotional discount.
     */
    private Double finalAmount;

    /**
     * Descriptive business status message or error explanation.
     */
    private String message;

    /**
     * Default constructor for serialization frameworks.
     */
    public CouponValidateResponse() {
    }

    /**
     * Constructor for successful coupon validation responses.
     *
     * @param valid true if validation succeeded
     * @param discountAmount the calculated monetary discount
     * @param finalAmount the net order total after discount
     */
    public CouponValidateResponse(boolean valid, Double discountAmount, Double finalAmount) {
        this.valid = valid;
        this.discountAmount = discountAmount;
        this.finalAmount = finalAmount;
    }

    /**
     * Constructor for validation failure or informative responses.
     *
     * @param valid validation status flag
     * @param message descriptive failure reason or notification
     */
    public CouponValidateResponse(boolean valid, String message) {
        this.valid = valid;
        this.message = message;
    }

    /**
     * Full parameterized constructor.
     *
     * @param valid validation status flag
     * @param discountAmount discount monetary amount
     * @param finalAmount net payable monetary amount
     * @param message descriptive response message
     */
    public CouponValidateResponse(boolean valid, Double discountAmount, Double finalAmount, String message) {
        this.valid = valid;
        this.discountAmount = discountAmount;
        this.finalAmount = finalAmount;
        this.message = message;
    }

    public boolean isValid() {
        return valid;
    }

    public void setValid(boolean valid) {
        this.valid = valid;
    }

    public Double getDiscountAmount() {
        return discountAmount;
    }

    public void setDiscountAmount(Double discountAmount) {
        this.discountAmount = discountAmount;
    }

    public Double getFinalAmount() {
        return finalAmount;
    }

    public void setFinalAmount(Double finalAmount) {
        this.finalAmount = finalAmount;
    }

    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }
}
