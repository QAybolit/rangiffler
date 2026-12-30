from pathlib import Path
import re
import shlex

from hook_result import block


def guard(event):
    command = event["tool_input"]["command"]
    if event["tool_name"] == "apply_patch":
        for path in re.findall(r"^\*\*\* (?:Add File|Update File|Delete File|Move to): (.*)$", command, re.M):
            if ".codex" in Path(path).resolve().parts:
                block("Codex configuration is protected.")
        if re.search(r"^\*\*\* Delete File:", command, re.M):
            block("File deletion is disabled.")
        return
    lexer = shlex.shlex(command, posix=True, punctuation_chars=";&|()\n")
    lexer.whitespace = " \t\r"
    lexer.whitespace_split = True
    lexer.commenters = ""
    args = []
    try:
        for token in list(lexer) + [";"]:
            if re.fullmatch(r"[;&|()\n]+", token):
                check_command(args)
                args = []
            elif not args and re.match(r"\w+=", token):
                continue
            else:
                args.append(token)
    except ValueError:
        block("Cannot parse command for project safety checks.")


def check_command(args):
    if not args:
        return
    name = Path(args[0]).name
    words = args[1:]
    if name in "rm unlink rmdir shred truncate eval env xargs".split():
        block("Restricted command: " + name)
    if name in ("bash", "sh", "zsh", "python", "python3", "node", "perl", "ruby") and any(
            flag in words for flag in ("-c", "-e", "-lc", "--eval")):
        block("Inline interpreter commands are restricted.")
    if name == "git":
        while words and words[0].startswith("-"):
            words = words[2:] if words[0] in ("-C", "-c", "--git-dir", "--work-tree") else words[1:]
    if name == "git" and words and (words[0] in {"push", "send-pack", "clean", "rm", "restore"}
                          or {"reset", "--hard"} <= set(words)
                          or {"checkout", "--"} <= set(words)
                          or ("remote" in words and set(words) & {"add", "set-url"})
                          or ("config" in words and any("alias." in w for w in words))):
        block("Restricted Git operation.")
    if name == "gh" and ("api" in words or ("pr" in words and set(words) & {"create", "merge"})
                         or {"repo", "sync"} <= set(words)):
        block("Restricted GitHub operation.")
    if name == "docker" and ({"volume", "rm"} <= set(words) or {"system", "prune"} <= set(words)
                              or ("down" in words and set(words) & {"-v", "--volumes"})):
        block("Docker data deletion is disabled.")
    if (name == "find" and ("-delete" in words or "-exec" in words and "rm" in words)
            or name == "rsync" and any(w.startswith(("--delete", "--remove-source-files")) for w in words)):
        block("File deletion is disabled.")
