
# AUTOPILOT AUDIT PROTOCOL

## Purpose

Every task must be audited before implementation.

The CURRENT marker identifies the task to process, not proof
that previous tasks have been completed correctly.

Source code and actual test results are authoritative.

## Audit rules

For each requirement in the current task:

1. Locate the relevant source files.
2. Inspect the actual implementation.
3. Inspect the relevant tests.
4. Compare the implementation against the requirement.
5. Assign one status:

    - IMPLEMENTED: correct implementation exists.
    - PARTIAL: some requirements are missing.
    - MISSING: implementation does not exist.
    - UNVERIFIED: implementation exists but cannot be validated.

Never assume that a feature works just because a class,
function, screen or test exists.

## Implementation rules

- IMPLEMENTED: preserve the code and validate it.
- PARTIAL: implement only missing functionality.
- MISSING: implement the complete requirement.
- UNVERIFIED: investigate and validate before deciding.

Never rewrite working code merely to produce changes.

Never remove existing functionality unless the task explicitly
requires its removal.

Preserve existing architecture and naming conventions.

## Testing rules

Run the Android build and unit tests:

    .\gradlew.bat assembleDebug
    .\gradlew.bat test

Also run relevant additional tests.

Never report a test as successful unless it was executed.

Do not advance the CURRENT marker if validation fails.

Do not hide failures by weakening tests.

## Database safety

Database schema changes require special care.

Before a migration:
- Inspect the actual existing schema.
- Inspect migration history.
- Identify all data that must be preserved.
- Check migration compatibility.
- Use fake data in migration tests.

Stop for human approval before CLOUD PREFERRED tasks.

Never use destructive migrations to bypass migration problems.

## Git safety

Never commit or push.

Never discard user changes.

Do not modify unrelated files.

The human reviews and commits each completed task.

## Progress recovery

If a task is interrupted:

1. Read AGENT_PROGRESS.md.
2. Read the current task again.
3. Inspect git status and git diff.
4. Audit the source code again.
5. Determine what was actually completed.
6. Continue only with missing work.

Never blindly restart implementation.

Never assume a previous AI session completed something.

## Completion report

Record:
- Task number and title.
- Initial audit classification.
- Requirements already implemented.
- Requirements added or corrected.
- Files inspected.
- Files modified.
- Tests actually executed.
- Build result.
- Remaining issues.

A task is complete only after successful validation.
