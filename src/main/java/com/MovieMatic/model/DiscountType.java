package com.MovieMatic.model;

/**
 * Enumeration representing the supported promotional discount calculation types.
 *
 * @author CodeFactoryAgent
 */
public enum DiscountType {
    /**
     * Percentage-based discount relative to the total booking amount (e.g. 20% off).
     */
    PERCENTAGE,

    /**
     * Flat-rate currency reduction applied directly to the booking total (e.g. ₹50 off).
     */
    FLAT
}
