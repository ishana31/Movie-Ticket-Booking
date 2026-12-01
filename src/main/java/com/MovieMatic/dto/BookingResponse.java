package com.MovieMatic.dto;

/**
 * Data transfer object representing the successful booking response.
 *
 * @author CodeFactoryAgent
 */
public class BookingResponse {

    private Long bookingId;
    private double totalAmount;
    private double discountAmount;
    private String message;

    public BookingResponse() {
    }

    public BookingResponse(Long bookingId, double totalAmount, double discountAmount) {
        this.bookingId = bookingId;
        this.totalAmount = totalAmount;
        this.discountAmount = discountAmount;
    }

    public BookingResponse(Long bookingId, double totalAmount, double discountAmount, String message) {
        this.bookingId = bookingId;
        this.totalAmount = totalAmount;
        this.discountAmount = discountAmount;
        this.message = message;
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

    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }
}
