import copy
import importlib.util
import json
import os
import sys
import unittest
from contextlib import redirect_stderr, redirect_stdout
from io import StringIO
from pathlib import Path
from unittest import mock

HERE = Path(__file__).resolve().parent
FIXTURES = HERE / "testdata" / "skill-pins"
DOC = HERE.parent / "docs" / "skills.md"

GOOD_TABLE = """## In the Paperclip library

| Skill | Source | Pin | Path | For | Since |
|---|---|---|---|---|---|
| koin | insertkoinio/koin-skills | 1366a31c1619af3b240e2e262d70f4c69dc99bc7 | `plugin/skills/koin` | dependency injection | 2026-12-11 |
| roborazzi | takahirom/roborazzi | 561cc00d9c493ba0ec7e46dae667cac227dcf88d | skills/roborazzi | screenshots | 2026-12-11 |
"""


def load_script():
    spec = importlib.util.spec_from_file_location("check_skill_pins", HERE / "check-skill-pins.py")
    module = importlib.util.module_from_spec(spec)
    sys.modules[spec.name] = module
    spec.loader.exec_module(module)
    return module


def fixture(name):
    return (FIXTURES / name).read_text(encoding="utf-8")


def recorded_sources():
    return json.loads(fixture("paperclip-skill-sources.json"))


class FakeFetch:
    def __init__(self, responder):
        self.calls = []
        self.responder = responder

    def __call__(self, url, headers):
        self.calls.append((url, dict(headers)))
        return self.responder(url, headers)


