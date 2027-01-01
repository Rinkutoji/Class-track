package com.classtrack.security;

import com.classtrack.entity.User;
import com.classtrack.entity.enums.ActiveStatus;
import com.classtrack.entity.enums.Role;
import com.classtrack.support.TestData;
import com.jayway.jsonpath.JsonPath;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

import java.time.Instant;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.ThreadLocalRandom;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Real security filters, real database. Not transactional, so revocations must really commit. */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Import(TestData.class)
class AuthApiTest {

    private static final String COOKIE = "classtrack_refresh";

    @Autowired private MockMvc mvc;
    @Autowired private TestData data;
    @Autowired private JwtEncoder encoder;
    @Autowired private JdbcTemplate jdbc;

    private String address;

    @BeforeEach
    void newClientAddress() {
        // The attempt limit also counts per address, so each test uses its own.
        ThreadLocalRandom random = ThreadLocalRandom.current();
        address = "10." + random.nextInt(256) + "." + random.nextInt(256) + "." + random.nextInt(256);
    }

    @ParameterizedTest
    @EnumSource(Role.class)
    void everyRoleCanSignInAndReadItsAccount(Role role) throws Exception {
        User user = data.user(role);

        var response = login(user.getUsername(), TestData.PASSWORD)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.user.account.role").value(role.name()))
                .andExpect(jsonPath("$.data.user.account.passwordHash").doesNotExist())
                .andReturn().getResponse();

        Cookie cookie = response.getCookie(COOKIE);
        assertThat(cookie.isHttpOnly()).isTrue();
        assertThat(cookie.getPath()).isEqualTo("/api/v1/auth");
        assertThat(response.getHeader("Set-Cookie")).contains("SameSite=Strict");

        String token = JsonPath.read(response.getContentAsString(), "$.data.accessToken");
        mvc.perform(bearer(get("/api/v1/auth/me"), token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.account.username").value(user.getUsername()));
    }

    @Test
    void wrongPasswordAndUnknownUserLookTheSame() throws Exception {
        User user = data.user(Role.STUDENT);

        login(user.getUsername(), "wrong-password-1")
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error.code").value("INVALID_CREDENTIALS"));
        login("nobody-" + TestData.unique(), "wrong-password-1")
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error.code").value("INVALID_CREDENTIALS"));
    }

    @Test
    void inactiveAccountCannotSignIn() throws Exception {
        User user = data.user(Role.TEACHER);
        user.setStatus(ActiveStatus.INACTIVE);
        data.save(user);

        login(user.getUsername(), TestData.PASSWORD).andExpect(status().isUnauthorized());
    }

    @Test
    void oversizedPasswordIsRejectedWithoutError() throws Exception {
        User user = data.user(Role.STUDENT);

        login(user.getUsername(), "a1".repeat(45)).andExpect(status().isUnauthorized());
    }

    @Test
    void usernameWithInvisibleCharactersIsRejected() throws Exception {
        User user = data.user(Role.STUDENT);

        login(user.getUsername() + "\\u200B", TestData.PASSWORD).andExpect(status().isBadRequest());
    }

    @Test
    void repeatedFailuresAreBlockedEvenWithTheRightPassword() throws Exception {
        User user = data.user(Role.STUDENT);
        for (int i = 0; i < 5; i++) {
            login(user.getUsername(), "wrong-password-1").andExpect(status().isUnauthorized());
        }

        login(user.getUsername(), TestData.PASSWORD)
                .andExpect(status().isTooManyRequests())
                .andExpect(jsonPath("$.error.code").value("TOO_MANY_REQUESTS"));
    }

    @Test
    void protectedEndpointsNeedAValidToken() throws Exception {
        User user = data.user(Role.ADMIN);

        mvc.perform(get("/api/v1/auth/me"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error.code").value("UNAUTHORIZED"));
        mvc.perform(bearer(get("/api/v1/auth/me"), "not-a-token"))
                .andExpect(status().isUnauthorized());
        mvc.perform(bearer(get("/api/v1/auth/me"), expiredToken(user)))
                .andExpect(status().isUnauthorized());

        String token = accessToken(user);
        String tampered = token.substring(0, token.lastIndexOf('.') + 1) + "A".repeat(43);
        mvc.perform(bearer(get("/api/v1/auth/me"), tampered))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void deactivationStopsAnExistingAccessToken() throws Exception {
        User user = data.user(Role.TEACHER);
        String token = accessToken(user);

        user.setStatus(ActiveStatus.INACTIVE);
        data.save(user);

        mvc.perform(bearer(get("/api/v1/auth/me"), token)).andExpect(status().isUnauthorized());
    }

    @Test
    void refreshRotatesAndLateReuseEndsEverySession() throws Exception {
        User user = data.user(Role.TEACHER);
        Cookie first = refreshCookie(user);

        Cookie second = rotate(first);
        assertThat(second.getValue()).isNotEqualTo(first.getValue());
        letTheGracePeriodPass(user);

        // Someone replays the used token: the new one must stop working too.
        mvc.perform(refresh(first))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error.code").value("SESSION_EXPIRED"));
        mvc.perform(refresh(second)).andExpect(status().isUnauthorized());
    }

    @Test
    void aLostRefreshResponseDoesNotSignTheUserOut() throws Exception {
        Cookie first = refreshCookie(data.user(Role.TEACHER));

        rotate(first); // the browser never received this answer
        Cookie retried = rotate(first);
        Cookie again = rotate(first);

        assertThat(again.getValue()).isNotEqualTo(retried.getValue());
        rotate(again);
    }

    @Test
    void anOlderTokenCannotUndoLogout() throws Exception {
        Cookie first = refreshCookie(data.user(Role.STUDENT));
        Cookie second = rotate(first);

        mvc.perform(post("/api/v1/auth/logout").header("X-Requested-With", "ClassTrack").cookie(second))
                .andExpect(status().isNoContent());

        mvc.perform(refresh(first)).andExpect(status().isUnauthorized());
    }

    @Test
    void logoutWithAnOlderCookieAlsoEndsTheNewerToken() throws Exception {
        Cookie first = refreshCookie(data.user(Role.STUDENT));
        Cookie second = rotate(first);

        mvc.perform(post("/api/v1/auth/logout").header("X-Requested-With", "ClassTrack").cookie(first))
                .andExpect(status().isNoContent());

        mvc.perform(refresh(second)).andExpect(status().isUnauthorized());
    }

    @Test
    void refreshDuringAPasswordChangeCannotKeepASessionAlive() throws Exception {
        User user = data.user(Role.TEACHER);
        Cookie otherDevice = refreshCookie(user);
        String token = accessToken(user);

        ExecutorService pool = Executors.newSingleThreadExecutor();
        try {
            Future<?> change = pool.submit(() -> changePassword(token, TestData.PASSWORD, "Another-passw0rd")
                    .andExpect(status().isOk()));
            Thread.sleep(150); // land while the change is busy hashing
            mvc.perform(refresh(otherDevice));
            change.get(30, TimeUnit.SECONDS);
        } finally {
            pool.shutdown();
        }

        // Whichever went first, only the session made by the password change may remain.
        Integer live = jdbc.queryForObject(
                "select count(*) from refresh_tokens where user_id = ? and revoked_at is null",
                Integer.class, user.getId());
        assertThat(live).isEqualTo(1);
    }

    @Test
    void anotherDeviceAfterAPasswordChangeDoesNotEndTheNewSession() throws Exception {
        User user = data.user(Role.TEACHER);
        Cookie otherDevice = refreshCookie(user);
        Cookie newSession = changePassword(accessToken(user), TestData.PASSWORD, "Another-passw0rd")
                .andExpect(status().isOk())
                .andReturn().getResponse().getCookie(COOKIE);

        mvc.perform(refresh(otherDevice)).andExpect(status().isUnauthorized());
        rotate(newSession);
    }

    @Test
    void refreshNeedsTheCustomHeaderAndACookie() throws Exception {
        Cookie cookie = refreshCookie(data.user(Role.STUDENT));

        mvc.perform(post("/api/v1/auth/refresh").cookie(cookie)).andExpect(status().isBadRequest());
        mvc.perform(post("/api/v1/auth/refresh").header("X-Requested-With", "ClassTrack"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void logoutRevokesTheRefreshTokenAndClearsTheCookie() throws Exception {
        Cookie cookie = refreshCookie(data.user(Role.ADMIN));

        Cookie cleared = mvc.perform(post("/api/v1/auth/logout")
                        .header("X-Requested-With", "ClassTrack").cookie(cookie))
                .andExpect(status().isNoContent())
                .andReturn().getResponse().getCookie(COOKIE);

        assertThat(cleared.getMaxAge()).isZero();
        mvc.perform(refresh(cookie)).andExpect(status().isUnauthorized());
    }

    @Test
    void firstLoginMustChangeThePasswordBeforeAnythingElse() throws Exception {
        User user = data.user(Role.ADMIN);
        user.setMustChangePassword(true);
        data.save(user);

        var response = login(user.getUsername(), TestData.PASSWORD)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.user.account.mustChangePassword").value(true))
                .andReturn().getResponse();
        String token = JsonPath.read(response.getContentAsString(), "$.data.accessToken");
        Cookie oldCookie = response.getCookie(COOKIE);

        mvc.perform(bearer(get("/api/v1/students/1"), token))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.error.code").value("PASSWORD_CHANGE_REQUIRED"));

        changePassword(token, "not-the-current-1", "Another-passw0rd")
                .andExpect(status().isBadRequest());
        changePassword(token, TestData.PASSWORD, "short")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error.details[0].field").value("newPassword"));
        changePassword(token, TestData.PASSWORD, TestData.PASSWORD)
                .andExpect(status().isBadRequest());
        changePassword(token, TestData.PASSWORD, "Another-passw0rd")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.user.account.mustChangePassword").value(false));

        mvc.perform(refresh(oldCookie)).andExpect(status().isUnauthorized());
        login(user.getUsername(), TestData.PASSWORD).andExpect(status().isUnauthorized());
        login(user.getUsername(), "Another-passw0rd").andExpect(status().isOk());
    }

    @Test
    void apiDescriptionIsPublished() throws Exception {
        mvc.perform(get("/v3/api-docs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.paths['/api/v1/auth/login']").exists());
    }

    private RequestPostProcessor fromThisClient() {
        return request -> {
            request.setRemoteAddr(address);
            return request;
        };
    }

    private ResultActions login(String username, String password) throws Exception {
        return mvc.perform(post("/api/v1/auth/login")
                .with(fromThisClient())
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"username\":\"%s\",\"password\":\"%s\"}".formatted(username, password)));
    }

    private ResultActions changePassword(String token, String current, String next) throws Exception {
        return mvc.perform(bearer(post("/api/v1/auth/change-password"), token)
                .with(fromThisClient())
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"currentPassword\":\"%s\",\"newPassword\":\"%s\"}".formatted(current, next)));
    }

    private String accessToken(User user) throws Exception {
        String body = login(user.getUsername(), TestData.PASSWORD)
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        return JsonPath.read(body, "$.data.accessToken");
    }

    private Cookie refreshCookie(User user) throws Exception {
        return login(user.getUsername(), TestData.PASSWORD)
                .andExpect(status().isOk()).andReturn().getResponse().getCookie(COOKIE);
    }

    private Cookie rotate(Cookie cookie) throws Exception {
        return mvc.perform(refresh(cookie))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.accessToken").isNotEmpty())
                .andReturn().getResponse().getCookie(COOKIE);
    }

    /** Moves past revocations into the past instead of making the test sleep. */
    private void letTheGracePeriodPass(User user) {
        jdbc.update("update refresh_tokens set revoked_at = timestampadd(minute, -1, revoked_at) "
                + "where user_id = ? and revoked_at is not null", user.getId());
    }

    private static MockHttpServletRequestBuilder refresh(Cookie cookie) {
        return post("/api/v1/auth/refresh").header("X-Requested-With", "ClassTrack").cookie(cookie);
    }

    private static MockHttpServletRequestBuilder bearer(MockHttpServletRequestBuilder request, String token) {
        return request.header("Authorization", "Bearer " + token);
    }

    private String expiredToken(User user) {
        Instant past = Instant.now().minusSeconds(3600);
        JwtClaimsSet claims = JwtClaimsSet.builder()
                .issuer(JwtService.ISSUER)
                .subject(String.valueOf(user.getId()))
                // Valid in every other way, so only the expiry can be the reason for refusing it.
                .claim(JwtService.VERSION_CLAIM, user.getTokenVersion())
                .issuedAt(past.minusSeconds(900))
                .expiresAt(past)
                .build();
        return encoder.encode(JwtEncoderParameters.from(
                JwsHeader.with(MacAlgorithm.HS256).build(), claims)).getTokenValue();
    }
}
