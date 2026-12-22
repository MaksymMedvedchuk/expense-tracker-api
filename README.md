# Expense Tracker API

REST API for tracking personal expenses.

## Local run

The application needs PostgreSQL 16, which runs in Docker:

```bash
docker compose up -d   # start PostgreSQL (data is kept in the postgres-data volume)
./gradlew bootRun      # start the application on http://localhost:8080
docker compose down    # stop PostgreSQL; add -v to delete the data as well
```

The connection is configured by environment variables; the defaults match `compose.yaml` and are for local development only.

| Variable | Default |
|---|---|
| `DB_URL` | `jdbc:postgresql://localhost:5432/expenses` |
| `DB_USERNAME` | `expenses` |
| `DB_PASSWORD` | `expenses` |

Hibernate never creates the schema (`spring.jpa.hibernate.ddl-auto=validate`): tables come only from Flyway migrations.

## Database migrations

The schema is versioned by Flyway; migrations run automatically when the application starts.

- Location: `src/main/resources/db/migration`
- Name: `V<N>__<snake_case_description>.sql`, where `N` is the next whole number, e.g. `V2__add_user_id_to_expenses.sql`
- A migration that is already committed is never edited: every change goes into a new migration.
  A Claude Code hook (`.claude/hooks/protect-migrations.sh`) blocks edits to existing migration files.

## Git Flow

- `main` — stable branch
- `feature/...` — new functionality
- `fix/...` — bug fixes
- `refactor/...` — refactoring
- `chore/...` — maintenance (build, CI, tooling)

If the work comes from a task in `tasks.md`, put its number after the prefix:
`feature/TASK-010-short-description`.

Direct pushes to `main` forbidden

## Commits

Use conventional commits:

- `feat:` — new functionality
- `fix:` — bug fix
- `refactor:` — refactoring
- `test:` — tests
- `chore:` — maintenance
- `docs:` — documentation

## Pull Requests

- Every change requires a PR
- PR requires review
- CI must be green
- PR should be ≤ 300 lines

## Code Style

Code style is checked by Checkstyle as part of `./gradlew build` — any violation fails the build locally and in CI.

- Run checks only: `./gradlew checkstyleMain checkstyleTest`
- Config: `config/checkstyle/checkstyle.xml` (based on Google Java Style, 4-space indent)
- Report: `build/reports/checkstyle/` (also uploaded as a CI artifact when the build fails)
- Rules are tightened gradually, each change in a separate PR

## Testing

Tests use JUnit 5 and AssertJ (no `assertEquals` / Hamcrest). They run with `./gradlew test` locally and as part of `./gradlew build` in CI.

- **Naming:** `methodName_shouldExpectedBehavior_whenCondition` — hybrid snake_case: camelCase parts separated by `_`,
  e.g. `constructor_shouldThrowException_whenAmountIsNull`, `equals_shouldIgnoreScale_whenAmountsAreNumericallyEqual`.
  `_whenCondition` may be omitted when there is no condition. Helper methods in tests stay plain camelCase.
  Checkstyle allows `_` in method names only under `src/test`.
- **Structure:** given / when / then, separated by blank lines, without `// given` comments.
  For exceptions use `assertThatThrownBy`, which combines when and then.
- **One logical assert block:** several `assertThat` in a row are fine if they verify one behavior.
- Test behavior, not implementation.
