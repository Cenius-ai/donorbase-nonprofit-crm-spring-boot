package org.donorbase.web;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Backing bean for the sign-up form. */
public class RegistrationForm {

    @NotBlank(message = "Enter your name")
    @Size(min = 2, max = 120, message = "Use between 2 and 120 characters")
    private String displayName;

    @NotBlank(message = "Enter your email")
    @Email(message = "Enter a valid email address")
    @Size(max = 254, message = "Keep the email under 254 characters")
    private String email;

    @NotBlank(message = "Choose a password")
    @Size(min = 8, max = 100, message = "Use at least 8 characters")
    private String password;

    @NotBlank(message = "Re-enter your password")
    private String confirmPassword;

    public String getDisplayName() {
        return displayName;
    }

    public void setDisplayName(String displayName) {
        this.displayName = displayName;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getPassword() {
        return password;
    }

    public void setPassword(String password) {
        this.password = password;
    }

    public String getConfirmPassword() {
        return confirmPassword;
    }

    public void setConfirmPassword(String confirmPassword) {
        this.confirmPassword = confirmPassword;
    }
}
