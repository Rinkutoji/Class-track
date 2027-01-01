package com.classtrack.service;

import com.classtrack.dto.request.EnrollRequest;
import com.classtrack.dto.request.EnrollmentChangeRequest;
import com.classtrack.dto.response.EnrollmentResponse;
import com.classtrack.entity.AcademicYear;
import com.classtrack.entity.ClassEnrollment;
import com.classtrack.entity.SchoolClass;
import com.classtrack.entity.Student;
import com.classtrack.entity.enums.ActiveStatus;
import com.classtrack.entity.enums.EnrollmentStatus;
import com.classtrack.exception.BusinessRuleException;
import com.classtrack.exception.DuplicateResourceException;
import com.classtrack.exception.ResourceNotFoundException;
import com.classtrack.mapper.EnrollmentMapper;
import com.classtrack.repository.ClassEnrollmentRepository;
import com.classtrack.repository.SchoolClassRepository;
import com.classtrack.repository.StudentRepository;
import com.classtrack.security.CurrentUser;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

/** Enrollments are history: leaving a class closes the row and never deletes it. */
@Service
@PreAuthorize("hasRole('ADMIN')")
@Transactional(readOnly = true)
public class EnrollmentService {

    private final ClassEnrollmentRepository enrollments;
    private final SchoolClassRepository classes;
    private final StudentRepository students;
    private final YearGuard guard;
    private final AuditService audit;
    private final Clock clock;

    public EnrollmentService(ClassEnrollmentRepository enrollments, SchoolClassRepository classes,
                             StudentRepository students, YearGuard guard, AuditService audit, Clock clock) {
        this.enrollments = enrollments;
        this.classes = classes;
        this.students = students;
        this.guard = guard;
        this.audit = audit;
        this.clock = clock;
    }

    public List<EnrollmentResponse> list(Long classId) {
        if (!classes.existsById(classId)) {
            throw new ResourceNotFoundException("Class", classId);
        }
        return enrollments.findHistory(classId).stream().map(EnrollmentMapper::toResponse).toList();
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public EnrollmentResponse enroll(CurrentUser actor, Long classId, EnrollRequest request) {
        SchoolClass schoolClass = guard.lockOpenClass(classId);
        requireActive(schoolClass);
        Student student = students.findById(request.studentId())
                .orElseThrow(() -> new ResourceNotFoundException("Student", request.studentId()));
        if (student.getUser().getStatus() != ActiveStatus.ACTIVE) {
            throw new BusinessRuleException("This student account is deactivated");
        }
        AcademicYear year = schoolClass.getAcademicYear();
        enrollments.findByStudentIdAndAcademicYearIdAndStatus(student.getId(), year.getId(),
                EnrollmentStatus.ACTIVE).ifPresent(current -> {
            throw new DuplicateResourceException("The student is already in class "
                    + current.getSchoolClass().getName() + " this year");
        });
        LocalDate date = request.enrolledOn() != null
                ? request.enrolledOn()
                : clamp(LocalDate.now(clock), year.getStartDate(), year.getEndDate());
        if (date.isBefore(year.getStartDate()) || date.isAfter(year.getEndDate())) {
            throw new BusinessRuleException("The enrollment date must be inside the academic year");
        }
        ClassEnrollment enrollment = open(student, schoolClass, date);
        audit.record(actor, "ENROLL", "Enrollment", enrollment.getId(),
                Map.of("studentId", student.getId(), "classId", classId));
        return EnrollmentMapper.toResponse(enrollment);
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public EnrollmentResponse end(CurrentUser actor, Long enrollmentId, EnrollmentChangeRequest request) {
        Long classId = enrollments.findClassId(enrollmentId)
                .orElseThrow(() -> new ResourceNotFoundException("Enrollment", enrollmentId));
        SchoolClass from = guard.lockOpenClass(classId);
        ClassEnrollment enrollment = enrollments.findById(enrollmentId)
                .orElseThrow(() -> new ResourceNotFoundException("Enrollment", enrollmentId));
        if (enrollment.getStatus() != EnrollmentStatus.ACTIVE) {
            throw new BusinessRuleException("This enrollment has already ended");
        }
        if (request.status() != EnrollmentStatus.TRANSFERRED && request.status() != EnrollmentStatus.WITHDRAWN) {
            throw new BusinessRuleException("An enrollment can be transferred or withdrawn");
        }
        SchoolClass target = request.status() == EnrollmentStatus.TRANSFERRED
                ? target(from, request.targetClassId())
                : null;

        AcademicYear year = from.getAcademicYear();
        // Not in the future, and never past the end of the academic year.
        LocalDate latest = clamp(LocalDate.now(clock), enrollment.getEnrolledOn(),
                max(year.getEndDate(), enrollment.getEnrolledOn()));
        LocalDate date = request.date() != null ? request.date() : latest;
        if (date.isBefore(enrollment.getEnrolledOn()) || date.isAfter(latest)) {
            throw new BusinessRuleException(
                    "The date must be between the enrollment date and today, inside the academic year");
        }

        enrollment.setStatus(request.status());
        enrollment.setLeftOn(date);
        // Write the closed row before the new one: only one ACTIVE row per year is allowed.
        enrollments.flush();
        if (target != null) {
            open(enrollment.getStudent(), target, date);
        }
        audit.record(actor, "ENROLLMENT_END", "Enrollment", enrollmentId,
                Map.of("status", request.status(), "targetClassId", target == null ? "none" : target.getId()));
        return EnrollmentMapper.toResponse(enrollment);
    }

    private SchoolClass target(SchoolClass from, Long targetClassId) {
        if (targetClassId == null) {
            throw new BusinessRuleException("Choose the class to move the student to");
        }
        SchoolClass target = classes.findById(targetClassId)
                .orElseThrow(() -> new ResourceNotFoundException("Class", targetClassId));
        if (target.getId().equals(from.getId())
                || !target.getAcademicYear().getId().equals(from.getAcademicYear().getId())) {
            throw new BusinessRuleException("Choose another class of the same academic year");
        }
        requireActive(target);
        return target;
    }

    private ClassEnrollment open(Student student, SchoolClass schoolClass, LocalDate date) {
        ClassEnrollment enrollment = new ClassEnrollment();
        enrollment.setStudent(student);
        enrollment.setSchoolClass(schoolClass);
        enrollment.setAcademicYear(schoolClass.getAcademicYear());
        enrollment.setEnrolledOn(date);
        return enrollments.save(enrollment);
    }

    private static void requireActive(SchoolClass schoolClass) {
        if (schoolClass.getStatus() != ActiveStatus.ACTIVE) {
            throw new BusinessRuleException("The class " + schoolClass.getName() + " is deactivated");
        }
    }

    private static LocalDate clamp(LocalDate date, LocalDate from, LocalDate to) {
        return date.isBefore(from) ? from : date.isAfter(to) ? to : date;
    }

    private static LocalDate max(LocalDate a, LocalDate b) {
        return a.isAfter(b) ? a : b;
    }
}
