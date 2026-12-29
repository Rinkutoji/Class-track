package com.classtrack.dto.response;

/** The signed-in account plus the id of its teacher or student profile, if any. */
public record CurrentUserResponse(UserResponse account, Long teacherId, Long studentId) {
}
