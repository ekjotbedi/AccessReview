package dev.ekjot.accessreview;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Reads the two input files. A bad row stops the import, because skipping it could hide a risky account. */
public final class AccountFiles {

  static final String ACCOUNT_HEADER =
      "sAMAccountName,department,title,type,owner,enabled,lastLogon,passwordLastSet,memberOf";
  static final String ROLE_HEADER = "title,group";

  private AccountFiles() {}

  public static List<Account> readAccounts(Path file) throws IOException {
    List<Account> accounts = new ArrayList<>();
    Set<String> seen = new HashSet<>();
    for (String[] row : rows(file, ACCOUNT_HEADER)) {
      if (row[0].isEmpty() || !seen.add(row[0].toLowerCase())) {
        throw new BadFileException(file, "has a missing or repeated account name: \"" + row[0] + "\"");
      }
      accounts.add(new Account(
          row[0], row[1], row[2], row[3].equals("service"), row[4], yesOrNo(file, row[5]),
          date(file, row[6]), date(file, row[7]), groups(row[8])));
    }
    return accounts;
  }

  public static Map<String, Set<String>> readRoles(Path file) throws IOException {
    Map<String, Set<String>> allowed = new HashMap<>();
    for (String[] row : rows(file, ROLE_HEADER)) {
      allowed.computeIfAbsent(row[0], title -> new HashSet<>()).add(row[1]);
    }
    return allowed;
  }

  private static List<String[]> rows(Path file, String header) throws IOException {
    List<String> lines = Files.readAllLines(file);
    if (lines.isEmpty() || !lines.get(0).trim().equals(header)) {
      throw new BadFileException(file, "must start with the columns " + header);
    }
    int columns = header.split(",").length;
    List<String[]> rows = new ArrayList<>();
    for (int i = 1; i < lines.size(); i++) {
      if (lines.get(i).isBlank()) {
        continue;
      }
      String[] row = Arrays.stream(lines.get(i).split(",", -1)).map(String::trim).toArray(String[]::new);
      if (row.length != columns) {
        throw new BadFileException(file, "needs " + columns + " columns on line " + (i + 1));
      }
      rows.add(row);
    }
    return rows;
  }

  private static List<String> groups(String text) {
    return Arrays.stream(text.split(";")).map(String::trim).filter(group -> !group.isEmpty()).distinct().toList();
  }

  private static boolean yesOrNo(Path file, String text) {
    return switch (text.toLowerCase()) {
      case "true" -> true;
      case "false" -> false;
      default -> throw new BadFileException(file, "needs true or false, not \"" + text + "\"");
    };
  }

  private static LocalDate date(Path file, String text) {
    try {
      return text.isEmpty() ? null : LocalDate.parse(text);
    } catch (DateTimeParseException error) {
      throw new BadFileException(file, "needs dates like 2026-12-31, not \"" + text + "\"");
    }
  }
}
