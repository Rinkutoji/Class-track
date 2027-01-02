package com.classtrack.service;

import com.classtrack.dto.request.ScoreSaveRequest;
import com.classtrack.dto.response.ScoreHistoryResponse;
import com.classtrack.dto.response.ScoreSheetResponse;
import com.classtrack.entity.Assessment;
import com.classtrack.entity.ClassEnrollment;
import com.classtrack.entity.Score;
import com.classtrack.entity.ScoreHistory;
import com.classtrack.entity.User;
import com.classtrack.entity.enums.AcademicYearStatus;
import com.classtrack.entity.enums.EnrollmentStatus;
import com.classtrack.entity.enums.ScoreStatus;
import com.classtrack.exception.BusinessRuleException;
import com.classtrack.exception.ResourceNotFoundException;
import com.classtrack.repository.AssessmentRepository;
import com.classtrack.repository.ClassEnrollmentRepository;
import com.classtrack.repository.ScoreHistoryRepository;
import com.classtrack.repository.ScoreRepository;
import com.classtrack.repository.UserRepository;
import com.classtrack.security.AccessPolicy;
import com.classtrack.security.CurrentUser;
import com.classtrack.util.Text;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Clock;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Scores of one assessment. A blank stays blank and is never read as zero.
 * Every new value and every change is written to the score history.
 */
@Service
@Transactional(readOnly = true)
@PreAuthorize("hasAnyRole('ADMIN', 'TEACHER')")
public class ScoreService {

    private final AssessmentRepository assessments;
    private final ScoreRepository scores;
    private final ScoreHistoryRepository histories;
    private final ClassEnrollmentRepository enrollments;
    private final UserRepository users;
    private final ClassSubjectService classSubjects;
    private final AccessPolicy access;
    private final YearGuard guard;
    private final Clock clock;

    public ScoreService(AssessmentRepository assessments, ScoreRepository scores, ScoreHistoryRepository histories,
                        ClassEnrollmentRepository enrollments, UserRepository users,
                        ClassSubjectService classSubjects, AccessPolicy access, YearGuard guard, Clock clock) {
        this.assessments = assessments;
        this.scores = scores;
        this.histories = histories;
        this.enrollments = enrollments;
        this.users = users;
        this.classSubjects = classSubjects;
        this.access = access;
        this.guard = guard;
        this.clock = clock;
    }

    public ScoreSheetResponse sheet(CurrentUser user, Long assessmentId) {
        AssessmentRepository.Location location = view(user, assessmentId);
        return sheet(user, find(assessmentId), location.getClassId());
    }

