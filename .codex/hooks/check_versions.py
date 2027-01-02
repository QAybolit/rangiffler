import json
from pathlib import Path
import sys

from hook_result import run


if __name__ == "__main__":
    event = json.load(sys.stdin)
    if not event.get("stop_hook_active"):
        run(["scripts/check-versions.sh"], Path(__file__).resolve().parents[2])
