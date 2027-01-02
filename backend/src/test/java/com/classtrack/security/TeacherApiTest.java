package com.classtrack.security;

import com.classtrack.entity.AcademicYear;
import com.classtrack.entity.SchoolClass;
import com.classtrack.entity.Student;
import com.classtrack.entity.Teacher;
import com.classtrack.entity.User;
import com.classtrack.entity.enums.AcademicYearStatus;
import com.classtrack.entity.enums.Role;
import com.classtrack.repository.AcademicYearRepository;
import com.classtrack.support.TestData;
import com.jayway.jsonpath.JsonPath;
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

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.request;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Import(TestData.class)
class TeacherApiTest {

    @Autowired private MockMvc mvc;
    @Autowired private TestData data;
    @Autowired private AcademicYearRepository years;

    private String admin;
    private SchoolClass schoolClass;
    private Teacher homeroom;
    private Teacher subjectTeacher;
    private String homeroomToken;
    private String teacherToken;
    private String outsiderToken;

    @BeforeEach
    void setUpAClass() throws Exception {
        admin = token(data.user(Role.ADMIN));
        schoolClass = data.schoolClass();
        homeroom = data.teacher();
        subjectTeacher = data.teacher();
        data.homeroom(schoolClass, homeroom);
        homeroomToken = token(homeroom.getUser());
        teacherToken = token(subjectTeacher.getUser());
        outsiderToken = token(data.teacher().getUser());
    }

