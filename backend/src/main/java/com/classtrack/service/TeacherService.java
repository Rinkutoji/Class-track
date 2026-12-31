package com.classtrack.service;

import com.classtrack.dto.request.TeacherCreateRequest;
import com.classtrack.dto.request.TeacherUpdateRequest;
import com.classtrack.dto.response.TeacherResponse;
import com.classtrack.entity.Teacher;
import com.classtrack.entity.enums.ActiveStatus;
import com.classtrack.entity.enums.Role;
import com.classtrack.exception.DuplicateResourceException;
import com.classtrack.exception.ResourceNotFoundException;
import com.classtrack.mapper.TeacherMapper;
import com.classtrack.repository.TeacherRepository;
import com.classtrack.security.CurrentUser;
import com.classtrack.util.Text;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Map;

@Service
@PreAuthorize("hasRole('ADMIN')")
@Transactional(readOnly = true)
public class TeacherService {

    private final TeacherRepository teachers;
    private final AccountService accounts;
    private final AuditService audit;

    public TeacherService(TeacherRepository teachers, AccountService accounts, AuditService audit) {
        this.teachers = teachers;
        this.accounts = accounts;
        this.audit = audit;
    }

    public Page<TeacherResponse> search(String term, ActiveStatus status, Pageable pageable) {
        return teachers.search(term.strip(), status, pageable).map(TeacherMapper::toResponse);
    }

    public TeacherResponse get(Long id) {
        return TeacherMapper.toResponse(find(id));
    }

    @Transactional
    public TeacherResponse create(CurrentUser actor, TeacherCreateRequest request) {
        String code = request.teacherCode().strip();
        requireFreeCode(code);
        Teacher teacher = new Teacher();
        teacher.setUser(accounts.create(Role.TEACHER, request.username(), request.password(),
                request.fullName(), request.email(), request.phone()));
        teacher.setTeacherCode(code);
        teacher.setSpecialization(Text.blankToNull(request.specialization()));
        teachers.save(teacher);
        audit.record(actor, "TEACHER_CREATE", "Teacher", teacher.getId(), Map.of("teacherCode", code));
        return TeacherMapper.toResponse(teacher);
    }

    @Transactional
    public TeacherResponse update(CurrentUser actor, Long id, TeacherUpdateRequest request) {
        Teacher teacher = find(id);
        String code = request.teacherCode().strip();
        if (!code.equalsIgnoreCase(teacher.getTeacherCode())) {
            requireFreeCode(code);
        }
        accounts.applyContact(teacher.getUser(), request.fullName(), request.email(), request.phone());
        teacher.setTeacherCode(code);
        teacher.setSpecialization(Text.blankToNull(request.specialization()));
        audit.record(actor, "TEACHER_UPDATE", "Teacher", id, Map.of("teacherCode", code));
        return TeacherMapper.toResponse(teacher);
    }

    private Teacher find(Long id) {
        return teachers.findById(id).orElseThrow(() -> new ResourceNotFoundException("Teacher", id));
    }

    private void requireFreeCode(String code) {
        if (teachers.existsByTeacherCode(code)) {
            throw new DuplicateResourceException("The teacher code " + code + " is already used");
        }
    }
}
