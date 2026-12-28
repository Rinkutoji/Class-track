package com.classtrack.dto.request;

import com.classtrack.validation.StrongPassword;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record TeacherCreateRequest(
        @NotBlank @Size(min = 3, max = 50) @Pattern(regexp = "[A-Za-z0-9._-]+") String username,
        @NotBlank @StrongPassword String password,
        @NotBlank @Size(max = 150) String fullName,
        @Email @Size(max = 150) String email,
        @Size(max = 30) String phone,
        @NotBlank @Size(max = 20) String teacherCode,
        @Size(max = 100) String specialization) {

    /** Keeps the password out of logs. */
    @Override
    public String toString() {
        return "TeacherCreateRequest[username=" + username + ", teacherCode=" + teacherCode + "]";
    }
}
