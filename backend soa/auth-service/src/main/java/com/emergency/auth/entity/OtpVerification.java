package com.emergency.auth.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;

@Entity
@Table(name = "otp_verifications")
public class OtpVerification {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true)
    private String identifier; // email or phone

    @Column(nullable = false)
    private String otpHash; // BCrypt hash of OTP

    @Column(nullable = false)
    private Instant expiry;

    @Column(nullable = false)
    private int attempts;

    @Column(nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "pending_payload",
            nullable = false,
            columnDefinition = "TEXT")
    private String pendingPayload; // JSON of RegisterRequest with hashed password

    public OtpVerification() {}

    public OtpVerification(String identifier, String otpHash, Instant expiry, String pendingPayload) {
        this.identifier = identifier;
        this.otpHash = otpHash;
        this.expiry = expiry;
        this.attempts = 0;
        this.createdAt = Instant.now();
        this.pendingPayload = pendingPayload;
    }

    // getters and setters
    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getIdentifier() { return identifier; }
    public void setIdentifier(String identifier) { this.identifier = identifier; }
    public String getOtpHash() { return otpHash; }
    public void setOtpHash(String otpHash) { this.otpHash = otpHash; }
    public Instant getExpiry() { return expiry; }
    public void setExpiry(Instant expiry) { this.expiry = expiry; }
    public int getAttempts() { return attempts; }
    public void setAttempts(int attempts) { this.attempts = attempts; }
    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }
    public String getPendingPayload() { return pendingPayload; }
    public void setPendingPayload(String pendingPayload) { this.pendingPayload = pendingPayload; }
}
