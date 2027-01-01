package com.classtrack.service;

import com.classtrack.dto.request.ChangePasswordRequest;
import com.classtrack.dto.request.LoginRequest;
import com.classtrack.dto.response.AuthResponse;
import com.classtrack.dto.response.CurrentUserResponse;
import com.classtrack.entity.Student;
import com.classtrack.entity.Teacher;
import com.classtrack.entity.User;
import com.classtrack.entity.enums.ActiveStatus;
import com.classtrack.exception.BusinessRuleException;
import com.classtrack.exception.InvalidCredentialsException;
import com.classtrack.exception.SessionExpiredException;
import com.classtrack.mapper.UserMapper;
import com.classtrack.repository.StudentRepository;
import com.classtrack.repository.TeacherRepository;
import com.classtrack.repository.UserRepository;
import com.classtrack.security.CurrentUser;
import com.classtrack.security.JwtService;
import com.classtrack.security.LoginAttemptLimiter;
import com.classtrack.security.SecurityProperties;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.util.UUID;

@Service
public class AuthService {

    /** The response body plus the refresh token that goes into the cookie. */
    public record Session(AuthResponse body, String refreshToken) {
    }

    private final UserRepository users;
    private final TeacherRepository teachers;
    private final StudentRepository students;
    private final PasswordEncoder passwords;
    private final JwtService jwt;
    private final RefreshTokenService refreshTokens;
    private final LoginAttemptLimiter limiter;
    private final SecurityProperties properties;
    private final String dummyHash;

    public AuthService(UserRepository users, TeacherRepository teachers, StudentRepository students,
                       PasswordEncoder passwords, JwtService jwt, RefreshTokenService refreshTokens,
                       LoginAttemptLimiter limiter, SecurityProperties properties) {
        this.users = users;
        this.teachers = teachers;
        this.students = students;
        this.passwords = passwords;
        this.jwt = jwt;
        this.refreshTokens = refreshTokens;
        this.limiter = limiter;
        this.properties = properties;
        this.dummyHash = passwords.encode(UUID.randomUUID().toString());
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public Session login(LoginRequest request, String address) {
        limiter.attempt(request.username(), address);
        User user = users.findByUsername(request.username()).orElse(null);
        // Always run BCrypt, so response time does not show whether the username exists.
        boolean matches = matches(request.password(), user == null ? dummyHash : user.getPasswordHash());
        if (user == null || !matches || user.getStatus() != ActiveStatus.ACTIVE) {
            throw new InvalidCredentialsException();
        }
        limiter.succeeded(request.username(), address);
        // The password or status may have been changed while BCrypt was running.
        if (!users.lockActiveForSignIn(user.getId()).map(user.getPasswordHash()::equals).orElse(false)) {
            throw new InvalidCredentialsException();
        }
        return session(user, refreshTokens.issue(user));
    }

    @Transactional(isolation = Isolation.READ_COMMITTED, noRollbackFor = SessionExpiredException.class)
    public Session refresh(String refreshToken) {
        RefreshTokenService.Rotation rotation = refreshTokens.rotate(refreshToken);
        return session(rotation.user(), rotation.newToken());
    }

    public void logout(String refreshToken) {
        refreshTokens.revoke(refreshToken);
    }

    /** Ends every session of the account and starts a fresh one for this device. */
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public Session changePassword(CurrentUser current, ChangePasswordRequest request, String address) {
        limiter.attempt(current.username(), address);
        users.lockForSessionChange(current.id());
        User user = users.findById(current.id()).orElseThrow(SessionExpiredException::new);
        // The account may have been deactivated while this request waited for the lock.
        if (user.getStatus() != ActiveStatus.ACTIVE) {
            throw new SessionExpiredException();
        }
        if (!matches(request.currentPassword(), user.getPasswordHash())) {
            // Not a 401: the user is signed in, only the typed password is wrong.
            throw new BusinessRuleException("Current password is incorrect");
        }
        limiter.succeeded(current.username(), address);
        if (matches(request.newPassword(), user.getPasswordHash())) {
            throw new BusinessRuleException("Choose a password different from the current one");
        }
        user.setPasswordHash(passwords.encode(request.newPassword()));
        user.setMustChangePassword(false);
        user.endAccessTokens();
        refreshTokens.revokeAll(user.getId());
        return session(user, refreshTokens.issue(user));
    }

    @Transactional(readOnly = true)
    public CurrentUserResponse currentUser(CurrentUser current) {
        return describe(users.findById(current.id()).orElseThrow(SessionExpiredException::new));
    }

    private Session session(User user, String refreshToken) {
        AuthResponse body = new AuthResponse(jwt.createAccessToken(user),
                properties.accessTokenTtl().toSeconds(), describe(user));
        return new Session(body, refreshToken);
    }

    private CurrentUserResponse describe(User user) {
        Long teacherId = teachers.findByUserId(user.getId()).map(Teacher::getId).orElse(null);
        Long studentId = students.findByUserId(user.getId()).map(Student::getId).orElse(null);
        return new CurrentUserResponse(UserMapper.toResponse(user), teacherId, studentId);
    }

    /** BCrypt ignores bytes past 72, so a longer input can never be a real password. */
    private boolean matches(String raw, String hash) {
        return raw.getBytes(StandardCharsets.UTF_8).length <= 72 && passwords.matches(raw, hash);
    }
}
