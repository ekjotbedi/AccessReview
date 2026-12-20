package dev.ekjot.accessreview;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import dev.ekjot.accessreview.Finding.Status;
import dev.ekjot.accessreview.ReviewService.Decision;
import dev.ekjot.accessreview.ReviewService.ImportResult;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.core.io.ClassPathResource;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.springframework.jdbc.datasource.init.ResourceDatabasePopulator;

/** Runs the service against a real in-memory database. */
class ReviewServiceTest {

  private static final LocalDate START = LocalDate.of(2027, 1, 15);
  private static final String EXTRA_ACCESS = "achen,Trading,Trader,person,,true,%s,%s,Trading-App;Payments";
  private static final String CORRECT_ACCESS = "achen,Trading,Trader,person,,true,%s,%s,Trading-App";

  @TempDir Path folder;
  private FindingRepository repository;

  @BeforeEach
  void createDatabase() {
    DriverManagerDataSource database =
        new DriverManagerDataSource("jdbc:h2:mem:" + UUID.randomUUID() + ";DB_CLOSE_DELAY=-1", "sa", "");
    new ResourceDatabasePopulator(new ClassPathResource("schema.sql")).execute(database);
    repository = new FindingRepository(new JdbcTemplate(database));
  }

  private ReviewService on(LocalDate day) {
    Clock clock = Clock.fixed(day.atStartOfDay().toInstant(ZoneOffset.UTC), ZoneOffset.UTC);
    return new ReviewService(repository, clock, folder.toString());
  }

  private ImportResult importOn(LocalDate day, String account) throws IOException {
    Files.writeString(folder.resolve("accounts.csv"),
        AccountFiles.ACCOUNT_HEADER + "\n" + String.format(account, day, day) + "\n");
    Files.writeString(folder.resolve("roles.csv"), "title,group\nTrader,Trading-App\n");
    return on(day).importAccounts();
  }

  private Finding only() {
    assertThat(repository.all()).hasSize(1);
    return repository.all().get(0);
  }

  @Test
  void aNewProblemIsOpenedWithADueDate() throws IOException {
    assertThat(importOn(START, EXTRA_ACCESS)).isEqualTo(new ImportResult(1, 1, 0, 0));
    assertThat(only().status()).isEqualTo(Status.OPEN);
    assertThat(only().item()).isEqualTo("Payments");
    assertThat(only().dueOn()).isEqualTo(START.plusDays(14));
  }

  @Test
  void importingTheSameFileAgainChangesNothing() throws IOException {
    importOn(START, EXTRA_ACCESS);
    assertThat(importOn(START.plusDays(1), EXTRA_ACCESS)).isEqualTo(new ImportResult(1, 0, 0, 0));
    assertThat(repository.history(only().id())).hasSize(1);
  }

  @Test
  void removedAccessIsFixedOnlyWhenTheNextImportProvesIt() throws IOException {
    importOn(START, EXTRA_ACCESS);
    on(START).decide(only().id(), new Decision(false, "eroy", "Not part of this job"));
    assertThat(only().status()).isEqualTo(Status.TO_FIX);

    assertThat(importOn(START.plusDays(1), CORRECT_ACCESS).fixed()).isEqualTo(1);
    assertThat(only().status()).isEqualTo(Status.FIXED);
    assertThat(repository.history(only().id())).extracting(Change::status)
        .containsExactly(Status.OPEN, Status.TO_FIX, Status.FIXED);
  }

  @Test
  void aProblemThatComesBackIsReopenedWithANewDueDate() throws IOException {
    importOn(START, EXTRA_ACCESS);
    importOn(START.plusDays(1), CORRECT_ACCESS);
    assertThat(importOn(START.plusDays(40), EXTRA_ACCESS).reopened()).isEqualTo(1);
    assertThat(only().status()).isEqualTo(Status.OPEN);
    assertThat(only().dueOn()).isEqualTo(START.plusDays(54));
  }

  @Test
  void approvedAccessMustBeRecertifiedAfter180Days() throws IOException {
    importOn(START, EXTRA_ACCESS);
    on(START).decide(only().id(), new Decision(true, "eroy", "Covers for a colleague"));

    importOn(START.plusDays(180), EXTRA_ACCESS);
    assertThat(only().status()).isEqualTo(Status.APPROVED);
    importOn(START.plusDays(181), EXTRA_ACCESS);
    assertThat(only().status()).isEqualTo(Status.OPEN);
  }

  @Test
  void nobodyCanReviewTheirOwnAccess() throws IOException {
    importOn(START, EXTRA_ACCESS);
    assertThatThrownBy(() -> on(START).decide(only().id(), new Decision(true, "AChen", "I need it")))
        .hasMessage("You cannot review your own access");
    assertThat(only().status()).isEqualTo(Status.OPEN);
  }

  @Test
  void aDecisionNeedsAChoiceANameAndAReason() throws IOException {
    importOn(START, EXTRA_ACCESS);
    int id = only().id();
    assertThatThrownBy(() -> on(START).decide(id, new Decision(null, "eroy", "x"))).hasMessageContaining("Choose");
    assertThatThrownBy(() -> on(START).decide(id, new Decision(true, " ", "x"))).hasMessageContaining("account name");
    assertThatThrownBy(() -> on(START).decide(id, new Decision(true, "eroy", null))).hasMessageContaining("reason");
  }

  @Test
  void aBadFileChangesNothing() throws IOException {
    importOn(START, EXTRA_ACCESS);
    assertThatThrownBy(() -> importOn(START.plusDays(1), "broken row")).isInstanceOf(BadFileException.class);
    assertThat(only().status()).isEqualTo(Status.OPEN);
  }

  @Test
  void theSampleFilesShowEveryRule() throws IOException {
    SampleFiles.createIfMissing(folder, START);
    ImportResult result = on(START).importAccounts();
    assertThat(result.accounts()).isEqualTo(10);
    assertThat(repository.all()).extracting(Finding::rule).contains(Rule.values());
  }
}
