
# Thaleia — Autonomous Development Progress

## Overall objective

Complete all tasks remaining in PROMPTS_LOCAL.md in their specified order.

Use one fresh OpenCode invocation per numbered task.

Before implementing each task:
1. Audit the existing source code.
2. Identify implemented, partially implemented and missing requirements.
3. Validate existing implementations.
4. Implement only what is missing.
5. Run the required tests and build.
6. Record actual results.

This file records verified progress, not assumptions.

The source code, Git history and actual test results are authoritative.
Never rely exclusively on this file or conversation history.

---

## Current task

**18.1 — Ovulation and fertile window (pure Kotlin)**

Status: READY FOR AUDIT

Initial audit: NOT PERFORMED

Implementation status: UNKNOWN

Validation status: NOT PERFORMED

Do not assume this task is missing or implemented.
Inspect the actual project before deciding what to do.

---

## Completed tasks

The following task is assumed completed based on the supplied project history.
Verify against source code and Git history when relevant.

- [x] 17.1 — Update SPEC.md for period-day model

---

## Tasks awaiting audit and validation

Every task below must be inspected before implementation.

A task is not considered completed merely because its implementation or tests appear to exist.

### 18 — Ovulation, phases and supportive messages

- [ ] 18.1 — Ovulation and fertile window estimate
- [ ] 18.2 — Add phase descriptions (English)
- [ ] 18.3 — Add phase descriptions (French) and parity test
- [ ] 18.4 — Show phase info and fertile days in the calendar
- [ ] 18.5 — Add cycle phases screen
- [ ] 18.6 — Add supportive messages and selection logic
- [ ] 18.7 — Show daily message on Home

### 19 — Pause tracking

- [ ] 19.1 — Add pause state and average exclusion
- [ ] 19.2 — Add pause tracking UI
- [ ] 19.3 — Include pause state in export and import

### 20 — Per-day data model

- [ ] 20.1 — Add period grouping from period days
- [ ] 20.2 — Add per-day entity and Room migration [CLOUD PREFERRED]
- [ ] 20.3 — Add repository API for period days
- [ ] 20.4 — Use derived periods in predictions
- [ ] 20.5 — Add day-based export and import format

### 21 — Day editing UI

- [ ] 21.1 — Add day bottom sheet
- [ ] 21.2 — Add day edit route and (+) button
- [ ] 21.3 — Add day edit form with defaults
- [ ] 21.4 — Add day removal with undo
- [ ] 21.5 — Remove start/end period flow
- [ ] 21.6 — Add day flow ViewModel tests

### 22 — Final period-day integration

- [ ] 22.1 — Mark period days from drag selection
- [ ] 22.2 — Update launcher shortcuts for period days
- [ ] 22.3 — Align reminders and late-cycle count with period days
- [ ] 22.4 — Drop old cycle tables [CLOUD PREFERRED]

---

## Historical tasks

Tasks 0.1 through 16.3 are assumed to belong to the already completed portion of the original project.

Their actual implementation status has not been independently audited by this progress file.

Do not redo them automatically.

If a later task depends on an earlier feature, inspect the relevant implementation and tests before making changes.

---

## Last verified commit

Task: 17.1

Commit hash: UNKNOWN — VERIFY WITH GIT

Commit message: UNKNOWN — VERIFY WITH GIT

Do not invent commit hashes or claim that a commit exists without checking Git history.

---

## Last execution

Task: None recorded.

Audit result: None recorded.

Implementation result: None recorded.

Build result: None recorded.

Unit test result: None recorded.

Additional test result: None recorded.

Files modified: None recorded.

---

## Validation requirements

For every task:

- Inspect the implementation before coding.
- Inspect existing tests.
- Run relevant tests.
- Run `.\gradlew.bat assembleDebug`.
- Run `.\gradlew.bat test`.
- Inspect `git diff`.
- Record actual results.
- Never weaken tests to make them pass.
- Never claim successful validation without executing it.

For UI tasks, manual verification on a physical Android device is required where practical.

For database tasks, migration tests and schema verification are required.

For export/import tasks, verify compatibility with all previously supported formats.

---

## Manual approval requirements

### Database migrations

Tasks marked CLOUD PREFERRED require human approval.

In particular:

- 20.2 — Add DayEntry and migrate existing data.
- 22.4 — Drop old Cycle and DayLog tables.

Before these tasks:
- Inspect the current schema.
- Inspect migration history.
- Explain the migration plan.
- Identify possible data-loss risks.
- Use fake data in migration tests.

Do not proceed without approval.

### Other sensitive changes

Review carefully:
- Export/import compatibility.
- Preservation of symptoms and notes.
- Pause/resume behavior.
- Reminder scheduling.
- Offline/privacy restrictions.

---

## Blockers

None currently recorded.

Record blockers here when encountered.

Do not silently skip blocked tasks.

---

## Git rules

- Work on dev or a feature branch.
- Never commit to main.
- Never commit or push automatically.
- Never discard user changes.
- The human reviews and commits each completed task.

A task can be marked complete after successful validation, even before the human commits it.

However, record its commit hash only after verifying the actual commit.

---

## Progress update rules

After each task:

1. Record its initial audit classification.
2. Record requirements already implemented.
3. Record what was implemented or corrected.
4. Record files inspected and modified.
5. Record tests actually executed and their results.
6. Record build results.
7. Record remaining issues.
8. Mark the task complete only after successful validation.
9. Advance CURRENT in PROMPTS_LOCAL.md to the next task.

If everything was already implemented, successful validation is sufficient to complete the task without unnecessary code changes.

If interrupted:
- Do not mark the task complete.
- Preserve the current source changes.
- Reinspect the working tree.
- Audit the task again before resuming.

---

## Next task

**18.1 — Ovulation and fertile window (pure Kotlin)**

Status: READY FOR AUDIT

No implementation or validation assumptions should be made before inspecting the project.
