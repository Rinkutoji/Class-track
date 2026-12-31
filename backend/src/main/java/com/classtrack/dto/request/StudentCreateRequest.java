package com.classtrack.dto.request;

import com.classtrack.entity.enums.Gender;
import com.classtrack.validation.StrongPassword;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Past;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

/** The student code is also the username the student signs in with. */
public record StudentCreateRequest(
        @NotBlank @Size(min = 3, max = 20)
        @Pattern(regexp = "[A-Za-z0-9._-]+", message = "letters, digits, dot, dash and underscore only")
        String studentCode,
        @NotBlank @StrongPassword String password,
        @NotBlank @Size(max = 150) String fullName,
        @Email @Size(max = 150) String email,
        @Size(max = 30) String phone,
        Gender gender,
        @Past LocalDate dateOfBirth,
        @Size(max = 150) String guardianName,
        @Size(max = 30) String guardianPhone,
        @Size(max = 255) String address) {

    /** Keeps the password out of logs. */
    @Override
    public String toString() {
        return "StudentCreateRequest[studentCode=" + studentCode + "]";
    }
}
