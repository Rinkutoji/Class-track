package com.classtrack.service;

import com.classtrack.dto.request.AcademicYearRequest;
import com.classtrack.dto.response.AcademicYearResponse;
import com.classtrack.entity.AcademicYear;
import com.classtrack.entity.enums.AcademicYearStatus;
import com.classtrack.exception.BusinessRuleException;
import com.classtrack.exception.DuplicateResourceException;
import com.classtrack.mapper.AcademicYearMapper;
import com.classtrack.repository.AcademicYearRepository;
import com.classtrack.repository.ClassEnrollmentRepository;
import com.classtrack.repository.GradingPeriodRepository;
import com.classtrack.security.CurrentUser;
import org.springframework.data.domain.Sort;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;

@Service
@Transactional(readOnly = true)
public class AcademicYearService {

    private final AcademicYearRepository years;
    private final ClassEnrollmentRepository enrollments;
    private final GradingPeriodRepository periods;
    private final YearGuard guard;
    private final AuditService audit;

    public AcademicYearService(AcademicYearRepository years, ClassEnrollmentRepository enrollments,
                               GradingPeriodRepository periods, YearGuard guard, AuditService audit) {
        this.years = years;
        this.enrollments = enrollments;
        this.periods = periods;
        this.guard = guard;
        this.audit = audit;
    }

    @PreAuthorize("hasAnyRole('ADMIN','TEACHER')")
    public List<AcademicYearResponse> list() {
        return years.findAll(Sort.by(Sort.Direction.DESC, "startDate")).stream()
                .map(AcademicYearMapper::toResponse)
                .toList();
    }

    @PreAuthorize("hasRole('ADMIN')")
    @Transactional
    public AcademicYearResponse create(CurrentUser actor, AcademicYearRequest request) {
        requireFreeName(request.name().trim());
        AcademicYear year = new AcademicYear();
        AcademicYearMapper.apply(request, year);
        years.save(year);
        audit.record(actor, "YEAR_CREATE", "AcademicYear", year.getId(), Map.of("name", year.getName()));
        return AcademicYearMapper.toResponse(year);
    }

    @PreAuthorize("hasRole('ADMIN')")
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public AcademicYearResponse update(CurrentUser actor, Long id, AcademicYearRequest request) {
        AcademicYear year = guard.lockOpen(id);
        if (!request.name().trim().equalsIgnoreCase(year.getName())) {
            requireFreeName(request.name().trim());
        }
        boolean datesChange = !request.startDate().equals(year.getStartDate())
                || !request.endDate().equals(year.getEndDate());
        if (datesChange && periods.existsByAcademicYearId(id)) {
            throw new BusinessRuleException("Remove the grading periods first, then set them up again");
        }
        if (enrollments.existsOutside(id, request.startDate(), request.endDate())) {
            throw new BusinessRuleException("Some enrollment dates would fall outside the new dates");
        }
        AcademicYearMapper.apply(request, year);
        audit.record(actor, "YEAR_UPDATE", "AcademicYear", id, Map.of("name", year.getName()));
        return AcademicYearMapper.toResponse(year);
    }

    /** PLANNED becomes ACTIVE, ACTIVE becomes CLOSED. A closed year can be reopened after a mistake. */
    @PreAuthorize("hasRole('ADMIN')")
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public AcademicYearResponse setStatus(CurrentUser actor, Long id, AcademicYearStatus status) {
        AcademicYear year = guard.lock(id);
        AcademicYearStatus current = year.getStatus();
        boolean allowed = switch (status) {
            case ACTIVE -> current != AcademicYearStatus.ACTIVE;
            case CLOSED -> current == AcademicYearStatus.ACTIVE;
            case PLANNED -> false;
        };
        if (!allowed) {
            throw new BusinessRuleException("A " + current + " year cannot become " + status);
        }
        if (status == AcademicYearStatus.ACTIVE) {
            years.findByStatus(AcademicYearStatus.ACTIVE).ifPresent(other -> {
                throw new DuplicateResourceException(other.getName() + " is still active. Close it first");
            });
        }
        year.setStatus(status);
        audit.record(actor, "YEAR_STATUS", "AcademicYear", id, Map.of("from", current, "to", status));
        return AcademicYearMapper.toResponse(year);
    }

    private void requireFreeName(String name) {
        if (years.existsByName(name)) {
            throw new DuplicateResourceException("The academic year " + name + " already exists");
        }
    }
}
