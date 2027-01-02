---
name: rfr-failure-analysis
description: Analyze failed rfr-e2e runs using the Allure report. Use when asked to investigate failures, a red run, or failures.md.
---

# Analyze rfr-e2e failures

## Check freshness

Before reading the report, compare the modification time of `rfr-e2e/build/reports/allure-report/allureReport/failures.md` with the latest modification time of any `*-result.json` in `rfr-e2e/build/allure-results` and the time of the latest commit (`git log -1 --format=%ct`). Inspect only filenames and metadata in the results directory.

The report must exist and be strictly newer than both timestamps. If it is missing, stale, or freshness cannot be confirmed, explain why and ask for the report to be rebuilt with `./gradlew :rfr-e2e:allureReport`. Stop until a fresh report is available.

## Investigate

1. Read `rfr-e2e/build/reports/allure-report/allureReport/failures.md`. Open only files linked from it. Follow links to failed test `*-result.json` files, fixture `*-container.json` files, retries, and global errors when available. Do not scan the contents of `allure-results`.
2. Classify each failure using the evidence. The classes are product bug, test bug, environment, and data. If evidence is insufficient, say so and identify what is missing.
3. Give the failed step and its message. For data failures, include the fixture SQL from the linked `*-container.json` or an attachment linked from it. For environment failures, include the network error from the stack trace. State when the report does not link to the required file.
4. Propose the next action for the established cause. For a product bug, draft a product issue. For a test bug, identify the file to fix. For an environment failure, give the command to start the stand. For a data failure, suggest the SQL correction.
5. Group failures with the same cause into one row listing all affected tests. Do not group failures solely because they share a status.

## Response format

Use a table with the columns "Test", "Class", "Evidence", and "Action". Link to the evidence files. Never infer a cause unsupported by the available files.
