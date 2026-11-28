package com.emergency.auth.repository;

import com.emergency.auth.model.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

@Repository
public interface UserRepository extends JpaRepository<User, Long> {
    Optional<User> findByUsername(String username);
    Optional<User> findByEmail(String email);
    Optional<User> findByEmailIgnoreCaseAndEmailVerifiedTrue(String email);
    Optional<User> findByPhoneNumberAndPhoneVerifiedTrue(String phoneNumber);
    Optional<User> findByPhoneNumber(String phoneNumber);
    boolean existsByUsername(String username);
    boolean existsByEmail(String email);
    boolean existsByPhoneNumber(String phoneNumber);
    @Query(value = """
        SELECT EXISTS (
            SELECT 1 FROM (
                SELECT regexp_replace(
                    phone_number, '[^0-9]', '', 'g'
                ) AS digits
                FROM users
                WHERE phone_number IS NOT NULL
            ) p
            WHERE CASE
                WHEN length(digits) = 11
                    AND left(digits, 1) = '0'
                    THEN substr(digits, 2)
                WHEN length(digits) = 12
                    AND left(digits, 2) = '91'
                    THEN substr(digits, 3)
                WHEN length(digits) = 13
                    AND left(digits, 3) = '091'
                    THEN substr(digits, 4)
                ELSE digits
            END = :phone
        )
        """, nativeQuery = true)
    boolean existsByNormalizedPhoneNumber(
            @Param("phone") String phone);

    boolean existsByEmailIgnoreCase(String email);
}
