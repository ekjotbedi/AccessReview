package dev.ekjot.accessreview;

import static org.assertj.core.api.Assertions.assertThat;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;

/** Starts the whole app the way a user would, then asks it for the findings from the first import. */
@SpringBootTest(
    webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
    properties = {"spring.datasource.url=jdbc:h2:mem:app", "access-review.folder=./target/test-data"})
class AccessReviewApplicationTest {

  @Value("${local.server.port}")
  private int port;

  @Test
  void theAppStartsAndImportsTheSampleFiles() throws Exception {
    HttpRequest request = HttpRequest.newBuilder(URI.create("http://localhost:" + port + "/api/findings")).build();
    HttpResponse<String> response = HttpClient.newHttpClient().send(request, HttpResponse.BodyHandlers.ofString());
    assertThat(response.statusCode()).isEqualTo(200);
    assertThat(response.body()).contains("svc-payments", "SERVICE_PASSWORD_OLD");
    assertThat(response.body()).containsPattern("\"dueOn\":\"\\d{4}-\\d{2}-\\d{2}\""); // the web page needs dates as text
  }
}
