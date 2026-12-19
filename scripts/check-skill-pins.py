#!/usr/bin/env python3
"""Checks the library skill pins in docs/skills.md.

  python3 scripts/check-skill-pins.py            check pins and SKILL.md paths on GitHub (CI)
  python3 scripts/check-skill-pins.py --library  check the Paperclip company library (review)

Default mode uses GITHUB_TOKEN when set. --library needs PAPERCLIP_API_URL, PAPERCLIP_API_KEY and
PAPERCLIP_COMPANY_ID. A failing row prints one line and the script exits non-zero. The API key is
never printed. This script is not part of `./gradlew gate`, which stays offline.
"""
import argparse
import json
import os
import re
import sys
import urllib.error
import urllib.parse
import urllib.request
from collections import defaultdict
from dataclasses import dataclass
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
SKILLS_DOC = ROOT / "docs/skills.md"
GITHUB_API = "https://api.github.com"
PIN_RE = re.compile(r"[0-9a-fA-F]{40}")
REQUIRED_COLUMNS = ("Skill", "Source", "Pin", "Path")
SEPARATOR_CELL = re.compile(r":?-+:?")


@dataclass(frozen=True)
class SkillRow:
    skill: str
    source: str
    pin: str
    path: str


class TableError(Exception):
    def __init__(self, errors):
        super().__init__("\n".join(errors))
        self.errors = list(errors)


def _cells(line):
    stripped = line.strip()
    if not stripped.startswith("|"):
        return None
    return [cell.strip() for cell in stripped.strip("|").split("|")]


def _clean(value):
    return value.strip().strip("`").strip()


def parse_table(markdown):
    lines = markdown.splitlines()
    start = 0
    for index, line in enumerate(lines):
        if line.strip() == "## In the Paperclip library":
            start = index + 1
            break
    header = None
    header_index = None
    for index in range(start, len(lines)):
        cells = _cells(lines[index])
        if cells and "Skill" in cells:
            header = [_clean(cell) for cell in cells]
            header_index = index
            break
    if header is None:
        raise TableError(["no skills table found in docs/skills.md"])
    missing = [column for column in REQUIRED_COLUMNS if column not in header]
    if missing:
        raise TableError([f"docs/skills.md table is missing column: {', '.join(missing)}"])

    rows = []
    errors = []
    for number, line in enumerate(lines[header_index + 1 :], start=header_index + 2):
        cells = _cells(line)
        if cells is None:
            break
        if all(SEPARATOR_CELL.fullmatch(cell) for cell in cells):
            continue
        if len(cells) != len(header):
            errors.append(f"line {number}: expected {len(header)} columns, got {len(cells)}")
            continue
        record = {column: _clean(value) for column, value in zip(header, cells)}
        skill = record["Skill"]
        reasons = []
        for column in REQUIRED_COLUMNS:
            if not record[column]:
                reasons.append(f"{column} is empty")
        pin = record["Pin"]
        if pin and not PIN_RE.fullmatch(pin):
            reasons.append(f"Pin {pin!r} is not 40 hexadecimal characters")
        if reasons:
            errors.append(f"{skill or f'line {number}'}: {'; '.join(reasons)}")
            continue
        rows.append(SkillRow(skill, record["Source"], pin, record["Path"]))
    if not rows and not errors:
        errors.append("docs/skills.md table has no skills")
    if errors:
        raise TableError(errors)
    return rows


def http_get(url, headers):
    request = urllib.request.Request(url, headers=headers)
    try:
        with urllib.request.urlopen(request, timeout=30) as response:
            return response.status, response.read().decode("utf-8", errors="replace")
    except urllib.error.HTTPError as error:
        return error.code, error.read().decode("utf-8", errors="replace")


def _github_headers(token):
    headers = {
        "Accept": "application/vnd.github+json",
        "User-Agent": "nomad-track-check-skill-pins",
    }
    if token:
        headers["Authorization"] = f"Bearer {token}"
    return headers


def check_github(rows, fetch, token=None):
    headers = _github_headers(token)
    failures = []
    for row in rows:
        repo = urllib.parse.quote(row.source, safe="/")
        pin = urllib.parse.quote(row.pin, safe="")
        commit_url = f"{GITHUB_API}/repos/{repo}/commits/{pin}"
        try:
            status, _ = fetch(commit_url, headers)
        except Exception as error:
            failures.append(f"{row.skill}: GitHub commit request failed: {error}")
            continue
        if status != 200:
            failures.append(f"{row.skill}: commit {row.pin} not found in {row.source} (HTTP {status})")
            continue
        skill_file = urllib.parse.quote(f"{row.path.strip('/')}/SKILL.md", safe="/")
        content_url = f"{GITHUB_API}/repos/{repo}/contents/{skill_file}?ref={pin}"
        try:
            status, _ = fetch(content_url, headers)
        except Exception as error:
            failures.append(f"{row.skill}: GitHub contents request failed: {error}")
            continue
        if status != 200:
            failures.append(
                f"{row.skill}: {row.path.strip('/')}/SKILL.md not found in {row.source} at {row.pin} (HTTP {status})"
            )
    return failures


