package dev.ekjot.accessreview;

import java.io.IOException;
import java.nio.file.Path;
import java.time.Clock;
import java.time.LocalDate;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/** Runs the import when the app starts, and again every night. */
@Component
public class ImportJob {

  private static final Logger log = LoggerFactory.getLogger(ImportJob.class);

  private final ReviewService service;
  private final Clock clock;
  private final Path folder;

  public ImportJob(ReviewService service, Clock clock, @Value("${access-review.folder}") String folder) {
    this.service = service;
    this.clock = clock;
    this.folder = Path.of(folder);
  }

  @EventListener(ApplicationReadyEvent.class)
  public void runAtStart() throws IOException {
    SampleFiles.createIfMissing(folder, LocalDate.now(clock));
    run();
  }

  @Scheduled(cron = "${access-review.schedule}")
  public void run() {
    try {
      log.info("Import finished: {}", service.importAccounts());
    } catch (RuntimeException error) {
      // Yesterday's findings stay in place, so the app keeps working until the file is corrected.
      log.error("Import failed, nothing was changed: {}", error.getMessage(), error);
    }
  }
}
