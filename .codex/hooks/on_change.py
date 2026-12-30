import hashlib
import json
import os
from pathlib import Path
import subprocess
import sys

from compile_frontend import compile_frontend
from compile_java import compile_java
from guard import guard


def snapshot():
    files = {}
    for flags in (["diff", "--name-only", "--no-renames", "HEAD"], ["ls-files", "-o", "--exclude-standard"]):
        for path in subprocess.check_output(["git", *flags, "-z"]).decode().split("\0"):
            if path.endswith((".java", ".ts", ".tsx")):
                p = Path(path)
                files[path] = hashlib.sha256(p.read_bytes()).hexdigest() if p.is_file() and not p.is_symlink() else None
    return files


def main(event):
    before = event["hook_event_name"] == "PreToolUse"
    if before:
        guard(event)
    os.chdir(Path(__file__).resolve().parents[2])
    key = hashlib.sha256((event["session_id"] + event["tool_use_id"]).encode()).hexdigest()
    state = Path("build/codex-hooks") / key
    current = snapshot()
    if before:
        state.parent.mkdir(parents=True, exist_ok=True)
        state.write_text(json.dumps(current))
        return
    previous = json.loads(state.read_text()) if state.exists() else {}
    state.unlink(missing_ok=True)
    changed = {path for path in previous.keys() | current.keys()
               if path not in previous or path not in current or previous[path] != current[path]}
    compile_java(changed)
    compile_frontend(changed)


if __name__ == "__main__":
    main(json.load(sys.stdin))
