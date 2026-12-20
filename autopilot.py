
import re
import subprocess
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parent

PROGRESS_FILE = ROOT / "AGENT_PROGRESS.md"
PROMPTS_FILE = ROOT / "PROMPTS_LOCAL.md"
INSTRUCTIONS_FILE = ROOT / "AUTOPILOT_INSTRUCTIONS.md"
AUDIT_FILE = ROOT / "AUTOPILOT_AUDIT.md"

MODEL = "ollama/qwen3-coder-32k:latest"
AGENT = "build"

# One task per execution. Review and commit before running again.
MAX_TASKS_PER_RUN = 1


def read_file(path):
    if not path.exists():
        raise RuntimeError(f"Missing file: {path.name}")
    return path.read_text(encoding="utf-8")


def get_current_task():
    content = read_file(PROMPTS_FILE)

    markers = list(re.finditer(
        r"(?m)^### CURRENT ###\s*$",
        content
    ))

    if len(markers) != 1:
        raise RuntimeError(
            f"Expected exactly one CURRENT marker, found {len(markers)}. "
            "Fix PROMPTS_LOCAL.md before continuing."
        )

    remaining = content[markers[0].end():]

    match = re.search(
        r"(?m)^\s*#\s+(\d+\.\d+)\s+(.+?)\s*$",
        remaining
    )

    if not match:
        raise RuntimeError(
            "Cannot find a task immediately after CURRENT marker."
        )

    return match.group(1), match.group(2).strip()


def git(*args):
    result = subprocess.run(
        ["git", *args],
        cwd=ROOT,
        text=True,
        capture_output=True
    )

    if result.returncode != 0:
        raise RuntimeError(
            f"Git command failed: {' '.join(args)}\n"
            f"{result.stderr}"
        )

    return result.stdout.strip()


def check_initial_state():
    branch = git("branch", "--show-current")

    if not branch or branch == "main":
        raise RuntimeError(
            "Must run on a development branch, never main."
        )

    status = git("status", "--porcelain")

    if status:
        raise RuntimeError(
            "Working tree is not clean.\n"
            "Review and commit or resolve previous changes first:\n"
            + status
        )

    print(f"Branch: {branch}")
    print("Working tree: clean")


def check_cloud_preferred(task_title):
    if "CLOUD PREFERRED" in task_title.upper():
        raise RuntimeError(
            "This task is marked CLOUD PREFERRED. "
            "Autopilot will not run it with the local model. "
            "Use a cloud model and review the migration carefully."
        )


def build_prompt(task_id, task_title):
    return f"""
You are working on the Android project Thaleia.

Your task is to audit and, if necessary, complete ONE task.

TASK ID: {task_id}
TASK TITLE: {task_title}

MANDATORY READING
Read these files completely:
- AGENTS.md
- SPEC.md
- PROMPTS_LOCAL.md
- AUTOPILOT_INSTRUCTIONS.md
- AUTOPILOT_AUDIT.md
- AGENT_PROGRESS.md

IMPORTANT: Do not assume previous progress information is correct.
The source code and actual test results are authoritative.

STEP 1 - IDENTIFY THE TASK

Find the task currently marked CURRENT in PROMPTS_LOCAL.md.

Verify that its ID and title match:
{task_id} - {task_title}

If they do not match, stop.

Read the COMPLETE task description.

STEP 2 - AUDIT BEFORE CODING

Inspect the existing source code, tests, database schema,
resources and relevant project configuration.

Break the task into individual requirements.

For every requirement, determine whether it is:

- IMPLEMENTED
- PARTIAL
- MISSING
- UNVERIFIED

Do not rely only on class names, existing tests or progress notes.
Inspect the actual implementation.

Report the audit findings briefly.

STEP 3 - IMPLEMENT ONLY WHAT IS MISSING

If everything is implemented:
- Do not rewrite working code.
- Validate the existing implementation.
- Fix only problems discovered during validation.

If partially implemented:
- Preserve working code.
- Implement only missing or incorrect requirements.

If missing:
- Implement the task according to its complete description.

IMPORTANT:
You MUST edit the actual project files.
Never answer with code snippets instead of editing files.
Do not merely describe what should be done.

Do not change unrelated functionality.
Do not add dependencies without permission.
Never weaken or delete tests to make them pass.

STEP 4 - VALIDATE

Run:

    .\\gradlew.bat assembleDebug
    .\\gradlew.bat test

Run additional relevant tests when necessary.

If a command fails:
- Investigate the failure.
- Fix problems caused by this task.
- Rerun the relevant tests.

Never claim that a test passed unless you actually ran it.

If validation cannot be completed, STOP.
Do not advance CURRENT.

STEP 5 - REVIEW

Inspect your changes using git diff.

Check:
- No unrelated modifications.
- No accidental deletion of user data.
- No privacy rule violations.
- No missing translations.
- No unnecessary dependencies.
- No generated secrets or local configuration files.

STEP 6 - UPDATE PROGRESS

Only after successful implementation or successful validation
of an already implemented task:

1. Update AGENT_PROGRESS.md with:
   - Task ID and title.
   - Initial audit result.
   - Requirements already implemented.
   - Work performed, if any.
   - Files inspected and modified.
   - Tests executed and actual results.
   - Build result.
   - Remaining issues.

2. Move the single CURRENT marker in PROMPTS_LOCAL.md
   to the next task.

3. Do not delete the completed task description.

4. Do not mark the next task as completed.

If this is the last task, do not invent a next task.
Record that all tasks are complete.

STEP 7 - STOP

Do NOT:
- Commit.
- Push.
- Start another task.
- Modify unrelated files.
- Output large source files in chat.

The human will inspect git diff and commit manually.

At the end, provide a concise report:
- Task ID and title.
- Initial audit classification.
- Implemented requirements.
- Tests and build results.
- Files changed.
- Next CURRENT task.

If interrupted or uncertain, preserve the current state and explain
exactly what remains to be done.
"""


