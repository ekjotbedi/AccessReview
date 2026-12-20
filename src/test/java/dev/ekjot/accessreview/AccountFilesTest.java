package dev.ekjot.accessreview;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class AccountFilesTest {

  @TempDir Path folder;

  private Path accounts(String... rows) throws IOException {
    Path file = folder.resolve("accounts.csv");
    Files.writeString(file, AccountFiles.ACCOUNT_HEADER + "\n" + String.join("\n", rows) + "\n");
    return file;
  }

  @Test
  void readsEveryColumn() throws IOException {
    Account account = AccountFiles.readAccounts(
        accounts("svc-a, Technology ,,service,fwong,TRUE,,2026-12-31,Reports-Read; Admin;Admin", "")).get(0);
    assertThat(account).isEqualTo(new Account("svc-a", "Technology", "", true, "fwong", true, null,
        LocalDate.of(2026, 12, 31), List.of("Reports-Read", "Admin")));
  }

  @ParameterizedTest
  @CsvSource(delimiter = '|', value = {
      "a,Dept,Title,person,,yes,,,          | true or false",
      "a,Dept,Title,person,,true,31/12/26,, | dates like",
      "a,Dept,Title                         | 9 columns on line 2",
      ",Dept,Title,person,,true,,,          | missing or repeated",
  })
  void aBadRowStopsTheImport(String row, String message) throws IOException {
    Path file = accounts(row);
    assertThatThrownBy(() -> AccountFiles.readAccounts(file))
        .isInstanceOf(BadFileException.class).hasMessageContaining(message);
  }

  @Test
  void repeatedNamesAreFoundWhateverTheirCase() throws IOException {
    Path file = accounts("achen,D,T,person,,true,,,", "AChen,D,T,person,,true,,,");
    assertThatThrownBy(() -> AccountFiles.readAccounts(file)).hasMessageContaining("repeated");
  }

  @Test
  void theWrongFileIsRefused() throws IOException {
    Path file = Files.writeString(folder.resolve("roles.csv"), "name,email\na,b\n");
    assertThatThrownBy(() -> AccountFiles.readRoles(file)).hasMessageContaining("must start with the columns title,group");
  }
}
