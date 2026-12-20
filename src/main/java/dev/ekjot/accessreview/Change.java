package dev.ekjot.accessreview;

import java.time.LocalDate;

public record Change(Finding.Status status, String changedBy, String reason, LocalDate changedOn) {}
