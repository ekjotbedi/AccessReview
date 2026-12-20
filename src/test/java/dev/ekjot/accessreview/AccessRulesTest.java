package dev.ekjot.accessreview;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;

class AccessRulesTest {

  private static final LocalDate TODAY = LocalDate.of(2027, 1, 15);
  private static final Map<String, Set<String>> ROLES = Map.of("Trader", Set.of("Trading-App"));

  private static Account person(String title, boolean enabled, LocalDate lastLogon, String... groups) {
    return new Account("achen", "Trading", title, false, "", enabled, lastLogon, TODAY, List.of(groups));
  }

  private static Account service(String owner, LocalDate passwordSet) {
    return new Account("svc-a", "Technology", "", true, owner, true, null, passwordSet, List.of("Any-Group"));
  }

  private static List<String> check(Account account) {
    return AccessRules.check(List.of(account), ROLES, TODAY).stream()
        .map(issue -> issue.rule() + ":" + issue.item()).toList();
  }

  @Test
  void accessThatMatchesTheRoleIsFine() {
    assertThat(check(person("Trader", true, TODAY, "Trading-App"))).isEmpty();
  }

  @Test
  void eachGroupOutsideTheRoleIsReported() {
    assertThat(check(person("Trader", true, TODAY, "Trading-App", "Payments", "Admin")))
        .containsExactly("ROLE_MISMATCH:Payments", "ROLE_MISMATCH:Admin");
  }

  @Test
  void aTitleWithNoRoleMayHaveNoGroups() {
    assertThat(check(person("Intern", true, TODAY, "Trading-App"))).containsExactly("ROLE_MISMATCH:Trading-App");
  }

  @Test
  void disabledAccountsAreReportedOnlyWhileTheyStillHaveAccess() {
    assertThat(check(person("Trader", false, TODAY.minusYears(1), "Trading-App")))
        .containsExactly("DISABLED_WITH_ACCESS:Trading-App");
    assertThat(check(person("Trader", false, TODAY.minusYears(1)))).isEmpty();
  }

  @Test
  void inactiveStartsOnDay91() {
    assertThat(check(person("Trader", true, TODAY.minusDays(90)))).isEmpty();
    assertThat(check(person("Trader", true, TODAY.minusDays(91)))).containsExactly("INACTIVE:");
  }

  @Test
  void neverLoggedInCountsAsInactive() {
    assertThat(check(person("Trader", true, null))).containsExactly("INACTIVE:");
  }

  @Test
  void servicePasswordIsOldOnDay91() {
    assertThat(check(service("achen", TODAY.minusDays(90)))).isEmpty();
    assertThat(check(service("achen", TODAY.minusDays(91)))).containsExactly("SERVICE_PASSWORD_OLD:");
  }

  @Test
  void serviceAccountNeedsAnOwner() {
    assertThat(check(service("", TODAY))).containsExactly("SERVICE_NO_OWNER:");
  }
}
