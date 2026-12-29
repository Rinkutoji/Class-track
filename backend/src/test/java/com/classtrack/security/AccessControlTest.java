package com.classtrack.security;

import com.classtrack.entity.SchoolClass;
import com.classtrack.entity.Student;
import com.classtrack.entity.Teacher;
import com.classtrack.entity.TeacherSubjectAssignment;
import com.classtrack.entity.User;
import com.classtrack.entity.enums.Role;
import com.classtrack.exception.ResourceNotFoundException;
import com.classtrack.support.TestData;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Who may see which record, checked through the real API. */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Import(TestData.class)
class AccessControlTest {

    @Autowired private MockMvc mvc;
    @Autowired private TestData data;
    @Autowired private AccessPolicy policy;

    private SchoolClass classA;
    private SchoolClass classB;
    private Teacher homeroomA;
    private Teacher subjectTeacherA;
    private TeacherSubjectAssignment assignmentA;
    private Student studentA;
    private Student studentB;
    private User admin;

    @BeforeEach
    void createSchool() {
        classA = data.schoolClass();
        classB = data.schoolClass();
        homeroomA = data.teacher();
        subjectTeacherA = data.teacher();
        data.homeroom(classA, homeroomA);
        assignmentA = data.subjectTeacher(classA, subjectTeacherA);
        studentA = data.student();
        studentB = data.student();
        data.enroll(studentA, classA);
        data.enroll(studentB, classB);
        admin = data.user(Role.ADMIN);
    }

    @Test
    void studentSeesOnlyTheirOwnProfile() throws Exception {
        String token = token(studentA.getUser());

        getStudent(token, studentA).andExpect(status().isOk())
                .andExpect(jsonPath("$.data.studentCode").value(studentA.getStudentCode()))
                .andExpect(jsonPath("$.data.account.passwordHash").doesNotExist());
        getStudent(token, studentB).andExpect(status().isNotFound());
        getClassById(token, classA).andExpect(status().isForbidden())
                .andExpect(jsonPath("$.error.code").value("FORBIDDEN"));
    }

    @Test
    void homeroomTeacherSeesOnlyTheirClass() throws Exception {
        String token = token(homeroomA.getUser());

        getStudent(token, studentA).andExpect(status().isOk());
        getClassById(token, classA).andExpect(status().isOk());
        getStudent(token, studentB).andExpect(status().isNotFound());
        getClassById(token, classB).andExpect(status().isNotFound());
    }

    @Test
    void subjectTeacherSeesTheClassTheyTeachUntilTheAssignmentEnds() throws Exception {
        String token = token(subjectTeacherA.getUser());

        getStudent(token, studentA).andExpect(status().isOk());
        getClassById(token, classA).andExpect(status().isOk());
        getClassById(token, classB).andExpect(status().isNotFound());

        assignmentA.setEndedOn(LocalDate.of(2026, 12, 1));
        data.save(assignmentA);

        getStudent(token, studentA).andExpect(status().isNotFound());
        getClassById(token, classA).andExpect(status().isNotFound());
    }

    @Test
    void adminSeesEveryClassAndStudent() throws Exception {
        String token = token(admin);

        getStudent(token, studentA).andExpect(status().isOk());
        getStudent(token, studentB).andExpect(status().isOk());
        getClassById(token, classB).andExpect(status().isOk());
        mvc.perform(get("/api/v1/students/{id}", Long.MAX_VALUE).header("Authorization", "Bearer " + token))
                .andExpect(status().isNotFound());
    }

    @Test
    void nothingIsReadableWithoutSigningIn() throws Exception {
        mvc.perform(get("/api/v1/students/{id}", studentA.getId())).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/v1/classes/{id}", classA.getId())).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/v1/anything-else")).andExpect(status().isUnauthorized());
    }

    @Test
    void onlyTheHomeroomTeacherPassesTheHomeroomCheck() {
        assertThatCode(() -> policy.requireHomeroom(current(homeroomA.getUser()), classA.getId()))
                .doesNotThrowAnyException();
        assertThatThrownBy(() -> policy.requireHomeroom(current(subjectTeacherA.getUser()), classA.getId()))
                .isInstanceOf(AccessDeniedException.class);
        assertThatThrownBy(() -> policy.requireHomeroom(current(homeroomA.getUser()), classB.getId()))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void onlyTheAssignedTeacherPassesTheScoringCheck() {
        Long classSubjectId = assignmentA.getClassSubject().getId();

        assertThatCode(() -> policy.requireSubjectTeacher(current(subjectTeacherA.getUser()), classSubjectId))
                .doesNotThrowAnyException();
        assertThatThrownBy(() -> policy.requireSubjectTeacher(current(homeroomA.getUser()), classSubjectId))
                .isInstanceOf(AccessDeniedException.class);
        assertThatThrownBy(() -> policy.requireSubjectTeacher(current(studentA.getUser()), classSubjectId))
                .isInstanceOf(AccessDeniedException.class);
    }

    private static CurrentUser current(User user) {
        return new CurrentUser(user.getId(), user.getUsername(), user.getRole(), false);
    }

    private ResultActions getStudent(String token, Student student) throws Exception {
        return mvc.perform(get("/api/v1/students/{id}", student.getId())
                .header("Authorization", "Bearer " + token));
    }

    private ResultActions getClassById(String token, SchoolClass schoolClass) throws Exception {
        return mvc.perform(get("/api/v1/classes/{id}", schoolClass.getId())
                .header("Authorization", "Bearer " + token));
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
