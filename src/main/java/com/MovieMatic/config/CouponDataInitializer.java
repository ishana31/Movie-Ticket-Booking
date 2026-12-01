package com.MovieMatic.config;

import java.time.LocalDateTime;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

import com.MovieMatic.model.Coupon;
import com.MovieMatic.model.DiscountType;
import com.MovieMatic.repository.CouponRepository;

/**
 * Database pre-seeder initializing default promotional discount coupons on startup
 * to support immediate checkout testing and development verification.
 *
 * @author CodeFactoryAgent
 */
@Component
public class CouponDataInitializer implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(CouponDataInitializer.class);

    private final CouponRepository couponRepository;

    @Autowired
    public CouponDataInitializer(CouponRepository couponRepository) {
        this.couponRepository = couponRepository;
    }

    @Override
    public void run(String... args) {
        log.info("Checking and seeding default promotional coupons...");

        seedCouponIfNotExists("SAVE20", DiscountType.PERCENTAGE, 20.0, 300.0,
                LocalDateTime.now().plusMonths(6), 100, 0, true);

        seedCouponIfNotExists("FLAT50", DiscountType.FLAT, 50.0, 200.0,
                LocalDateTime.now().plusMonths(6), 50, 0, true);

        seedCouponIfNotExists("EXPIRED10", DiscountType.PERCENTAGE, 10.0, 100.0,
                LocalDateTime.now().minusDays(5), 50, 0, true);

        seedCouponIfNotExists("LIMITREACHED", DiscountType.FLAT, 30.0, 100.0,
                LocalDateTime.now().plusMonths(1), 5, 5, true);

        log.info("Coupon pre-seeding completed. Total coupons in database: {}", couponRepository.count());
    }

    private void seedCouponIfNotExists(String code, DiscountType discountType, double discountValue,
                                      double minOrderAmount, LocalDateTime validUntil,
                                      Integer usageLimit, int usedCount, boolean isActive) {
        if (!couponRepository.existsByCodeIgnoreCase(code)) {
            Coupon coupon = new Coupon(code, discountType, discountValue, minOrderAmount,
                    validUntil, usageLimit, usedCount, isActive);
            couponRepository.save(coupon);
            log.info("Pre-seeded coupon: {} ({}, value: {}, minOrder: ₹{})",
                    code, discountType, discountValue, minOrderAmount);
        } else {
            log.debug("Coupon '{}' already exists in repository; skipping seed", code);
        }
    }
}
