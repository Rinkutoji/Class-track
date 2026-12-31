package com.classtrack.dto.request;

import com.classtrack.entity.enums.Gender;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Past;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

/** The student code cannot be changed, because it is the sign-in name. */
public record StudentUpdateRequest(
        @NotBlank @Size(max = 150) String fullName,
        @Email @Size(max = 150) String email,
        @Size(max = 30) String phone,
        Gender gender,
        @Past LocalDate dateOfBirth,
        @Size(max = 150) String guardianName,
        @Size(max = 30) String guardianPhone,
        @Size(max = 255) String address) {
}
