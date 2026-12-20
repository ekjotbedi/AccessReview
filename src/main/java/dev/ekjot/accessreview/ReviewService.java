package dev.ekjot.accessreview;

import dev.ekjot.accessreview.Finding.Status;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Path;
import java.time.Clock;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ReviewService {

  static final int RECERTIFY_DAYS = 180;
  static final String SYSTEM = "Nightly import";

  private final FindingRepository findings;
  private final Clock clock;
  private final Path folder;

  public ReviewService(FindingRepository findings, Clock clock, @Value("${access-review.folder}") String folder) {
    this.findings = findings;
    this.clock = clock;
    this.folder = Path.of(folder);
  }

  public record ImportResult(int accounts, int added, int reopened, int fixed) {}

  public List<Finding> all() {
    return findings.all();
  }

  public List<Change> history(int id) {
    find(id);
    return findings.history(id);
  }

  /** Reads both files and brings the findings up to date. Either everything is saved or nothing is. */
  @Transactional
  public ImportResult importAccounts() {
    LocalDate today = LocalDate.now(clock);
    List<Account> accounts;
    Map<String, Set<String>> roles;
    try {
      accounts = AccountFiles.readAccounts(folder.resolve("accounts.csv"));
      roles = AccountFiles.readRoles(folder.resolve("roles.csv"));
    } catch (IOException error) {
      throw new UncheckedIOException("Could not read accounts.csv and roles.csv", error);
    }

    Map<String, Finding> known = new HashMap<>();
    for (Finding finding : findings.all()) {
      known.put(key(finding.account(), finding.rule(), finding.item()), finding);
    }

    int added = 0;
    int reopened = 0;
    Set<String> current = new HashSet<>();
    for (Issue issue : AccessRules.check(accounts, roles, today)) {
      String key = key(issue.account(), issue.rule(), issue.item());
      current.add(key);
      Finding finding = known.get(key);
      if (finding == null) {
        save(findings.add(issue, today), Status.OPEN, SYSTEM, "Found in the import", today);
        added++;
      } else if (finding.status() == Status.FIXED) {
        reopen(finding, "The problem came back", today);
        reopened++;
      } else if (finding.status() == Status.APPROVED && approvalExpired(finding, today)) {
        reopen(finding, "Approved over " + RECERTIFY_DAYS + " days ago, so it needs a new review", today);
        reopened++;
      }
    }

    int fixed = 0;
    for (Map.Entry<String, Finding> entry : known.entrySet()) {
      Finding finding = entry.getValue();
      if (!current.contains(entry.getKey()) && finding.status() != Status.FIXED) {
        findings.setStatus(finding.id(), Status.FIXED, finding.dueOn());
        save(finding, Status.FIXED, SYSTEM, "No longer in the import", today);
        fixed++;
      }
    }
    return new ImportResult(accounts.size(), added, reopened, fixed);
  }

  /** Records a reviewer's choice to keep or remove access. */
  @Transactional
  public Finding decide(int id, Decision decision) {
    Finding finding = find(id);
    String reviewer = required(decision.reviewer(), "Enter your account name", 100);
    String reason = required(decision.reason(), "Give a reason for the decision", 500);
    if (decision.keep() == null) {
      throw new IllegalArgumentException("Choose to keep or remove the access");
    }
    if (reviewer.equalsIgnoreCase(finding.account())) {
      throw new IllegalArgumentException("You cannot review your own access");
    }
    if (finding.status() == Status.FIXED) {
      throw new IllegalStateException("This finding is already fixed");
    }
    Status status = decision.keep() ? Status.APPROVED : Status.TO_FIX;
    LocalDate today = LocalDate.now(clock);
    findings.setStatus(id, status, finding.dueOn());
    save(finding, status, reviewer, reason, today);
    return find(id);
  }

  public record Decision(Boolean keep, String reviewer, String reason) {}

  private void reopen(Finding finding, String reason, LocalDate today) {
    findings.setStatus(finding.id(), Status.OPEN, today.plusDays(finding.rule().daysToFix()));
    save(finding, Status.OPEN, SYSTEM, reason, today);
  }

  private void save(Finding finding, Status status, String changedBy, String reason, LocalDate today) {
    findings.addHistory(finding.id(), new Change(status, changedBy, reason, today));
  }

  private boolean approvalExpired(Finding finding, LocalDate today) {
    List<Change> history = findings.history(finding.id());
    LocalDate approved = history.get(history.size() - 1).changedOn();
    return approved.isBefore(today.minusDays(RECERTIFY_DAYS));
  }

  private Finding find(int id) {
    return findings.find(id).orElseThrow(() -> new NotFoundException("Finding " + id + " does not exist"));
  }

  private static String key(String account, Rule rule, String item) {
    return account + "|" + rule + "|" + item;
  }

  private static String required(String text, String message, int max) {
    if (text == null || text.isBlank()) {
      throw new IllegalArgumentException(message);
    }
    if (text.length() > max) {
      throw new IllegalArgumentException("Use " + max + " characters or fewer");
    }
    return text.trim();
  }
}
