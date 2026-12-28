package com.classtrack.repository;

import com.classtrack.entity.GradingRuleItem;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface GradingRuleItemRepository extends JpaRepository<GradingRuleItem, Long> {

    List<GradingRuleItem> findByRuleId(Long ruleId);
}
