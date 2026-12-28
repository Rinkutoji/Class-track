package com.classtrack.entity;

import com.classtrack.entity.enums.MissingScorePolicy;
import com.classtrack.entity.enums.PeriodType;
import com.classtrack.entity.enums.RuleStatus;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "grading_rules")
public class GradingRule extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "academic_year_id", nullable = false)
    private AcademicYear academicYear;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "class_subject_id")
    private ClassSubject classSubject;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(name = "period_type", nullable = false, length = 10)
    private PeriodType periodType;

    @Column(name = "rule_version", nullable = false)
    private Integer ruleVersion = 1;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(name = "missing_policy", nullable = false, length = 12)
    private MissingScorePolicy missingPolicy = MissingScorePolicy.INCOMPLETE;

    @Column(name = "pass_threshold", nullable = false, precision = 5, scale = 2)
    private BigDecimal passThreshold;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(nullable = false, length = 10)
    private RuleStatus status = RuleStatus.DRAFT;

    @OneToMany(mappedBy = "rule", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<GradingRuleItem> items = new ArrayList<>();

    public AcademicYear getAcademicYear() {
        return academicYear;
    }

    public void setAcademicYear(AcademicYear academicYear) {
        this.academicYear = academicYear;
    }

    public ClassSubject getClassSubject() {
        return classSubject;
    }

    public void setClassSubject(ClassSubject classSubject) {
        this.classSubject = classSubject;
    }

    public PeriodType getPeriodType() {
        return periodType;
    }

    public void setPeriodType(PeriodType periodType) {
        this.periodType = periodType;
    }

    public Integer getRuleVersion() {
        return ruleVersion;
    }

    public void setRuleVersion(Integer ruleVersion) {
        this.ruleVersion = ruleVersion;
    }

    public MissingScorePolicy getMissingPolicy() {
        return missingPolicy;
    }

    public void setMissingPolicy(MissingScorePolicy missingPolicy) {
        this.missingPolicy = missingPolicy;
    }

    public BigDecimal getPassThreshold() {
        return passThreshold;
    }

    public void setPassThreshold(BigDecimal passThreshold) {
        this.passThreshold = passThreshold;
    }

    public RuleStatus getStatus() {
        return status;
    }

    public void setStatus(RuleStatus status) {
        this.status = status;
    }

    public List<GradingRuleItem> getItems() {
        return items;
    }
}
