package com.MovieMatic.dto;

/**
 * Data transfer object representing the response payload for a ticket booking creation.
 *
 * @author CodeFactoryAgent
 */
public class BookingResponse {

    /**
     * Unique identifier of the persisted booking.
     */
    private Long bookingId;

    /**
     * Final payable total amount for the booking.
     */
    private double totalAmount;

    /**
     * Applied promotional discount amount deducted from original price.
     */
    private double discountAmount;

    public BookingResponse() {
    }

    public BookingResponse(Long bookingId, double totalAmount, double discountAmount) {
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

    public double getTotalAmount() {
        return totalAmount;
    }

    public void setTotalAmount(double totalAmount) {
        this.totalAmount = totalAmount;
    }

    public double getDiscountAmount() {
        return discountAmount;
    }

    public void setDiscountAmount(double discountAmount) {
        this.discountAmount = discountAmount;
    }
}
