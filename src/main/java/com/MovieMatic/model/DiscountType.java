package com.MovieMatic.model;

/**
 * Enumeration of supported discount calculation mechanisms for promotional coupons.
 *
 * @author CodeFactoryAgent
 */
public enum DiscountType {

    /**
     * Percentage-based discount deducted from order total (e.g., 20%).
     */
    PERCENTAGE,

    /**
     * Fixed flat amount deducted directly from order total (e.g., ₹50.00).
     */
    FLAT
}
