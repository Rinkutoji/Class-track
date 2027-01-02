package com.classtrack.service;

import com.classtrack.dto.request.ClassSubjectRequest;
import com.classtrack.dto.request.ClassSubjectUpdateRequest;
import com.classtrack.dto.response.ClassSubjectResponse;
import com.classtrack.dto.response.TeacherOption;
import com.classtrack.dto.response.TeachingResponse;
import com.classtrack.entity.AcademicYear;
import com.classtrack.entity.ClassSubject;
import com.classtrack.entity.SchoolClass;
import com.classtrack.entity.Subject;
import com.classtrack.entity.Teacher;
import com.classtrack.entity.TeacherSubjectAssignment;
import com.classtrack.entity.enums.AcademicYearStatus;
import com.classtrack.entity.enums.ActiveStatus;
import com.classtrack.entity.enums.ClassTeacherRole;
import com.classtrack.exception.BusinessRuleException;
import com.classtrack.exception.DuplicateResourceException;
import com.classtrack.exception.ResourceNotFoundException;
import com.classtrack.repository.ClassSubjectRepository;
import com.classtrack.repository.ClassTeacherRepository;
import com.classtrack.repository.SubjectRepository;
import com.classtrack.repository.TeacherRepository;
import com.classtrack.repository.TeacherSubjectAssignmentRepository;
import com.classtrack.security.AccessPolicy;
import com.classtrack.security.CurrentUser;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDate;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/** Which subjects a class studies, and who teaches each one. */
@Service
@Transactional(readOnly = true)
@PreAuthorize("hasAnyRole('ADMIN', 'TEACHER')")
public class ClassSubjectService {

    private static final Comparator<ClassSubject> BY_NEWEST_YEAR_THEN_NAME = Comparator
            .comparing((ClassSubject c) -> c.getSchoolClass().getAcademicYear().getStartDate()).reversed()
            .thenComparing(c -> c.getSchoolClass().getName())
            .thenComparing(c -> c.getSubject().getName());

    private final ClassSubjectRepository classSubjects;
    private final TeacherSubjectAssignmentRepository assignments;
    private final ClassTeacherRepository classTeachers;
    private final SubjectRepository subjects;
    private final TeacherRepository teachers;
    private final AccessPolicy access;
    private final YearGuard guard;
    private final AuditService audit;
    private final Clock clock;

    public ClassSubjectService(ClassSubjectRepository classSubjects, TeacherSubjectAssignmentRepository assignments,
                               ClassTeacherRepository classTeachers, SubjectRepository subjects,
                               TeacherRepository teachers, AccessPolicy access, YearGuard guard,
                               AuditService audit, Clock clock) {
        this.classSubjects = classSubjects;
        this.assignments = assignments;
        this.classTeachers = classTeachers;
        this.subjects = subjects;
        this.teachers = teachers;
        this.access = access;
        this.guard = guard;
        this.audit = audit;
        this.clock = clock;
    }

    public List<ClassSubjectResponse> list(CurrentUser user, Long classId) {
        access.requireClassAccess(user, classId);
        return responses(user, classSubjects.findBySchoolClassId(classId));
    }

    public ClassSubjectResponse get(CurrentUser user, Long id) {
        ClassSubject classSubject = find(id);
        access.requireClassAccess(user, classSubject.getSchoolClass().getId());
        return responses(user, List.of(classSubject)).getFirst();
    }

    @PreAuthorize("hasRole('TEACHER')")
    public TeachingResponse teaching(CurrentUser user) {
        Teacher teacher = teachers.findByUserId(user.id())
                .orElseThrow(() -> new ResourceNotFoundException("Teacher", user.id()));
        List<TeachingResponse.Homeroom> homerooms = classTeachers
                .findByTeacherIdAndRole(teacher.getId(), ClassTeacherRole.HOMEROOM).stream()
                .map(link -> link.getSchoolClass())
                .sorted(Comparator.comparing((SchoolClass c) -> c.getAcademicYear().getStartDate()).reversed()
                        .thenComparing(SchoolClass::getName))
                .map(c -> new TeachingResponse.Homeroom(c.getId(), c.getName(), c.getAcademicYear().getName(),
                        closed(c.getAcademicYear())))
                .toList();
        List<ClassSubject> taught = assignments.findByTeacherIdAndEndedOnIsNull(teacher.getId()).stream()
                .map(TeacherSubjectAssignment::getClassSubject)
                .toList();
        return new TeachingResponse(homerooms, responses(user, taught));
    }

