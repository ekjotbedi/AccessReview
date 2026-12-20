package dev.ekjot.accessreview;

import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/** Turns expected problems into a status code and one clear message. */
@RestControllerAdvice
public class ApiErrors {

  @ExceptionHandler(IllegalArgumentException.class)
  public ResponseEntity<Map<String, String>> badInput(IllegalArgumentException error) {
    return answer(HttpStatus.BAD_REQUEST, error);
  }

  @ExceptionHandler(NotFoundException.class)
  public ResponseEntity<Map<String, String>> notFound(NotFoundException error) {
    return answer(HttpStatus.NOT_FOUND, error);
  }

  @ExceptionHandler({IllegalStateException.class, BadFileException.class})
  public ResponseEntity<Map<String, String>> conflict(RuntimeException error) {
    return answer(HttpStatus.CONFLICT, error);
  }

  private static ResponseEntity<Map<String, String>> answer(HttpStatus status, RuntimeException error) {
    return ResponseEntity.status(status).body(Map.of("error", error.getMessage()));
  }
}
