package com.emergency.auth.service;

import com.emergency.auth.dto.*;
import com.emergency.auth.entity.OtpVerification;
import com.emergency.auth.model.Role;
import com.emergency.auth.model.User;
import com.emergency.auth.repository.OtpVerificationRepository;
import com.emergency.auth.repository.UserRepository;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.SimpleMailMessage;

import java.time.Instant;
import java.time.Duration;
import java.util.Optional;
import java.security.SecureRandom;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.JsonNode;
import org.springframework.transaction.annotation.Transactional;

@Service
public class OtpService {

private final OtpVerificationRepository otpRepo;
private final UserRepository userRepo;
private final PasswordEncoder passwordEncoder =
        new BCryptPasswordEncoder();

    private final JavaMailSender mailSender;
    private final TwilioVerifyService twilioVerifyService;
    @Value("${SPRING_MAIL_USERNAME:}")
    private String mailUsername;

    @Value("${SPRING_MAIL_HOST:}")
    private String mailHost;

    @Value("${SMS_PROVIDER_ENABLED:false}")
    private boolean smsEnabled;

    @Autowired
    public OtpService(OtpVerificationRepository otpRepo, UserRepository userRepo, JavaMailSender mailSender, TwilioVerifyService twilioVerifyService) {
        this.otpRepo = otpRepo;
        this.userRepo = userRepo;
        this.mailSender = mailSender;
        this.twilioVerifyService = twilioVerifyService;
    }

    private String normalizePhone(String phone) {
        String digits = phone.replaceAll("[^0-9]", "");

        if (digits.length() == 11 && digits.startsWith("0")) {
            return digits.substring(1);
        }

        if (digits.length() == 12 && digits.startsWith("91")) {
            return digits.substring(2);
        }

        if (digits.length() == 13 && digits.startsWith("091")) {
            return digits.substring(3);
        }

        return digits;
    }

    private String generateOtp() {
        SecureRandom secureRandom = new SecureRandom();
        int number = 100000 + secureRandom.nextInt(900000);
        return String.valueOf(number);
    }

        private java.util.Map<String, Object> otpSession(
            OtpVerification otp, boolean resumed) {

        Instant now = Instant.now();

        return java.util.Map.of(
                "message", resumed
                    ? "Existing verification session resumed."
                    : "Verification code sent.",
                "resumed", resumed,
                "expiresInSeconds", Math.max(0,
                    Duration.between(now, otp.getExpiry()).getSeconds()),
                "resendInSeconds", Math.max(0,
                    Duration.between(now,
                        otp.getExpiry().minusSeconds(240)).getSeconds())
        );
    }

    private boolean matchesPendingRegistration(
            OtpVerification otp, RegisterRequest request) {

        try {
            JsonNode p = new ObjectMapper()
                    .readTree(otp.getPendingPayload());

            return passwordEncoder.matches(
                    request.getPassword(),
                    p.path("password").asText(""))
                && java.util.Objects.equals(
                    request.getUsername(), p.path("username").asText(null))
                && java.util.Objects.equals(
                    request.getFullName(), p.path("fullName").asText(null))
                && java.util.Objects.equals(
                    request.getRole().name(), p.path("role").asText(null))
                && java.util.Objects.equals(
                    request.getEmail(), p.path("email").asText(null))
                && java.util.Objects.equals(
                    request.getPhoneNumber(), p.path("phoneNumber").asText(null))
                && java.util.Objects.equals(
                    request.getDepartment(), p.path("department").asText(null))
                && java.util.Objects.equals(
                    request.getDesignation(), p.path("designation").asText(null))
                && java.util.Objects.equals(
                    request.getOfficeLocation(), p.path("officeLocation").asText(null))
                && java.util.Objects.equals(
                    request.getResponderCategory(), p.path("responderCategory").asText(null))
                && java.util.Objects.equals(
                    request.getEmployeeId(), p.path("employeeId").asText(null))
                && java.util.Objects.equals(
                    request.getBaseLocation(), p.path("baseLocation").asText(null));

        } catch (Exception e) {
            return false;
        }
    }

