package com.MovieMatic.exception;

/**
 * Exception thrown when a promotional coupon code fails validation due to expiration,
 * insufficient booking amount, exceeded usage limit, or invalid/inactive status.
 *
 * @author CodeFactoryAgent
 */
public class CouponValidationException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    /**
     * Constructs a new CouponValidationException with the specified descriptive error message.
     *
     * @param message the business explanation for the validation failure
     */
    public CouponValidationException(String message) {
        super(message);
    }

    /**
     * Constructs a new CouponValidationException with the specified error message and underlying cause.
     *
     * @param message the business explanation for the validation failure
     * @param cause the root cause throwable
     */
    public CouponValidationException(String message, Throwable cause) {
        super(message, cause);
    }
}
