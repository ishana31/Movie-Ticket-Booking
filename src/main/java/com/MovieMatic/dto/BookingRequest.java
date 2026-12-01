package com.MovieMatic.dto;

/**
 * Data transfer object representing a request to create a movie ticket booking.
 *
 * @author CodeFactoryAgent
 */
public class BookingRequest {

    private Long showId;

    private String seatNumbers;

    private int seatCount;

    /**
     * Optional promotional coupon code applied at checkout.
     */
    private String couponCode;

    public BookingRequest() {
    }

    public BookingRequest(Long showId, String seatNumbers, String couponCode) {
        this.showId = showId;
        this.seatNumbers = seatNumbers;
        this.couponCode = couponCode;
    }

    public Long getShowId() {
        return showId;
    }

    public void setShowId(Long showId) {
        this.showId = showId;
    }

    public String getSeatNumbers() {
        return seatNumbers;
    }

    public void setSeatNumbers(String seatNumbers) {
        this.seatNumbers = seatNumbers;
    }

    public int getSeatCount() {
        return seatCount;
    }

    public void setSeatCount(int seatCount) {
        this.seatCount = seatCount;
    }

    public String getCouponCode() {
        return couponCode;
    }

    public void setCouponCode(String couponCode) {
        this.couponCode = couponCode;
    }
}
