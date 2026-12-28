package com.classtrack.persistence;

import com.classtrack.entity.AcademicYear;
import com.classtrack.entity.Subject;
import com.classtrack.entity.User;
import com.classtrack.entity.enums.AcademicYearStatus;
import com.classtrack.entity.enums.ActiveStatus;
import com.classtrack.entity.enums.Role;
import com.classtrack.repository.AcademicYearRepository;
import com.classtrack.repository.SubjectRepository;
import com.classtrack.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.PageRequest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Starts the whole application against a real MySQL test database: Flyway runs the
 * migrations and Hibernate validates every entity. Each test is rolled back.
 */
@SpringBootTest
@ActiveProfiles("test")
@Transactional
class PersistenceTest {

    @Autowired
    private UserRepository users;
    @Autowired
    private SubjectRepository subjects;
    @Autowired
    private AcademicYearRepository years;

    @Test
    void savesAndSearchesSubjects() {
        User teacher = saveTeacher();
        subjects.saveAndFlush(subject("TEST-MATH", "Mathematics", teacher));

        var page = subjects.search("math", ActiveStatus.ACTIVE, PageRequest.of(0, 10));

        assertThat(page.getContent()).extracting(Subject::getCode).contains("TEST-MATH");
    }

    @Test
    void rejectsDuplicateSubjectCodeIgnoringCase() {
        User teacher = saveTeacher();
        subjects.saveAndFlush(subject("TEST-KH", "Khmer", teacher));

        assertThatThrownBy(() -> subjects.saveAndFlush(subject("test-kh", "Khmer again", teacher)))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void allowsOnlyOneActiveAcademicYear() {
        // Assumes the test database has no committed ACTIVE year.
        years.saveAndFlush(year("T-2026", AcademicYearStatus.ACTIVE));

        assertThatThrownBy(() -> years.saveAndFlush(year("T-2027", AcademicYearStatus.ACTIVE)))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    private User saveTeacher() {
        User user = new User();
        user.setUsername("test.teacher");
        user.setPasswordHash("not-a-real-hash");
        user.setFullName("Test Teacher");
        user.setRole(Role.TEACHER);
        return users.saveAndFlush(user);
    }

    private Subject subject(String code, String name, User creator) {
        Subject subject = new Subject();
        subject.setCode(code);
        subject.setName(name);
        subject.setCreatedBy(creator);
        return subject;
    }

    private AcademicYear year(String name, AcademicYearStatus status) {
        AcademicYear year = new AcademicYear();
        year.setName(name);
        year.setStartDate(LocalDate.of(2026, 11, 1));
        year.setEndDate(LocalDate.of(2027, 8, 31));
        year.setStatus(status);
        return year;
    }
}
