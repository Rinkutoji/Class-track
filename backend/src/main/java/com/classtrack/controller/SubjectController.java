package com.classtrack.controller;

import com.classtrack.dto.request.SubjectRequest;
import com.classtrack.dto.request.SubjectStatusRequest;
import com.classtrack.dto.response.ApiResponse;
import com.classtrack.dto.response.SubjectResponse;
import com.classtrack.entity.enums.ActiveStatus;
import com.classtrack.security.CurrentUser;
import com.classtrack.service.SubjectService;
import com.classtrack.util.Paging;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@Tag(name = "Subjects")
@RestController
@RequestMapping("/api/v1/subjects")
public class SubjectController {

    private final SubjectService subjects;

    public SubjectController(SubjectService subjects) {
        this.subjects = subjects;
    }

    @GetMapping
    public ApiResponse<List<SubjectResponse>> search(@RequestParam(required = false) String q,
                                                     @RequestParam(required = false) ActiveStatus status,
                                                     @RequestParam(defaultValue = "0") int page,
                                                     @RequestParam(defaultValue = "20") int size) {
        return Paging.response(subjects.search(q, status, page, size));
    }

    @GetMapping("/{id}")
    public ApiResponse<SubjectResponse> get(@PathVariable Long id) {
        return ApiResponse.ok(subjects.get(id));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<SubjectResponse> create(@AuthenticationPrincipal CurrentUser user,
                                               @Valid @RequestBody SubjectRequest request) {
        return ApiResponse.ok(subjects.create(user, request));
    }

    @PutMapping("/{id}")
    public ApiResponse<SubjectResponse> update(@AuthenticationPrincipal CurrentUser user, @PathVariable Long id,
                                               @Valid @RequestBody SubjectRequest request) {
        return ApiResponse.ok(subjects.update(user, id, request));
    }

    @PatchMapping("/{id}/status")
    public ApiResponse<SubjectResponse> setStatus(@AuthenticationPrincipal CurrentUser user, @PathVariable Long id,
                                                  @Valid @RequestBody SubjectStatusRequest request) {
        return ApiResponse.ok(subjects.setStatus(user, id, request.status()));
    }
}
