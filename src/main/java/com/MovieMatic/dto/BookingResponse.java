package com.MovieMatic.dto;

/**
 * Data transfer object returned to the client upon successful booking creation.
 * Contains the generated booking identifier, final payable total amount, and discount amount.
 *
 * @author CodeFactoryAgent
 */
public class BookingResponse {

    /**
     * Unique identifier of the persisted booking entity.
     */
    private Long bookingId;

    /**
     * Final payable total amount for the booking after promotional discount subtraction.
     */
    private Double totalAmount;

    /**
     * Monetary discount amount deducted from the gross booking price.
     */
    private Double discountAmount;

    public BookingResponse() {
    }

    public BookingResponse(Long bookingId, Double totalAmount, Double discountAmount) {
        this.bookingId = bookingId;
        this.totalAmount = totalAmount;
        this.discountAmount = discountAmount;
    }

    public Long getBookingId() {
        return bookingId;
    }

    public void setBookingId(Long bookingId) {
        this.bookingId = bookingId;
    }

    public Double getTotalAmount() {
        return totalAmount;
    }

    public void setTotalAmount(Double totalAmount) {
        this.totalAmount = totalAmount;
    }

    public Double getDiscountAmount() {
        return discountAmount;
    }

    public void setDiscountAmount(Double discountAmount) {
        this.discountAmount = discountAmount;
    }
}
