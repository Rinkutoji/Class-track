package com.classtrack.security;

import com.classtrack.entity.SchoolClass;
import com.classtrack.entity.Student;
import com.classtrack.entity.Teacher;
import com.classtrack.entity.User;
import com.classtrack.entity.enums.AcademicYearStatus;
import com.classtrack.entity.enums.Role;
import com.classtrack.repository.AcademicYearRepository;
import com.classtrack.repository.AuditLogRepository;
import com.classtrack.support.TestData;
import com.jayway.jsonpath.JsonPath;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import static com.classtrack.support.TestData.unique;
import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.request;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** The administrator modules, checked through the real API and database. */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Import(TestData.class)
class AdminApiTest {

    private static final String TEMPORARY = "Temporary-1";

    @Autowired private MockMvc mvc;
    @Autowired private TestData data;
    @Autowired private AcademicYearRepository years;
    @Autowired private AuditLogRepository auditLogs;

    private String admin;

    @BeforeEach
    void signInAsAdmin() throws Exception {
        admin = token(data.user(Role.ADMIN));
    }

    @Test
    void onlyAnAdministratorMayUseTheAdminEndpoints() throws Exception {
        Teacher teacher = data.teacher();
        Student student = data.student();
        SchoolClass schoolClass = data.schoolClass();
        data.homeroom(schoolClass, teacher);
        data.enroll(student, schoolClass);
        String year = schoolClass.getAcademicYear().getId().toString();

        for (User user : new User[]{teacher.getUser(), student.getUser()}) {
            String token = token(user);
            send(HttpMethod.GET, "/api/v1/teachers", token, null).andExpect(status().isForbidden());
            send(HttpMethod.GET, "/api/v1/students", token, null).andExpect(status().isForbidden());
            send(HttpMethod.GET, "/api/v1/classes?academicYearId=" + year, token, null)
                    .andExpect(status().isForbidden());
            send(HttpMethod.GET, "/api/v1/classes/" + schoolClass.getId() + "/enrollments", token, null)
                    .andExpect(status().isForbidden());
            send(HttpMethod.POST, "/api/v1/teachers", token, teacherJson("t" + unique(), "T" + unique()))
                    .andExpect(status().isForbidden());
            send(HttpMethod.POST, "/api/v1/students", token, studentJson("S" + unique()))
                    .andExpect(status().isForbidden());
            send(HttpMethod.PATCH, "/api/v1/users/" + student.getUser().getId() + "/status", token,
                    "{\"status\":\"INACTIVE\"}").andExpect(status().isForbidden());
            send(HttpMethod.POST, "/api/v1/users/" + student.getUser().getId() + "/reset-password", token,
                    "{\"password\":\"" + TEMPORARY + "\"}").andExpect(status().isForbidden());
            send(HttpMethod.POST, "/api/v1/classes/" + schoolClass.getId() + "/enrollments", token,
                    "{\"studentId\":" + student.getId() + "}").andExpect(status().isForbidden());
            send(HttpMethod.PUT, "/api/v1/classes/" + schoolClass.getId() + "/homeroom", token,
                    "{\"teacherId\":null}").andExpect(status().isForbidden());
            send(HttpMethod.PATCH, "/api/v1/academic-years/" + year + "/status", token,
                    "{\"status\":\"ACTIVE\"}").andExpect(status().isForbidden());
        }
        mvc.perform(request(HttpMethod.GET, "/api/v1/teachers")).andExpect(status().isUnauthorized());
    }

    @Test
    void aNewTeacherMustChangeTheTemporaryPassword() throws Exception {
        String username = "t" + unique();
        String code = "T" + unique();
        send(HttpMethod.POST, "/api/v1/teachers", admin, teacherJson(username, code))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.teacherCode").value(code))
                .andExpect(jsonPath("$.data.account.mustChangePassword").value(true))
                .andExpect(jsonPath("$.data.account.passwordHash").doesNotExist());

        String token = login(username, TEMPORARY);
        send(HttpMethod.GET, "/api/v1/academic-years", token, null)
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.error.code").value("PASSWORD_CHANGE_REQUIRED"));

        send(HttpMethod.POST, "/api/v1/teachers", admin, teacherJson(username, "T" + unique()))
                .andExpect(status().isConflict());
        send(HttpMethod.POST, "/api/v1/teachers", admin, teacherJson("t" + unique(), code))
                .andExpect(status().isConflict());
        assertThat(auditLogs.findAll()).anyMatch(log -> log.getAction().equals("TEACHER_CREATE")
                && log.getNewValue().contains(code));
    }

