package com.classtrack.dto.request;

import com.classtrack.validation.StrongPassword;
import jakarta.validation.constraints.NotBlank;

public record ResetPasswordRequest(@NotBlank @StrongPassword String password) {

    @Override
    public String toString() {
        return "ResetPasswordRequest[]";
    }
}
