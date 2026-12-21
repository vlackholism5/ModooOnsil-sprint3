import json
import pathlib
import tempfile
import unittest

from task import append_event, git, prepare, task_path, verify_scope


class WorktreeTest(unittest.TestCase):
    def test_explicit_base_preserves_dirty_tree_and_isolates_roles(self):
        with tempfile.TemporaryDirectory() as temp:
            root = pathlib.Path(temp) / "repo"
            root.mkdir()
            git("init", cwd=root)
            git("config", "user.email", "test@example.invalid", cwd=root)
            git("config", "user.name", "Harness Test", cwd=root)
            (root / "readme.md").write_text("baseline", encoding="utf-8")
            git("add", "readme.md", cwd=root)
            git("commit", "-m", "baseline", cwd=root)
            base = git("rev-parse", "HEAD", cwd=root)
            (root / "readme.md").write_text("unsaved", encoding="utf-8")
            with self.assertRaises(ValueError):
                prepare(root, 17, "frontend", base, False)
            roles = [prepare(root, 17, role, base, True) for role in ("planning", "frontend", "backend", "qa")]
            self.assertEqual(len({role["worktree"] for role in roles}), 4)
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


if __name__ == "__main__":
    unittest.main()
