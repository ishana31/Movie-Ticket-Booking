package com.MovieMatic.exception;

/**
 * Exception thrown when coupon validation fails due to expiry, spend limits,
 * inactive state, or invalid promotional codes.
 *
 * @author CodeFactoryAgent
 */
public class CouponValidationException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    /**
     * Constructs a new CouponValidationException with the specified descriptive message.
     *
     * @param message descriptive failure reason
     */
    public CouponValidationException(String message) {
        super(message);
    }
}
