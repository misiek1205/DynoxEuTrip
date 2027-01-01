#!/usr/bin/env python3
"""Zero-touch release preparation: auto-bump version & generate PL/EN/DE Play release notes."""

from __future__ import annotations

import argparse
import json
import os
import re
import subprocess
import sys
from pathlib import Path

MAX_RELEASE_NOTES_LEN = 500
BUMP_MODES = ("auto", "patch", "minor", "major", "none")

VERSION_CODE_RE = re.compile(
    r"^(\s*(?:val\s+defaultVersionCode|versionCode)\s*=\s*)(\d+)(\s*)$",
    re.MULTILINE,
)
VERSION_NAME_RE = re.compile(
    r'^(\s*(?:val\s+defaultVersionName|versionName)\s*=\s*")(\d+\.\d+\.\d+)(")(\s*)$',
    re.MULTILINE,
)
CONVENTIONAL_PREFIX_RE = re.compile(
    r"^(feat|fix|perf|refactor|docs|chore|ci|build|style|test)(\([^)]*\))?(!)?:\s*",
    re.IGNORECASE,
)
PR_SUFFIX_RE = re.compile(r"\s*\(#\d+\)\s*$")
IGNORED_SUBJECT_PATTERNS = (
    "[skip ci]",
    "[no-release]",
    "chore(release):",
    "merge pull request",
    "merge branch",
)


def parse_gradle_version(gradle_text: str) -> tuple[int, str]:
    code_match = VERSION_CODE_RE.search(gradle_text)
    name_match = VERSION_NAME_RE.search(gradle_text)
    if not code_match or not name_match:
        raise ValueError("Could not locate versionCode/versionName in app/build.gradle.kts")
    return int(code_match.group(2)), name_match.group(2)


def update_gradle_version(gradle_text: str, new_code: int, new_name: str) -> str:
    updated, code_subs = VERSION_CODE_RE.subn(rf"\g<1>{new_code}\g<3>", gradle_text, count=1)
    updated, name_subs = VERSION_NAME_RE.subn(rf"\g<1>{new_name}\g<3>\g<4>", updated, count=1)
    if code_subs != 1 or name_subs != 1:
        raise ValueError("Failed to update versionCode/versionName in app/build.gradle.kts")
    return updated


def determine_bump_kind(requested_bump: str, commits: list[str]) -> str:
    if requested_bump != "auto":
        return requested_bump
    has_minor = False
    for subject in commits:
        normalized = subject.strip()
        lowered = normalized.lower()
        if any(pattern in lowered for pattern in IGNORED_SUBJECT_PATTERNS):
            continue
        match = CONVENTIONAL_PREFIX_RE.match(normalized)
        if match:
            commit_type = match.group(1).lower()
            is_breaking = bool(match.group(3)) or "breaking change" in lowered
            if is_breaking:
                return "major"
            if commit_type == "feat":
                has_minor = True
    return "minor" if has_minor else "patch"


def bump_semver(version_name: str, bump_kind: str) -> str:
    if bump_kind == "none":
        return version_name
    parts = [int(part) for part in version_name.split(".")]
    if len(parts) != 3:
        raise ValueError(f"Expected X.Y.Z semver, got: {version_name}")
    major, minor, patch = parts
    if bump_kind == "major":
        return f"{major + 1}.0.0"
    if bump_kind == "minor":
        return f"{major}.{minor + 1}.0"
    if bump_kind == "patch":
        return f"{major}.{minor}.{patch + 1}"
    raise ValueError(f"Unsupported bump kind: {bump_kind}")


