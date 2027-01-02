from pathlib import Path

from hook_result import run


def compile_frontend(files):
    module = Path("rfr-gql-client")
    frontend = [Path(path) for path in sorted(files)
                if path.startswith("rfr-gql-client/") and path.endswith((".ts", ".tsx"))]
    if frontend:
        run(["npx", "--no-install", "tsc", "--noEmit"], module)
        existing = [str(path.relative_to(module)) for path in frontend if path.is_file()]
        if existing:
            run(["npx", "--no-install", "eslint", "--report-unused-disable-directives",
                 "--max-warnings", "0", "--", *existing], module)