    public List<ScoreHistoryResponse> history(CurrentUser user, Long assessmentId) {
        view(user, assessmentId);
        return histories.findByScoreAssessmentIdOrderByChangedAtDescIdDesc(assessmentId).stream()
                .map(h -> new ScoreHistoryResponse(h.getId(),
                        h.getScore().getEnrollment().getStudent().getUser().getFullName(),
                        h.getOldScore(), h.getNewScore(), h.getOldStatus(), h.getNewStatus(), h.getReason(),
                        h.getChangedBy().getFullName(), h.getChangedAt()))
                .toList();
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public ScoreSheetResponse save(CurrentUser actor, Long assessmentId, ScoreSaveRequest request) {
        AssessmentRepository.Location location = view(actor, assessmentId);
        access.requireSubjectTeacher(actor, location.getClassSubjectId());
        guard.lockOpen(location.getYearId());

        Assessment assessment = find(assessmentId);
        Map<Long, Score> existing = byEnrollment(assessmentId);
        Map<Long, ClassEnrollment> roster = enrollments.findHistory(location.getClassId()).stream()
                .collect(Collectors.toMap(ClassEnrollment::getId, Function.identity()));
        User author = users.getReferenceById(actor.id());
        String reason = Text.blankToNull(request.reason());

        Set<Long> seen = new HashSet<>();
        for (ScoreSaveRequest.Entry entry : request.entries()) {
            if (!seen.add(entry.enrollmentId())) {
                throw new BusinessRuleException("The same student appears twice");
            }
            ClassEnrollment enrollment = roster.get(entry.enrollmentId());
            if (enrollment == null) {
                throw new ResourceNotFoundException("Enrollment", entry.enrollmentId());
            }
            apply(assessment, enrollment, existing.get(entry.enrollmentId()), entry, author, reason);
        }
        scores.flush();
        return sheet(actor, assessment, location.getClassId());
    }

    private void apply(Assessment assessment, ClassEnrollment enrollment, Score current,
                       ScoreSaveRequest.Entry entry, User author, String reason) {
        String student = enrollment.getStudent().getUser().getFullName();
        boolean exempt = Boolean.TRUE.equals(entry.exempt());
        ScoreStatus status = exempt ? ScoreStatus.EXEMPT : ScoreStatus.SCORED;
        BigDecimal value = exempt ? null : entry.score();

        if (current == null) {
            if (status == ScoreStatus.SCORED && value == null) {
                return;
            }
        } else if (current.getStatus() == status && sameNumber(current.getScore(), value)) {
            return;
        }

        // The screen must have been showing what is stored now, or someone else's change would be lost.
        Integer version = current == null ? null : current.getVersion();
        if (!Objects.equals(version, entry.version())) {
            throw new OptimisticLockingFailureException("The score of " + student + " has changed");
        }
        if (status == ScoreStatus.SCORED) {
            if (value == null) {
                throw new BusinessRuleException(
                        student + ": a saved score cannot be blanked. Correct it or mark the student exempt");
            }
            if (value.compareTo(assessment.getMaxScore()) > 0) {
                throw new BusinessRuleException(student + ": the score is above the maximum of "
                        + assessment.getMaxScore().toPlainString());
            }
        }
        if (current == null && enrollment.getStatus() != EnrollmentStatus.ACTIVE) {
            throw new BusinessRuleException(student + " is no longer in this class");
        }

        ScoreHistory history = new ScoreHistory();
        history.setOldScore(current == null ? null : current.getScore());
        history.setOldStatus(current == null ? null : current.getStatus());

        Score score = current == null ? new Score() : current;
        score.setAssessment(assessment);
        score.setEnrollment(enrollment);
        score.setScore(value);
        score.setStatus(status);
        score.setEnteredBy(author);
        scores.save(score);

        history.setScore(score);
        history.setNewScore(value);
        history.setNewStatus(status);
        history.setReason(reason);
        history.setChangedBy(author);
        history.setChangedAt(clock.instant());
        histories.save(history);
    }

    private ScoreSheetResponse sheet(CurrentUser user, Assessment assessment, Long classId) {
        Map<Long, Score> existing = byEnrollment(assessment.getId());
        // Students who left keep the scores they earned; they are listed only if they have one.
        List<ScoreSheetResponse.Row> rows = enrollments.findHistory(classId).stream()
                .filter(e -> e.getStatus() == EnrollmentStatus.ACTIVE || existing.containsKey(e.getId()))
                .map(e -> {
                    Score score = existing.get(e.getId());
                    return new ScoreSheetResponse.Row(e.getId(), e.getStudent().getStudentCode(),
                            e.getStudent().getUser().getFullName(), e.getStatus() == EnrollmentStatus.ACTIVE,
                            score == null ? null : score.getScore(),
                            score != null && score.getStatus() == ScoreStatus.EXEMPT,
                            score == null ? null : score.getVersion());
                })
                .toList();
        boolean editable = access.canGrade(user, assessment.getClassSubject().getId())
                && assessment.getClassSubject().getSchoolClass().getAcademicYear().getStatus()
                != AcademicYearStatus.CLOSED;
        return new ScoreSheetResponse(AssessmentService.toResponse(assessment, existing.size()),
                classSubjects.get(user, assessment.getClassSubject().getId()), editable, rows);
    }

    private AssessmentRepository.Location view(CurrentUser user, Long assessmentId) {
        AssessmentRepository.Location location = assessments.locate(assessmentId)
                .orElseThrow(() -> new ResourceNotFoundException("Assessment", assessmentId));
        access.requireSubjectView(user, location.getClassId(), location.getClassSubjectId());
        return location;
    }

    private Assessment find(Long id) {
        return assessments.findById(id).orElseThrow(() -> new ResourceNotFoundException("Assessment", id));
    }

    private Map<Long, Score> byEnrollment(Long assessmentId) {
        return scores.findByAssessmentId(assessmentId).stream()
                .collect(Collectors.toMap(s -> s.getEnrollment().getId(), Function.identity()));
    }

    private static boolean sameNumber(BigDecimal a, BigDecimal b) {
        return a == null ? b == null : b != null && a.compareTo(b) == 0;
    }
}
