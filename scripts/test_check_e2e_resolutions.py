import json
import tempfile
import unittest
from pathlib import Path

from check_e2e_resolutions import problems


def report(directory, resolution=None, name="A test", errors=()):
    folder = directory / "report"
    (folder / "data/test-results").mkdir(parents=True)
    (folder / "widgets").mkdir()
    (folder / "widgets/globals.json").write_text(json.dumps({"errors": errors}))
    result = {"fullName": "example.Sample.test", "name": name, "status": "failed", "isRetry": False}
    if resolution:
        result.update(resolution=resolution, resolutionIssue={"id": "9", "type": "github"})
    (folder / "data/test-results/test.json").write_text(json.dumps(result))
    return folder


def gradle(directory):
    folder = directory / "gradle"
    folder.mkdir()
    (folder / "TEST-example.Sample.xml").write_text(
        '<testsuite tests="1" failures="1" errors="0">'
        '<testcase classname="example.Sample" name="A test"><failure/></testcase></testsuite>'
    )
    return folder


class ResolutionCheckTest(unittest.TestCase):
    def test_known_issue_does_not_block_ci(self):
        with tempfile.TemporaryDirectory() as temporary:
            directory = Path(temporary)
            self.assertEqual([], problems(report(directory, "issue"), gradle(directory)), "Known issue blocked CI")

    def test_new_failure_does_not_pass_ci(self):
        with tempfile.TemporaryDirectory() as temporary:
            directory = Path(temporary)
            self.assertTrue(problems(report(directory), gradle(directory)), "New failure passed CI")

    def test_unmatched_failure_does_not_pass_ci(self):
        with tempfile.TemporaryDirectory() as temporary:
            directory = Path(temporary)
            self.assertTrue(problems(report(directory, "issue", "Another test"), gradle(directory)), "Unmatched failure passed CI")

    def test_global_error_does_not_pass_ci(self):
        with tempfile.TemporaryDirectory() as temporary:
            directory = Path(temporary)
            self.assertTrue(problems(report(directory, "issue", errors=["setup failed"]), gradle(directory)), "Global error passed CI")

    def test_non_issue_resolution_does_not_pass_ci(self):
        with tempfile.TemporaryDirectory() as temporary:
            directory = Path(temporary)
            self.assertTrue(problems(report(directory, "muted"), gradle(directory)), "Muted failure passed CI")