    public java.util.Map<String, Object> requestOtp(@Valid RegisterRequest request) {
        if (request.getRole() == Role.ADMIN) {
            throw new IllegalArgumentException("ADMIN registration is not allowed via OTP flow");
        }
        if (userRepo.existsByUsername(request.getUsername())) {
            throw new IllegalArgumentException("Username already exists");
        }
        if (request.getEmail() != null && !request.getEmail().isEmpty() && userRepo.existsByEmailIgnoreCase(request.getEmail())) {
            throw new IllegalArgumentException("Email already in use");
        }
        if (request.getPhoneNumber() != null && !request.getPhoneNumber().isEmpty() && userRepo.existsByNormalizedPhoneNumber(normalizePhone(request.getPhoneNumber()))) {
            throw new IllegalArgumentException("Phone number already in use");
        }
        if (request.getRole() == null) {
            throw new IllegalArgumentException("Role is required");
        }

        boolean hasEmail = request.getEmail() != null
                && !request.getEmail().isBlank();

        boolean hasPhone = request.getPhoneNumber() != null
                && !request.getPhoneNumber().isBlank();

        if (hasEmail == hasPhone) {
            throw new IllegalArgumentException(
                    "Provide either email or mobile number");
        }

        boolean phoneSignup = hasPhone;

        if (phoneSignup && !smsEnabled) {
            throw new IllegalArgumentException(
                    "SMS verification is not enabled");
        }

        if (phoneSignup && !request.getPhoneNumber()
                .matches("^\\+91[6-9][0-9]{9}$")) {
            throw new IllegalArgumentException(
                    "Enter a valid Indian mobile number with +91");
        }

        String identifier = phoneSignup
                ? request.getPhoneNumber()
                : request.getEmail();

        Optional<OtpVerification> existingOtp =
                otpRepo.findByIdentifier(identifier);

        if (existingOtp.isPresent()) {
            OtpVerification previousOtp = existingOtp.get();

            if (Instant.now().isBefore(previousOtp.getExpiry())) {

                if (previousOtp.getAttempts() >= 5) {
                    throw new IllegalArgumentException(
                            "Maximum OTP attempts exceeded");
                }

                if (!matchesPendingRegistration(previousOtp, request)) {
                    throw new IllegalArgumentException(
                            "A verification session already exists with different registration details. Use the original details or wait for expiry.");
                }

                return otpSession(previousOtp, true);
            }

            otpRepo.delete(previousOtp);
            otpRepo.flush();
        }

        String rawOtp = phoneSignup ? null : generateOtp();
        String otpHash = phoneSignup
                ? "TWILIO_VERIFY"
                : passwordEncoder.encode(rawOtp);
        String hashedPassword = passwordEncoder.encode(request.getPassword());
        // Build minimal JSON payload
        // Build JSON payload with all registration fields (excluding confirmPassword)
        com.fasterxml.jackson.databind.ObjectMapper mapper = new com.fasterxml.jackson.databind.ObjectMapper();
        java.util.Map<String, Object> payloadMap = new java.util.HashMap<>();
        payloadMap.put("username", request.getUsername());
        payloadMap.put("password", hashedPassword);
        payloadMap.put("role", request.getRole().name());
        payloadMap.put("fullName", request.getFullName());
        payloadMap.put("email", request.getEmail());
        payloadMap.put("phoneNumber", request.getPhoneNumber());
        payloadMap.put("department", request.getDepartment());
        payloadMap.put("designation", request.getDesignation());
        payloadMap.put("officeLocation", request.getOfficeLocation());
        payloadMap.put("responderCategory", request.getResponderCategory());
        payloadMap.put("employeeId", request.getEmployeeId());
        payloadMap.put("baseLocation", request.getBaseLocation());
        String payloadJson;
        try {
            payloadJson = mapper.writeValueAsString(payloadMap);
        } catch (com.fasterxml.jackson.core.JsonProcessingException e) {
            throw new IllegalStateException("Failed to serialize registration payload", e);
        }
        OtpVerification otp = new OtpVerification(
                identifier,
                otpHash,
                Instant.now().plus(Duration.ofMinutes(5)),
                payloadJson
        );
        otpRepo.save(otp);

        if (phoneSignup) {
            try {
                twilioVerifyService.sendOtp(identifier);
                return otpSession(otp, false);
            } catch (Exception e) {
                otpRepo.delete(otp);
                throw new IllegalStateException(
                        "Failed to send SMS verification code", e);
            }
        }
try {
    SimpleMailMessage message = new SimpleMailMessage();

    message.setFrom(mailUsername);
    message.setTo(request.getEmail());
    message.setSubject("AEGIS - Email Verification Code");

    message.setText(
        "Dear User,\n\n" +
        "Your AEGIS account verification code is: " + rawOtp +
        "\n\nThis code is valid for 5 minutes.\n\n" +
        "Do not share this verification code with anyone.\n\n" +
        "Regards,\n" +
        "AEGIS Emergency Response System"
    );

    mailSender.send(message);

} catch (Exception e) {
    otpRepo.delete(otp);
    throw new IllegalStateException("Failed to send OTP email", e);
        }
        return otpSession(otp, false);
    }

