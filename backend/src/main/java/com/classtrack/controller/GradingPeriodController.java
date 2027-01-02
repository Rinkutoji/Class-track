package com.classtrack.controller;

import com.classtrack.dto.request.PeriodSetupRequest;
import com.classtrack.dto.response.ApiResponse;
import com.classtrack.dto.response.GradingPeriodResponse;
import com.classtrack.security.CurrentUser;
import com.classtrack.service.GradingPeriodService;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@Tag(name = "Grading periods")
@RestController
@RequestMapping("/api/v1")
public class GradingPeriodController {

    private final GradingPeriodService periods;

    public GradingPeriodController(GradingPeriodService periods) {
        this.periods = periods;
    }

    @GetMapping("/grading-periods")
    public ApiResponse<List<GradingPeriodResponse>> list(@RequestParam Long academicYearId) {
        return ApiResponse.ok(periods.list(academicYearId));
    }

    @PostMapping("/academic-years/{yearId}/grading-periods")
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<List<GradingPeriodResponse>> setUp(@AuthenticationPrincipal CurrentUser user,
                                                          @PathVariable Long yearId,
                                                          @Valid @RequestBody PeriodSetupRequest request) {
        return ApiResponse.ok(periods.setUp(user, yearId, request.secondSemesterStart()));
    }

    @DeleteMapping("/academic-years/{yearId}/grading-periods")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void remove(@AuthenticationPrincipal CurrentUser user, @PathVariable Long yearId) {
        periods.remove(user, yearId);
    }
}
