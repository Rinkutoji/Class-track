package com.classtrack.controller;

import com.classtrack.dto.request.AssessmentRequest;
import com.classtrack.dto.request.AssessmentUpdateRequest;
import com.classtrack.dto.request.ScoreSaveRequest;
import com.classtrack.dto.response.ApiResponse;
import com.classtrack.dto.response.AssessmentResponse;
import com.classtrack.dto.response.ScoreHistoryResponse;
import com.classtrack.dto.response.ScoreSheetResponse;
import com.classtrack.security.CurrentUser;
import com.classtrack.service.AssessmentService;
import com.classtrack.service.ScoreService;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@Tag(name = "Assessments and scores")
@RestController
@RequestMapping("/api/v1/assessments")
public class AssessmentController {

    private final AssessmentService assessments;
    private final ScoreService scores;

    public AssessmentController(AssessmentService assessments, ScoreService scores) {
        this.assessments = assessments;
        this.scores = scores;
    }

    @GetMapping
    public ApiResponse<List<AssessmentResponse>> list(@AuthenticationPrincipal CurrentUser user,
                                                      @RequestParam Long classSubjectId) {
        return ApiResponse.ok(assessments.list(user, classSubjectId));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<AssessmentResponse> create(@AuthenticationPrincipal CurrentUser user,
                                                  @Valid @RequestBody AssessmentRequest request) {
        return ApiResponse.ok(assessments.create(user, request));
    }

    @PutMapping("/{id}")
    public ApiResponse<AssessmentResponse> update(@AuthenticationPrincipal CurrentUser user, @PathVariable Long id,
                                                  @Valid @RequestBody AssessmentUpdateRequest request) {
        return ApiResponse.ok(assessments.update(user, id, request));
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@AuthenticationPrincipal CurrentUser user, @PathVariable Long id) {
        assessments.delete(user, id);
    }

    @GetMapping("/{id}/scores")
    public ApiResponse<ScoreSheetResponse> sheet(@AuthenticationPrincipal CurrentUser user, @PathVariable Long id) {
        return ApiResponse.ok(scores.sheet(user, id));
    }

    @PutMapping("/{id}/scores")
    public ApiResponse<ScoreSheetResponse> save(@AuthenticationPrincipal CurrentUser user, @PathVariable Long id,
                                                @Valid @RequestBody ScoreSaveRequest request) {
        return ApiResponse.ok(scores.save(user, id, request));
    }

    @GetMapping("/{id}/score-history")
    public ApiResponse<List<ScoreHistoryResponse>> history(@AuthenticationPrincipal CurrentUser user,
                                                           @PathVariable Long id) {
        return ApiResponse.ok(scores.history(user, id));
    }
}
