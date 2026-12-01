package com.MovieMatic.model;

/**
 * Enumeration representing the supported promotional discount calculation types
 * within the MovieMatic ticket booking application.
 *
 * @author CodeFactoryAgent
 */
public enum DiscountType {
    /**
     * Percentage discount applied against the total booking order value.
     */
    PERCENTAGE,

    /**
     * Flat fixed monetary discount subtracted from the total booking order value.
     */
    FLAT
}
