package com.classtrack.controller;

import com.classtrack.dto.common.ApiResponse;
import com.classtrack.dto.request.ChangePasswordRequest;
import com.classtrack.dto.request.LoginRequest;
import com.classtrack.dto.response.AuthResponse;
import com.classtrack.dto.response.CurrentUserResponse;
import com.classtrack.exception.SessionExpiredException;
import com.classtrack.security.CurrentUser;
import com.classtrack.security.SecurityProperties;
import com.classtrack.service.AuthService;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseCookie;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.CookieValue;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.Duration;

/**
 * The refresh token travels only in an httpOnly cookie, which page scripts cannot
 * read. Refresh and logout also require the X-Requested-With header: another site
 * cannot send it without passing the CORS check.
 */
@Tag(name = "Authentication")
@RestController
@RequestMapping("/api/v1/auth")
public class AuthController {

    static final String COOKIE = "classtrack_refresh";
    private static final String COOKIE_PATH = "/api/v1/auth";
    private static final String CSRF_HEADER = "X-Requested-With";

    private final AuthService auth;
    private final SecurityProperties properties;

    public AuthController(AuthService auth, SecurityProperties properties) {
        this.auth = auth;
        this.properties = properties;
    }

    @PostMapping("/login")
    public ResponseEntity<ApiResponse<AuthResponse>> login(@Valid @RequestBody LoginRequest request,
                                                           HttpServletRequest http) {
        return respond(auth.login(request, http.getRemoteAddr()));
    }

    @PostMapping("/refresh")
    public ResponseEntity<ApiResponse<AuthResponse>> refresh(
            @RequestHeader(CSRF_HEADER) String requestedWith,
            @CookieValue(name = COOKIE, required = false) String refreshToken) {
        if (refreshToken == null || refreshToken.isBlank()) {
            throw new SessionExpiredException();
        }
        return respond(auth.refresh(refreshToken));
    }

    @PostMapping("/logout")
    public ResponseEntity<Void> logout(
            @RequestHeader(CSRF_HEADER) String requestedWith,
            @CookieValue(name = COOKIE, required = false) String refreshToken) {
        if (refreshToken != null && !refreshToken.isBlank()) {
            auth.logout(refreshToken);
        }
        return ResponseEntity.noContent()
                .header(HttpHeaders.SET_COOKIE, cookie("", Duration.ZERO).toString())
                .build();
    }

    @GetMapping("/me")
    public ApiResponse<CurrentUserResponse> me(@AuthenticationPrincipal CurrentUser user) {
        return ApiResponse.ok(auth.currentUser(user));
    }

    @PostMapping("/change-password")
    public ResponseEntity<ApiResponse<AuthResponse>> changePassword(
            @AuthenticationPrincipal CurrentUser user,
            @Valid @RequestBody ChangePasswordRequest request,
            HttpServletRequest http) {
        return respond(auth.changePassword(user, request, http.getRemoteAddr()));
    }

    private ResponseEntity<ApiResponse<AuthResponse>> respond(AuthService.Session session) {
        ResponseCookie cookie = cookie(session.refreshToken(), properties.refreshTokenTtl());
        return ResponseEntity.ok()
                .header(HttpHeaders.SET_COOKIE, cookie.toString())
                .body(ApiResponse.ok(session.body()));
    }

    private ResponseCookie cookie(String value, Duration maxAge) {
        return ResponseCookie.from(COOKIE, value)
                .httpOnly(true)
                .secure(properties.cookieSecure())
                .sameSite("Strict")
                .path(COOKIE_PATH)
                .maxAge(maxAge)
                .build();
    }
}
