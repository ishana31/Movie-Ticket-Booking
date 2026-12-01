package com.MovieMatic.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import com.MovieMatic.model.Coupon;

/**
 * Spring Data JPA repository for managing {@link Coupon} persistence operations.
 *
 * @author CodeFactoryAgent
 */
@Repository
public interface CouponRepository extends JpaRepository<Coupon, Long> {

    /**
     * Find an active promotional coupon by code ignoring case sensitivity.
     *
     * @param code coupon code string
     * @return Optional containing the active Coupon if found
     */
    @Query("SELECT c FROM Coupon c WHERE LOWER(c.code) = LOWER(:code) AND c.isActive = true")
    Optional<Coupon> findByCodeIgnoreCaseAndIsActiveTrue(@Param("code") String code);

    /**
     * Find a promotional coupon by code ignoring case sensitivity, regardless of active state.
     *
     * @param code coupon code string
     * @return Optional containing the Coupon if found
     */
    Optional<Coupon> findByCodeIgnoreCase(String code);
}