def _selected_entries(sources):
    for source in sources:
        for entry in source.get("entries") or []:
            if entry.get("selection") == "selected":
                yield source, entry


def check_library(rows, sources):
    failures = []
    rows_by_source = defaultdict(list)
    for row in rows:
        rows_by_source[row.source.lower()].append(row)

    for row in rows:
        source_name = row.source.lower()
        matching_sources = [
            source
            for source in sources
            if str(source.get("fullName", "")).lower() == source_name
            and source.get("trackingRef") == row.pin
        ]
        if not matching_sources:
            known = [
                source
                for source in sources
                if str(source.get("fullName", "")).lower() == source_name
            ]
            if known:
                refs = ", ".join(str(source.get("trackingRef")) for source in known)
                failures.append(
                    f"{row.skill}: {row.source} is pinned to {row.pin} in docs/skills.md, library tracks {refs}"
                )
            else:
                failures.append(f"{row.skill}: no library source {row.source}")
            continue
        selected = [
            entry
            for source in matching_sources
            for entry in source.get("entries") or []
            if entry.get("selection") == "selected" and entry.get("name") == row.skill
        ]
        expected_path = f"{row.path.strip('/')}/SKILL.md"
        if not selected:
            failures.append(
                f"{row.skill}: no selected library entry named {row.skill} in {row.source} at {row.pin}"
            )
        elif not any(entry.get("path") == expected_path for entry in selected):
            paths = ", ".join(str(entry.get("path")) for entry in selected)
            failures.append(
                f"{row.skill}: selected library entry path {paths} does not match {expected_path}"
            )

    for source, entry in _selected_entries(sources):
        source_name = str(source.get("fullName", "")).lower()
        if source_name not in rows_by_source:
            continue
        allowed = {row.skill for row in rows_by_source[source_name]}
        name = entry.get("name")
        if name not in allowed:
            failures.append(
                f"{name}: selected entry {entry.get('path')} in {source.get('fullName')} is missing from docs/skills.md"
            )
    return failures


def main(argv=None, fetch=None):
    parser = argparse.ArgumentParser(description="Check the library skill pins in docs/skills.md.")
    parser.add_argument("--library", action="store_true", help="check the Paperclip company library")
    args = parser.parse_args(argv)
    get = fetch or http_get

    try:
        rows = parse_table(SKILLS_DOC.read_text(encoding="utf-8"))
    except TableError as error:
        for line in error.errors:
            print(line, file=sys.stderr)
        return 1

    if args.library:
        names = ("PAPERCLIP_API_URL", "PAPERCLIP_API_KEY", "PAPERCLIP_COMPANY_ID")
        missing = [name for name in names if not os.environ.get(name)]
        if missing:
            print(f"missing environment variable(s): {', '.join(missing)}", file=sys.stderr)
            return 2
        api_url = os.environ["PAPERCLIP_API_URL"].rstrip("/")
        company_id = urllib.parse.quote(os.environ["PAPERCLIP_COMPANY_ID"], safe="")
        url = f"{api_url}/api/companies/{company_id}/skill-sources"
        headers = {
            "Accept": "application/json",
            "User-Agent": "nomad-track-check-skill-pins",
            "Authorization": f"Bearer {os.environ['PAPERCLIP_API_KEY']}",
        }
        try:
            status, body = get(url, headers)
        except Exception as error:
            print(f"Paperclip API request failed: {error}", file=sys.stderr)
            return 1
        if status != 200:
            print(f"Paperclip API returned HTTP {status}", file=sys.stderr)
            return 1
        try:
            sources = json.loads(body)
        except ValueError:
            print("Paperclip API returned invalid JSON", file=sys.stderr)
            return 1
        if not isinstance(sources, list):
            print("Paperclip API returned an unexpected skill-sources response", file=sys.stderr)
            return 1
        failures = check_library(rows, sources)
    else:
        failures = check_github(rows, get, token=os.environ.get("GITHUB_TOKEN"))

    for line in failures:
        print(line, file=sys.stderr)
    return 1 if failures else 0


if __name__ == "__main__":
    sys.exit(main())
