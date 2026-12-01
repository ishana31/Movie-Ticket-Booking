package com.MovieMatic.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.MovieMatic.model.Coupon;

/**
 * Spring Data JPA repository interface for performing CRUD and search operations
 * on {@link Coupon} entities in the MovieMatic database.
 *
 * @author CodeFactoryAgent
 */
@Repository
public interface CouponRepository extends JpaRepository<Coupon, Long> {

    /**
     * Finds an active promotional coupon by its code, ignoring letter case.
     *
     * @param code the promotional coupon code to match
     * @return an {@link Optional} containing the matching active coupon if found, or empty
     */
    Optional<Coupon> findByCodeIgnoreCaseAndIsActiveTrue(String code);

    /**
     * Finds any promotional coupon by its code regardless of active status, ignoring letter case.
     *
     * @param code the promotional coupon code to match
     * @return an {@link Optional} containing the coupon if found, or empty
     */
    Optional<Coupon> findByCodeIgnoreCase(String code);

    /**
     * Checks if a coupon with the given code already exists in the system, ignoring letter case.
     *
     * @param code the promotional coupon code to check
     * @return true if a coupon exists with the code, false otherwise
     */
    boolean existsByCodeIgnoreCase(String code);
}
