package com.classtrack.dto.response;

public record TeacherResponse(Long id, UserResponse account, String teacherCode, String specialization) {
}
