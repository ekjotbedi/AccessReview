# AccessReview

[![CI](https://github.com/ekjotbedi/AccessReview/actions/workflows/ci.yml/badge.svg)](https://github.com/ekjotbedi/AccessReview/actions/workflows/ci.yml)

Finds system access that people and service accounts should not have, and records every decision to remove or keep it.

![A list of access problems, with one open to show its history and the form for a decision](docs/images/app.png)

All accounts are invented.

## What it does

A batch job reads an Active Directory export every night and looks for five problems:

| Problem | Days to fix |
|---|---|
| A disabled account still belongs to groups | 7 |
| A person belongs to a group their role does not need | 14 |
| A service account password is over 90 days old | 14 |
| A service account has no owner | 30 |
| Nobody has signed in for over 90 days | 30 |

A reviewer then removes or keeps the access and gives a reason. The app enforces four rules:

- Nobody can review their own access.
- Removed access counts as fixed only when a later import proves it.
- Approved access must be reviewed again after 180 days.
- Every change is kept in the history.

## Run it

You need [Docker](https://docs.docker.com/get-docker/).

```bash
docker build -t access-review .
docker run --rm -p 8080:8080 access-review
```

Open <http://localhost:8080>. Sample accounts are created on the first run.

## Work on it

You need Java 17 or later, Maven and Node.js 22.

```bash
cd web
npm install
npm run build        # puts the Angular app where Spring Boot serves it
cd ..
mvn spring-boot:run
```

Run the tests with `mvn test`. While working on the page, run `npm start` in `web` and open <http://localhost:4200>.

To use your own files, put `accounts.csv` and `roles.csv` in the `data` folder, with the same columns as the sample files.

## How it is built

| Part | Technology |
|---|---|
| Web page | Angular, TypeScript |
| API and nightly job | Java, Spring Boot |
| Database | H2, using SQL through Spring's `JdbcTemplate` |
| Tests | JUnit, AssertJ, MockMvc |
| Delivery | Docker, GitHub Actions |

## Documents

- [Technical design](docs/technical-design.md)
- [Test strategy](docs/test-strategy.md)
- [Guide: fixing each problem](docs/remediation-guide.md)
