package com.classtrack.dto.request;

import com.classtrack.validation.StrongPassword;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record ChangePasswordRequest(
        @NotBlank @Size(max = 100) String currentPassword,
        @NotBlank @StrongPassword String newPassword) {

    @Override
    public String toString() {
        return "ChangePasswordRequest[]";
    }
}
