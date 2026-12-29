package com.classtrack.support;

import com.classtrack.entity.AcademicYear;
import com.classtrack.entity.ClassEnrollment;
import com.classtrack.entity.ClassSubject;
import com.classtrack.entity.ClassTeacher;
import com.classtrack.entity.SchoolClass;
import com.classtrack.entity.Student;
import com.classtrack.entity.Subject;
import com.classtrack.entity.Teacher;
import com.classtrack.entity.TeacherSubjectAssignment;
import com.classtrack.entity.User;
import com.classtrack.entity.enums.ClassTeacherRole;
import com.classtrack.entity.enums.Role;
import com.classtrack.repository.AcademicYearRepository;
import com.classtrack.repository.ClassEnrollmentRepository;
import com.classtrack.repository.ClassSubjectRepository;
import com.classtrack.repository.ClassTeacherRepository;
import com.classtrack.repository.SchoolClassRepository;
import com.classtrack.repository.StudentRepository;
import com.classtrack.repository.SubjectRepository;
import com.classtrack.repository.TeacherRepository;
import com.classtrack.repository.TeacherSubjectAssignmentRepository;
import com.classtrack.repository.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.TestComponent;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.time.LocalDate;
import java.util.UUID;

/**
 * Creates rows for API tests. Every name is unique, so tests can commit real
 * transactions without clashing. Use a database that exists only for tests.
 */
@TestComponent
public class TestData {

    public static final String PASSWORD = "Passw0rd-for-tests";

    @Autowired private UserRepository users;
    @Autowired private TeacherRepository teachers;
    @Autowired private StudentRepository students;
    @Autowired private AcademicYearRepository years;
    @Autowired private SchoolClassRepository classes;
    @Autowired private ClassTeacherRepository classTeachers;
    @Autowired private ClassEnrollmentRepository enrollments;
    @Autowired private SubjectRepository subjects;
    @Autowired private ClassSubjectRepository classSubjects;
    @Autowired private TeacherSubjectAssignmentRepository assignments;
    @Autowired private PasswordEncoder passwords;

    public static String unique() {
        return UUID.randomUUID().toString().substring(0, 8);
    }

    public User user(Role role) {
        User user = new User();
        user.setUsername("t-" + unique());
        user.setPasswordHash(passwords.encode(PASSWORD));
        user.setFullName("Test " + role);
        user.setRole(role);
        user.setMustChangePassword(false);
        return users.save(user);
    }

    public Teacher teacher() {
        Teacher teacher = new Teacher();
        teacher.setUser(user(Role.TEACHER));
        teacher.setTeacherCode("T" + unique());
        return teachers.save(teacher);
    }

    public Student student() {
        Student student = new Student();
        student.setUser(user(Role.STUDENT));
        student.setStudentCode("S" + unique());
        return students.save(student);
    }

    public SchoolClass schoolClass() {
        AcademicYear year = new AcademicYear();
        year.setName("Y" + unique());
        year.setStartDate(LocalDate.of(2026, 11, 1));
        year.setEndDate(LocalDate.of(2027, 8, 31));
        years.save(year);

        SchoolClass schoolClass = new SchoolClass();
        schoolClass.setAcademicYear(year);
        schoolClass.setName("C" + unique());
        return classes.save(schoolClass);
    }

    public void homeroom(SchoolClass schoolClass, Teacher teacher) {
        ClassTeacher link = new ClassTeacher();
        link.setSchoolClass(schoolClass);
        link.setTeacher(teacher);
        link.setRole(ClassTeacherRole.HOMEROOM);
        classTeachers.save(link);
    }

    public void enroll(Student student, SchoolClass schoolClass) {
        ClassEnrollment enrollment = new ClassEnrollment();
        enrollment.setStudent(student);
        enrollment.setSchoolClass(schoolClass);
        enrollment.setAcademicYear(schoolClass.getAcademicYear());
        enrollment.setEnrolledOn(LocalDate.of(2026, 11, 2));
        enrollments.save(enrollment);
    }

    /** Returns the assignment of a new subject in the class to the teacher. */
    public TeacherSubjectAssignment subjectTeacher(SchoolClass schoolClass, Teacher teacher) {
        Subject subject = new Subject();
        subject.setCode("SB" + unique());
        subject.setName("Subject " + unique());
        subject.setCreatedBy(teacher.getUser());
        subjects.save(subject);

        ClassSubject classSubject = new ClassSubject();
        classSubject.setSchoolClass(schoolClass);
        classSubject.setSubject(subject);
        classSubjects.save(classSubject);

        TeacherSubjectAssignment assignment = new TeacherSubjectAssignment();
        assignment.setClassSubject(classSubject);
        assignment.setTeacher(teacher);
        assignment.setAssignedOn(LocalDate.of(2026, 11, 2));
        return assignments.save(assignment);
    }

    public User save(User user) {
        return users.save(user);
    }

    public void save(TeacherSubjectAssignment assignment) {
        assignments.save(assignment);
    }
}
