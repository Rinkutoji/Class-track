package com.classtrack.dto.response;

import com.classtrack.entity.enums.Gender;

import java.time.LocalDate;
import java.util.List;

/** activeClasses: current classes in years that are not closed, such as "10A (2026-2027)". */
public record StudentResponse(Long id, UserResponse account, String studentCode, Gender gender,
                              LocalDate dateOfBirth, String guardianName, String guardianPhone, String address,
                              List<String> activeClasses) {
}
