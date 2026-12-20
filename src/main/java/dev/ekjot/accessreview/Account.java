package dev.ekjot.accessreview;

import java.time.LocalDate;
import java.util.List;

/** One row of the Active Directory export. Service accounts are not tied to one person. */
public record Account(
    String name,
    String department,
    String title,
    boolean serviceAccount,
    String owner,
    boolean enabled,
    LocalDate lastLogon,
    LocalDate passwordSet,
    List<String> groups) {}
