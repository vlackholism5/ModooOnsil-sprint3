import json
import pathlib
import tempfile
import unittest

from task import append_event, branch_name, git, load_config, prepare, task_path, verify_scope


CONFIG = {
    "git": {
        "branchPattern": "{prefix}_issue-{number}-{slug}",
        "commitPrefixes": ["feat", "fix", "design", "refactor", "test", "docs", "chore"],
        "forbidSlashInBranch": True,
        "requireIdentifier": True,
    },
    "roles": {
        "planning": {"prefix": "docs"},
        "frontend": {"prefix": "feat"},
        "backend": {"prefix": "feat"},
        "qa": {"prefix": "test"},
    },
}


def write_config(root, config=CONFIG):
    path = root / ".claude"
    path.mkdir(exist_ok=True)
    (path / "workflow.json").write_text(json.dumps(config), encoding="utf-8")


class WorktreeTest(unittest.TestCase):
    def test_explicit_base_preserves_dirty_tree_and_isolates_roles(self):
        with tempfile.TemporaryDirectory() as temp:
            root = pathlib.Path(temp) / "repo"
            root.mkdir()
            git("init", cwd=root)
            git("config", "user.email", "test@example.invalid", cwd=root)
            git("config", "user.name", "Harness Test", cwd=root)
            write_config(root)
            (root / "readme.md").write_text("baseline", encoding="utf-8")
            git("add", "readme.md", cwd=root)
            git("commit", "-m", "baseline", cwd=root)
            base = git("rev-parse", "HEAD", cwd=root)
            (root / "readme.md").write_text("unsaved", encoding="utf-8")
            with self.assertRaises(ValueError):
                prepare(root, 17, "frontend", base, False)
            roles = [prepare(root, 17, role, base, True) for role in ("planning", "frontend", "backend", "qa")]
            self.assertEqual(len({role["worktree"] for role in roles}), 4)
            self.assertEqual(
                [role["branch"] for role in roles],
                ["docs_issue-17-planning", "feat_issue-17-frontend", "feat_issue-17-backend", "test_issue-17-qa"],
            )
            self.assertEqual((root / "readme.md").read_text(), "unsaved")
            frontend = roles[1]
            worktree = pathlib.Path(frontend["worktree"])
            (worktree / "frontend").mkdir()
            (worktree / "frontend" / "app.ts").write_text("test", encoding="utf-8")
            self.assertEqual(verify_scope(frontend), [])
            (worktree / "readme.md").write_text("out of scope", encoding="utf-8")
            self.assertEqual(verify_scope(frontend), ["readme.md"])
            directory = task_path(root, 17, "frontend")
            append_event(directory, frontend, "blocked")
            logs = [json.loads(line) for line in (directory / "events.jsonl").read_text().splitlines()]
            self.assertEqual([event["state"] for event in logs], ["started", "blocked"])
            self.assertEqual(logs[0]["commit"], base)
            self.assertEqual(set(logs[0]), {"time", "issue", "role", "state", "commit"})


class ConventionTest(unittest.TestCase):
    """The branch pattern must come from the config, never from a default inside the harness."""

    def test_missing_config_fails_instead_of_falling_back(self):
        with tempfile.TemporaryDirectory() as temp:
            root = pathlib.Path(temp)
            with self.assertRaises(ValueError) as caught:
                load_config(root)
            self.assertIn(".claude/workflow.json", str(caught.exception))

    def test_pattern_change_reaches_the_branch_name(self):
        changed = json.loads(json.dumps(CONFIG))
        changed["git"]["branchPattern"] = "{prefix}-{number}-{slug}"
        self.assertEqual(branch_name(changed, 7, "qa"), "test-7-qa")

    def test_slash_in_pattern_is_rejected(self):
        changed = json.loads(json.dumps(CONFIG))
        changed["git"]["branchPattern"] = "codex/issue-{number}-{slug}"
        with self.assertRaises(ValueError) as caught:
            branch_name(changed, 17, "qa")
        self.assertIn("forbidSlashInBranch", str(caught.exception))

    def test_unregistered_prefix_is_rejected(self):
        changed = json.loads(json.dumps(CONFIG))
        changed["roles"]["qa"]["prefix"] = "wip"
        with self.assertRaises(ValueError):
            branch_name(changed, 17, "qa")


if __name__ == "__main__":
    unittest.main()
