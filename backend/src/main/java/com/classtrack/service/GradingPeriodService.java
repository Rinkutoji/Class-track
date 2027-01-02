package com.classtrack.service;

import com.classtrack.dto.response.GradingPeriodResponse;
import com.classtrack.entity.AcademicYear;
import com.classtrack.entity.GradingPeriod;
import com.classtrack.entity.enums.PeriodType;
import com.classtrack.exception.BusinessRuleException;
import com.classtrack.exception.DuplicateResourceException;
import com.classtrack.repository.AssessmentRepository;
import com.classtrack.repository.GradingPeriodRepository;
import com.classtrack.security.CurrentUser;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.TextStyle;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/** A year is divided into two semesters, and each semester into its months. */
@Service
@Transactional(readOnly = true)
public class GradingPeriodService {

    private final GradingPeriodRepository periods;
    private final AssessmentRepository assessments;
    private final YearGuard guard;
    private final AuditService audit;

    public GradingPeriodService(GradingPeriodRepository periods, AssessmentRepository assessments,
                                YearGuard guard, AuditService audit) {
        this.periods = periods;
        this.assessments = assessments;
        this.guard = guard;
        this.audit = audit;
    }

    @PreAuthorize("hasAnyRole('ADMIN', 'TEACHER')")
    public List<GradingPeriodResponse> list(Long academicYearId) {
        return periods.findByAcademicYearIdOrderByStartDate(academicYearId).stream()
                // Annual, then the semester, then its first month when they start on the same day.
                .sorted(Comparator.comparing(GradingPeriod::getStartDate)
                        .thenComparing(GradingPeriod::getPeriodType, Comparator.reverseOrder()))
                .map(GradingPeriodService::toResponse)
                .toList();
    }

    @PreAuthorize("hasRole('ADMIN')")
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public List<GradingPeriodResponse> setUp(CurrentUser actor, Long yearId, LocalDate secondSemesterStart) {
        AcademicYear year = guard.lockOpen(yearId);
        if (periods.existsByAcademicYearId(yearId)) {
            throw new DuplicateResourceException("Grading periods are already set up for this year");
        }
        if (secondSemesterStart.getDayOfMonth() != 1
                || !secondSemesterStart.isAfter(year.getStartDate())
                || secondSemesterStart.isAfter(year.getEndDate())) {
            throw new BusinessRuleException("Semester 2 must start on the first day of a month inside the year");
        }

        GradingPeriod annual = save(year, null, PeriodType.ANNUAL, "ANNUAL", "Annual",
                year.getStartDate(), year.getEndDate());
        semester(year, annual, 1, year.getStartDate(), secondSemesterStart.minusDays(1));
        semester(year, annual, 2, secondSemesterStart, year.getEndDate());

        audit.record(actor, "GRADING_PERIODS_CREATE", "AcademicYear", yearId,
                Map.of("secondSemesterStart", secondSemesterStart.toString()));
        return list(yearId);
    }

    /** Only while nothing has been graded, so no score ever loses its period. */
    @PreAuthorize("hasRole('ADMIN')")
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public void remove(CurrentUser actor, Long yearId) {
        guard.lockOpen(yearId);
        if (assessments.existsByGradingPeriodAcademicYearId(yearId)) {
            throw new BusinessRuleException("Assessments already use these grading periods");
        }
        List<GradingPeriod> all = periods.findByAcademicYearIdOrderByStartDate(yearId);
        // Children first: MONTH, then SEMESTER, then ANNUAL.
        for (PeriodType type : PeriodType.values()) {
            periods.deleteAll(all.stream().filter(p -> p.getPeriodType() == type).toList());
            periods.flush();
        }
        audit.record(actor, "GRADING_PERIODS_REMOVE", "AcademicYear", yearId, Map.of("count", all.size()));
    }

    private void semester(AcademicYear year, GradingPeriod annual, int number, LocalDate start, LocalDate end) {
        GradingPeriod semester = save(year, annual, PeriodType.SEMESTER, "S" + number, "Semester " + number,
                start, end);
        for (YearMonth month = YearMonth.from(start); !month.isAfter(YearMonth.from(end)); month = month.plusMonths(1)) {
            LocalDate first = month.atDay(1).isBefore(start) ? start : month.atDay(1);
            LocalDate last = month.atEndOfMonth().isAfter(end) ? end : month.atEndOfMonth();
            String name = month.getMonth().getDisplayName(TextStyle.FULL, Locale.ENGLISH) + " " + month.getYear();
            save(year, semester, PeriodType.MONTH, "M-" + month, name, first, last);
        }
    }

    private GradingPeriod save(AcademicYear year, GradingPeriod parent, PeriodType type, String code,
                               String name, LocalDate start, LocalDate end) {
        GradingPeriod period = new GradingPeriod();
        period.setAcademicYear(year);
        period.setParent(parent);
        period.setPeriodType(type);
        period.setCode(code);
        period.setName(name);
        period.setStartDate(start);
        period.setEndDate(end);
        return periods.save(period);
    }

    private static GradingPeriodResponse toResponse(GradingPeriod period) {
        return new GradingPeriodResponse(period.getId(),
                period.getParent() == null ? null : period.getParent().getId(), period.getPeriodType(),
                period.getCode(), period.getName(), period.getStartDate(), period.getEndDate());
    }
}
