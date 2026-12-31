package com.classtrack.service;

import com.classtrack.dto.request.StudentCreateRequest;
import com.classtrack.dto.request.StudentUpdateRequest;
import com.classtrack.dto.response.StudentResponse;
import com.classtrack.entity.ClassEnrollment;
import com.classtrack.entity.Student;
import com.classtrack.entity.enums.ActiveStatus;
import com.classtrack.entity.enums.Role;
import com.classtrack.exception.ResourceNotFoundException;
import com.classtrack.mapper.StudentMapper;
import com.classtrack.repository.ClassEnrollmentRepository;
import com.classtrack.repository.StudentRepository;
import com.classtrack.security.AccessPolicy;
import com.classtrack.security.CurrentUser;
import com.classtrack.util.Text;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@Transactional(readOnly = true)
public class StudentService {

    private final StudentRepository students;
    private final ClassEnrollmentRepository enrollments;
    private final AccessPolicy access;
    private final AccountService accounts;
    private final AuditService audit;

    public StudentService(StudentRepository students, ClassEnrollmentRepository enrollments,
                          AccessPolicy access, AccountService accounts, AuditService audit) {
        this.students = students;
        this.enrollments = enrollments;
        this.access = access;
        this.accounts = accounts;
        this.audit = audit;
    }

    public StudentResponse get(CurrentUser user, Long studentId) {
        access.requireStudentAccess(user, studentId);
        return response(find(studentId));
    }

    /** notEnrolledInYear keeps only students who have no class in that academic year. */
    @PreAuthorize("hasRole('ADMIN')")
    public Page<StudentResponse> search(String term, ActiveStatus status, Long notEnrolledInYear,
                                        Pageable pageable) {
        Page<Student> page = students.search(term.strip(), status, notEnrolledInYear, pageable);
        Map<Long, List<String>> classes = activeClasses(page.map(Student::getId).getContent());
        return page.map(student ->
                StudentMapper.toResponse(student, classes.getOrDefault(student.getId(), List.of())));
    }

    @PreAuthorize("hasRole('ADMIN')")
    @Transactional
    public StudentResponse create(CurrentUser actor, StudentCreateRequest request) {
        Student student = new Student();
        // The account check covers the student code too, because the code is the username.
        student.setUser(accounts.create(Role.STUDENT, request.studentCode(), request.password(),
                request.fullName(), request.email(), request.phone()));
        student.setStudentCode(request.studentCode());
        student.setGender(request.gender());
        student.setDateOfBirth(request.dateOfBirth());
        student.setGuardianName(Text.blankToNull(request.guardianName()));
        student.setGuardianPhone(Text.blankToNull(request.guardianPhone()));
        student.setAddress(Text.blankToNull(request.address()));
        students.save(student);
        audit.record(actor, "STUDENT_CREATE", "Student", student.getId(),
                Map.of("studentCode", student.getStudentCode()));
        return StudentMapper.toResponse(student, List.of());
    }

    @PreAuthorize("hasRole('ADMIN')")
    @Transactional
    public StudentResponse update(CurrentUser actor, Long id, StudentUpdateRequest request) {
        Student student = find(id);
        accounts.applyContact(student.getUser(), request.fullName(), request.email(), request.phone());
        student.setGender(request.gender());
        student.setDateOfBirth(request.dateOfBirth());
        student.setGuardianName(Text.blankToNull(request.guardianName()));
        student.setGuardianPhone(Text.blankToNull(request.guardianPhone()));
        student.setAddress(Text.blankToNull(request.address()));
        audit.record(actor, "STUDENT_UPDATE", "Student", id, Map.of("studentCode", student.getStudentCode()));
        return response(student);
    }

    private Student find(Long id) {
        return students.findById(id).orElseThrow(() -> new ResourceNotFoundException("Student", id));
    }

    private StudentResponse response(Student student) {
        return StudentMapper.toResponse(student,
                activeClasses(List.of(student.getId())).getOrDefault(student.getId(), List.of()));
    }

    private Map<Long, List<String>> activeClasses(List<Long> studentIds) {
        return enrollments.findCurrent(studentIds).stream().collect(Collectors.groupingBy(
                (ClassEnrollment e) -> e.getStudent().getId(),
                Collectors.mapping(e -> e.getSchoolClass().getName() + " (" + e.getAcademicYear().getName() + ")",
                        Collectors.toList())));
    }
}
