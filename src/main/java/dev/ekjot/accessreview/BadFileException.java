package dev.ekjot.accessreview;

import java.nio.file.Path;

public class BadFileException extends RuntimeException {
  public BadFileException(Path file, String problem) {
    super(file.getFileName() + " " + problem);
  }
}
