package com.classtrack.mapper;

import com.classtrack.dto.request.SubjectRequest;
import com.classtrack.dto.response.SubjectResponse;
import com.classtrack.entity.Subject;

import java.util.Locale;

/** Call inside a transaction, because it reads the lazy creator relation. */
public final class SubjectMapper {

    private SubjectMapper() {
    }

    /** Copies editable fields. Status and creator are set by the service. */
    public static void apply(SubjectRequest request, Subject subject) {
        subject.setCode(request.code().trim().toUpperCase(Locale.ROOT));
        subject.setName(request.name().trim());
        subject.setDescription(request.description());
        subject.setDefaultMaxScore(request.defaultMaxScore());
    }

    public static SubjectResponse toResponse(Subject subject) {
        return new SubjectResponse(subject.getId(), subject.getCode(), subject.getName(), subject.getDescription(),
                subject.getDefaultMaxScore(), subject.getStatus(), subject.getCreatedBy().getFullName(),
                subject.getCreatedAt(), subject.getUpdatedAt());
    }
}
