package com.emergency.auth.dto;

import com.emergency.auth.model.Role;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import jakarta.validation.constraints.AssertTrue;

public class RegisterRequest {
    @NotBlank(message = "Username is required")
    @Size(min = 3, max = 30, message = "Username must be between 3 and 30 characters")
    @Pattern(regexp = "^[a-zA-Z0-9._-]+$", message = "Username may only contain letters, numbers, dots, dashes, and underscores")
    private String username;
@NotBlank(message = "Password is required")
@Size(min = 8, message = "Password must be at least 8 characters")
@Pattern(
    regexp = "^(?=.*[a-z])(?=.*[A-Z])(?=.*[0-9])(?=.*\\p{Punct}).+$",
    message = "Password must contain uppercase, lowercase, digit, and special character"
)
private String password;    @NotBlank(message = "Confirm password is required")
    private String confirmPassword;

    private Role role; // validation for allowed roles is done in service

    @NotBlank(message = "Full name is required")
    private String fullName;

    // Email is optional for mobile registration but must be valid if provided
    @Email(message = "Invalid email address")
    private String email;

    // Phone number is optional for email registration but must be valid E.164 if provided
    @Pattern(regexp = "^\\+?[1-9]\\d{1,14}$", message = "Invalid phone number (must be in E.164 format)")
    private String phoneNumber;

    private String department;
    private String designation;
    private String officeLocation;
    private String responderCategory;
    private String employeeId;
    private String baseLocation;

    // getters and setters omitted for brevity – generate via IDE

    /**
     * Validates that {@code password} and {@code confirmPassword} are identical.
     */
    @AssertTrue(message = "Passwords do not match")
    public boolean isPasswordConfirmed() {
        // Both fields are annotated @NotBlank, but guard against null for safety.
        if (password == null || confirmPassword == null) {
            return false;
        }
        return password.equals(confirmPassword);
    }
    public RegisterRequest() {}
    // ... existing constructors can stay if needed
    // Generate getters and setters for all fields
    public String getUsername() { return username; }
    public void setUsername(String username) { this.username = username; }
    public String getPassword() { return password; }
    public void setPassword(String password) { this.password = password; }
    public String getConfirmPassword() { return confirmPassword; }
    public void setConfirmPassword(String confirmPassword) { this.confirmPassword = confirmPassword; }
    public Role getRole() { return role; }
    public void setRole(Role role) { this.role = role; }
    public String getFullName() { return fullName; }
    public void setFullName(String fullName) { this.fullName = fullName; }
    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }
    public String getPhoneNumber() { return phoneNumber; }
    public void setPhoneNumber(String phoneNumber) { this.phoneNumber = phoneNumber; }
    public String getDepartment() { return department; }
    public void setDepartment(String department) { this.department = department; }
    public String getDesignation() { return designation; }
    public void setDesignation(String designation) { this.designation = designation; }
    public String getOfficeLocation() { return officeLocation; }
    public void setOfficeLocation(String officeLocation) { this.officeLocation = officeLocation; }
    public String getResponderCategory() { return responderCategory; }
    public void setResponderCategory(String responderCategory) { this.responderCategory = responderCategory; }
    public String getEmployeeId() { return employeeId; }
    public void setEmployeeId(String employeeId) { this.employeeId = employeeId; }
    public String getBaseLocation() { return baseLocation; }
    public void setBaseLocation(String baseLocation) { this.baseLocation = baseLocation; }
}