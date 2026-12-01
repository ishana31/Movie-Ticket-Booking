package com.MovieMatic.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.MovieMatic.model.Coupon;

/**
 * Spring Data JPA repository for {@link Coupon} management.
 *
 * @author CodeFactoryAgent
 */
@Repository
public interface CouponRepository extends JpaRepository<Coupon, Long> {

    /**
     * Finds an active promotional coupon by code, ignoring case distinctions.
     *
     * @param code the promotional discount code
     * @return an {@link Optional} containing the active coupon if found, or empty
     */
    Optional<Coupon> findByCodeIgnoreCaseAndIsActiveTrue(String code);

    /**
     * Checks if a coupon exists matching the provided code ignoring case.
     *
     * @param code coupon code string
     * @return true if coupon code is present
     */
    boolean existsByCodeIgnoreCase(String code);
}
