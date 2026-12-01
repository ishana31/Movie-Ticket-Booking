package com.MovieMatic.controller;

import java.util.HashMap;
import java.util.Map;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.MovieMatic.dto.CouponValidateRequest;
import com.MovieMatic.dto.CouponValidateResponse;
import com.MovieMatic.exception.CouponValidationException;
import com.MovieMatic.service.CouponService;

/**
 * REST controller managing promotional coupon operations including real-time code validation,
 * discount rate calculations, and order spend threshold verification.
 *
 * @author CodeFactoryAgent
 */
@RestController
@RequestMapping("/user/coupons")
public class CouponController {

    private static final Logger log = LoggerFactory.getLogger(CouponController.class);

    private final CouponService couponService;

    @Autowired
    public CouponController(CouponService couponService) {
        this.couponService = couponService;
    }

    /**
     * Validates a promotional discount coupon code against a gross booking order amount.
     * Ensures coupon existence, active status, expiration timestamp, usage quota, and minimum spend.
     *
     * @param request payload containing coupon code and gross pre-discount total amount
     * @return 200 OK with discount calculation if valid, or 400 Bad Request with descriptive error message
     */
    @PostMapping("/validate")
    public ResponseEntity<?> validateCoupon(@RequestBody CouponValidateRequest request) {
        log.info("Processing coupon validation request: code='{}', amount={}", 
                request != null ? request.getCode() : "null",
                request != null ? request.getTotalAmount() : "null");

        if (request == null || request.getCode() == null || request.getCode().trim().isEmpty() || request.getTotalAmount() == null) {
            Map<String, String> error = new HashMap<>();
            error.put("message", "Invalid or expired coupon code");
            return ResponseEntity.badRequest().body(error);
        }

        try {
            CouponValidateResponse response = couponService.validateCoupon(request.getCode(), request.getTotalAmount());
            return ResponseEntity.ok(response);
        } catch (CouponValidationException e) {
            log.warn("Coupon validation failed for code '{}': {}", request.getCode(), e.getMessage());
            Map<String, String> error = new HashMap<>();
            error.put("message", e.getMessage());
            return ResponseEntity.badRequest().body(error);
        }
    }
}
