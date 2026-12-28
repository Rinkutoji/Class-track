package com.classtrack.dto.request;

import com.classtrack.entity.enums.ActiveStatus;
import jakarta.validation.constraints.NotNull;

public record SubjectStatusRequest(@NotNull ActiveStatus status) {
}
