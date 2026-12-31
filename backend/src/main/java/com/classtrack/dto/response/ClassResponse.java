package com.classtrack.dto.response;

import com.classtrack.entity.enums.ActiveStatus;
import com.classtrack.entity.enums.ScoreListVisibility;

public record ClassResponse(Long id, Long academicYearId, String academicYearName, String name,
                            String gradeLevel, ScoreListVisibility scoreListVisibility, ActiveStatus status,
                            Long homeroomTeacherId, String homeroomTeacherName, long studentCount) {
}
