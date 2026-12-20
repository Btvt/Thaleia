
import re
import subprocess
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parent

PROGRESS_FILE = ROOT / "AGENT_PROGRESS.md"
PROMPTS_FILE = ROOT / "PROMPTS_LOCAL.md"
INSTRUCTIONS_FILE = ROOT / "AUTOPILOT_INSTRUCTIONS.md"

# Start conservatively. Increase only after successful testing.
MAX_TASKS_PER_RUN = 1

# Replace this with the exact model identifier shown by:
# opencode models ollama
MODEL = "ollama/qwen3-coder:32k"

AGENT = "build"


def read_file(path):
    if not path.exists():
        raise RuntimeError(f"Missing file: {path.name}")

    return path.read_text(encoding="utf-8")


def get_current_task():
    content = read_file(PROMPTS_FILE)

    match = re.search(
        r"### CURRENT ###\s*#\s*(\d+\.\d+)\s+(.+)",
        content
    )

    if not match:
        raise RuntimeError(
            "Cannot identify CURRENT task in PROMPTS_LOCAL.md"
        )

    return match.group(1), match.group(2).strip()


def get_progress_status():
    content = read_file(PROGRESS_FILE)

    match = re.search(
        r"## Current task\s+(.+)",
        content
    )

    if not match:
        raise RuntimeError(
            "Cannot identify current task in AGENT_PROGRESS.md"
        )

    return match.group(1).strip()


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

    if branch == "main":
        raise RuntimeError(
            "Refusing to run on main branch."
        )

    if not branch:
        raise RuntimeError("Cannot identify Git branch.")

    status = git("status", "--porcelain")

    if status:
        raise RuntimeError(
            "Working tree is not clean.\n"
            "Commit or resolve existing changes first:\n"
            + status
        )

    print(f"Git branch: {branch}")
    print("Working tree: clean")


def run_one_task(task_id, task_title):
    prompt = """
Read AUTOPILOT_INSTRUCTIONS.md, AGENTS.md, SPEC.md,
PROMPTS_LOCAL.md and AGENT_PROGRESS.md.

Implement exactly the task currently marked CURRENT
in PROMPTS_LOCAL.md.

The expected task is:

TASK ID: {task_id}
TASK TITLE: {task_title}

Before implementation, verify that this is still the
first incomplete task.

Read the task description completely.

Edit actual project files. Do not merely print code
or implementation instructions.

Follow AUTOPILOT_INSTRUCTIONS.md strictly.

Run the required tests and Android build.
Inspect git diff.
Commit only after successful validation.

Update AGENT_PROGRESS.md and PROMPTS_LOCAL.md
only after successful commit.

Do not push to remote.

Stop after this one task.
""".format(
        task_id=task_id,
        task_title=task_title
    )

    command = [
        "opencode",
        "run",
        "--dir",
        str(ROOT),
        "--model",
        MODEL,
        "--agent",
        AGENT,
        prompt
    ]

    print("\n" + "=" * 65)
    print(f"Starting task {task_id}: {task_title}")
    print("=" * 65 + "\n")

    result = subprocess.run(
        command,
        cwd=ROOT
    )

    return result.returncode


def verify_task(before_task, before_commit):
    after_task = get_current_task()
    after_commit = git("rev-parse", "HEAD")

    if after_task[0] == before_task[0]:
        raise RuntimeError(
            "CURRENT marker did not advance. "
            "Task is not considered completed."
        )

    if after_commit == before_commit:
        raise RuntimeError(
            "No new Git commit was created. "
            "Task is not considered completed."
        )

    status = git("status", "--porcelain")

    if status:
        raise RuntimeError(
            "Working tree is not clean after task.\n"
            + status
        )

    print("\nTask verification passed.")
    print(f"Completed: {before_task[0]}")
    print(f"Next task: {after_task[0]} - {after_task[1]}")
    print(f"Commit: {after_commit}")

    return True


def main():
    print("THALEIA AUTOPILOT")
    print("================")

    for required in (
        INSTRUCTIONS_FILE,
        PROGRESS_FILE,
        PROMPTS_FILE
    ):
        if not required.exists():
            raise RuntimeError(
                f"Required file missing: {required.name}"
            )

    check_initial_state()

    for iteration in range(MAX_TASKS_PER_RUN):
        task_id, task_title = get_current_task()

        print(f"\nNext task: {task_id} - {task_title}")

        before_commit = git("rev-parse", "HEAD")
        before_task = (task_id, task_title)

        exit_code = run_one_task(task_id, task_title)

        if exit_code != 0:
            raise RuntimeError(
                f"OpenCode exited with code {exit_code}. "
                "Stopping without starting another task."
            )

        verify_task(before_task, before_commit)

    print("\nAutopilot finished successfully.")
    print("No remote push was performed.")


if __name__ == "__main__":
    try:
        main()
    except KeyboardInterrupt:
        print("\nInterrupted by user.")
        sys.exit(130)
    except Exception as error:
        print(f"\nAUTOPILOT STOPPED: {error}")
        sys.exit(1)
