package com.emergency.auth.controller;

import com.emergency.auth.dto.*;
import com.emergency.auth.service.AuthService;
import com.emergency.auth.service.OtpService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/api/auth")
@Tag(name = "Authentication \u0026 User Management", description = "Endpoints for user registration, authentication, JWT tokens, and user administration")
public class AuthController {

    private final AuthService authService;
    private final OtpService otpService;

    public AuthController(AuthService authService, OtpService otpService) {
        this.authService = authService;
        this.otpService = otpService;
    }

    @PostMapping("/register/request-otp")
    @Operation(summary = "Request OTP for registration", description = "Sends OTP to email or phone based on registration data")
    public ResponseEntity<java.util.Map<String, Object>> requestOtp(
            @Valid @RequestBody RegisterRequest request) {

        return ResponseEntity.ok(otpService.requestOtp(request));
    }

    @PostMapping("/register/verify-otp")
    @Operation(summary = "Verify OTP and complete registration", description = "Validates OTP and creates user account")
    public ResponseEntity<AuthResponse> verifyOtp(@Valid @RequestBody OtpVerifyRequest request) {
        AuthResponse response = otpService.verifyOtp(request);
        return new ResponseEntity<>(response, HttpStatus.CREATED);
    }

    @PostMapping("/register/resend-otp")
    @Operation(summary = "Resend OTP for registration", description = "Resends OTP respecting rate limits")
    public ResponseEntity<MessageResponse> resendOtp(@Valid @RequestBody OtpResendRequest request) {
        otpService.resendOtp(request);
        return ResponseEntity.ok(new MessageResponse("OTP resent if allowed."));
    }

