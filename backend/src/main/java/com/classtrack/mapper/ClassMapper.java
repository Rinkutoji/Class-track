package com.classtrack.mapper;

import com.classtrack.dto.response.ClassResponse;
import com.classtrack.entity.SchoolClass;
import com.classtrack.entity.Teacher;

/** Call inside a transaction, because it reads lazy relations. */
public final class ClassMapper {

    private ClassMapper() {
    }

    public static ClassResponse toResponse(SchoolClass schoolClass, Teacher homeroom, long studentCount) {
        return new ClassResponse(schoolClass.getId(), schoolClass.getAcademicYear().getId(),
                schoolClass.getAcademicYear().getName(), schoolClass.getName(), schoolClass.getGradeLevel(),
                schoolClass.getScoreListVisibility(), schoolClass.getStatus(),
                homeroom == null ? null : homeroom.getId(),
                homeroom == null ? null : homeroom.getUser().getFullName(),
                studentCount);
    }
}