    @Test
    void aStudentSignsInWithTheStudentCodeAndCanBeSearched() throws Exception {
        String code = "S" + unique();
        long id = number(send(HttpMethod.POST, "/api/v1/students", admin, studentJson(code))
                .andExpect(status().isCreated()), "$.data.id");

        login(code, TEMPORARY);
        send(HttpMethod.POST, "/api/v1/students", admin, studentJson(code.toLowerCase()))
                .andExpect(status().isConflict());
        send(HttpMethod.PUT, "/api/v1/students/" + id, admin,
                "{\"fullName\":\"New Name\",\"email\":\"\",\"guardianName\":\"Parent\"}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.studentCode").value(code))
                .andExpect(jsonPath("$.data.account.fullName").value("New Name"))
                .andExpect(jsonPath("$.data.account.email").value((Object) null));
        send(HttpMethod.GET, "/api/v1/students?q=" + code + "&size=1", admin, null)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].id").value(id))
                .andExpect(jsonPath("$.meta.total").value(1));
    }

    @Test
    void deactivatingAnAccountEndsItsSessions() throws Exception {
        Teacher teacher = data.teacher();
        var response = mvc.perform(post("/api/v1/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content(loginJson(teacher.getUser().getUsername(), TestData.PASSWORD)))
                .andExpect(status().isOk()).andReturn().getResponse();
        String token = JsonPath.read(response.getContentAsString(), "$.data.accessToken");
        Cookie cookie = response.getCookie("classtrack_refresh");
        String url = "/api/v1/users/" + teacher.getUser().getId() + "/status";

        send(HttpMethod.PATCH, url, admin, "{\"status\":\"INACTIVE\"}").andExpect(status().isNoContent());

        send(HttpMethod.GET, "/api/v1/auth/me", token, null).andExpect(status().isUnauthorized());
        send(HttpMethod.PATCH, url, admin, "{\"status\":\"ACTIVE\"}").andExpect(status().isNoContent());
        // Reactivating must not bring the old session back.
        send(HttpMethod.GET, "/api/v1/auth/me", token, null).andExpect(status().isUnauthorized());
        mvc.perform(post("/api/v1/auth/refresh").cookie(cookie).header("X-Requested-With", "ClassTrack"))
                .andExpect(status().isUnauthorized());
        login(teacher.getUser().getUsername(), TestData.PASSWORD);
    }

    @Test
    void resettingAPasswordReplacesIt() throws Exception {
        Student student = data.student();
        String username = student.getUser().getUsername();

        send(HttpMethod.POST, "/api/v1/users/" + student.getUser().getId() + "/reset-password", admin,
                "{\"password\":\"" + TEMPORARY + "\"}").andExpect(status().isNoContent());

        mvc.perform(post("/api/v1/auth/login").contentType(MediaType.APPLICATION_JSON)
                .content(loginJson(username, TestData.PASSWORD))).andExpect(status().isUnauthorized());
        send(HttpMethod.GET, "/api/v1/auth/me", login(username, TEMPORARY), null)
                .andExpect(jsonPath("$.data.account.mustChangePassword").value(true));
    }

    @Test
    void anAccessTokenFromBeforeAResetStaysDeadAfterTheNewPasswordIsSet() throws Exception {
        Student student = data.student();
        String username = student.getUser().getUsername();
        String stolen = token(student.getUser());

        send(HttpMethod.POST, "/api/v1/users/" + student.getUser().getId() + "/reset-password", admin,
                "{\"password\":\"" + TEMPORARY + "\"}").andExpect(status().isNoContent());
        send(HttpMethod.POST, "/api/v1/auth/change-password", login(username, TEMPORARY),
                "{\"currentPassword\":\"" + TEMPORARY + "\",\"newPassword\":\"Their-own-passw0rd\"}")
                .andExpect(status().isOk());

        send(HttpMethod.GET, "/api/v1/auth/me", stolen, null).andExpect(status().isUnauthorized());
        send(HttpMethod.GET, "/api/v1/auth/me", login(username, "Their-own-passw0rd"), null)
                .andExpect(status().isOk());
    }

    @Test
    void yearDatesCannotLeaveAnEnrollmentOutside() throws Exception {
        SchoolClass schoolClass = data.schoolClass();
        data.enroll(data.student(), schoolClass);
        String url = "/api/v1/academic-years/" + schoolClass.getAcademicYear().getId();
        String name = schoolClass.getAcademicYear().getName();

        send(HttpMethod.PUT, url, admin,
                "{\"name\":\"%s\",\"startDate\":\"2026-12-01\",\"endDate\":\"2027-08-31\"}".formatted(name))
                .andExpect(status().isBadRequest());
        send(HttpMethod.PUT, url, admin,
                "{\"name\":\"%s\",\"startDate\":\"2026-10-01\",\"endDate\":\"2027-08-31\"}".formatted(name))
                .andExpect(status().isOk());
    }

    @Test
    void administratorAccountsCannotBeChangedHere() throws Exception {
        User other = data.user(Role.ADMIN);

        send(HttpMethod.PATCH, "/api/v1/users/" + other.getId() + "/status", admin, "{\"status\":\"INACTIVE\"}")
                .andExpect(status().isBadRequest());
        send(HttpMethod.POST, "/api/v1/users/" + other.getId() + "/reset-password", admin,
                "{\"password\":\"" + TEMPORARY + "\"}").andExpect(status().isBadRequest());
    }

    @Test
    void transferringAndWithdrawingKeepTheHistory() throws Exception {
        SchoolClass first = data.schoolClass();
        long year = first.getAcademicYear().getId();
        long second = number(send(HttpMethod.POST, "/api/v1/classes", admin,
                "{\"academicYearId\":" + year + ",\"name\":\"Second\"}").andExpect(status().isCreated()),
                "$.data.id");
        Student student = data.student();
        String enrollBody = "{\"studentId\":" + student.getId() + ",\"enrolledOn\":\"2026-11-02\"}";

        long enrollment = number(send(HttpMethod.POST, enrollments(first.getId()), admin, enrollBody)
                .andExpect(status().isCreated()), "$.data.id");
        send(HttpMethod.POST, enrollments(second), admin, enrollBody).andExpect(status().isConflict());
        send(HttpMethod.GET, "/api/v1/students?q=" + student.getStudentCode() + "&notEnrolledInYear=" + year,
                admin, null).andExpect(jsonPath("$.meta.total").value(0));

        send(HttpMethod.PATCH, "/api/v1/enrollments/" + enrollment, admin,
                "{\"status\":\"TRANSFERRED\",\"targetClassId\":" + second + "}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("TRANSFERRED"))
                .andExpect(jsonPath("$.data.leftOn").isNotEmpty());
        send(HttpMethod.GET, enrollments(first.getId()), admin, null)
                .andExpect(jsonPath("$.data[0].status").value("TRANSFERRED"));
        long moved = number(send(HttpMethod.GET, enrollments(second), admin, null)
                .andExpect(jsonPath("$.data[0].status").value("ACTIVE")), "$.data[0].id");

        send(HttpMethod.PATCH, "/api/v1/enrollments/" + enrollment, admin, "{\"status\":\"WITHDRAWN\"}")
                .andExpect(status().isBadRequest());
        send(HttpMethod.PATCH, "/api/v1/enrollments/" + moved, admin, "{\"status\":\"WITHDRAWN\"}")
                .andExpect(status().isOk());
        send(HttpMethod.GET, "/api/v1/students?q=" + student.getStudentCode() + "&notEnrolledInYear=" + year,
                admin, null).andExpect(jsonPath("$.meta.total").value(1));
    }

    @Test
    void changingTheHomeroomTeacherMovesAccessToTheClass() throws Exception {
        SchoolClass schoolClass = data.schoolClass();
        Teacher first = data.teacher();
        Teacher second = data.teacher();
        String url = "/api/v1/classes/" + schoolClass.getId();

        send(HttpMethod.PUT, url + "/homeroom", admin, "{\"teacherId\":" + first.getId() + "}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.homeroomTeacherId").value(first.getId()));
        String firstToken = token(first.getUser());
        send(HttpMethod.GET, url, firstToken, null).andExpect(status().isOk());

        send(HttpMethod.PUT, url + "/homeroom", admin, "{\"teacherId\":" + second.getId() + "}")
                .andExpect(jsonPath("$.data.homeroomTeacherId").value(second.getId()));
        send(HttpMethod.GET, url, firstToken, null).andExpect(status().isNotFound());
        send(HttpMethod.PUT, url + "/homeroom", admin, "{\"teacherId\":null}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.homeroomTeacherName").isEmpty());
    }

    @Test
    void onlyOneYearIsActiveAndAClosedYearCannotBeChanged() throws Exception {
        // The test database is shared, so another test may have left a year active.
        years.findByStatus(AcademicYearStatus.ACTIVE).ifPresent(year -> {
            year.setStatus(AcademicYearStatus.CLOSED);
            years.save(year);
        });
        SchoolClass one = data.schoolClass();
        SchoolClass two = data.schoolClass();
        String first = "/api/v1/academic-years/" + one.getAcademicYear().getId();
        String second = "/api/v1/academic-years/" + two.getAcademicYear().getId();

        send(HttpMethod.PATCH, first + "/status", admin, "{\"status\":\"CLOSED\"}")
                .andExpect(status().isBadRequest());
        send(HttpMethod.PATCH, first + "/status", admin, "{\"status\":\"ACTIVE\"}").andExpect(status().isOk());
        send(HttpMethod.PATCH, second + "/status", admin, "{\"status\":\"ACTIVE\"}")
                .andExpect(status().isConflict());
        send(HttpMethod.PATCH, first + "/status", admin, "{\"status\":\"CLOSED\"}").andExpect(status().isOk());

        Student student = data.student();
        send(HttpMethod.POST, enrollments(one.getId()), admin, "{\"studentId\":" + student.getId() + "}")
                .andExpect(status().isBadRequest());
        send(HttpMethod.PUT, "/api/v1/classes/" + one.getId() + "/homeroom", admin, "{\"teacherId\":null}")
                .andExpect(status().isBadRequest());
        send(HttpMethod.POST, "/api/v1/classes", admin,
                "{\"academicYearId\":" + one.getAcademicYear().getId() + ",\"name\":\"Late\"}")
                .andExpect(status().isBadRequest());
    }

    @Test
    void aClassWithStudentsCannotBeDeactivated() throws Exception {
        SchoolClass schoolClass = data.schoolClass();
        data.enroll(data.student(), schoolClass);

        send(HttpMethod.PUT, "/api/v1/classes/" + schoolClass.getId(), admin,
                "{\"name\":\"Renamed\",\"scoreListVisibility\":\"HIDDEN\",\"status\":\"INACTIVE\"}")
                .andExpect(status().isBadRequest());
        send(HttpMethod.PUT, "/api/v1/classes/" + schoolClass.getId(), admin,
                "{\"name\":\"Renamed\",\"scoreListVisibility\":\"HIDDEN\",\"status\":\"ACTIVE\"}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.studentCount").value(1));
    }

    private static String enrollments(long classId) {
        return "/api/v1/classes/" + classId + "/enrollments";
    }

    private static String teacherJson(String username, String code) {
        return "{\"username\":\"%s\",\"password\":\"%s\",\"fullName\":\"Teacher\",\"teacherCode\":\"%s\"}"
                .formatted(username, TEMPORARY, code);
    }

    private static String studentJson(String code) {
        return "{\"studentCode\":\"%s\",\"password\":\"%s\",\"fullName\":\"Student\"}".formatted(code, TEMPORARY);
    }

    private static String loginJson(String username, String password) {
        return "{\"username\":\"%s\",\"password\":\"%s\"}".formatted(username, password);
    }

    private ResultActions send(HttpMethod method, String url, String token, String body) throws Exception {
        var builder = request(method, url).header("Authorization", "Bearer " + token);
        if (body != null) {
            builder.contentType(MediaType.APPLICATION_JSON).content(body);
        }
        return mvc.perform(builder);
    }

    private static long number(ResultActions result, String path) throws Exception {
        Number value = JsonPath.read(result.andReturn().getResponse().getContentAsString(), path);
        return value.longValue();
    }

    private String token(User user) throws Exception {
        return login(user.getUsername(), TestData.PASSWORD);
    }

    private String login(String username, String password) throws Exception {
        String body = mvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(loginJson(username, password)))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return JsonPath.read(body, "$.data.accessToken");
    }
}
