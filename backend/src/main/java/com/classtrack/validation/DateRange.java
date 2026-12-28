package com.classtrack.validation;

import java.time.LocalDate;

/** Implemented by requests that have a start and an end date. */
public interface DateRange {

    LocalDate startDate();

    LocalDate endDate();
}
