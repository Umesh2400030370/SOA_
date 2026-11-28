package com.emergency.auth.service;

import com.emergency.auth.dto.*;
import com.emergency.auth.exception.TokenRefreshException;
import com.emergency.auth.exception.UserAlreadyExistsException;
import com.emergency.auth.exception.UserNotFoundException;
import com.emergency.auth.model.RefreshToken;
import com.emergency.auth.model.Role;
import com.emergency.auth.model.User;
import com.emergency.auth.repository.UserRepository;
import com.emergency.auth.security.JwtUtil;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.stream.Collectors;

@Service
public class AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtUtil jwtUtil;
    private final AuthenticationManager authenticationManager;
    private final RefreshTokenService refreshTokenService;

    public AuthService(UserRepository userRepository,
                       PasswordEncoder passwordEncoder,
                       JwtUtil jwtUtil,
                       AuthenticationManager authenticationManager,
                       RefreshTokenService refreshTokenService) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtUtil = jwtUtil;
        this.authenticationManager = authenticationManager;
        this.refreshTokenService = refreshTokenService;
    }

    public AuthResponse register(RegisterRequest request) {
        if (request.getUsername() == null || request.getUsername().isBlank() ||
            request.getPassword() == null || request.getPassword().isBlank()) {
            throw new IllegalArgumentException("Username and password must not be empty");
        }

        if (userRepository.existsByUsername(request.getUsername())) {
            throw new UserAlreadyExistsException("Username already exists: " + request.getUsername());
        }

        // Public registration only allows EMERGENCY_OFFICIAL or FIELD_RESPONDER.
        // If ADMIN is requested or role is null/invalid, default to FIELD_RESPONDER to prevent privilege escalation.
        Role role = request.getRole();
        if (role == null || role == Role.ADMIN) {
            role = Role.FIELD_RESPONDER;
        }

        User user = new User(
                request.getUsername(),
                passwordEncoder.encode(request.getPassword()),
                role,
                true
        );

        if (request.getFullName() != null && !request.getFullName().isBlank()) {
            user.setFullName(request.getFullName().trim());
        }
        if (request.getEmail() != null && !request.getEmail().isBlank()) {
            user.setEmail(request.getEmail().trim());
        }
        if (request.getPhoneNumber() != null && !request.getPhoneNumber().isBlank()) {
            user.setPhoneNumber(request.getPhoneNumber().trim());
        }
        if (request.getDepartment() != null && !request.getDepartment().isBlank()) {
            user.setDepartment(request.getDepartment().trim());
        }
        if (request.getDesignation() != null && !request.getDesignation().isBlank()) {
            user.setDesignation(request.getDesignation().trim());
        }
        if (request.getOfficeLocation() != null && !request.getOfficeLocation().isBlank()) {
            user.setOfficeLocation(request.getOfficeLocation().trim());
        }
        if (request.getResponderCategory() != null && !request.getResponderCategory().isBlank()) {
            user.setResponderCategory(request.getResponderCategory().trim());
        }
        if (request.getEmployeeId() != null && !request.getEmployeeId().isBlank()) {
            user.setEmployeeId(request.getEmployeeId().trim());
        }
        if (request.getBaseLocation() != null && !request.getBaseLocation().isBlank()) {
            user.setBaseLocation(request.getBaseLocation().trim());
        }

        user = userRepository.save(user);

        String accessToken = jwtUtil.generateToken(user.getUsername(), user.getRole().name());
        RefreshToken refreshToken = refreshTokenService.createRefreshToken(user);

        return new AuthResponse(
                accessToken,
                refreshToken.getToken(),
                "Bearer",
                jwtUtil.getAccessTokenExpirationMs(),
                user.getUsername(),
                user.getRole(),
                "User registered successfully"
        );
    }

    public AuthResponse login(LoginRequest request) {
        if (request.getUsername() == null || request.getUsername().isBlank() ||
            request.getPassword() == null || request.getPassword().isBlank()) {
            throw new IllegalArgumentException("Username and password must not be empty");
        }

        String identifier = request.getUsername().trim();

        User user = userRepository.findByUsername(identifier)
                .orElse(null);

        if (user == null && identifier.contains("@")) {
            user = userRepository
                    .findByEmailIgnoreCaseAndEmailVerifiedTrue(identifier)
                    .orElse(null);
        }

        if (user == null && identifier.matches("^\\+?[0-9]{10,15}$")) {

            String phone = identifier;

            if (phone.matches("^[6-9][0-9]{9}$")) {
                phone = "+91" + phone;
            }

            user = userRepository
                    .findByPhoneNumberAndPhoneVerifiedTrue(phone)
                    .orElse(null);
        }

        if (user == null) {
            throw new org.springframework.security.authentication.BadCredentialsException(
                    "Invalid username or password");
        }

        authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(
                        user.getUsername(),
                        request.getPassword()
                )
        );

        if (!user.isActive()) {
            throw new DisabledException("User account is inactive");
        }

        String accessToken = jwtUtil.generateToken(user.getUsername(), user.getRole().name());
        RefreshToken refreshToken = refreshTokenService.createRefreshToken(user);

        return new AuthResponse(
                accessToken,
                refreshToken.getToken(),
                "Bearer",
                jwtUtil.getAccessTokenExpirationMs(),
                user.getUsername(),
                user.getRole(),
                "Login successful"
        );
    }

    public AuthResponse refreshToken(RefreshTokenRequest request) {
        if (request == null || request.getRefreshToken() == null || request.getRefreshToken().isBlank()) {
            throw new TokenRefreshException("Refresh token must not be empty");
        }

        RefreshToken token = refreshTokenService.findByToken(request.getRefreshToken())
                .orElseThrow(() -> new TokenRefreshException("Refresh token not found"));

        token = refreshTokenService.verifyExpirationAndStatus(token);

        User user = token.getUser();
        if (user == null || !user.isActive()) {
            throw new TokenRefreshException("User account is inactive or not found");
        }

        // Token rotation: revoke old token and create new token
        refreshTokenService.revokeToken(token);
        RefreshToken newRefreshToken = refreshTokenService.createRefreshToken(user);

        String newAccessToken = jwtUtil.generateToken(user.getUsername(), user.getRole().name());

        return new AuthResponse(
                newAccessToken,
                newRefreshToken.getToken(),
                "Bearer",
                jwtUtil.getAccessTokenExpirationMs(),
                user.getUsername(),
                user.getRole(),
                "Token refreshed successfully"
        );
    }

    public MessageResponse logout(LogoutRequest request) {
        if (request != null && request.getRefreshToken() != null && !request.getRefreshToken().isBlank()) {
            refreshTokenService.findByToken(request.getRefreshToken())
                    .ifPresent(refreshTokenService::revokeToken);
        }
        return new MessageResponse("Logout successful");
    }

    public MessageResponse logoutAll(String username) {
        User user = userRepository.findByUsername(username)
                .orElseThrow(() -> new UserNotFoundException("User not found with username: " + username));

        refreshTokenService.revokeAllUserTokens(user);
        return new MessageResponse("Logged out from all devices successfully");
    }

    public UserResponse getCurrentUser(String username) {
        User user = userRepository.findByUsername(username)
                .orElseThrow(() -> new UserNotFoundException("User not found with username: " + username));

        return mapToUserResponse(user);
    }

    public MessageResponse changePassword(String username, ChangePasswordRequest request) {
        if (request == null ||
            request.getCurrentPassword() == null || request.getCurrentPassword().isBlank() ||
            request.getNewPassword() == null || request.getNewPassword().isBlank()) {
            throw new IllegalArgumentException("Current password and new password must not be empty");
        }

        User user = userRepository.findByUsername(username)
                .orElseThrow(() -> new UserNotFoundException("User not found with username: " + username));

        if (!passwordEncoder.matches(request.getCurrentPassword(), user.getPassword())) {
            throw new BadCredentialsException("Invalid current password");
        }

        user.setPassword(passwordEncoder.encode(request.getNewPassword()));
        userRepository.save(user);

        return new MessageResponse("Password changed successfully");
    }

    public List<UserResponse> getAllUsers() {
        return userRepository.findAll().stream()
                .map(this::mapToUserResponse)
                .collect(Collectors.toList());
    }

    public UserResponse getUserById(Long id) {
        User user = userRepository.findById(id)
                .orElseThrow(() -> new UserNotFoundException("User not found with id: " + id));

        return mapToUserResponse(user);
    }

    public UserResponse updateUserStatus(Long id, UpdateStatusRequest request) {
        if (request == null || request.getActive() == null) {
            throw new IllegalArgumentException("Active status is required");
        }

        User user = userRepository.findById(id)
                .orElseThrow(() -> new UserNotFoundException("User not found with id: " + id));

        user.setActive(request.getActive());
        User savedUser = userRepository.save(user);

        return mapToUserResponse(savedUser);
    }

    public UserResponse updateUserRole(Long id, UpdateRoleRequest request) {
        if (request == null || request.getRole() == null || request.getRole().trim().isEmpty()) {
            throw new IllegalArgumentException("Role is required");
        }

        Role newRole;
        try {
            newRole = Role.valueOf(request.getRole().trim().toUpperCase());
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException("Invalid role: " + request.getRole());
        }

        User user = userRepository.findById(id)
                .orElseThrow(() -> new UserNotFoundException("User not found with id: " + id));

        user.setRole(newRole);
        User savedUser = userRepository.save(user);

        return mapToUserResponse(savedUser);
    }

    public UserResponse updateProfile(String username, UpdateProfileRequest request) {
        User user = userRepository.findByUsername(username)
                .orElseThrow(() -> new UserNotFoundException("User not found with username: " + username));

        if (request != null) {
            if (request.getFullName() != null) {
                user.setFullName(request.getFullName().trim());
            }
            if (request.getEmail() != null) {
                user.setEmail(request.getEmail().trim());
            }
            if (request.getPhoneNumber() != null) {
                user.setPhoneNumber(request.getPhoneNumber().trim());
            }
            if (request.getDepartment() != null) {
                user.setDepartment(request.getDepartment().trim());
            }
            if (request.getDesignation() != null) {
                user.setDesignation(request.getDesignation().trim());
            }
            if (request.getOfficeLocation() != null) {
                user.setOfficeLocation(request.getOfficeLocation().trim());
            }
            if (request.getResponderCategory() != null) {
                user.setResponderCategory(request.getResponderCategory().trim());
            }
            if (request.getEmployeeId() != null) {
                user.setEmployeeId(request.getEmployeeId().trim());
            }
            if (request.getBaseLocation() != null) {
                user.setBaseLocation(request.getBaseLocation().trim());
            }
        }

        User savedUser = userRepository.save(user);
        return mapToUserResponse(savedUser);
    }

    public UserResponse mapToUserResponse(User user) {
        return new UserResponse(
                user.getId(),
                user.getUsername(),
                user.getRole(),
                user.getFullName(),
                user.getEmail(),
                user.getPhoneNumber(),
                user.getDepartment(),
                user.getDesignation(),
                user.getOfficeLocation(),
                user.getResponderCategory(),
                user.getEmployeeId(),
                user.getBaseLocation(),
                user.isActive(),
                user.getCreatedAt(),
                user.getUpdatedAt()
        );
    }

    @org.springframework.transaction.annotation.Transactional
    @org.springframework.security.access.prepost.PreAuthorize("hasRole('ADMIN')")
    public MessageResponse deleteUser(Long id, String adminUsername) {

        User user = userRepository.findById(id)
                .orElseThrow(() -> new UserNotFoundException(
                        "User not found with id: " + id));

        if (user.getUsername().equals(adminUsername)) {
            throw new IllegalArgumentException(
                    "You cannot delete your own account");
        }

        if (user.getRole() == Role.ADMIN) {
            throw new IllegalArgumentException(
                    "Administrator accounts are protected");
        }

        refreshTokenService.deleteByUser(user);

        userRepository.delete(user);
        userRepository.flush();

        return new MessageResponse(
                "User account deleted successfully");
    }
}
