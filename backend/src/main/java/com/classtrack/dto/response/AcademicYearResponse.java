package com.classtrack.dto.response;

import com.classtrack.entity.enums.AcademicYearStatus;

import java.time.LocalDate;

public record AcademicYearResponse(Long id, String name, LocalDate startDate, LocalDate endDate,
                                   AcademicYearStatus status) {
}
