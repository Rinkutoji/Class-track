package com.classtrack.entity;

import com.classtrack.entity.enums.GradeComponent;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;
import java.math.BigDecimal;

@Entity
@Table(name = "grading_rule_items")
public class GradingRuleItem extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "rule_id", nullable = false)
    private GradingRule rule;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(nullable = false, length = 20)
    private GradeComponent component;

    @Column(nullable = false, precision = 5, scale = 2)
    private BigDecimal weight;

    public GradingRule getRule() {
        return rule;
    }

    public void setRule(GradingRule rule) {
        this.rule = rule;
    }

    public GradeComponent getComponent() {
        return component;
    }

    public void setComponent(GradeComponent component) {
        this.component = component;
    }

    public BigDecimal getWeight() {
        return weight;
    }

    public void setWeight(BigDecimal weight) {
        this.weight = weight;
    }
}
