package dev.ekjot.accessreview;

import java.time.LocalDate;

public record Finding(
    int id, String account, String department, Rule rule, String item, Status status, LocalDate foundOn, LocalDate dueOn) {

  public enum Status {
    OPEN, // waiting for a reviewer
    TO_FIX, // access must be removed
    APPROVED, // access may stay, until it is reviewed again
    FIXED // the latest import no longer shows the problem
  }
}
