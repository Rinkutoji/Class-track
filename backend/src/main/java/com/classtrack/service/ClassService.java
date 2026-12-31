package com.classtrack.service;

import com.classtrack.dto.request.ClassRequest;
import com.classtrack.dto.request.ClassUpdateRequest;
import com.classtrack.dto.response.ClassResponse;
import com.classtrack.entity.AcademicYear;
import com.classtrack.entity.ClassTeacher;
import com.classtrack.entity.SchoolClass;
import com.classtrack.entity.Teacher;
import com.classtrack.entity.enums.ActiveStatus;
import com.classtrack.entity.enums.ClassTeacherRole;
import com.classtrack.entity.enums.EnrollmentStatus;
import com.classtrack.exception.BusinessRuleException;
import com.classtrack.exception.DuplicateResourceException;
import com.classtrack.exception.ResourceNotFoundException;
import com.classtrack.mapper.ClassMapper;
import com.classtrack.repository.ClassEnrollmentRepository;
import com.classtrack.repository.ClassTeacherRepository;
import com.classtrack.repository.SchoolClassRepository;
import com.classtrack.repository.TeacherRepository;
import com.classtrack.security.AccessPolicy;
import com.classtrack.security.CurrentUser;
import com.classtrack.util.Text;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
@Transactional(readOnly = true)
public class ClassService {

    private final SchoolClassRepository classes;
    private final ClassTeacherRepository classTeachers;
    private final ClassEnrollmentRepository enrollments;
    private final TeacherRepository teachers;
    private final AccessPolicy access;
    private final YearGuard guard;
    private final AuditService audit;

    public ClassService(SchoolClassRepository classes, ClassTeacherRepository classTeachers,
                        ClassEnrollmentRepository enrollments, TeacherRepository teachers,
                        AccessPolicy access, YearGuard guard, AuditService audit) {
        this.classes = classes;
        this.classTeachers = classTeachers;
        this.enrollments = enrollments;
        this.teachers = teachers;
        this.access = access;
        this.guard = guard;
        this.audit = audit;
    }

    public ClassResponse get(CurrentUser user, Long classId) {
        access.requireClassAccess(user, classId);
        return responses(List.of(find(classId))).getFirst();
    }

    @PreAuthorize("hasRole('ADMIN')")
    public List<ClassResponse> list(Long academicYearId) {
        return responses(classes.findByAcademicYearIdOrderByName(academicYearId));
    }

    @PreAuthorize("hasRole('ADMIN')")
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public ClassResponse create(CurrentUser actor, ClassRequest request) {
        AcademicYear year = guard.lockOpen(request.academicYearId());
        String name = request.name().strip();
        requireFreeName(year.getId(), name);
        SchoolClass schoolClass = new SchoolClass();
        schoolClass.setAcademicYear(year);
        schoolClass.setName(name);
        schoolClass.setGradeLevel(Text.blankToNull(request.gradeLevel()));
        if (request.scoreListVisibility() != null) {
            schoolClass.setScoreListVisibility(request.scoreListVisibility());
        }
        classes.save(schoolClass);
        audit.record(actor, "CLASS_CREATE", "Class", schoolClass.getId(), Map.of("name", name));
        return ClassMapper.toResponse(schoolClass, null, 0);
    }

    @PreAuthorize("hasRole('ADMIN')")
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public ClassResponse update(CurrentUser actor, Long classId, ClassUpdateRequest request) {
        SchoolClass schoolClass = guard.lockOpenClass(classId);
        String name = request.name().strip();
        if (!name.equalsIgnoreCase(schoolClass.getName())) {
            requireFreeName(schoolClass.getAcademicYear().getId(), name);
        }
        if (request.status() == ActiveStatus.INACTIVE
                && !enrollments.findBySchoolClassIdAndStatus(classId, EnrollmentStatus.ACTIVE).isEmpty()) {
            throw new BusinessRuleException("Move or withdraw the students before deactivating the class");
        }
        schoolClass.setName(name);
        schoolClass.setGradeLevel(Text.blankToNull(request.gradeLevel()));
        schoolClass.setScoreListVisibility(request.scoreListVisibility());
        schoolClass.setStatus(request.status());
        audit.record(actor, "CLASS_UPDATE", "Class", classId,
                Map.of("name", name, "status", request.status(), "scoreList", request.scoreListVisibility()));
        return responses(List.of(schoolClass)).getFirst();
    }

    @PreAuthorize("hasRole('ADMIN')")
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public ClassResponse setHomeroom(CurrentUser actor, Long classId, Long teacherId) {
        SchoolClass schoolClass = guard.lockOpenClass(classId);
        Teacher teacher = null;
        if (teacherId != null) {
            teacher = teachers.findById(teacherId)
                    .orElseThrow(() -> new ResourceNotFoundException("Teacher", teacherId));
            if (teacher.getUser().getStatus() != ActiveStatus.ACTIVE) {
                throw new BusinessRuleException("This teacher account is deactivated");
            }
        }

        // Remove the old link first: only one homeroom teacher per class is allowed.
        classTeachers.findBySchoolClassIdAndRole(classId, ClassTeacherRole.HOMEROOM)
                .ifPresent(classTeachers::delete);
        classTeachers.flush();

        if (teacher != null) {
            ClassTeacher link = classTeachers.findBySchoolClassIdAndTeacherId(classId, teacherId)
                    .orElseGet(ClassTeacher::new);
            link.setSchoolClass(schoolClass);
            link.setTeacher(teacher);
            link.setRole(ClassTeacherRole.HOMEROOM);
            classTeachers.save(link);
        }
        audit.record(actor, "CLASS_HOMEROOM", "Class", classId,
                Map.of("teacherId", teacherId == null ? "none" : teacherId));
        return responses(List.of(schoolClass)).getFirst();
    }

    private SchoolClass find(Long classId) {
        return classes.findById(classId).orElseThrow(() -> new ResourceNotFoundException("Class", classId));
    }

    private void requireFreeName(Long yearId, String name) {
        if (classes.existsByAcademicYearIdAndName(yearId, name)) {
            throw new DuplicateResourceException("This year already has a class named " + name);
        }
    }

    private List<ClassResponse> responses(List<SchoolClass> found) {
        List<Long> ids = found.stream().map(SchoolClass::getId).toList();
        Map<Long, Teacher> homerooms = new HashMap<>();
        classTeachers.findHomerooms(ids)
                .forEach(link -> homerooms.put(link.getSchoolClass().getId(), link.getTeacher()));
        Map<Long, Long> counts = new HashMap<>();
        enrollments.countActive(ids).forEach(row -> counts.put(row.getClassId(), row.getTotal()));
        return found.stream()
                .map(c -> ClassMapper.toResponse(c, homerooms.get(c.getId()), counts.getOrDefault(c.getId(), 0L)))
                .toList();
    }
}
