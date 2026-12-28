package com.classtrack.validation;

import com.classtrack.dto.request.AcademicYearRequest;
import com.classtrack.dto.request.SubjectRequest;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;

class RequestValidationTest {

    private static ValidatorFactory factory;
    private static Validator validator;

    @BeforeAll
    static void setUp() {
        factory = Validation.buildDefaultValidatorFactory();
        validator = factory.getValidator();
    }

    @AfterAll
    static void tearDown() {
        factory.close();
    }

    @Test
    void rejectsAcademicYearThatEndsBeforeItStarts() {
        var request = new AcademicYearRequest("2026-2027", LocalDate.of(2027, 8, 1), LocalDate.of(2026, 11, 1));

        assertThat(validator.validate(request)).hasSize(1);
    }

    @Test
    void acceptsValidAcademicYear() {
        var request = new AcademicYearRequest("2026-2027", LocalDate.of(2026, 11, 1), LocalDate.of(2027, 8, 31));

        assertThat(validator.validate(request)).isEmpty();
    }

    @Test
    void rejectsBadSubjectCodeAndZeroMaxScore() {
        var request = new SubjectRequest("MA TH", "Mathematics", null, BigDecimal.ZERO);

        assertThat(validator.validate(request))
                .extracting(v -> v.getPropertyPath().toString())
                .containsExactlyInAnyOrder("code", "defaultMaxScore");
    }

    @Test
    void passwordRules() {
        assertThat(PasswordRules.isStrong("Student123")).isTrue();
        assertThat(PasswordRules.isStrong("short1")).isFalse();
        assertThat(PasswordRules.isStrong("onlyletters")).isFalse();
        assertThat(PasswordRules.isStrong("a1" + "x".repeat(71))).isFalse();
    }
}
