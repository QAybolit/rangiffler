from hook_result import run


def compile_java(files):
    tasks = set()
    for path in files:
        module, _, relative = path.partition("/")
        if module in ("rfr-api", "rfr-auth", "rfr-e2e") and relative.endswith(".java"):
            test = module == "rfr-e2e" or relative.startswith("src/test/")
            tasks.add(":" + module + (":compileTestJava" if test else ":compileJava"))
    if tasks:
        run(["./gradlew", "--console=plain", "-q", *sorted(tasks)])
