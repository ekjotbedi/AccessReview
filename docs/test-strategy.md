# Test strategy

## Goal

A missed problem leaves risky access in place, and a false one wastes a reviewer's time. Most tests are about the exact line between the two.

| Level | Tests | What it covers |
|---|---|---|
| Rules | `AccessRulesTest` | Each rule, including day 90 against day 91 and missing dates |
| Files | `AccountFilesTest` | Every column, bad values, repeated names, the wrong file |
| Service and database | `ReviewServiceTest` | Life of a finding over several imports, using real SQL in memory |
| API | `ReviewControllerTest` | Requests, responses and error messages |
| Whole app | `AccessReviewApplicationTest` | Spring Boot starts, runs the import and answers a request |

GitHub Actions runs all of them on every push, then starts the finished app and its Docker image and asks each for data.

## Checks by hand before a release

1. Open a finding and press **Remove access** with no name. A message explains what is missing.
2. Enter the same name as the account. The app refuses.
3. Enter another name and a reason. The finding moves to **Remove access**, and its history shows the change.
4. Narrow the window to phone width. Nothing scrolls sideways.

## Not covered

Automated browser tests, large files and many reviewers at once.
