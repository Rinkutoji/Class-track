package com.classtrack.mapper;

import com.classtrack.dto.request.AcademicYearRequest;
import com.classtrack.dto.response.AcademicYearResponse;
import com.classtrack.entity.AcademicYear;

public final class AcademicYearMapper {

    private AcademicYearMapper() {
    }

    public static void apply(AcademicYearRequest request, AcademicYear year) {
        year.setName(request.name().trim());
        year.setStartDate(request.startDate());
        year.setEndDate(request.endDate());
    }

    public static AcademicYearResponse toResponse(AcademicYear year) {
        return new AcademicYearResponse(year.getId(), year.getName(), year.getStartDate(), year.getEndDate(),
                year.getStatus());
    }
}
