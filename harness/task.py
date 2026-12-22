"""Prepare isolated Git worktrees and record minimal, local agent audit events."""
import argparse
import datetime
import json
import pathlib
import re
import subprocess
import sys


ROLES = json.loads(pathlib.Path(__file__).with_name("roles.json").read_text(encoding="utf-8"))
STATES = ("started", "blocked", "review", "passed", "failed", "handed-off")
CONFIG_RELATIVE = pathlib.PurePosixPath(".claude/workflow.json")


def load_config(root):
    """Read branch conventions from the repository's single source of truth.

    The harness must not carry its own copy of the branch pattern. A tool that
    falls back to a built-in default when the file is absent is how the rule
    silently forks: people read the document, tools follow the code, and the two
    drift apart. So a missing or unusable config is an error, not a default.
    """
    path = pathlib.Path(root).joinpath(*CONFIG_RELATIVE.parts)
    try:
        config = json.loads(path.read_text(encoding="utf-8"))
    except FileNotFoundError:
        raise ValueError(f"{CONFIG_RELATIVE} is missing; the harness does not guess branch conventions")
    except json.JSONDecodeError as error:
        raise ValueError(f"{CONFIG_RELATIVE} is not valid JSON: {error}")
    for section, key in (("git", "branchPattern"), ("roles", None)):
        if not isinstance(config.get(section), dict):
            raise ValueError(f'{CONFIG_RELATIVE} has no "{section}" section')
        if key and key not in config[section]:
            raise ValueError(f'{CONFIG_RELATIVE} has no "{section}.{key}"')
    return config


def branch_name(config, issue, role):
    """Build the role branch name from the configured pattern, then check it against the rules."""
    settings = config["git"]
    try:
        prefix = config["roles"][role]["prefix"]
    except KeyError:
        raise ValueError(f'{CONFIG_RELATIVE} has no "roles.{role}.prefix"')
    allowed = settings.get("commitPrefixes")
    if allowed and prefix not in allowed:
        raise ValueError(f'Role "{role}" maps to prefix "{prefix}", which is not in git.commitPrefixes')
    try:
        name = settings["branchPattern"].format(prefix=prefix, number=issue, slug=role)
    except KeyError as error:
        raise ValueError(f"git.branchPattern uses an unknown placeholder {error}")
    if settings.get("forbidSlashInBranch") and "/" in name:
        raise ValueError(f'Branch "{name}" contains "/", which git.forbidSlashInBranch disallows')
    if settings.get("requireIdentifier") and str(issue) not in name:
        raise ValueError(f'Branch "{name}" does not carry the issue identifier')
    return name


def git(*args, cwd=None):
    return subprocess.check_output(["git", *args], cwd=cwd, encoding="utf-8").strip()


def task_path(root, issue, role):
    if issue < 1 or role not in ROLES:
        raise ValueError("A positive issue number and a registered role are required")
    common = pathlib.Path(git("rev-parse", "--path-format=absolute", "--git-common-dir", cwd=root))
    return common / "modoo-harness" / f"{issue}-{role}"


def prepare(root, issue, role, base, allow_dirty, config=None):
    config = load_config(root) if config is None else config
    if git("status", "--porcelain", cwd=root) and not allow_dirty:
        raise ValueError("Working tree is dirty; review and commit a baseline, or explicitly use --allow-dirty-base")
    if not re.fullmatch(r"[0-9a-fA-F]{7,64}", base):
        raise ValueError("--base must be an explicit commit SHA")
    commit = git("rev-parse", "--verify", f"{base}^{{commit}}", cwd=root)
    directory = task_path(root, issue, role)
    directory.mkdir(parents=True, exist_ok=False)
    branch = branch_name(config, issue, role)
    worktree = root.parent / f"{root.name}-worktrees" / f"{issue}-{role}"
    try:
        worktree.parent.mkdir(parents=True, exist_ok=True)
        git("worktree", "add", "-b", branch, str(worktree), commit, cwd=root)
    except (OSError, subprocess.CalledProcessError):
        directory.rmdir()
        raise
    metadata = {"issue": issue, "role": role, "base": commit, "branch": branch, "worktree": str(worktree), "write": ROLES[role]["write"]}
    (directory / "task.json").write_text(json.dumps(metadata, indent=2), encoding="utf-8")
    append_event(directory, metadata, "started")
    return metadata


def append_event(directory, metadata, state):
    if state not in STATES:
        raise ValueError("Unknown event state")
    entry = {"time": datetime.datetime.now(datetime.timezone.utc).isoformat(), "issue": metadata["issue"], "role": metadata["role"], "state": state, "commit": git("rev-parse", "HEAD", cwd=metadata["worktree"])}
    with (directory / "events.jsonl").open("a", encoding="utf-8") as file:
        file.write(json.dumps(entry, ensure_ascii=False) + "\n")
    return entry


def read_metadata(directory):
    return json.loads((directory / "task.json").read_text(encoding="utf-8"))


def verify_scope(metadata):
    worktree = metadata["worktree"]
    paths = set(git("diff", "-z", "--name-only", "--no-renames", metadata["base"], "--", cwd=worktree).split("\0"))
    paths.update(git("ls-files", "-z", "--others", "--exclude-standard", cwd=worktree).split("\0"))
    paths.discard("")
    return sorted(path for path in paths if not any(path.startswith(prefix) for prefix in metadata["write"]))


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    commands = parser.add_subparsers(dest="command", required=True)
    for name in ("start", "record", "check", "show"):
        command = commands.add_parser(name)
        command.add_argument("issue", type=int)
        command.add_argument("role", choices=ROLES)
        if name == "start":
            command.add_argument("--base", required=True)
            command.add_argument("--allow-dirty-base", action="store_true")
        if name == "record":
            command.add_argument("state", choices=STATES[1:])
    args = parser.parse_args()
    root = pathlib.Path(git("rev-parse", "--show-toplevel"))
    try:
        if git("remote", "get-url", "origin", cwd=root).rstrip("/").removesuffix(".git") not in (
            "https://github.com/vlackholism5/ModooOnsil-sprint3",
            "git@github.com:vlackholism5/ModooOnsil-sprint3",
        ):
            raise ValueError("Run the harness from the personal ModooOnsil-sprint3 repository")
        directory = task_path(root, args.issue, args.role)
        if args.command == "start":
            result = prepare(root, args.issue, args.role, args.base, args.allow_dirty_base)
        else:
            metadata = read_metadata(directory)
            if args.command == "check":
                outside = verify_scope(metadata)
                print(json.dumps({"outside_scope": outside}))
                return int(bool(outside))
            if args.command == "record":
                if args.state in ("review", "passed", "handed-off") and verify_scope(metadata):
                    raise ValueError("Worktree has edits outside the role's scope")
                result = append_event(directory, metadata, args.state)
            else:
                result = {"task": metadata, "events": [json.loads(line) for line in (directory / "events.jsonl").read_text(encoding="utf-8").splitlines()]}
        print(json.dumps(result, indent=2, ensure_ascii=False))
        return 0
    except (OSError, ValueError, subprocess.CalledProcessError) as error:
        print(f"Harness: {error}", file=sys.stderr)
        return 1


if __name__ == "__main__":
    sys.exit(main())
