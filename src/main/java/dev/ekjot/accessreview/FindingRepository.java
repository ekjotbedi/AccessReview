package dev.ekjot.accessreview;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class FindingRepository {

  private final JdbcTemplate jdbc;

  public FindingRepository(JdbcTemplate jdbc) {
    this.jdbc = jdbc;
  }

  public List<Finding> all() {
    return jdbc.query("SELECT * FROM findings ORDER BY due_on, account, item", FindingRepository::finding);
  }

  public Optional<Finding> find(int id) {
    return jdbc.query("SELECT * FROM findings WHERE id = ?", FindingRepository::finding, id).stream().findFirst();
  }

  public Finding add(Issue issue, LocalDate today) {
    jdbc.update(
        "INSERT INTO findings (account, department, rule, item, status, found_on, due_on) VALUES (?, ?, ?, ?, ?, ?, ?)",
        issue.account(), issue.department(), issue.rule().name(), issue.item(), Finding.Status.OPEN.name(),
        today, today.plusDays(issue.rule().daysToFix()));
    return jdbc.query("SELECT * FROM findings WHERE account = ? AND rule = ? AND item = ?",
        FindingRepository::finding, issue.account(), issue.rule().name(), issue.item()).get(0);
  }

  public void setStatus(int id, Finding.Status status, LocalDate dueOn) {
    jdbc.update("UPDATE findings SET status = ?, due_on = ? WHERE id = ?", status.name(), dueOn, id);
  }

  public void addHistory(int findingId, Change change) {
    jdbc.update(
        "INSERT INTO history (finding_id, status, changed_by, reason, changed_on) VALUES (?, ?, ?, ?, ?)",
        findingId, change.status().name(), change.changedBy(), change.reason(), change.changedOn());
  }

  public List<Change> history(int findingId) {
    return jdbc.query("SELECT * FROM history WHERE finding_id = ? ORDER BY id",
        (row, number) -> new Change(Finding.Status.valueOf(row.getString("status")), row.getString("changed_by"),
            row.getString("reason"), row.getObject("changed_on", LocalDate.class)),
        findingId);
  }

  private static Finding finding(ResultSet row, int number) throws SQLException {
    return new Finding(row.getInt("id"), row.getString("account"), row.getString("department"),
        Rule.valueOf(row.getString("rule")), row.getString("item"), Finding.Status.valueOf(row.getString("status")),
        row.getObject("found_on", LocalDate.class), row.getObject("due_on", LocalDate.class));
  }
}