    @Transactional(noRollbackFor = IllegalArgumentException.class)
public AuthResponse verifyOtp(@Valid OtpVerifyRequest request) {

    OtpVerification otp = otpRepo
            .findByIdentifierForUpdate(request.getIdentifier().trim())
            .orElseThrow(() -> new IllegalArgumentException(
                    "No OTP request found"));

    if (!Instant.now().isBefore(otp.getExpiry())) {
        otpRepo.delete(otp);
        throw new IllegalArgumentException("OTP has expired");
    }

    if (otp.getAttempts() >= 5) {
        throw new IllegalArgumentException(
                "Maximum OTP attempts exceeded");
    }

    boolean phoneSignup = "TWILIO_VERIFY".equals(otp.getOtpHash());

    if (phoneSignup && !smsEnabled) {
        throw new IllegalArgumentException(
                "SMS verification is not enabled");
    }

    boolean validOtp = phoneSignup
            ? twilioVerifyService.verifyOtp(
                    otp.getIdentifier(), request.getOtp())
            : passwordEncoder.matches(
                    request.getOtp(), otp.getOtpHash());

    if (!validOtp) {

        otp.setAttempts(otp.getAttempts() + 1);
        otpRepo.save(otp);

        throw new IllegalArgumentException("Invalid OTP");
    }

    JsonNode payload;

    try {
        ObjectMapper mapper = new ObjectMapper();
        payload = mapper.readTree(otp.getPendingPayload());
    } catch (Exception e) {
        throw new IllegalStateException(
                "Invalid registration payload", e);
    }

    String username = payload.path("username").asText(null);
    String passwordHash = payload.path("password").asText(null);
    String email = payload.path("email").asText(null);
    String phoneNumber = payload.path("phoneNumber").asText(null);
    String roleName = payload.path("role").asText(null);

    if (username == null || passwordHash == null ||
            roleName == null) {

        throw new IllegalStateException(
                "Incomplete registration details");
    }

    String verifiedIdentifier = phoneSignup
            ? phoneNumber : email;

    if (verifiedIdentifier == null ||
            verifiedIdentifier.isBlank() ||
            !verifiedIdentifier.equals(otp.getIdentifier())) {

        throw new IllegalStateException(
                "Verification identifier mismatch");
    }

    Role role = Role.valueOf(roleName);

    if (role == Role.ADMIN) {
        throw new IllegalArgumentException(
                "ADMIN registration is not allowed");
    }

    if (userRepo.existsByUsername(username)) {
        throw new IllegalArgumentException(
                "Username already exists");
    }

    if (email != null && !email.isBlank()
            && userRepo.existsByEmailIgnoreCase(email)) {
        throw new IllegalArgumentException(
                "Email already in use");
    }

    if (phoneNumber != null && !phoneNumber.isBlank()
            && userRepo.existsByNormalizedPhoneNumber(normalizePhone(phoneNumber))) {

        throw new IllegalArgumentException(
                "Phone number already in use");
    }

    User user = new User();

    user.setUsername(username);
    user.setPassword(passwordHash);
    user.setRole(role);

    user.setFullName(
            payload.path("fullName").asText(null));

    user.setEmail(email);
    user.setPhoneNumber(phoneNumber);

    user.setDepartment(
            payload.path("department").asText(null));

    user.setDesignation(
            payload.path("designation").asText(null));

    user.setOfficeLocation(
            payload.path("officeLocation").asText(null));

    user.setResponderCategory(
            payload.path("responderCategory").asText(null));

    user.setEmployeeId(
            payload.path("employeeId").asText(null));

    user.setBaseLocation(
            payload.path("baseLocation").asText(null));

    user.setEmailVerified(!phoneSignup);
    user.setPhoneVerified(phoneSignup);
    user.setActive(true);

    userRepo.saveAndFlush(user);

    otpRepo.delete(otp);

    return new AuthResponse(
            null, null, null, "Registration successful");
}
    @Transactional
    public void resendOtp(@Valid OtpResendRequest request) {

        String identifier = request.getIdentifier().trim();

        boolean phoneSignup = !identifier.contains("@");

        if (phoneSignup && !smsEnabled) {
            throw new IllegalArgumentException(
                    "SMS verification is not enabled");
        }

        if (phoneSignup &&
                !identifier.matches("^\\+91[6-9][0-9]{9}$")) {
            throw new IllegalArgumentException(
                    "Invalid mobile number");
        }

        if (phoneSignup
                ? userRepo.existsByNormalizedPhoneNumber(normalizePhone(identifier))
                : userRepo.existsByEmailIgnoreCase(identifier)) {

            throw new IllegalArgumentException(
                    "Contact already registered");
        }

        OtpVerification existing = otpRepo
                .findByIdentifierForUpdate(identifier)
                .orElseThrow(() -> new IllegalArgumentException(
                        "No pending registration found. Please sign up again"));

        Instant now = Instant.now();

        Instant lastSentAt = existing.getExpiry()
                .minus(Duration.ofMinutes(5));

        if (now.isBefore(lastSentAt.plusSeconds(60))) {
            throw new IllegalArgumentException(
                    "Please wait 60 seconds before requesting another OTP");
        }

        if (!now.isBefore(existing.getCreatedAt()
                .plus(Duration.ofMinutes(30)))) {
            throw new IllegalArgumentException(
                    "Registration session expired. Please sign up again");
        }

        if (phoneSignup != "TWILIO_VERIFY".equals(existing.getOtpHash())) {
            throw new IllegalStateException(
                    "Verification channel mismatch");
        }

        if (phoneSignup) {

            if (existing.getAttempts() >= 5) {
                throw new IllegalArgumentException(
                        "Maximum OTP attempts exceeded");
            }

            twilioVerifyService.sendOtp(identifier);

            existing.setExpiry(
                    Instant.now().plus(Duration.ofMinutes(5)));

            otpRepo.saveAndFlush(existing);
            return;
        }

        String rawOtp;

        do {
            rawOtp = generateOtp();
        } while (passwordEncoder.matches(
                rawOtp, existing.getOtpHash()));

        existing.setOtpHash(passwordEncoder.encode(rawOtp));
        existing.setExpiry(now.plus(Duration.ofMinutes(5)));
        existing.setAttempts(0);

        otpRepo.saveAndFlush(existing);

        try {
            SimpleMailMessage message = new SimpleMailMessage();

            message.setFrom(mailUsername);
            message.setTo(identifier);
            message.setSubject("AEGIS - New Email Verification Code");

            message.setText(
                    "Dear User,\n\n" +
                    "Your new AEGIS verification code is: " + rawOtp +
                    "\n\nThis code is valid for 5 minutes." +
                    "\nYour previous verification code is no longer valid." +
                    "\n\nDo not share this code with anyone." +
                    "\n\nRegards,\n" +
                    "AEGIS Emergency Response System"
            );

            mailSender.send(message);

        } catch (Exception e) {
            throw new IllegalStateException(
                    "Failed to resend OTP email", e);
        }
    }
}