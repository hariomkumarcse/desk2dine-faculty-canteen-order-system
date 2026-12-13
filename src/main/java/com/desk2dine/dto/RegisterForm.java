package com.desk2dine.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public class RegisterForm {

    @NotBlank(message = "Full name is required")
    @Size(max = 100, message = "Name is too long")
    private String fullName;

    @NotBlank(message = "Choose a username")
    @Size(min = 3, max = 60, message = "Username must be 3 to 60 characters")
    @Pattern(regexp = "^[A-Za-z0-9._@-]*$", message = "Use only letters, digits and . _ @ -")
    private String username;

    @NotBlank(message = "Department is required")
    @Size(max = 100, message = "Department name is too long")
    private String department;

    @Pattern(regexp = "^$|^[0-9+\\- ]{7,15}$", message = "Enter a valid phone number")
    private String phone;

    @NotBlank(message = "Choose a password")
    @Size(min = 6, max = 72, message = "Password must be 6 to 72 characters")
    private String password;

    @NotBlank(message = "Please repeat the password")
    private String confirmPassword;

    public String getFullName() { return fullName; }
    public void setFullName(String fullName) { this.fullName = fullName; }
    public String getUsername() { return username; }
    public void setUsername(String username) { this.username = username; }
    public String getDepartment() { return department; }
    public void setDepartment(String department) { this.department = department; }
    public String getPhone() { return phone; }
    public void setPhone(String phone) { this.phone = phone; }
    public String getPassword() { return password; }
    public void setPassword(String password) { this.password = password; }
    public String getConfirmPassword() { return confirmPassword; }
    public void setConfirmPassword(String confirmPassword) { this.confirmPassword = confirmPassword; }
}
