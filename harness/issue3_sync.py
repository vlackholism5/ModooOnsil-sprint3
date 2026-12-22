"""Synchronize only the existing personal #3 Project card from local validation tasks."""
import argparse
import datetime
import json
import pathlib
import subprocess
import time


OWNER = "vlackholism5"
REPO = "vlackholism5/ModooOnsil-sprint3"
ISSUE = 3
BOARD = "modoo-sprint3"
TASKS = {"planning": "t_770cb22d", "frontend": "t_f9b51cdb", "backend": "t_b50ecbff", "qa": "t_ec75e99e"}
OUTPUT = pathlib.Path(__file__).resolve().parent.parent / "output/issue3-pilot/sync.json"


def run(*args):
    return subprocess.check_output(args, encoding="utf-8", timeout=30)


def synchronize():
    tasks = json.loads(run("docker", "exec", "modoo-hermes", "hermes", "kanban", "--board", BOARD, "list", "--json"))
    selected = {item["assignee"]: item for item in tasks if TASKS.get(item["assignee"]) == item["id"]}
    if set(selected) != set(TASKS):
        raise ValueError("Expected four explicitly mapped local cards")
    project = json.loads(run("gh", "project", "view", "1", "--owner", OWNER, "--format", "json"))
    if project["owner"]["login"] != OWNER or project["title"] != "ModooOnsil-sprint3" or project["public"]:
        raise ValueError("Unexpected project identity")
    items = json.loads(run("gh", "project", "item-list", "1", "--owner", OWNER, "--limit", "100", "--format", "json"))["items"]
    matches = [item for item in items if item.get("content", {}).get("number") == ISSUE and item.get("content", {}).get("repository") == REPO and item.get("content", {}).get("type") == "Issue"]
    if len(matches) != 1:
        raise ValueError("Expected a single personal #3 item")
    item = matches[0]
    before = item.get("status")
    states = {role: task["status"] for role, task in selected.items()}
    # Human owns Done/Backlog. Local validation alone cannot close the issue.
    target = "In Progress" if before == "Todo" else before
    if before == "Todo":
        fields = json.loads(run("gh", "project", "field-list", "1", "--owner", OWNER, "--format", "json"))["fields"]
        field = next(field for field in fields if field["name"] == "Status")
        option = next(option for option in field["options"] if option["name"] == target)
        run("gh", "project", "item-edit", "--id", item["id"], "--project-id", project["id"], "--field-id", field["id"], "--single-select-option-id", option["id"])
        verified_items = json.loads(run("gh", "project", "item-list", "1", "--owner", OWNER, "--limit", "100", "--format", "json"))["items"]
        target = next(v["status"] for v in verified_items if v["id"] == item["id"])
        if target != "In Progress":
            raise ValueError("Project status write could not be verified")
    return {"timestamp_utc": datetime.datetime.now(datetime.timezone.utc).isoformat(), "issue": ISSUE, "repository": REPO, "project_url": project["url"], "github_status": target, "previous_status": before, "changed": before != target, "mode": "one-way scoped local-to-project; human controls Done", "tasks": [{"role": role, "id": task["id"], "status": task["status"]} for role, task in selected.items()], "local_states": states, "result": "verified"}


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument("--watch", action="store_true")
    parser.add_argument("--interval", type=int, default=60)
    parser.add_argument("--cycles", type=int, default=1)
    args = parser.parse_args()
    if args.interval < 30 or args.cycles < 1:
        parser.error("interval >= 30 and cycles >= 1")
    for cycle in range(args.cycles if args.watch else 1):
        try:
            result = synchronize()
        except (ValueError, KeyError, StopIteration, subprocess.SubprocessError):
            result = {"timestamp_utc": datetime.datetime.now(datetime.timezone.utc).isoformat(), "issue": ISSUE, "result": "failed; inspect CLI permissions and task mapping"}
        OUTPUT.parent.mkdir(parents=True, exist_ok=True)
        temporary = OUTPUT.with_suffix(".tmp")
        temporary.write_text(json.dumps(result, indent=2), encoding="utf-8")
        temporary.replace(OUTPUT)
        print(json.dumps(result, ensure_ascii=False), flush=True)
        if args.watch and cycle + 1 < args.cycles:
            time.sleep(args.interval)
        if not args.watch and result["result"] != "verified":
            return 1
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
