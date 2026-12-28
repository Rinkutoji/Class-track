package com.classtrack.mapper;

import com.classtrack.dto.response.ClassResponse;
import com.classtrack.entity.SchoolClass;

/** Call inside a transaction, because it reads the lazy academic year relation. */
public final class ClassMapper {

    private ClassMapper() {
    }

    public static ClassResponse toResponse(SchoolClass schoolClass) {
        return new ClassResponse(schoolClass.getId(), schoolClass.getAcademicYear().getId(),
                schoolClass.getAcademicYear().getName(), schoolClass.getName(), schoolClass.getGradeLevel(),
                schoolClass.getScoreListVisibility(), schoolClass.getStatus());
    }
}
