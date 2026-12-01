package com.MovieMatic.dto;

/**
 * Data transfer object encapsulating client parameters when initiating a ticket booking.
 * Carries show identification, selected seat numbers, and optional promotional coupon code.
 *
 * @author CodeFactoryAgent
 */
public class BookingRequest {

    /**
     * Unique identifier of the show to reserve seats for.
     */
    private Long showId;

    /**
     * Comma-separated list of selected seat labels (e.g. "A1,A2").
     */
    private String seatNumbers;

    /**
     * Count of individual seats included in this booking.
     */
    private int seatCount;

    /**
     * Optional promotional discount code entered by the user at checkout.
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
