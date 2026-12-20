package dev.ekjot.accessreview;

import java.time.Clock;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class AccessReviewApplication {

  public static void main(String[] args) {
    SpringApplication.run(AccessReviewApplication.class, args);
  }

  /** Passed in wherever today's date is needed, so tests can choose the date. */
  @Bean
  Clock clock() {
    return Clock.systemDefaultZone();
  }
}
