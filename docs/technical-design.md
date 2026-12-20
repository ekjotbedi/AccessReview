# Technical design

## Structure

```
accounts.csv, roles.csv  ->  ImportJob  ->  ReviewService  ->  FindingRepository  ->  H2
Angular page             ->  ReviewController  ->  ReviewService
```

| Class | Job |
|---|---|
| `AccountFiles` | Reads and checks the two input files |
| `AccessRules` | Decides what counts as a problem. Plain Java, with no Spring or database |
| `ReviewService` | Compares each import with what is already known, and records decisions |
| `FindingRepository` | All SQL |
| `ReviewController`, `ApiErrors` | The web API and its error messages |
| `ImportJob` | Runs the import at start and every night at 2:00 |

## Life of a finding

```mermaid
stateDiagram-v2
  [*] --> OPEN : found by an import
  OPEN --> TO_FIX : reviewer removes access
  OPEN --> APPROVED : reviewer keeps access
  TO_FIX --> FIXED : gone from the next import
  OPEN --> FIXED : gone from the next import
  APPROVED --> FIXED : gone from the next import
  APPROVED --> OPEN : 180 days passed
  FIXED --> OPEN : the problem came back
```

A reviewer can also change a decision between `TO_FIX` and `APPROVED`.

## API

| Method and path | Does |
|---|---|
| `GET /api/findings` | Lists every finding |
| `GET /api/findings/{id}/history` | Lists every change to one finding |
| `POST /api/findings/{id}/decision` | Keeps or removes access. Body: `keep`, `reviewer`, `reason` |
| `POST /api/imports` | Runs the import now |

Errors look like `{ "error": "You cannot review your own access" }`.

## Decisions

| Decision | Reason | What it costs |
|---|---|---|
| One bad row stops the whole import | Skipping a row could hide a risky account | Someone must correct the file first |
| The import runs in one transaction | A failure halfway changes nothing | The import holds its changes until the end |
| "Fixed" needs proof from a later import | A promise to remove access is not the same as removing it | A fix shows up a day later, or after a manual import |
| A missing date counts as old | Nobody can show the account was used or its password changed | A new account with no sign-in is reported |
| The date comes from a `Clock` | Tests can check day 90, day 91 and day 181 exactly | One more object to pass in |
| SQL through `JdbcTemplate`, not JPA | Two tables and seven short queries are easier to read as SQL | Rows are turned into objects by hand |

## Limits

- There is no login, so the reviewer types their own name. Real use needs single sign-on, and the "not your own access" rule depends on it.
- The app does not change Active Directory. It tracks the work for the people who do.
- Values in the input files cannot contain commas.
