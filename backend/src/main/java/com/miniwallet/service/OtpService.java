package com.miniwallet.service;

import com.miniwallet.dto.AuthDtos.OtpDispatchResponse;
import com.miniwallet.entity.OtpVerification;
import com.miniwallet.entity.enums.OtpPurpose;
import com.miniwallet.exception.BadRequestException;
import com.miniwallet.repository.OtpVerificationRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.Locale;

@Service
@RequiredArgsConstructor
@Slf4j
public class OtpService {

    private static final long OTP_TTL_SECONDS = 300;
    private static final int MAX_ATTEMPTS = 5;
    private static final SecureRandom SECURE_RANDOM = new SecureRandom();

    private final OtpVerificationRepository otpRepository;

    @Transactional
    public OtpDispatchResponse issueOtp(String rawEmail, OtpPurpose purpose) {
        String email = normalizeEmail(rawEmail);
        String code = String.format("%06d", SECURE_RANDOM.nextInt(1_000_000));

        OtpVerification otp = OtpVerification.builder()
                .email(email)
                .otpCode(code)
                .purpose(purpose)
                .expiresAt(LocalDateTime.now().plusSeconds(OTP_TTL_SECONDS))
                .used(false)
                .attempts(0)
                .build();
        otpRepository.save(otp);

        // TODO: SECURITY - Replace console dispatch + devOtpPreview with JavaMailSender SMTP & Redis OTP store + rate limiting
        log.info("[DEV EMAIL DISPATCH] To: {} | Purpose: {} | OTP: {} (expires in {}s)",
                email, purpose, code, OTP_TTL_SECONDS);

        return new OtpDispatchResponse(
                "Verification OTP sent to " + email + " (check dev inbox preview)",
                email,
                purpose.name(),
                OTP_TTL_SECONDS,
                code
        );
    }

    @Transactional(noRollbackFor = BadRequestException.class)
    public void verifyOtp(String rawEmail, String otpCode, OtpPurpose purpose, boolean consume) {
        String email = normalizeEmail(rawEmail);
        OtpVerification latest = otpRepository
                .findTopByEmailAndPurposeOrderByCreatedAtDescIdDesc(email, purpose)
                .orElseThrow(() -> new BadRequestException("No OTP found for this email. Please request a new OTP."));

        if (latest.isUsed()) {
            throw new BadRequestException("This OTP has already been used. Please request a new one.");
        }
        if (latest.getExpiresAt().isBefore(LocalDateTime.now())) {
            throw new BadRequestException("This OTP has expired. Please request a new one.");
        }
        if (latest.getAttempts() >= MAX_ATTEMPTS) {
            throw new BadRequestException("Too many failed OTP attempts. Please request a new OTP.");
        }

        if (!latest.getOtpCode().equals(otpCode)) {
            latest.setAttempts(latest.getAttempts() + 1);
            otpRepository.save(latest);
            throw new BadRequestException("Invalid 6-digit OTP code.");
        }

        if (consume) {
            latest.setUsed(true);
            otpRepository.save(latest);
        }
    }

    private String normalizeEmail(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }
}