    // Legacy endpoint blocked – returns error to enforce OTP flow
    @PostMapping("/register")
    @Operation(summary = "Legacy registration (blocked)", description = "Direct registration without OTP is disabled")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "400", description = "Registration requires OTP verification")
    })
    public ResponseEntity<Void> register(@RequestBody RegisterRequest request) {
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).build();
    }

    @PostMapping("/login")
    @Operation(summary = "Authenticate user", description = "Authenticates user credentials and returns JWT access and refresh tokens")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Successfully authenticated"),
            @ApiResponse(responseCode = "401", description = "Invalid credentials or account disabled")
    })
    public ResponseEntity<AuthResponse> login(@RequestBody LoginRequest request) {
        AuthResponse response = authService.login(request);
        return ResponseEntity.ok(response);
    }

    @PostMapping("/refresh")
    @Operation(summary = "Refresh JWT access token", description = "Generates a new access token using a valid refresh token")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Token successfully refreshed"),
            @ApiResponse(responseCode = "401", description = "Invalid or expired refresh token")
    })
    public ResponseEntity<AuthResponse> refresh(@RequestBody RefreshTokenRequest request) {
        AuthResponse response = authService.refreshToken(request);
        return ResponseEntity.ok(response);
    }

    @PostMapping("/logout")
    @Operation(summary = "Logout user", description = "Revokes refresh token and terminates current session")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Successfully logged out")
    })
    public ResponseEntity<MessageResponse> logout(@RequestBody(required = false) LogoutRequest request) {
        MessageResponse response = authService.logout(request);
        return ResponseEntity.ok(response);
    }

    @PostMapping("/logout-all")
    @Operation(summary = "Logout from all sessions", description = "Revokes all refresh tokens and active sessions for the current user",
            security = @SecurityRequirement(name = "BearerAuth"))
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Successfully logged out from all sessions"),
            @ApiResponse(responseCode = "401", description = "Unauthorized")
    })
    public ResponseEntity<MessageResponse> logoutAll(Authentication authentication) {
        String username = authentication.getName();
        MessageResponse response = authService.logoutAll(username);
        return ResponseEntity.ok(response);
    }

    @GetMapping("/me")
    @Operation(summary = "Get current authenticated user profile", description = "Retrieves profile details of currently logged-in user",
            security = @SecurityRequirement(name = "BearerAuth"))
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Profile retrieved successfully"),
            @ApiResponse(responseCode = "401", description = "Unauthorized")
    })
    public ResponseEntity<UserResponse> getCurrentUser(Authentication authentication) {
        String username = authentication.getName();
        UserResponse response = authService.getCurrentUser(username);
        return ResponseEntity.ok(response);
    }

    @PutMapping({"/me", "/profile"})
    @Operation(summary = "Update current authenticated user profile", description = "Updates profile details (fullName, email, phoneNumber, department) for the currently authenticated user",
            security = @SecurityRequirement(name = "BearerAuth"))
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Profile updated successfully"),
            @ApiResponse(responseCode = "400", description = "Invalid profile data"),
            @ApiResponse(responseCode = "401", description = "Unauthorized")
    })
    public ResponseEntity<UserResponse> updateCurrentUserProfile(@RequestBody UpdateProfileRequest request,
                                                                 Authentication authentication) {
        String username = authentication.getName();
        UserResponse response = authService.updateProfile(username, request);
        return ResponseEntity.ok(response);
    }

    @PutMapping("/password")
    @Operation(summary = "Change password", description = "Updates password for currently authenticated user",
            security = @SecurityRequirement(name = "BearerAuth"))
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Password changed successfully"),
            @ApiResponse(responseCode = "400", description = "Current password invalid or validation error"),
            @ApiResponse(responseCode = "401", description = "Unauthorized")
    })
    public ResponseEntity<MessageResponse> changePassword(@RequestBody ChangePasswordRequest request,
                                                          Authentication authentication) {
        String username = authentication.getName();
        MessageResponse response = authService.changePassword(username, request);
        return ResponseEntity.ok(response);
    }

    @GetMapping("/users")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "List all users (Admin)", description = "Retrieves a list of all registered users. Requires ADMIN role.",
            security = @SecurityRequirement(name = "BearerAuth"))
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "List of users"),
            @ApiResponse(responseCode = "401", description = "Unauthorized"),
            @ApiResponse(responseCode = "403", description = "Forbidden - Admin role required")
    })
    public ResponseEntity<List<UserResponse>> getAllUsers() {
        List<UserResponse> users = authService.getAllUsers();
        return ResponseEntity.ok(users);
    }

    @GetMapping("/users/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Get user by ID (Admin)", description = "Retrieves user details by their ID. Requires ADMIN role.",
            security = @SecurityRequirement(name = "BearerAuth"))
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "User details"),
            @ApiResponse(responseCode = "401", description = "Unauthorized"),
            @ApiResponse(responseCode = "403", description = "Forbidden - Admin role required"),
            @ApiResponse(responseCode = "404", description = "User not found")
    })
    public ResponseEntity<UserResponse> getUserById(@Parameter(description = "ID of user to retrieve") @PathVariable("id") Long id) {
        UserResponse user = authService.getUserById(id);
        return ResponseEntity.ok(user);
    }

    @PutMapping("/users/{id}/status")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Update user status (Admin)", description = "Enables or disables user account. Requires ADMIN role.",
            security = @SecurityRequirement(name = "BearerAuth"))
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "User status updated"),
            @ApiResponse(responseCode = "401", description = "Unauthorized"),
            @ApiResponse(responseCode = "403", description = "Forbidden - Admin role required"),
            @ApiResponse(responseCode = "404", description = "User not found")
    })
    public ResponseEntity<UserResponse> updateUserStatus(@Parameter(description = "ID of user to update") @PathVariable("id") Long id,
                                                          @RequestBody UpdateStatusRequest request) {
        UserResponse updatedUser = authService.updateUserStatus(id, request);
        return ResponseEntity.ok(updatedUser);
    }

    @PutMapping("/users/{id}/role")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Update user role (Admin)", description = "Assigns a new role to user. Requires ADMIN role.",
            security = @SecurityRequirement(name = "BearerAuth"))
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "User role updated"),
            @ApiResponse(responseCode = "401", description = "Unauthorized"),
            @ApiResponse(responseCode = "403", description = "Forbidden - Admin role required"),
            @ApiResponse(responseCode = "404", description = "User not found")
    })
    public ResponseEntity<UserResponse> updateUserRole(@Parameter(description = "ID of user to update") @PathVariable("id") Long id,
                                                       @RequestBody UpdateRoleRequest request) {
        UserResponse updatedUser = authService.updateUserRole(id, request);
        return ResponseEntity.ok(updatedUser);
    }

    @DeleteMapping("/users/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Permanently delete user (Admin)")
    public ResponseEntity<MessageResponse> deleteUser(
            @PathVariable("id") Long id,
            Authentication authentication) {

        return ResponseEntity.ok(
                authService.deleteUser(
                        id, authentication.getName()));
    }
}
