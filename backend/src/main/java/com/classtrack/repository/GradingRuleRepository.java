package com.classtrack.repository;

import com.classtrack.entity.GradingRule;
import com.classtrack.entity.enums.PeriodType;
import com.classtrack.entity.enums.RuleStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface GradingRuleRepository extends JpaRepository<GradingRule, Long> {

    List<GradingRule> findByAcademicYearIdAndPeriodTypeAndStatus(
            Long academicYearId, PeriodType periodType, RuleStatus status);
}
