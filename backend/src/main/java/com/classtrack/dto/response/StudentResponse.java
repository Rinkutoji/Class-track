package com.classtrack.dto.response;

import com.classtrack.entity.enums.Gender;

import java.time.LocalDate;

public record StudentResponse(Long id, UserResponse account, String studentCode, Gender gender,
                              LocalDate dateOfBirth, String guardianName, String guardianPhone, String address) {
}
