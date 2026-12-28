package com.classtrack.mapper;

import com.classtrack.dto.response.UserResponse;
import com.classtrack.entity.User;

public final class UserMapper {

    private UserMapper() {
    }

    public static UserResponse toResponse(User user) {
        return new UserResponse(user.getId(), user.getUsername(), user.getFullName(), user.getEmail(),
                user.getPhone(), user.getRole(), user.getStatus(), user.getMustChangePassword());
    }
}
