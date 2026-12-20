package dev.ekjot.accessreview;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.List;

/** Invented accounts for a first run. Dates are counted back from today, so the sample never goes stale. */
public final class SampleFiles {

  private SampleFiles() {}

  public static void createIfMissing(Path folder, LocalDate today) throws IOException {
    Files.createDirectories(folder);
    Path accounts = folder.resolve("accounts.csv");
    Path roles = folder.resolve("roles.csv");
    if (Files.notExists(accounts)) {
      Files.write(accounts, List.of(
          AccountFiles.ACCOUNT_HEADER,
          account("achen", "Trading", "Trader", "person", "", true, today, 1, 20, "Trading-App;Market-Data"),
          account("bsingh", "Trading", "Trader", "person", "", true, today, 2, 40, "Trading-App;Payments-Approve"),
          account("cmartin", "Operations", "Operations Analyst", "person", "", true, today, 3, 30, "Payments-Enter"),
          account("dkhan", "Operations", "Operations Analyst", "person", "", true, today, 130, 160, "Payments-Enter"),
          account("eroy", "Operations", "Operations Manager", "person", "", true, today, 1, 15, "Payments-Approve"),
          account("fwong", "Technology", "Developer", "person", "", true, today, 1, 60, "Source-Code;Production-Admin"),
          account("gpatel", "Technology", "Developer", "person", "", false, today, 45, 70, "Source-Code;Trading-App"),
          account("svc-reports", "Technology", "", "service", "fwong", true, today, 0, 35, "Reports-Read"),
          account("svc-payments", "Operations", "", "service", "eroy", true, today, 0, 210, "Payments-Enter"),
          account("svc-legacy", "Technology", "", "service", "", true, today, 12, 400, "Reports-Read")));
    }
    if (Files.notExists(roles)) {
      Files.write(roles, List.of(
          AccountFiles.ROLE_HEADER,
          "Trader,Trading-App",
          "Trader,Market-Data",
          "Operations Analyst,Payments-Enter",
          "Operations Manager,Payments-Approve",
          "Operations Manager,Reports-Read",
          "Developer,Source-Code"));
    }
  }

  private static String account(String name, String department, String title, String type, String owner,
      boolean enabled, LocalDate today, int logonDaysAgo, int passwordDaysAgo, String groups) {
    return String.join(",", name, department, title, type, owner, String.valueOf(enabled),
        today.minusDays(logonDaysAgo).toString(), today.minusDays(passwordDaysAgo).toString(), groups);
  }
}
