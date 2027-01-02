package com.classtrack.dto.response;

/** Only what a pick list needs. Contact details stay with the administrator. */
public record TeacherOption(Long id, String teacherCode, String fullName) {
}
