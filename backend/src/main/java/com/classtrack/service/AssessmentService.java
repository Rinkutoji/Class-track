package com.classtrack.service;

import com.classtrack.dto.request.AssessmentRequest;
import com.classtrack.dto.request.AssessmentUpdateRequest;
import com.classtrack.dto.response.AssessmentResponse;
import com.classtrack.entity.Assessment;
import com.classtrack.entity.ClassSubject;
import com.classtrack.entity.GradingPeriod;
import com.classtrack.entity.enums.ActiveStatus;
import com.classtrack.entity.enums.AssessmentType;
import com.classtrack.entity.enums.PeriodType;
import com.classtrack.exception.BusinessRuleException;
import com.classtrack.exception.ResourceNotFoundException;
import com.classtrack.repository.AssessmentRepository;
import com.classtrack.repository.ClassSubjectRepository;
import com.classtrack.repository.GradingPeriodRepository;
import com.classtrack.repository.ScoreRepository;
import com.classtrack.repository.UserRepository;
import com.classtrack.security.AccessPolicy;
import com.classtrack.security.CurrentUser;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

@Service
@Transactional(readOnly = true)
@PreAuthorize("hasAnyRole('ADMIN', 'TEACHER')")
public class AssessmentService {

    private final AssessmentRepository assessments;
    private final ClassSubjectRepository classSubjects;
    private final GradingPeriodRepository periods;
    private final ScoreRepository scores;
    private final UserRepository users;
    private final AccessPolicy access;
    private final YearGuard guard;
    private final AuditService audit;

    public AssessmentService(AssessmentRepository assessments, ClassSubjectRepository classSubjects,
                             GradingPeriodRepository periods, ScoreRepository scores, UserRepository users,
                             AccessPolicy access, YearGuard guard, AuditService audit) {
        this.assessments = assessments;
        this.classSubjects = classSubjects;
        this.periods = periods;
        this.scores = scores;
        this.users = users;
        this.access = access;
        this.guard = guard;
        this.audit = audit;
    }

    public List<AssessmentResponse> list(CurrentUser user, Long classSubjectId) {
        ClassSubjectRepository.Location location = locate(classSubjectId);
        access.requireSubjectView(user, location.getClassId(), classSubjectId);
        return assessments.findByClassSubjectIdOrderByAssessmentDateAscIdAsc(classSubjectId).stream()
                .map(a -> toResponse(a, scores.countByAssessmentId(a.getId())))
                .toList();
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public AssessmentResponse create(CurrentUser actor, AssessmentRequest request) {
        ClassSubjectRepository.Location location = locate(request.classSubjectId());
        requireGrader(actor, location.getClassId(), request.classSubjectId());
        guard.lockOpen(location.getYearId());

        ClassSubject classSubject = classSubjects.findById(request.classSubjectId()).orElseThrow();
        if (classSubject.getStatus() != ActiveStatus.ACTIVE
                || classSubject.getSubject().getStatus() != ActiveStatus.ACTIVE
                || classSubject.getSchoolClass().getStatus() != ActiveStatus.ACTIVE) {
            throw new BusinessRuleException("This subject or class is deactivated and accepts no new assessments");
        }
        GradingPeriod period = periods.findById(request.gradingPeriodId())
                .filter(p -> p.getAcademicYear().getId().equals(location.getYearId()))
                .orElseThrow(() -> new ResourceNotFoundException("Grading period", request.gradingPeriodId()));
        requireFittingType(request.assessmentType(), period);
        requireInside(period, request.assessmentDate());

        Assessment assessment = new Assessment();
        assessment.setClassSubject(classSubject);
        assessment.setGradingPeriod(period);
        assessment.setAssessmentType(request.assessmentType());
        assessment.setTitle(request.title().strip());
        assessment.setMaxScore(request.maxScore());
        assessment.setAssessmentDate(request.assessmentDate());
        assessment.setCreatedBy(users.getReferenceById(actor.id()));
        assessments.save(assessment);
        audit.record(actor, "ASSESSMENT_CREATE", "Assessment", assessment.getId(),
                Map.of("classSubjectId", request.classSubjectId(), "title", assessment.getTitle()));
        return toResponse(assessment, 0);
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public AssessmentResponse update(CurrentUser actor, Long id, AssessmentUpdateRequest request) {
        Assessment assessment = openForGrader(actor, id);
        requireInside(assessment.getGradingPeriod(), request.assessmentDate());
        scores.highestScore(id)
                .filter(highest -> highest.compareTo(request.maxScore()) > 0)
                .ifPresent(highest -> {
                    throw new BusinessRuleException(
                            "A student already has " + highest.toPlainString() + ", above the new maximum");
                });
        assessment.setTitle(request.title().strip());
        assessment.setMaxScore(request.maxScore());
        assessment.setAssessmentDate(request.assessmentDate());
        audit.record(actor, "ASSESSMENT_UPDATE", "Assessment", id,
                Map.of("title", assessment.getTitle(), "maxScore", request.maxScore()));
        return toResponse(assessment, scores.countByAssessmentId(id));
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public void delete(CurrentUser actor, Long id) {
        Assessment assessment = openForGrader(actor, id);
        if (scores.existsByAssessmentId(id)) {
            throw new BusinessRuleException("This assessment has scores, so it cannot be deleted");
        }
        assessments.delete(assessment);
        audit.record(actor, "ASSESSMENT_DELETE", "Assessment", id, Map.of("title", assessment.getTitle()));
    }

    private ClassSubjectRepository.Location locate(Long classSubjectId) {
        return classSubjects.locate(classSubjectId)
                .orElseThrow(() -> new ResourceNotFoundException("Class subject", classSubjectId));
    }

    private void requireGrader(CurrentUser user, Long classId, Long classSubjectId) {
        access.requireSubjectView(user, classId, classSubjectId);
        access.requireSubjectTeacher(user, classSubjectId);
    }

    private Assessment openForGrader(CurrentUser actor, Long id) {
        AssessmentRepository.Location location = assessments.locate(id)
                .orElseThrow(() -> new ResourceNotFoundException("Assessment", id));
        requireGrader(actor, location.getClassId(), location.getClassSubjectId());
        guard.lockOpen(location.getYearId());
        return assessments.findById(id).orElseThrow(() -> new ResourceNotFoundException("Assessment", id));
    }

    /** Monthly work belongs to a month and the semester exam to a semester, so nothing counts twice. */
    private static void requireFittingType(AssessmentType type, GradingPeriod period) {
        PeriodType wanted = type == AssessmentType.SEMESTER_EXAM ? PeriodType.SEMESTER : PeriodType.MONTH;
        if (period.getPeriodType() != wanted) {
            throw new BusinessRuleException(type == AssessmentType.SEMESTER_EXAM
                    ? "A semester exam belongs to a semester"
                    : "This type of assessment belongs to a month");
        }
    }

    private static void requireInside(GradingPeriod period, LocalDate date) {
        if (date.isBefore(period.getStartDate()) || date.isAfter(period.getEndDate())) {
            throw new BusinessRuleException("The date must be inside " + period.getName() + " ("
                    + period.getStartDate() + " to " + period.getEndDate() + ")");
        }
    }

    static AssessmentResponse toResponse(Assessment a, long scoreCount) {
        return new AssessmentResponse(a.getId(), a.getClassSubject().getId(), a.getGradingPeriod().getId(),
                a.getGradingPeriod().getName(), a.getAssessmentType(), a.getTitle(), a.getMaxScore(),
                a.getAssessmentDate(), scoreCount);
    }
}
