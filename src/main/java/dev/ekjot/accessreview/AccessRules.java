package dev.ekjot.accessreview;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Compares accounts with the access policy. Plain Java, so it can be tested without Spring. */
public final class AccessRules {

  static final int INACTIVE_DAYS = 90;
  static final int PASSWORD_DAYS = 90;

  private AccessRules() {}

  /**
   * @param allowed the groups each job title may belong to
   */
  public static List<Issue> check(List<Account> accounts, Map<String, Set<String>> allowed, LocalDate today) {
    List<Issue> issues = new ArrayList<>();
    for (Account account : accounts) {
      if (!account.enabled()) {
        for (String group : account.groups()) {
          issues.add(issue(account, Rule.DISABLED_WITH_ACCESS, group));
        }
        continue; // the other rules only matter for accounts that can be used
      }
      if (account.serviceAccount()) {
        if (isOlderThan(account.passwordSet(), PASSWORD_DAYS, today)) {
          issues.add(issue(account, Rule.SERVICE_PASSWORD_OLD, ""));
        }
        if (account.owner().isEmpty()) {
          issues.add(issue(account, Rule.SERVICE_NO_OWNER, ""));
        }
      } else {
        Set<String> expected = allowed.getOrDefault(account.title(), Set.of());
        for (String group : account.groups()) {
          if (!expected.contains(group)) {
            issues.add(issue(account, Rule.ROLE_MISMATCH, group));
          }
        }
        if (isOlderThan(account.lastLogon(), INACTIVE_DAYS, today)) {
          issues.add(issue(account, Rule.INACTIVE, ""));
        }
      }
    }
    return issues;
  }

  /** A missing date counts as old: nobody can show that the account was used or its password changed. */
  private static boolean isOlderThan(LocalDate date, int days, LocalDate today) {
    return date == null || date.isBefore(today.minusDays(days));
  }

  private static Issue issue(Account account, Rule rule, String item) {
    return new Issue(account.name(), account.department(), rule, item);
  }
}