    @Test
    void teachersManageTheSubjectCatalogAndStudentsCannot() throws Exception {
        String code = "M" + TestData.unique();
        long id = number(send(HttpMethod.POST, "/api/v1/subjects", teacherToken, subject(code, "Mathematics"))
                .andExpect(status().isCreated()), "$.data.id");

        send(HttpMethod.POST, "/api/v1/subjects", outsiderToken, subject(code.toLowerCase(), "Copy"))
                .andExpect(status().isConflict());
        send(HttpMethod.PUT, "/api/v1/subjects/" + id, outsiderToken, subject(code, "Maths"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.name").value("Maths"));
        send(HttpMethod.PATCH, "/api/v1/subjects/" + id + "/status", teacherToken, "{\"status\":\"INACTIVE\"}")
                .andExpect(status().isOk());

        String student = token(data.student().getUser());
        send(HttpMethod.GET, "/api/v1/subjects", student, null).andExpect(status().isForbidden());
        send(HttpMethod.POST, "/api/v1/subjects", student, subject("X" + TestData.unique(), "Nope"))
                .andExpect(status().isForbidden());
    }

    @Test
    void onlyTheHomeroomTeacherAssignsSubjectsAndTeachers() throws Exception {
        long classSubject = addSubject(homeroomToken);
        String teachersUrl = "/api/v1/class-subjects/" + classSubject + "/teachers";
        String assign = "{\"teacherIds\":[" + subjectTeacher.getId() + "]}";

        send(HttpMethod.PUT, teachersUrl, outsiderToken, assign).andExpect(status().isNotFound());
        send(HttpMethod.PUT, teachersUrl, homeroomToken, assign)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.teachers[0].id").value(subjectTeacher.getId()));

        // Teaching a subject does not give control over who teaches it.
        send(HttpMethod.PUT, teachersUrl, teacherToken, assign).andExpect(status().isForbidden());
        send(HttpMethod.GET, "/api/v1/teaching", teacherToken, null)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.subjects[0].canGrade").value(true))
                .andExpect(jsonPath("$.data.subjects[0].canManage").value(false))
                .andExpect(jsonPath("$.data.homerooms").isEmpty());
        send(HttpMethod.GET, "/api/v1/class-subjects?classId=" + schoolClass.getId(), outsiderToken, null)
                .andExpect(status().isNotFound());

        // Removing a teacher ends their access, and they can be added back.
        send(HttpMethod.PUT, teachersUrl, homeroomToken, "{\"teacherIds\":[]}").andExpect(status().isOk());
        send(HttpMethod.GET, "/api/v1/class-subjects/" + classSubject, teacherToken, null)
                .andExpect(status().isNotFound());
        send(HttpMethod.PUT, teachersUrl, homeroomToken, assign).andExpect(status().isOk());
        send(HttpMethod.GET, "/api/v1/class-subjects/" + classSubject, teacherToken, null)
                .andExpect(status().isOk());
    }

    @Test
    void anAdministratorDividesTheYearIntoSemestersAndMonths() throws Exception {
        Long yearId = schoolClass.getAcademicYear().getId();
        String url = "/api/v1/academic-years/" + yearId + "/grading-periods";

        send(HttpMethod.POST, url, homeroomToken, "{\"secondSemesterStart\":\"2027-03-01\"}")
                .andExpect(status().isForbidden());
        send(HttpMethod.POST, url, admin, "{\"secondSemesterStart\":\"2027-03-15\"}")
                .andExpect(status().isBadRequest());
        send(HttpMethod.POST, url, admin, "{\"secondSemesterStart\":\"2027-03-01\"}")
                .andExpect(status().isCreated())
                // Annual, two semesters and the ten months from November to August.
                .andExpect(jsonPath("$.data.length()").value(13))
                .andExpect(jsonPath("$.data[0].periodType").value("ANNUAL"))
                .andExpect(jsonPath("$.data[1].periodType").value("SEMESTER"))
                .andExpect(jsonPath("$.data[2].periodType").value("MONTH"));
        send(HttpMethod.POST, url, admin, "{\"secondSemesterStart\":\"2027-03-01\"}")
                .andExpect(status().isConflict());

        send(HttpMethod.DELETE, url, admin, null).andExpect(status().isNoContent());
        send(HttpMethod.GET, "/api/v1/grading-periods?academicYearId=" + yearId, teacherToken, null)
                .andExpect(jsonPath("$.data").isEmpty());
    }

    @Test
    void anAssessmentMustFitItsPeriodAndOnlyTheSubjectTeacherCreatesIt() throws Exception {
        long classSubject = addSubject(homeroomToken);
        assign(classSubject, subjectTeacher);
        long month = period("M-2026-11");
        long semester = period("S1");

        String exam = assessment(classSubject, month, "MONTHLY_EXAM", "2026-11-20");
        send(HttpMethod.POST, "/api/v1/assessments", outsiderToken, exam).andExpect(status().isNotFound());
        send(HttpMethod.POST, "/api/v1/assessments", homeroomToken, exam).andExpect(status().isForbidden());
        send(HttpMethod.POST, "/api/v1/assessments", teacherToken,
                assessment(classSubject, month, "SEMESTER_EXAM", "2026-11-20"))
                .andExpect(status().isBadRequest());
        send(HttpMethod.POST, "/api/v1/assessments", teacherToken,
                assessment(classSubject, semester, "QUIZ", "2026-11-20"))
                .andExpect(status().isBadRequest());
        send(HttpMethod.POST, "/api/v1/assessments", teacherToken,
                assessment(classSubject, month, "QUIZ", "2026-12-01"))
                .andExpect(status().isBadRequest());
        send(HttpMethod.POST, "/api/v1/assessments", teacherToken, exam).andExpect(status().isCreated());

        long subjectId = number(send(HttpMethod.GET, "/api/v1/class-subjects/" + classSubject, teacherToken, null),
                "$.data.subjectId");
        send(HttpMethod.PATCH, "/api/v1/subjects/" + subjectId + "/status", homeroomToken,
                "{\"status\":\"INACTIVE\"}").andExpect(status().isOk());
        send(HttpMethod.POST, "/api/v1/assessments", teacherToken, exam).andExpect(status().isBadRequest());
    }

    @Test
    void scoresAreValidatedAndEveryChangeIsRecorded() throws Exception {
        Student first = data.student();
        data.enroll(first, schoolClass);
        data.enroll(data.student(), schoolClass);
        long classSubject = addSubject(homeroomToken);
        assign(classSubject, subjectTeacher);
        long assessment = number(send(HttpMethod.POST, "/api/v1/assessments", teacherToken,
                assessment(classSubject, period("M-2026-11"), "QUIZ", "2026-11-20"))
                .andExpect(status().isCreated()), "$.data.id");
        String url = "/api/v1/assessments/" + assessment + "/scores";
        ResultActions sheet = send(HttpMethod.GET, url, teacherToken, null)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.editable").value(true));
        long a = number(sheet, "$.data.rows[0].enrollmentId");
        long b = number(sheet, "$.data.rows[1].enrollmentId");

        send(HttpMethod.PUT, url, teacherToken, entries(a, "11", null))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error.message").value(containsString("above the maximum")));
        send(HttpMethod.PUT, url, teacherToken, entries(a, "-1", null))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error.code").value("VALIDATION_ERROR"));
        // The second student is left blank: no score is stored and none is read as zero.
        send(HttpMethod.PUT, url, teacherToken,
                "{\"entries\":[{\"enrollmentId\":%d,\"score\":8},{\"enrollmentId\":%d,\"score\":null}]}"
                        .formatted(a, b))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.rows[0].score").value(8.0))
                .andExpect(jsonPath("$.data.rows[1].score").doesNotExist());

        // Saving from a screen that has not seen the stored score is refused.
        send(HttpMethod.PUT, url, teacherToken, entries(a, "9", null)).andExpect(status().isConflict());
        send(HttpMethod.PUT, url, teacherToken, entries(a, "null", 0))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error.message").value(containsString("cannot be blanked")));
        send(HttpMethod.PUT, url, teacherToken, entries(a, "9.5", 0)).andExpect(status().isOk());

        String history = send(HttpMethod.GET, "/api/v1/assessments/" + assessment + "/score-history",
                teacherToken, null).andReturn().getResponse().getContentAsString();
        List<Double> newScores = JsonPath.read(history, "$.data[*].newScore");
        assertThat(newScores).containsExactly(9.5, 8.0);

        send(HttpMethod.DELETE, "/api/v1/assessments/" + assessment, teacherToken, null)
                .andExpect(status().isBadRequest());
        send(HttpMethod.PUT, "/api/v1/assessments/" + assessment, teacherToken,
                "{\"title\":\"Quiz\",\"maxScore\":9,\"assessmentDate\":\"2026-11-20\"}")
                .andExpect(status().isBadRequest());

        // The homeroom teacher may read the scores but not change them.
        send(HttpMethod.GET, url, homeroomToken, null)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.editable").value(false));
        send(HttpMethod.PUT, url, homeroomToken, entries(b, "5", null)).andExpect(status().isForbidden());
        send(HttpMethod.GET, url, outsiderToken, null).andExpect(status().isNotFound());
        send(HttpMethod.GET, url, token(first.getUser()), null).andExpect(status().isForbidden());

        AcademicYear year = years.findById(schoolClass.getAcademicYear().getId()).orElseThrow();
        year.setStatus(AcademicYearStatus.CLOSED);
        years.save(year);
        send(HttpMethod.PUT, url, teacherToken, entries(b, "5", null))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error.message").value(containsString("is closed")));
    }

    private long addSubject(String token) throws Exception {
        long subject = number(send(HttpMethod.POST, "/api/v1/subjects", token,
                subject("S" + TestData.unique(), "Subject")).andExpect(status().isCreated()), "$.data.id");
        return number(send(HttpMethod.POST, "/api/v1/class-subjects", token,
                "{\"classId\":%d,\"subjectId\":%d,\"coefficient\":1}".formatted(schoolClass.getId(), subject))
                .andExpect(status().isCreated()), "$.data.id");
    }

    private void assign(long classSubject, Teacher teacher) throws Exception {
        send(HttpMethod.PUT, "/api/v1/class-subjects/" + classSubject + "/teachers", homeroomToken,
                "{\"teacherIds\":[" + teacher.getId() + "]}").andExpect(status().isOk());
    }

    /** Sets up the periods of the year on first use and returns the id of the one with this code. */
    private long period(String code) throws Exception {
        Long yearId = schoolClass.getAcademicYear().getId();
        send(HttpMethod.POST, "/api/v1/academic-years/" + yearId + "/grading-periods", admin,
                "{\"secondSemesterStart\":\"2027-03-01\"}");
        String body = send(HttpMethod.GET, "/api/v1/grading-periods?academicYearId=" + yearId, admin, null)
                .andReturn().getResponse().getContentAsString();
        List<Number> ids = JsonPath.read(body, "$.data[?(@.code=='" + code + "')].id");
        return ids.getFirst().longValue();
    }

    private static String subject(String code, String name) {
        return "{\"code\":\"%s\",\"name\":\"%s\",\"defaultMaxScore\":100}".formatted(code, name);
    }

    private static String assessment(long classSubject, long period, String type, String date) {
        return ("{\"classSubjectId\":%d,\"gradingPeriodId\":%d,\"assessmentType\":\"%s\","
                + "\"title\":\"Test\",\"maxScore\":10,\"assessmentDate\":\"%s\"}")
                .formatted(classSubject, period, type, date);
    }

    private static String entries(long enrollment, String score, Integer version) {
        return "{\"reason\":\"checked\",\"entries\":[{\"enrollmentId\":%d,\"score\":%s,\"version\":%s}]}"
                .formatted(enrollment, score, version);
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
        String body = mvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"%s\",\"password\":\"%s\"}"
                                .formatted(user.getUsername(), TestData.PASSWORD)))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return JsonPath.read(body, "$.data.accessToken");
    }
}