def collect_commits_since_last_tag(repo_root: Path) -> tuple[str | None, list[str]]:
    last_tag: str | None = None
    tag_proc = subprocess.run(
        ["git", "-C", str(repo_root), "describe", "--tags", "--abbrev=0", "--match", "v*"],
        capture_output=True,
        text=True,
        check=False,
    )
    if tag_proc.returncode == 0:
        candidate = tag_proc.stdout.strip()
        if candidate:
            last_tag = candidate

    rev_range = f"{last_tag}..HEAD" if last_tag else "HEAD"
    log_proc = subprocess.run(
        ["git", "-C", str(repo_root), "log", rev_range, "--no-merges", "--pretty=format:%s", "-n", "25"],
        capture_output=True,
        text=True,
        check=False,
    )
    if log_proc.returncode != 0:
        return last_tag, []
    subjects = [line.strip() for line in log_proc.stdout.splitlines() if line.strip()]
    return last_tag, subjects


def clean_commit_subject(subject: str) -> str | None:
    stripped = subject.strip()
    if not stripped:
        return None
    lowered = stripped.lower()
    if any(pattern in lowered for pattern in IGNORED_SUBJECT_PATTERNS):
        return None
    cleaned = CONVENTIONAL_PREFIX_RE.sub("", stripped)
    cleaned = PR_SUFFIX_RE.sub("", cleaned).strip()
    if not cleaned:
        return None
    return cleaned[0].upper() + cleaned[1:]


def format_release_notes(
    version_name: str,
    commits: list[str],
    locale: str,
    max_len: int = MAX_RELEASE_NOTES_LEN,
) -> str:
    cleaned_items: list[str] = []
    seen: set[str] = set()
    for subject in commits:
        item = clean_commit_subject(subject)
        if not item:
            continue
        key = item.lower()
        if key in seen:
            continue
        seen.add(key)
        cleaned_items.append(item)

    if locale == "pl-PL":
        header = f"Dynox Podróż UE & Winiety v{version_name}"
        fallback_bullets = [
            "Usprawnienia przepisów 12 krajów UE, kalkulatora winiet 2026 i taryfikatora mandatów PL.",
            "Poprawki czytelności, stabilności i działania 100% offline.",
        ]
    elif locale == "de-DE":
        header = f"Dynox EU-Reise & Vignetten v{version_name}"
        fallback_bullets = [
            "Verbesserungen bei 12 EU-Verkehrsregeln, Vignetten-Rechner 2026 und PL-Bußgeldkatalog.",
            "Stabilitäts-, Lesbarkeits- und Offline-Optimierungen.",
        ]
    else:
        header = f"Dynox EU Trip & Vignettes v{version_name}"
        fallback_bullets = [
            "Updates to offline EU road rules for 12 countries, 2026 vignette estimator, and PL fine tariff.",
            "Readability, stability, and offline performance improvements.",
        ]

    bullets = cleaned_items if cleaned_items else fallback_bullets
    lines = [header]
    for bullet in bullets:
        candidate = f"• {bullet}"
        projected = "\n".join(lines + [candidate])
        if len(projected) <= max_len:
            lines.append(candidate)
        else:
            remaining = max_len - len("\n".join(lines)) - 4
            if len(lines) == 1 and remaining > 12:
                lines.append(f"• {bullet[:remaining].rstrip()}…")
            break

    result = "\n".join(lines)
    if len(result) > max_len:
        result = result[: max_len - 1].rstrip() + "…"
    return result


def query_play_max_version_code(package_name: str, sa_json: str) -> int | None:
    if not sa_json.strip():
        return None
    from google.oauth2 import service_account
    from googleapiclient.discovery import build

    credentials = service_account.Credentials.from_service_account_info(
        json.loads(sa_json),
        scopes=["https://www.googleapis.com/auth/androidpublisher"],
    )
    service = build("androidpublisher", "v3", credentials=credentials, cache_discovery=False)
    edit = service.edits().insert(body={}, packageName=package_name).execute()
    edit_id = edit["id"]
    max_code = 0
    try:
        bundles_resp = service.edits().bundles().list(packageName=package_name, editId=edit_id).execute()
        for bundle in bundles_resp.get("bundles", []):
            code = int(bundle.get("versionCode", 0))
            if code > max_code:
                max_code = code

        tracks_resp = service.edits().tracks().list(packageName=package_name, editId=edit_id).execute()
        for track in tracks_resp.get("tracks", []):
            for release in track.get("releases", []):
                for raw_code in release.get("versionCodes", []):
                    code = int(raw_code)
                    if code > max_code:
                        max_code = code
    finally:
        try:
            service.edits().delete(packageName=package_name, editId=edit_id).execute()
        except Exception:
            pass
    return max_code