    public List<TeacherOption> teacherOptions() {
        return teachers.findActive().stream().map(ClassSubjectService::option).toList();
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public ClassSubjectResponse add(CurrentUser actor, ClassSubjectRequest request) {
        requireManager(actor, request.classId());
        SchoolClass schoolClass = guard.lockOpenClass(request.classId());
        if (schoolClass.getStatus() != ActiveStatus.ACTIVE) {
            throw new BusinessRuleException("The class is deactivated");
        }
        Subject subject = subjects.findById(request.subjectId())
                .orElseThrow(() -> new ResourceNotFoundException("Subject", request.subjectId()));
        if (subject.getStatus() != ActiveStatus.ACTIVE) {
            throw new BusinessRuleException("The subject " + subject.getName() + " is deactivated");
        }
        if (classSubjects.existsBySchoolClassIdAndSubjectId(request.classId(), request.subjectId())) {
            throw new DuplicateResourceException("This class already has " + subject.getName());
        }
        ClassSubject classSubject = new ClassSubject();
        classSubject.setSchoolClass(schoolClass);
        classSubject.setSubject(subject);
        classSubject.setCoefficient(request.coefficient());
        classSubjects.save(classSubject);
        audit.record(actor, "CLASS_SUBJECT_ADD", "ClassSubject", classSubject.getId(),
                Map.of("classId", request.classId(), "subjectId", request.subjectId()));
        return responses(actor, List.of(classSubject)).getFirst();
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public ClassSubjectResponse update(CurrentUser actor, Long id, ClassSubjectUpdateRequest request) {
        ClassSubject classSubject = openForManager(actor, id);
        classSubject.setCoefficient(request.coefficient());
        classSubject.setStatus(request.status());
        audit.record(actor, "CLASS_SUBJECT_UPDATE", "ClassSubject", id,
                Map.of("coefficient", request.coefficient(), "status", request.status()));
        return responses(actor, List.of(classSubject)).getFirst();
    }

    /** Ended assignments are kept with their end date, so past responsibility stays on record. */
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public ClassSubjectResponse setTeachers(CurrentUser actor, Long id, Set<Long> teacherIds) {
        ClassSubject classSubject = openForManager(actor, id);
        LocalDate today = LocalDate.now(clock);
        Set<Long> missing = new HashSet<>(teacherIds);
        for (TeacherSubjectAssignment assignment : assignments.findByClassSubjectId(id)) {
            boolean wanted = missing.remove(assignment.getTeacher().getId());
            if (wanted && assignment.getEndedOn() != null) {
                requireActive(assignment.getTeacher());
                assignment.setAssignedOn(today);
                assignment.setEndedOn(null);
            } else if (!wanted && assignment.getEndedOn() == null) {
                assignment.setEndedOn(today);
            }
        }
        for (Long teacherId : missing) {
            Teacher teacher = teachers.findById(teacherId)
                    .orElseThrow(() -> new ResourceNotFoundException("Teacher", teacherId));
            requireActive(teacher);
            TeacherSubjectAssignment assignment = new TeacherSubjectAssignment();
            assignment.setClassSubject(classSubject);
            assignment.setTeacher(teacher);
            assignment.setAssignedOn(today);
            assignments.save(assignment);
        }
        assignments.flush();
        audit.record(actor, "CLASS_SUBJECT_TEACHERS", "ClassSubject", id, Map.of("teacherIds", teacherIds));
        return responses(actor, List.of(classSubject)).getFirst();
    }

    /** 404 for a class the user cannot see, 403 for one they can see but do not manage. */
    private void requireManager(CurrentUser user, Long classId) {
        access.requireClassAccess(user, classId);
        access.requireHomeroom(user, classId);
    }

    private ClassSubject openForManager(CurrentUser actor, Long id) {
        ClassSubjectRepository.Location location = classSubjects.locate(id)
                .orElseThrow(() -> new ResourceNotFoundException("Class subject", id));
        requireManager(actor, location.getClassId());
        guard.lockOpen(location.getYearId());
        return find(id);
    }

    private ClassSubject find(Long id) {
        return classSubjects.findById(id).orElseThrow(() -> new ResourceNotFoundException("Class subject", id));
    }

    private static void requireActive(Teacher teacher) {
        if (teacher.getUser().getStatus() != ActiveStatus.ACTIVE) {
            throw new BusinessRuleException("This teacher account is deactivated");
        }
    }

    private static boolean closed(AcademicYear year) {
        return year.getStatus() == AcademicYearStatus.CLOSED;
    }

    private static TeacherOption option(Teacher teacher) {
        return new TeacherOption(teacher.getId(), teacher.getTeacherCode(), teacher.getUser().getFullName());
    }

    private List<ClassSubjectResponse> responses(CurrentUser user, List<ClassSubject> found) {
        Map<Long, List<TeacherOption>> teaching = assignments
                .findByClassSubjectIdInAndEndedOnIsNull(found.stream().map(ClassSubject::getId).toList())
                .stream()
                .collect(Collectors.groupingBy(a -> a.getClassSubject().getId(),
                        Collectors.mapping(a -> option(a.getTeacher()), Collectors.toList())));
        Map<Long, Boolean> manages = new HashMap<>();
        return found.stream()
                .sorted(BY_NEWEST_YEAR_THEN_NAME)
                .map(c -> {
                    SchoolClass schoolClass = c.getSchoolClass();
                    AcademicYear year = schoolClass.getAcademicYear();
                    Subject subject = c.getSubject();
                    return new ClassSubjectResponse(c.getId(), schoolClass.getId(), schoolClass.getName(),
                            year.getId(), year.getName(), closed(year), subject.getId(), subject.getCode(),
                            subject.getName(), subject.getStatus(), subject.getDefaultMaxScore(),
                            c.getCoefficient(), c.getStatus(), teaching.getOrDefault(c.getId(), List.of()),
                            manages.computeIfAbsent(schoolClass.getId(), id -> access.isHomeroom(user, id)),
                            access.canGrade(user, c.getId()));
                })
                .toList();
    }
}