class CheckSkillPinsTest(unittest.TestCase):
    @classmethod
    def setUpClass(cls):
        cls.mod = load_script()

    def test_parse_good_table(self):
        rows = self.mod.parse_table(GOOD_TABLE)
        self.assertEqual(
            [
                ("koin", "insertkoinio/koin-skills", "1366a31c1619af3b240e2e262d70f4c69dc99bc7", "plugin/skills/koin"),
                ("roborazzi", "takahirom/roborazzi", "561cc00d9c493ba0ec7e46dae667cac227dcf88d", "skills/roborazzi"),
            ],
            [(row.skill, row.source, row.pin, row.path) for row in rows],
        )

    def test_parse_short_pin_fails(self):
        table = GOOD_TABLE.replace("1366a31c1619af3b240e2e262d70f4c69dc99bc7", "1366a31c")
        with self.assertRaises(self.mod.TableError) as caught:
            self.mod.parse_table(table)
        self.assertEqual(1, len(caught.exception.errors))
        self.assertIn("koin", caught.exception.errors[0])

    def test_parse_missing_column_fails(self):
        table = """| Skill | Source | Pin | For | Since |
|---|---|---|---|---|
| koin | insertkoinio/koin-skills | 1366a31c1619af3b240e2e262d70f4c69dc99bc7 | dependency injection | 2026-12-11 |
"""
        with self.assertRaises(self.mod.TableError) as caught:
            self.mod.parse_table(table)
        self.assertIn("Path", str(caught.exception))

    def test_docs_skills_lists_nine_skills_with_paths(self):
        rows = self.mod.parse_table(DOC.read_text(encoding="utf-8"))
        self.assertEqual(
            {
                "koin": "plugin/skills/koin",
                "gradle-best-practices": "skills/gradle-best-practices",
                "android-permissions-security": "security/android-permissions-security",
                "edge-to-edge": "system/edge-to-edge",
                "jetpack-compose-performance": "jetpack-compose/jetpack-compose-performance",
                "compose-state-and-effects": "skills/compose-state-and-effects",
                "kotlin-concurrency-and-flow": "skills/kotlin-concurrency-and-flow",
                "compose-ui-testing-patterns": "skills/compose-ui-testing-patterns",
                "roborazzi": "skills/roborazzi",
            },
            {row.skill: row.path for row in rows},
        )

    def test_github_checks_commit_and_skill_file(self):
        row = self.mod.parse_table(GOOD_TABLE)[0]
        commit = fixture("github-commit.json")
        content = fixture("github-content.json")

        def responder(url, headers):
            return (200, commit) if "/commits/" in url else (200, content)

        fetch = FakeFetch(responder)
        failures = self.mod.check_github([row], fetch, token="github-token")
        self.assertEqual([], failures)
        self.assertEqual(
            [
                f"https://api.github.com/repos/{row.source}/commits/{row.pin}",
                f"https://api.github.com/repos/{row.source}/contents/{row.path}/SKILL.md?ref={row.pin}",
            ],
            [url for url, _ in fetch.calls],
        )
        headers = fetch.calls[0][1]
        self.assertEqual("Bearer github-token", headers["Authorization"])
        self.assertEqual("application/vnd.github+json", headers["Accept"])

    def test_github_missing_commit_fails_row(self):
        row = self.mod.parse_table(GOOD_TABLE)[0]
        not_found = fixture("github-not-found.json")
        fetch = FakeFetch(lambda url, headers: (404, not_found))
        failures = self.mod.check_github([row], fetch)
        self.assertEqual(1, len(failures))
        self.assertIn("koin", failures[0])
        self.assertIn("commit", failures[0])
        self.assertEqual(1, len(fetch.calls))

    def test_github_missing_skill_file_fails_row(self):
        row = self.mod.parse_table(GOOD_TABLE)[0]
        commit = fixture("github-commit.json")
        not_found = fixture("github-not-found.json")

        def responder(url, headers):
            return (200, commit) if "/commits/" in url else (404, not_found)

        failures = self.mod.check_github([row], FakeFetch(responder))
        self.assertEqual(1, len(failures))
        self.assertIn("koin", failures[0])
        self.assertIn("plugin/skills/koin/SKILL.md", failures[0])

    def test_library_matches_recorded_sources(self):
        rows = self.mod.parse_table(DOC.read_text(encoding="utf-8"))
        self.assertEqual([], self.mod.check_library(rows, recorded_sources()))

    def test_library_fails_on_pin_mismatch(self):
        rows = self.mod.parse_table(DOC.read_text(encoding="utf-8"))
        sources = recorded_sources()
        for source in sources:
            if source["fullName"].lower() == "insertkoinio/koin-skills":
                source["trackingRef"] = "0" * 40
        failures = self.mod.check_library(rows, sources)
        self.assertEqual(1, len(failures))
        self.assertIn("koin", failures[0])

    def test_library_fails_on_missing_selected_entry(self):
        rows = self.mod.parse_table(DOC.read_text(encoding="utf-8"))
        sources = recorded_sources()
        for source in sources:
            if source["fullName"] == "takahirom/roborazzi":
                source["entries"][0]["selection"] = "excluded"
        failures = self.mod.check_library(rows, sources)
        self.assertEqual(1, len(failures))
        self.assertIn("roborazzi", failures[0])

    def test_library_fails_on_wrong_selected_path(self):
        rows = self.mod.parse_table(DOC.read_text(encoding="utf-8"))
        sources = recorded_sources()
        for source in sources:
            if source["fullName"].lower() == "insertkoinio/koin-skills":
                for entry in source["entries"]:
                    if entry["path"] == "plugin/skills/koin/SKILL.md":
                        entry["path"] = "other/koin/SKILL.md"
        failures = self.mod.check_library(rows, sources)
        self.assertEqual(1, len(failures))
        self.assertIn("koin", failures[0])
        self.assertIn("plugin/skills/koin/SKILL.md", failures[0])

    def test_library_fails_on_extra_selected_entry_from_table_source(self):
        rows = self.mod.parse_table(DOC.read_text(encoding="utf-8"))
        sources = recorded_sources()
        for source in sources:
            if source["fullName"] == "android/skills":
                source["entries"].append(
                    {"name": "testing-setup", "path": "testing/testing-setup/SKILL.md", "selection": "selected"}
                )
        failures = self.mod.check_library(rows, sources)
        self.assertEqual(1, len(failures))
        self.assertIn("testing-setup", failures[0])

    def test_library_main_uses_credentials_without_printing_key(self):
        sources = fixture("paperclip-skill-sources.json")
        seen = {}

        def fetch(url, headers):
            seen["url"] = url
            seen["headers"] = headers
            return (200, sources)

        env = {
            "PAPERCLIP_API_URL": "https://paperclip.example",
            "PAPERCLIP_API_KEY": "secret-key-123",
            "PAPERCLIP_COMPANY_ID": "company-1",
        }
        out, err = StringIO(), StringIO()
        with mock.patch.dict(os.environ, env, clear=True), redirect_stdout(out), redirect_stderr(err):
            status = self.mod.main(["--library"], fetch=fetch)
        self.assertEqual(0, status)
        self.assertEqual("https://paperclip.example/api/companies/company-1/skill-sources", seen["url"])
        self.assertEqual("Bearer secret-key-123", seen["headers"]["Authorization"])
        self.assertNotIn("secret-key-123", out.getvalue() + err.getvalue())

    def test_library_main_reports_missing_credentials(self):
        out, err = StringIO(), StringIO()
        with mock.patch.dict(os.environ, {}, clear=True), redirect_stdout(out), redirect_stderr(err):
            status = self.mod.main(["--library"], fetch=lambda url, headers: self.fail("no request expected"))
        self.assertNotEqual(0, status)
        self.assertIn("PAPERCLIP_API_KEY", err.getvalue())
        self.assertIn("PAPERCLIP_API_URL", err.getvalue())
        self.assertIn("PAPERCLIP_COMPANY_ID", err.getvalue())

    def test_library_main_api_failure_never_prints_key(self):
        env = {
            "PAPERCLIP_API_URL": "https://paperclip.example",
            "PAPERCLIP_API_KEY": "secret-key-123",
            "PAPERCLIP_COMPANY_ID": "company-1",
        }
        out, err = StringIO(), StringIO()
        with mock.patch.dict(os.environ, env, clear=True), redirect_stdout(out), redirect_stderr(err):
            status = self.mod.main(["--library"], fetch=lambda url, headers: (500, '{"message":"boom"}'))
        self.assertNotEqual(0, status)
        self.assertNotIn("secret-key-123", out.getvalue() + err.getvalue())

    def test_default_main_checks_all_rows(self):
        commit = fixture("github-commit.json")
        content = fixture("github-content.json")

        def responder(url, headers):
            return (200, commit) if "/commits/" in url else (200, content)

        fetch = FakeFetch(responder)
        out, err = StringIO(), StringIO()
        with mock.patch.dict(os.environ, {}, clear=True), redirect_stdout(out), redirect_stderr(err):
            status = self.mod.main([], fetch=fetch)
        self.assertEqual(0, status)
        self.assertEqual(18, len(fetch.calls))
        self.assertNotIn("Authorization", fetch.calls[0][1])
        self.assertEqual("", err.getvalue())


if __name__ == "__main__":
    unittest.main()
