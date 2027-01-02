package com.classtrack.service;

import com.classtrack.dto.request.SubjectRequest;
import com.classtrack.dto.response.SubjectResponse;
import com.classtrack.entity.Subject;
import com.classtrack.entity.enums.ActiveStatus;
import com.classtrack.exception.DuplicateResourceException;
import com.classtrack.exception.ResourceNotFoundException;
import com.classtrack.mapper.SubjectMapper;
import com.classtrack.repository.SubjectRepository;
import com.classtrack.repository.UserRepository;
import com.classtrack.security.CurrentUser;
import com.classtrack.util.Paging;
import com.classtrack.util.Text;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Map;

/**
 * One subject catalog for the school. Teachers manage it without an administrator.
 * There is no delete: a subject that is no longer taught is deactivated, so its scores stay.
 */
@Service
@Transactional(readOnly = true)
@PreAuthorize("hasAnyRole('ADMIN', 'TEACHER')")
public class SubjectService {

    private final SubjectRepository subjects;
    private final UserRepository users;
    private final AuditService audit;

    public SubjectService(SubjectRepository subjects, UserRepository users, AuditService audit) {
        this.subjects = subjects;
        this.users = users;
        this.audit = audit;
    }

    public Page<SubjectResponse> search(String q, ActiveStatus status, int page, int size) {
        Pageable clamped = Paging.of(page, size);
        Pageable sorted = PageRequest.of(clamped.getPageNumber(), clamped.getPageSize(), Sort.by("name", "id"));
        return subjects.search(Text.blankToNull(q), status, sorted).map(SubjectMapper::toResponse);
    }

    public SubjectResponse get(Long id) {
        return SubjectMapper.toResponse(find(id));
    }

    @Transactional
    public SubjectResponse create(CurrentUser actor, SubjectRequest request) {
        requireFreeCode(request.code().trim());
        Subject subject = new Subject();
        SubjectMapper.apply(request, subject);
        subject.setCreatedBy(users.getReferenceById(actor.id()));
        subjects.save(subject);
        audit.record(actor, "SUBJECT_CREATE", "Subject", subject.getId(), Map.of("code", subject.getCode()));
        return SubjectMapper.toResponse(subject);
    }

    @Transactional
    public SubjectResponse update(CurrentUser actor, Long id, SubjectRequest request) {
        Subject subject = find(id);
        String code = request.code().trim();
        if (!code.equalsIgnoreCase(subject.getCode())) {
            requireFreeCode(code);
        }
        SubjectMapper.apply(request, subject);
        audit.record(actor, "SUBJECT_UPDATE", "Subject", id,
                Map.of("code", subject.getCode(), "name", subject.getName()));
        return SubjectMapper.toResponse(subject);
    }

    @Transactional
    public SubjectResponse setStatus(CurrentUser actor, Long id, ActiveStatus status) {
        Subject subject = find(id);
        subject.setStatus(status);
        audit.record(actor, "SUBJECT_STATUS", "Subject", id, Map.of("status", status));
        return SubjectMapper.toResponse(subject);
    }

    private Subject find(Long id) {
        return subjects.findById(id).orElseThrow(() -> new ResourceNotFoundException("Subject", id));
    }

    private void requireFreeCode(String code) {
        if (subjects.existsByCodeIgnoreCase(code)) {
            throw new DuplicateResourceException("A subject with code " + code + " already exists");
        }
    }
}
