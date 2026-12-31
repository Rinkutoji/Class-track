package com.classtrack.dto.response;

import com.classtrack.entity.enums.ActiveStatus;
import com.classtrack.entity.enums.EnrollmentStatus;

import java.time.LocalDate;

public record EnrollmentResponse(Long id, Long studentId, String studentCode, String studentName,
                                 ActiveStatus accountStatus, Long classId, LocalDate enrolledOn,
                                 LocalDate leftOn, EnrollmentStatus status) {
}
