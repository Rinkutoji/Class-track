package com.classtrack.security;

import com.classtrack.entity.Teacher;
import com.classtrack.entity.enums.ClassTeacherRole;
import com.classtrack.entity.enums.Role;
import com.classtrack.exception.ResourceNotFoundException;
import com.classtrack.repository.ClassEnrollmentRepository;
import com.classtrack.repository.ClassTeacherRepository;
import com.classtrack.repository.StudentRepository;
import com.classtrack.repository.TeacherRepository;
import com.classtrack.repository.TeacherSubjectAssignmentRepository;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Component;

/**
 * The single place that answers "may this user touch this record?".
 * Services call it; controllers do not repeat the rules.
 *
 * <p>A record the user may not see is reported as not found (404), so its existence
 * is not revealed. A forbidden action on a visible record is 403.
 */
@Component
public class AccessPolicy {

    private final TeacherRepository teachers;
    private final StudentRepository students;
    private final ClassTeacherRepository classTeachers;
    private final TeacherSubjectAssignmentRepository assignments;
    private final ClassEnrollmentRepository enrollments;

    public AccessPolicy(TeacherRepository teachers, StudentRepository students,
                        ClassTeacherRepository classTeachers,
                        TeacherSubjectAssignmentRepository assignments,
                        ClassEnrollmentRepository enrollments) {
        this.teachers = teachers;
        this.students = students;
        this.classTeachers = classTeachers;
        this.assignments = assignments;
        this.enrollments = enrollments;
    }

    /** Admin: every class. Teacher: homeroom, co-manager or subject teacher of it. */
    public void requireClassAccess(CurrentUser user, Long classId) {
        boolean allowed = switch (user.role()) {
            case ADMIN -> true;
            case TEACHER -> {
                Long teacherId = teacherId(user);
                yield teacherId != null
                        && (classTeachers.existsBySchoolClassIdAndTeacherId(classId, teacherId)
                        || assignments.existsByClassSubjectSchoolClassIdAndTeacherIdAndEndedOnIsNull(
                                classId, teacherId));
            }
            case STUDENT -> false;
        };
        if (!allowed) {
            throw new ResourceNotFoundException("Class", classId);
        }
    }

    /** Admin: every student. Teacher: students of their classes. Student: only themself. */
    public void requireStudentAccess(CurrentUser user, Long studentId) {
        boolean allowed = switch (user.role()) {
            case ADMIN -> true;
            case TEACHER -> {
                Long teacherId = teacherId(user);
                yield teacherId != null
                        && (enrollments.existsInHomeroomClassOfTeacher(studentId, teacherId)
                        || enrollments.existsInSubjectClassOfTeacher(studentId, teacherId));
            }
            case STUDENT -> students.findByUserId(user.id())
                    .map(own -> own.getId().equals(studentId))
                    .orElse(false);
        };
        if (!allowed) {
            throw new ResourceNotFoundException("Student", studentId);
        }
    }

    /** Attendance, leave approval and publishing belong to the homeroom teacher (or admin). */
    public void requireHomeroom(CurrentUser user, Long classId) {
        requireClassAccess(user, classId);
        if (user.role() == Role.ADMIN) {
            return;
        }
        if (!classTeachers.existsBySchoolClassIdAndTeacherIdAndRole(
                classId, teacherId(user), ClassTeacherRole.HOMEROOM)) {
            throw new AccessDeniedException("Only the homeroom teacher can do this");
        }
    }

    /** Scores may be changed only by the teacher assigned to that class subject (or admin). */
    public void requireSubjectTeacher(CurrentUser user, Long classSubjectId) {
        if (user.role() == Role.ADMIN) {
            return;
        }
        if (user.role() != Role.TEACHER || teacherId(user) == null
                || !assignments.existsByClassSubjectIdAndTeacherIdAndEndedOnIsNull(
                        classSubjectId, teacherId(user))) {
            throw new AccessDeniedException("You are not assigned to this subject");
        }
    }

    /** Admin or the homeroom teacher of the class. */
    public boolean isHomeroom(CurrentUser user, Long classId) {
        if (user.role() == Role.ADMIN) {
            return true;
        }
        Long teacherId = user.role() == Role.TEACHER ? teacherId(user) : null;
        return teacherId != null && classTeachers.existsBySchoolClassIdAndTeacherIdAndRole(
                classId, teacherId, ClassTeacherRole.HOMEROOM);
    }

    /** Admin or a teacher currently assigned to the class subject. */
    public boolean canGrade(CurrentUser user, Long classSubjectId) {
        if (user.role() == Role.ADMIN) {
            return true;
        }
        Long teacherId = user.role() == Role.TEACHER ? teacherId(user) : null;
        return teacherId != null
                && assignments.existsByClassSubjectIdAndTeacherIdAndEndedOnIsNull(classSubjectId, teacherId);
    }

    /** Assessments and scores: admin, the subject's teachers and the homeroom teacher. */
    public void requireSubjectView(CurrentUser user, Long classId, Long classSubjectId) {
        if (!canGrade(user, classSubjectId) && !isHomeroom(user, classId)) {
            throw new ResourceNotFoundException("Class subject", classSubjectId);
        }
    }

    private Long teacherId(CurrentUser user) {
        return teachers.findByUserId(user.id()).map(Teacher::getId).orElse(null);
    }
}
