package com.classtrack.security;

import com.classtrack.entity.User;
import com.classtrack.entity.enums.ActiveStatus;
import com.classtrack.repository.UserRepository;
import org.springframework.core.convert.converter.Converter;
import org.springframework.security.authentication.AbstractAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.InvalidBearerTokenException;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * Turns a verified token into a user. Role and status come from the database, so
 * deactivating an account takes effect at once instead of when the token expires.
 */
@Component
public class CurrentUserConverter implements Converter<Jwt, AbstractAuthenticationToken> {

    private final UserRepository users;

    public CurrentUserConverter(UserRepository users) {
        this.users = users;
    }

    @Override
    public AbstractAuthenticationToken convert(Jwt jwt) {
        User user = users.findById(userId(jwt))
                .filter(found -> found.getStatus() == ActiveStatus.ACTIVE)
                .orElseThrow(() -> new InvalidBearerTokenException("Account is not available"));

        // A password reset, password change or deactivation ends the tokens issued before it.
        Number version = jwt.getClaim(JwtService.VERSION_CLAIM);
        if (version == null || version.intValue() != user.getTokenVersion()) {
            throw new InvalidBearerTokenException("This token is no longer valid");
        }

        // Until the first password is changed the user gets no role, so role-protected
        // endpoints stay closed even if the frontend is bypassed.
        String authority = user.getMustChangePassword()
                ? "PASSWORD_CHANGE_REQUIRED"
                : "ROLE_" + user.getRole().name();

        CurrentUser current = new CurrentUser(
                user.getId(), user.getUsername(), user.getRole(), user.getMustChangePassword());
        return new CurrentUserAuthentication(current, List.of(new SimpleGrantedAuthority(authority)));
    }

    private static Long userId(Jwt jwt) {
        try {
            return Long.valueOf(jwt.getSubject());
        } catch (NumberFormatException ex) {
            throw new InvalidBearerTokenException("Invalid token subject");
        }
    }
}
