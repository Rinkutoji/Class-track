package com.classtrack.dto.response;

import java.util.List;

/** What the signed-in teacher is responsible for. */
public record TeachingResponse(List<Homeroom> homerooms, List<ClassSubjectResponse> subjects) {

    public record Homeroom(Long classId, String className, String academicYearName, boolean yearClosed) {
    }
}
