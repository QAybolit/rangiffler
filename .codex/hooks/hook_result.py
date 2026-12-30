import json
import subprocess
import sys


def block(reason):
    print(json.dumps({"decision": "block", "reason": reason}))
    sys.exit(0)


def run(command, cwd="."):
    result = subprocess.run(command, cwd=cwd, stdout=subprocess.PIPE, stderr=subprocess.STDOUT, text=True)
    if result.returncode:
        block(" ".join(command) + " failed\n" + "\n".join(result.stdout.splitlines()[-60:]))
