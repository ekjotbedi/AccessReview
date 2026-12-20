package dev.ekjot.accessreview;

import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.nio.file.Path;
import java.time.Clock;
import java.time.LocalDate;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.core.io.ClassPathResource;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.springframework.jdbc.datasource.init.ResourceDatabasePopulator;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

/** Sends HTTP requests through the controller, service and database. */
class ReviewControllerTest {

  @TempDir Path folder;
  private MockMvc web;

  @BeforeEach
  void start() throws Exception {
    DriverManagerDataSource database =
        new DriverManagerDataSource("jdbc:h2:mem:" + UUID.randomUUID() + ";DB_CLOSE_DELAY=-1", "sa", "");
    new ResourceDatabasePopulator(new ClassPathResource("schema.sql")).execute(database);
    SampleFiles.createIfMissing(folder, LocalDate.now());
    ReviewService service = new ReviewService(
        new FindingRepository(new JdbcTemplate(database)), Clock.systemDefaultZone(), folder.toString());
    web = MockMvcBuilders.standaloneSetup(new ReviewController(service)).setControllerAdvice(new ApiErrors()).build();
    web.perform(post("/api/imports")).andExpect(status().isOk());
  }

  private static String decision(String keep, String reviewer) {
    return "{\"keep\": " + keep + ", \"reviewer\": \"" + reviewer + "\", \"reason\": \"Checked\"}";
  }

  @Test
  void findingsAreListed() throws Exception {
    web.perform(get("/api/findings")).andExpect(status().isOk())
        .andExpect(content().string(containsString("\"rule\":\"SERVICE_PASSWORD_OLD\"")));
  }

  @Test
  void aDecisionIsSavedAndAppearsInTheHistory() throws Exception {
    web.perform(post("/api/findings/1/decision").contentType(MediaType.APPLICATION_JSON).content(decision("false", "mlee")))
        .andExpect(status().isOk()).andExpect(content().string(containsString("\"status\":\"TO_FIX\"")));
    web.perform(get("/api/findings/1/history")).andExpect(status().isOk())
        .andExpect(content().string(containsString("\"changedBy\":\"mlee\"")));
  }

  @Test
  void problemsComeBackAsClearMessages() throws Exception {
    web.perform(post("/api/findings/1/decision").contentType(MediaType.APPLICATION_JSON).content(decision("true", "")))
        .andExpect(status().isBadRequest()).andExpect(content().string(containsString("Enter your account name")));
    web.perform(get("/api/findings/999/history"))
        .andExpect(status().isNotFound()).andExpect(content().string(containsString("Finding 999 does not exist")));
  }
}
