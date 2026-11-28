package com.emergency.auth.repository;

import com.emergency.auth.entity.OtpVerification;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import jakarta.persistence.LockModeType;
import java.util.Optional;

public interface OtpVerificationRepository
        extends JpaRepository<OtpVerification, Long> {

    Optional<OtpVerification> findByIdentifier(String identifier);

    void deleteByIdentifier(String identifier);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT o FROM OtpVerification o WHERE o.identifier = :identifier")
    Optional<OtpVerification> findByIdentifierForUpdate(
        @Param("identifier") String identifier
    );
}