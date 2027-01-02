"""Reject new or unclassified Gradle failures after generating the Allure report."""

import argparse
import json
from collections import Counter
from pathlib import Path
from xml.etree import ElementTree


def problems(report, gradle):
    results = [
        json.loads(path.read_text())
        for path in (report / "data/test-results").glob("*.json")
    ]
    results = [result for result in results if not result.get("isRetry")]
    suites = [ElementTree.parse(path).getroot() for path in gradle.glob("TEST-*.xml")]
    errors = []
    if not results or not suites:
        errors.append("Allure or Gradle test results are missing")
    if json.loads((report / "widgets/globals.json").read_text())["errors"]:
        errors.append("Allure reported global errors")
    expected = Counter()
    for suite in suites:
        cases = suite.findall("testcase")
        failed = [case for case in cases if case.find("failure") is not None or case.find("error") is not None]
        if len(failed) != int(suite.get("failures", "0")) + int(suite.get("errors", "0")):
            errors.append(f"Gradle suite has unaccounted failures: {suite.get('name')}")
        expected.update((case.get("classname"), case.get("name")) for case in failed)
    actual = Counter()
    for result in results:
        if result.get("status") not in ("failed", "broken"):
            continue
        name = result.get("fullName", "").rsplit(".", 1)[0]
        actual.update([(name, result.get("name"))])
        issue = result.get("resolutionIssue") or {}
        if result.get("resolution") != "issue" or not issue.get("id") or not issue.get("type"):
            errors.append(f"New failure: {result.get('fullName')} ({result.get('name')})")
        else:
            print(f"Known issue {issue['type']} #{issue['id']}: {result.get('fullName')}")
    if actual != expected:
        errors.append(f"Gradle and Allure failures differ: Gradle {dict(expected)}, Allure {dict(actual)}")
    return errors


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("report", type=Path)
    parser.add_argument("gradle", type=Path)
    args = parser.parse_args()
    try:
        errors = problems(args.report, args.gradle)
    except (OSError, ValueError, KeyError, ElementTree.ParseError) as error:
        errors = [f"Cannot validate test results: {error}"]
    for error in errors:
        print(error)
    return bool(errors)


if __name__ == "__main__":
    raise SystemExit(main())
