package com.miniwallet.repository;

import com.miniwallet.entity.OtpVerification;
import com.miniwallet.entity.enums.OtpPurpose;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface OtpVerificationRepository extends JpaRepository<OtpVerification, Long> {
    Optional<OtpVerification> findTopByEmailAndPurposeOrderByCreatedAtDescIdDesc(String email, OtpPurpose purpose);
}
