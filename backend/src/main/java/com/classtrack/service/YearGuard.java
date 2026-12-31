package com.classtrack.service;

import com.classtrack.entity.AcademicYear;
import com.classtrack.entity.SchoolClass;
import com.classtrack.entity.enums.AcademicYearStatus;
import com.classtrack.exception.BusinessRuleException;
import com.classtrack.exception.ResourceNotFoundException;
import com.classtrack.repository.AcademicYearRepository;
import com.classtrack.repository.SchoolClassRepository;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/**
 * Every change to the structure of a year (its status, classes, enrollments and homeroom
 * teachers) locks the year row first. Changes therefore happen one at a time, and a year
 * cannot be closed halfway through one. Callers use READ_COMMITTED.
 */
@Component
@Transactional(propagation = Propagation.MANDATORY)
public class YearGuard {

    private final AcademicYearRepository years;
    private final SchoolClassRepository classes;

    public YearGuard(AcademicYearRepository years, SchoolClassRepository classes) {
        this.years = years;
        this.classes = classes;
    }

    public AcademicYear lock(Long yearId) {
        return years.lockById(yearId).orElseThrow(() -> new ResourceNotFoundException("Academic year", yearId));
    }

    /** A closed year is history and stays as it is. */
    public AcademicYear lockOpen(Long yearId) {
        AcademicYear year = lock(yearId);
        if (year.getStatus() == AcademicYearStatus.CLOSED) {
            throw new BusinessRuleException("The academic year " + year.getName() + " is closed");
        }
        return year;
    }

    public SchoolClass lockOpenClass(Long classId) {
        Long yearId = classes.findYearId(classId)
                .orElseThrow(() -> new ResourceNotFoundException("Class", classId));
        lockOpen(yearId);
        return classes.findById(classId).orElseThrow(() -> new ResourceNotFoundException("Class", classId));
    }
}
