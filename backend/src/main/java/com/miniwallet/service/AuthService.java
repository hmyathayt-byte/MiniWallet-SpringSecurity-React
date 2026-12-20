package com.miniwallet.service;

import com.miniwallet.dto.AuthDtos.*;
import com.miniwallet.entity.User;
import com.miniwallet.entity.Wallet;
import com.miniwallet.entity.enums.*;
import com.miniwallet.exception.BadRequestException;
import com.miniwallet.exception.ConflictException;
import com.miniwallet.exception.ForbiddenActionException;
import com.miniwallet.exception.ResourceNotFoundException;
import com.miniwallet.repository.UserRepository;
import com.miniwallet.repository.WalletRepository;
import lombok.RequiredArgsConstructor;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class AuthService {
	
	private final PasswordEncoder passwordEncoder;
    private final UserRepository userRepository;
    private final WalletRepository walletRepository;
    private final OtpService otpService;
    private final DtoMapper dtoMapper;

    public OtpDispatchResponse sendSignupOtp(SendSignupOtpRequest request) {
        String username = request.username().trim();
        String email = request.email().trim().toLowerCase(Locale.ROOT);

        if (userRepository.existsByUsername(username)) {
            throw new ConflictException("Username '" + username + "' is already taken");
        }
        if (userRepository.existsByEmail(email)) {
            throw new ConflictException("Email '" + email + "' is already registered");
        }

        return otpService.issueOtp(email, OtpPurpose.SIGNUP);
    }

    @Transactional
    public UserProfileResponse register(RegisterRequest request) {
        String username = request.username().trim();
        String email = request.email().trim().toLowerCase(Locale.ROOT);

        if (userRepository.existsByUsername(username)) {
            throw new ConflictException("Username '" + username + "' is already taken");
        }
        if (userRepository.existsByEmail(email)) {
            throw new ConflictException("Email '" + email + "' is already registered");
        }

        otpService.verifyOtp(email, request.otpCode().trim(), OtpPurpose.SIGNUP, true);

        // TODO: SECURITY - Hash password with BCryptPasswordEncoder & check against compromised password list
        // Strictly enforce ROLE_USER on self-registration (only one ROLE_BUSINESS Platform Owner exists)
        User newUser = User.builder()
                .username(username)
                .email(email)
                .password(request.password())
                .fullName(request.fullName().trim())
                .role(Role.ROLE_USER)
                .authProvider(AuthProvider.LOCAL)
                .accountStatus(AccountStatus.ACTIVE)
                .build();
        User savedUser = userRepository.save(newUser);

        Wallet wallet = Wallet.builder()
                .user(savedUser)
                .walletNumber(generateNextWalletNumber())
                .balance(BigDecimal.ZERO.setScale(2))
                .currency("MMK")
                .status(WalletStatus.ACTIVE)
                .isPlatformWallet(false)
                .build();
        Wallet savedWallet = walletRepository.save(wallet);

        return dtoMapper.toUserProfile(savedUser, savedWallet);
    }

    @Transactional(readOnly = true)
    public UserProfileResponse login(LoginRequest request) {
        // TODO: SECURITY - Replace with Spring Security AuthenticationManager + JWT + Refresh Token + Brute-force lockout
        User user = userRepository.findByUsername(request.username().trim())
                .orElseThrow(() -> new BadRequestException("Invalid username or password"));

        if (user.getAccountStatus() != AccountStatus.ACTIVE) {
            throw new ForbiddenActionException(
                    "Account is " + user.getAccountStatus() + ". Contact Security Admin to restore access.");
        }

        if (!user.getPassword().equals(request.password())) {
            throw new BadRequestException("Invalid username or password");
        }

        Wallet wallet = walletRepository.findByUserIdWithUser(user.getId()).orElse(null);
        return dtoMapper.toUserProfile(user, wallet);
    }

    public OtpDispatchResponse sendForgotPasswordOtp(ForgotPasswordSendOtpRequest request) {
        String email = request.email().trim().toLowerCase(Locale.ROOT);
        // TODO: SECURITY - In production, return generic 200 message without disclosing whether email exists
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new ResourceNotFoundException("No account found with email: " + email));

        if (user.getAccountStatus() == AccountStatus.BANNED) {
            throw new ForbiddenActionException("Banned accounts cannot reset passwords.");
        }

        return otpService.issueOtp(email, OtpPurpose.PASSWORD_RESET);
    }

    public SimpleMessageResponse verifyForgotPasswordOtp(VerifyOtpRequest request) {
        String email = request.email().trim().toLowerCase(Locale.ROOT);
        otpService.verifyOtp(email, request.otpCode().trim(), OtpPurpose.PASSWORD_RESET, false);
        return new SimpleMessageResponse("OTP verified. You may now set a new password.");
    }

    @Transactional
    public SimpleMessageResponse resetPassword(ResetPasswordRequest request) {
        String email = request.email().trim().toLowerCase(Locale.ROOT);
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new ResourceNotFoundException("No account found with email: " + email));

        otpService.verifyOtp(email, request.otpCode().trim(), OtpPurpose.PASSWORD_RESET, true);

        // TODO: SECURITY - Encode newPassword with BCryptPasswordEncoder and revoke existing JWT refresh tokens
        user.setPassword(request.newPassword());
        user.setFailedLoginAttempts(0);
        if (user.getAccountStatus() == AccountStatus.LOCKED) {
            user.setAccountStatus(AccountStatus.ACTIVE);
            user.setLockedUntil(null);
        }
        userRepository.save(user);

        return new SimpleMessageResponse("Password has been reset successfully. You can now log in.");
    }

    @Transactional(readOnly = true)
    public List<UserProfileResponse> getDemoUsers() {
        List<User> users = userRepository.findAllByOrderByIdAsc();
        Map<Long, Wallet> walletsByUserId = walletRepository.findAllWithUsers().stream()
                .collect(Collectors.toMap(w -> w.getUser().getId(), Function.identity()));

        return users.stream()
                .map(u -> dtoMapper.toUserProfile(u, walletsByUserId.get(u.getId())))
                .toList();
    }

    private String generateNextWalletNumber() {
        long seq = 100001L + walletRepository.count();
        String candidate = "MW-" + seq;
        while (walletRepository.existsByWalletNumber(candidate)) {
            seq++;
            candidate = "MW-" + seq;
        }
        return candidate;
    }
}
