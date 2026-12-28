package com.classtrack.dto.response;

import com.classtrack.entity.enums.ActiveStatus;
import com.classtrack.entity.enums.Role;

/** Account data that is safe to return. It never includes the password hash. */
public record UserResponse(Long id, String username, String fullName, String email, String phone,
                           Role role, ActiveStatus status, boolean mustChangePassword) {
}
