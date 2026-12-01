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
 * Startup database initializer to seed standard promotional coupons if not already present.
 * Ensures 'SAVE20' is readily available for interactive checkout testing.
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
        try {
            if (couponRepository.findByCodeIgnoreCase("SAVE20").isEmpty()) {
                Coupon save20 = new Coupon(
                        "SAVE20",
                        DiscountType.PERCENTAGE,
                        20.0,
                        300.0,
                        LocalDateTime.now().plusYears(2),
                        1000,
                        true
                );
                couponRepository.save(save20);
                log.info("Initialized default promotional coupon: SAVE20 (20% off, min spend ₹300.00)");
            }
        } catch (Exception e) {
            log.warn("CouponDataInitializer skipped or encountered non-fatal notice: {}", e.getMessage());
        }
    }
}