def run_one_task(task_id, task_title):
    prompt = build_prompt(task_id, task_title)

    command = [
        r"C:\Users\Paper\AppData\Roaming\npm\opencode.cmd",
        "run",
        "--dir",
        str(ROOT),
        "--model",
        MODEL,
        "--agent",
        AGENT,
        "--",
        prompt
    ]

    print("\n" + "=" * 65)
    print(f"Auditing task {task_id}: {task_title}")
    print("=" * 65 + "\n")

    return subprocess.run(
        command,
        cwd=ROOT
    ).returncode


def verify_task(before_task):
    after_task = get_current_task()

    if after_task[0] == before_task[0]:
        raise RuntimeError(
            "CURRENT marker did not advance. "
            "Task has NOT been accepted as complete."
        )

    progress = git("status", "--porcelain")

    if not progress:
        raise RuntimeError(
            "No project changes or progress updates were detected."
        )

    print("\n" + "=" * 65)
    print("TASK VALIDATION CHECK")
    print("=" * 65)

    print(f"Completed: {before_task[0]} - {before_task[1]}")
    print(f"Next task: {after_task[0]} - {after_task[1]}")

    print("\nChanged files:")
    print(git("status", "--short"))

    print("\nDiff summary:")
    print(git("diff", "--stat"))

    print("\nAutopilot stopped successfully.")
    print("No commit or push was performed.")
    print("Review changes and commit manually.")

    return True


def main():
    print("THALEIA AUTOPILOT")
    print("================")

    for required in (
        INSTRUCTIONS_FILE,
        PROGRESS_FILE,
        PROMPTS_FILE,
        AUDIT_FILE
    ):
        if not required.exists():
            raise RuntimeError(
                f"Required file missing: {required.name}"
            )

    check_initial_state()

    for _ in range(MAX_TASKS_PER_RUN):
        task_id, task_title = get_current_task()

        check_cloud_preferred(task_title)

        print(f"\nCurrent task: {task_id} - {task_title}")

        before_task = (task_id, task_title)

        exit_code = run_one_task(task_id, task_title)

        if exit_code != 0:
            raise RuntimeError(
                f"OpenCode exited with code {exit_code}. "
                "Inspect the working tree before resuming."
            )

        verify_task(before_task)
        changed_files = set(
            git("diff", "--name-only").splitlines()
        )

        required_updates = {
            "PROMPTS_LOCAL.md",
            "AGENT_PROGRESS.md"
        }

        missing_updates = required_updates - changed_files

        if missing_updates:
            raise RuntimeError(
                "Required progress files were not updated: "
                + ", ".join(sorted(missing_updates))
            )

        git("diff", "--check")
        print("\nAUTOPILOT FINISHED.")


if __name__ == "__main__":
    try:
        main()

    except KeyboardInterrupt:
        print("\nInterrupted by user.")
        sys.exit(130)

    except Exception as error:
        print(f"\nAUTOPILOT STOPPED: {error}")
        sys.exit(1)