def write_github_outputs(output_path: Path, values: dict[str, str]) -> None:
    with output_path.open("a", encoding="utf-8") as handle:
        for key, value in values.items():
            handle.write(f"{key}={value}\n")


def build_parser() -> argparse.ArgumentParser:
    parser = argparse.ArgumentParser(description="Auto-bump version and generate Play release notes")
    parser.add_argument("--gradle-file", type=Path, default=Path("app/build.gradle.kts"))
    parser.add_argument("--release-notes-dir", type=Path, default=Path("play_store/release-notes"))
    parser.add_argument("--repo-root", type=Path, default=Path("."))
    parser.add_argument("--bump", default="auto", choices=BUMP_MODES)
    parser.add_argument("--package-name", default="com.dynox.eutrip")
    parser.add_argument("--query-play-max-code", action="store_true")
    parser.add_argument("--github-output", type=Path, default=None)
    parser.add_argument("--dry-run", action="store_true")
    return parser


def main(argv: list[str] | None = None) -> int:
    args = build_parser().parse_args(argv)
    gradle_text = args.gradle_file.read_text(encoding="utf-8")
    current_code, current_name = parse_gradle_version(gradle_text)

    last_tag, commits = collect_commits_since_last_tag(args.repo_root)
    bump_kind = determine_bump_kind(args.bump, commits)

    play_max_code = 0
    if args.query_play_max_code and bump_kind != "none":
        sa_json = os.environ.get("GOOGLE_PLAY_SERVICE_ACCOUNT_JSON", "")
        if sa_json.strip():
            try:
                queried = query_play_max_version_code(args.package_name, sa_json)
                if queried is not None:
                    play_max_code = queried
                    print(f"Google Play highest existing versionCode={play_max_code}")
            except Exception as exc:
                print(
                    f"::warning::Could not query Play max versionCode (falling back to local gradle): {exc}",
                    file=sys.stderr,
                )

    if bump_kind == "none":
        next_code = current_code
        next_name = current_name
    else:
        next_code = max(current_code, play_max_code) + 1
        next_name = bump_semver(current_name, bump_kind)

    tag = f"v{next_name}-build{next_code}"
    pl_notes = format_release_notes(next_name, commits, locale="pl-PL")
    en_notes = format_release_notes(next_name, commits, locale="en-US")
    de_notes = format_release_notes(next_name, commits, locale="de-DE")

    if not args.dry_run and bump_kind != "none":
        updated_gradle = update_gradle_version(gradle_text, next_code, next_name)
        args.gradle_file.write_text(updated_gradle, encoding="utf-8")
        args.release_notes_dir.mkdir(parents=True, exist_ok=True)
        (args.release_notes_dir / "pl-PL.txt").write_text(pl_notes + "\n", encoding="utf-8")
        (args.release_notes_dir / "en-US.txt").write_text(en_notes + "\n", encoding="utf-8")
        (args.release_notes_dir / "de-DE.txt").write_text(de_notes + "\n", encoding="utf-8")

    outputs = {
        "previous_code": str(current_code),
        "previous_name": current_name,
        "code": str(next_code),
        "name": next_name,
        "tag": tag,
        "bump_kind": bump_kind,
        "changed": "true" if (next_code != current_code or next_name != current_name) else "false",
    }
    if args.github_output:
        write_github_outputs(args.github_output, outputs)

    print(
        f"Prepared release: {current_name} ({current_code}) -> {next_name} ({next_code}) "
        f"[bump={bump_kind}, last_tag={last_tag or 'none'}, tag={tag}]",
    )
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
