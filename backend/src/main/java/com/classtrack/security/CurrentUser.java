package com.classtrack.security;

import com.classtrack.entity.enums.Role;

/**
 * The signed-in user, loaded from the database on every request.
 * Controllers take identity from here and never from a request parameter.
 */
public record CurrentUser(Long id, String username, Role role, boolean mustChangePassword) {
}
