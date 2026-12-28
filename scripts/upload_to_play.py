#!/usr/bin/env python3
"""Upload a signed AAB (+ optional Store Listings & Screenshots) to Google Play via Publishing API v3."""

from __future__ import annotations

import argparse
import json
import os
import sys
from pathlib import Path
from typing import Any

ALLOWED_TRACKS = ("internal", "alpha", "beta", "production")
ALLOWED_STATUSES = ("auto", "draft", "completed", "halted", "inProgress")
MAX_RELEASE_NOTES_LEN = 500
MAX_TITLE_LEN = 30
MAX_SHORT_DESC_LEN = 80
MAX_FULL_DESC_LEN = 4000
MAX_PHONE_SCREENSHOTS = 8
DEFAULT_LOCALES = ["pl-PL", "en-US", "de-DE"]


def load_release_notes(notes_dir: Path) -> list[dict[str, str]]:
    if not notes_dir.is_dir():
        return []
    notes: list[dict[str, str]] = []
    for path in sorted(notes_dir.glob("*.txt")):
        text = path.read_text(encoding="utf-8").strip()
        if not text:
            continue
        if len(text) > MAX_RELEASE_NOTES_LEN:
            raise ValueError(
                f"Release notes in {path} exceed Play limit ({len(text)} > {MAX_RELEASE_NOTES_LEN} chars)",
            )
        notes.append({"language": path.stem, "text": text})
    return notes


def _validate_listing(lang: str, title: str, short_desc: str, full_desc: str, source: Path) -> dict[str, str]:
    if not (lang and title and short_desc and full_desc):
        raise ValueError(f"Incomplete store listing in {source}")
    if len(title) > MAX_TITLE_LEN:
        raise ValueError(f"{source}: title length {len(title)} > {MAX_TITLE_LEN}")
    if len(short_desc) > MAX_SHORT_DESC_LEN:
        raise ValueError(f"{source}: shortDescription length {len(short_desc)} > {MAX_SHORT_DESC_LEN}")
    if len(full_desc) > MAX_FULL_DESC_LEN:
        raise ValueError(f"{source}: fullDescription length {len(full_desc)} > {MAX_FULL_DESC_LEN}")
    return {
        "language": lang,
        "title": title,
        "shortDescription": short_desc,
        "fullDescription": full_desc,
    }


def load_store_listings(listings_dir: Path | None) -> list[dict[str, str]]:
    """Supports either <locale>.json files or <locale>/{title,short_description,full_description}.txt."""
    if not listings_dir or not listings_dir.is_dir():
        return []
    listings: list[dict[str, str]] = []
    for path in sorted(listings_dir.glob("*.json")):
        data = json.loads(path.read_text(encoding="utf-8"))
        listings.append(
            _validate_listing(
                lang=str(data.get("language") or path.stem).strip(),
                title=str(data.get("title", "")).strip(),
                short_desc=str(data.get("shortDescription", "")).strip(),
                full_desc=str(data.get("fullDescription", "")).strip(),
                source=path,
            ),
        )
    if listings:
        return listings

    for sub in sorted(p for p in listings_dir.iterdir() if p.is_dir()):
        title_file = sub / "title.txt"
        short_file = sub / "short_description.txt"
        full_file = sub / "full_description.txt"
        if title_file.is_file() and short_file.is_file() and full_file.is_file():
            listings.append(
                _validate_listing(
                    lang=sub.name,
                    title=title_file.read_text(encoding="utf-8").strip(),
                    short_desc=short_file.read_text(encoding="utf-8").strip(),
                    full_desc=full_file.read_text(encoding="utf-8").strip(),
                    source=sub,
                ),
            )
    return listings


def sync_store_listings(
    service: Any,
    package_name: str,
    edit_id: str,
    listings: list[dict[str, str]],
) -> list[str]:
    updated_locales: list[str] = []
    for item in listings:
        lang = item["language"]
        body = {
            "language": lang,
            "title": item["title"],
            "shortDescription": item["shortDescription"],
            "fullDescription": item["fullDescription"],
        }
        service.edits().listings().update(
            packageName=package_name,
            editId=edit_id,
            language=lang,
            body=body,
        ).execute()
        updated_locales.append(lang)
        print(f"Updated Play Store listing: {lang} ('{item['title']}')")
    return updated_locales


def sync_store_graphics(
    service: Any,
    package_name: str,
    edit_id: str,
    locales: list[str],
    icon_path: Path | None,
    feature_graphic_path: Path | None,
) -> int:
    from googleapiclient.http import MediaFileUpload

    uploaded = 0
    for lang in locales:
        if icon_path and icon_path.is_file():
            service.edits().images().deleteall(
                packageName=package_name,
                editId=edit_id,
                language=lang,
                imageType="icon",
            ).execute()
            media = MediaFileUpload(str(icon_path), mimetype="image/png", resumable=False)
            service.edits().images().upload(
                packageName=package_name,
                editId=edit_id,
                language=lang,
                imageType="icon",
                media_body=media,
            ).execute()
            uploaded += 1
            print(f"Uploaded icon for {lang}: {icon_path.name}")
        if feature_graphic_path and feature_graphic_path.is_file():
            service.edits().images().deleteall(
                packageName=package_name,
                editId=edit_id,
                language=lang,
                imageType="featureGraphic",
            ).execute()
            media = MediaFileUpload(str(feature_graphic_path), mimetype="image/png", resumable=False)
            service.edits().images().upload(
                packageName=package_name,
                editId=edit_id,
                language=lang,
                imageType="featureGraphic",
                media_body=media,
            ).execute()
            uploaded += 1
            print(f"Uploaded featureGraphic for {lang}: {feature_graphic_path.name}")
    return uploaded


def sync_phone_screenshots(
    service: Any,
    package_name: str,
    edit_id: str,
    screenshots_dir: Path,
    locales: list[str],
) -> int:
    if not screenshots_dir.is_dir():
        return 0
    fallback_pngs = sorted(screenshots_dir.glob("*.png"))[:MAX_PHONE_SCREENSHOTS]

    from googleapiclient.http import MediaFileUpload

    uploaded = 0
    for lang in locales:
        locale_dir = screenshots_dir / lang
        locale_pngs = sorted(locale_dir.glob("*.png"))[:MAX_PHONE_SCREENSHOTS] if locale_dir.is_dir() else []
        png_files = locale_pngs if locale_pngs else fallback_pngs
        if not png_files:
            continue
        service.edits().images().deleteall(
            packageName=package_name,
            editId=edit_id,
            language=lang,
            imageType="phoneScreenshots",
        ).execute()
        for png in png_files:
            media = MediaFileUpload(str(png), mimetype="image/png", resumable=False)
            service.edits().images().upload(
                packageName=package_name,
                editId=edit_id,
                language=lang,
                imageType="phoneScreenshots",
                media_body=media,
            ).execute()
            uploaded += 1
        print(f"Uploaded {len(png_files)} phoneScreenshots for {lang}: {[p.name for p in png_files]}")
    return uploaded


def is_draft_app_error(err: Exception) -> bool:
    text = str(err).lower()
    return "draft app" in text or "status draft may be created" in text


def is_changes_not_sent_for_review_error(err: Exception) -> bool:
    text = str(err).lower()
    return (
        "changesnotsentforreview" in text
        or "changes cannot be sent for review automatically" in text
    )


def build_publisher_service(sa_json: str) -> Any:
    from google.oauth2 import service_account
    from googleapiclient.discovery import build

    credentials = service_account.Credentials.from_service_account_info(
        json.loads(sa_json),
        scopes=["https://www.googleapis.com/auth/androidpublisher"],
    )
    return build("androidpublisher", "v3", credentials=credentials, cache_discovery=False)


def check_auth(service: Any, package_name: str) -> dict[str, Any]:
    edit = service.edits().insert(body={}, packageName=package_name).execute()
    edit_id = edit["id"]
    try:
        tracks_resp = service.edits().tracks().list(packageName=package_name, editId=edit_id).execute()
        bundles_resp = service.edits().bundles().list(packageName=package_name, editId=edit_id).execute()
    finally:
        try:
            service.edits().delete(packageName=package_name, editId=edit_id).execute()
        except Exception:
            pass

    tracks = tracks_resp.get("tracks", [])
    bundles = bundles_resp.get("bundles", [])
    max_version_code = max((int(b.get("versionCode", 0)) for b in bundles), default=0)
    return {
        "package_name": package_name,
        "tracks": [
            {
                "track": t.get("track"),
                "releases": [
                    {
                        "name": r.get("name"),
                        "status": r.get("status"),
                        "versionCodes": r.get("versionCodes", []),
                    }
                    for r in t.get("releases", [])
                ],
            }
            for t in tracks
        ],
        "bundle_count": len(bundles),
        "max_version_code": max_version_code,
    }


def commit_edit_with_review_fallback(service: Any, package_name: str, edit_id: str) -> bool:
    try:
        service.edits().commit(packageName=package_name, editId=edit_id).execute()
        return True
    except Exception as err:
        if is_changes_not_sent_for_review_error(err):
            print(
                "::notice::Google Play requested changesNotSentForReview=true; "
                "committing changes cleanly without forcing auto-review.",
            )
            service.edits().commit(
                packageName=package_name,
                editId=edit_id,
                changesNotSentForReview=True,
            ).execute()
            return False
        raise


def commit_track_with_auto_fallback(
    service: Any,
    package_name: str,
    edit_id: str,
    track: str,
    requested_status: str,
    version_name: str,
    version_code: int,
    release_notes: list[dict[str, str]],
) -> tuple[str, bool]:
    candidate_statuses = ["completed", "draft"] if requested_status == "auto" else [requested_status]
    last_error: Exception | None = None

    for idx, status in enumerate(candidate_statuses):
        release_entry: dict[str, object] = {
            "name": f"{version_name} ({version_code})",
            "versionCodes": [str(version_code)],
            "status": status,
        }
        if release_notes:
            release_entry["releaseNotes"] = release_notes

        try:
            service.edits().tracks().update(
                packageName=package_name,
                editId=edit_id,
                track=track,
                body={"track": track, "releases": [release_entry]},
            ).execute()
            sent_for_review = commit_edit_with_review_fallback(service, package_name, edit_id)
            return status, sent_for_review
        except Exception as err:
            last_error = err
            has_fallback = idx + 1 < len(candidate_statuses)
            if has_fallback and is_draft_app_error(err):
                print(
                    "::notice::App is still in draft/initial-review state on Google Play; "
                    "falling back automatically from 'completed' to 'draft'.",
                )
                continue
            raise

    assert last_error is not None
    raise last_error


def write_github_outputs(output_path: Path | None, values: dict[str, str]) -> None:
    if not output_path:
        return
    with output_path.open("a", encoding="utf-8") as handle:
        for key, value in values.items():
            handle.write(f"{key}={value}\n")


def build_parser() -> argparse.ArgumentParser:
    parser = argparse.ArgumentParser(description="Upload signed AAB & Store Listings to Google Play Console")
    parser.add_argument("--aab", type=Path, default=None, help="Path to signed app-release.aab")
    parser.add_argument("--package-name", default="com.dynox.eutrip", help="Android applicationId")
    parser.add_argument("--track", default="production", choices=ALLOWED_TRACKS)
    parser.add_argument("--status", default="auto", choices=ALLOWED_STATUSES)
    parser.add_argument("--version-name", default="", help="Release display name")
    parser.add_argument("--release-notes-dir", type=Path, default=Path("play_store/release-notes"))
    parser.add_argument("--listings-dir", type=Path, default=None)
    parser.add_argument("--screenshots-dir", type=Path, default=None)
    parser.add_argument("--icon-path", type=Path, default=None)
    parser.add_argument("--feature-graphic-path", type=Path, default=None)
    parser.add_argument("--github-output", type=Path, default=None)
    parser.add_argument("--dry-run", action="store_true")
    parser.add_argument("--check-auth", action="store_true")
    parser.add_argument(
        "--metadata-only",
        action="store_true",
        help="Sync store listings and phone screenshots without uploading an AAB or changing tracks",
    )
    return parser


def main(argv: list[str] | None = None) -> int:
    args = build_parser().parse_args(argv)

    if args.check_auth:
        sa_json = os.environ.get("GOOGLE_PLAY_SERVICE_ACCOUNT_JSON", "").strip()
        if not sa_json:
            print("::error::GOOGLE_PLAY_SERVICE_ACCOUNT_JSON environment variable is empty.", file=sys.stderr)
            return 1
        try:
            service = build_publisher_service(sa_json)
            summary = check_auth(service, args.package_name)
            print("PLAY AUTH CHECK OK:")
            print(json.dumps(summary, indent=2, ensure_ascii=False))
            write_github_outputs(
                args.github_output,
                {
                    "auth_ok": "true",
                    "max_version_code": str(summary["max_version_code"]),
                },
            )
            return 0
        except Exception as err:
            print(f"::error::Google Play auth check failed: {err}", file=sys.stderr)
            return 1

    if args.metadata_only:
        listings = load_store_listings(args.listings_dir)
        if args.dry_run:
            pngs = (
                sorted(args.screenshots_dir.glob("*.png"))[:MAX_PHONE_SCREENSHOTS]
                if args.screenshots_dir and args.screenshots_dir.is_dir()
                else []
            )
            print(
                f"DRY-RUN METADATA-ONLY OK: package={args.package_name}, "
                f"listings={[l['language'] for l in listings]}, screenshots={[p.name for p in pngs]}",
            )
            return 0
        sa_json = os.environ.get("GOOGLE_PLAY_SERVICE_ACCOUNT_JSON", "").strip()
        if not sa_json:
            print("::error::GOOGLE_PLAY_SERVICE_ACCOUNT_JSON environment variable is empty.", file=sys.stderr)
            return 1
        from googleapiclient.errors import HttpError

        service = build_publisher_service(sa_json)
        try:
            edit = service.edits().insert(body={}, packageName=args.package_name).execute()
            edit_id = edit["id"]

            updated_locales: list[str] = []
            if listings:
                updated_locales = sync_store_listings(service, args.package_name, edit_id, listings)

            screenshots_uploaded = 0
            target_locales = updated_locales or DEFAULT_LOCALES
            if args.screenshots_dir and args.screenshots_dir.is_dir():
                screenshots_uploaded = sync_phone_screenshots(
                    service,
                    args.package_name,
                    edit_id,
                    args.screenshots_dir,
                    target_locales,
                )
            graphics_uploaded = sync_store_graphics(
                service,
                args.package_name,
                edit_id,
                target_locales,
                args.icon_path,
                args.feature_graphic_path,
            )

            sent_for_review = commit_edit_with_review_fallback(service, args.package_name, edit_id)
            write_github_outputs(
                args.github_output,
                {
                    "effective_status": "metadata-only",
                    "sent_for_review": "true" if sent_for_review else "false",
                    "listings_updated": ",".join(updated_locales),
                    "screenshots_uploaded": str(screenshots_uploaded),
                    "graphics_uploaded": str(graphics_uploaded),
                },
            )
            print(
                f"SUCCESS: Synced metadata only (sent_for_review={sent_for_review}, "
                f"listings={updated_locales}, screenshots_uploaded={screenshots_uploaded}, "
                f"graphics_uploaded={graphics_uploaded}).",
            )
            return 0
        except HttpError as err:
            print(f"::error::Google Play API error ({err.status_code}): {err}", file=sys.stderr)
            return 1

    if not args.aab or not args.aab.is_file():
        print(f"::error::AAB not found: {args.aab}", file=sys.stderr)
        return 1
    if not args.version_name:
        print("::error::--version-name is required when uploading an AAB.", file=sys.stderr)
        return 1

    release_notes = load_release_notes(args.release_notes_dir)
    listings = load_store_listings(args.listings_dir)
    if args.dry_run:
        print(
            f"DRY-RUN OK: package={args.package_name}, aab={args.aab}, "
            f"track={args.track}, status={args.status}, locales={[n['language'] for n in release_notes]}, "
            f"listings={[l['language'] for l in listings]}",
        )
        return 0

    sa_json = os.environ.get("GOOGLE_PLAY_SERVICE_ACCOUNT_JSON", "").strip()
    if not sa_json:
        print("::error::GOOGLE_PLAY_SERVICE_ACCOUNT_JSON environment variable is empty.", file=sys.stderr)
        return 1

    from googleapiclient.errors import HttpError
    from googleapiclient.http import MediaFileUpload

    service = build_publisher_service(sa_json)

    try:
        edit = service.edits().insert(body={}, packageName=args.package_name).execute()
        edit_id = edit["id"]

        media = MediaFileUpload(str(args.aab), mimetype="application/octet-stream", resumable=True)
        bundle = (
            service.edits()
            .bundles()
            .upload(packageName=args.package_name, editId=edit_id, media_body=media)
            .execute()
        )
        version_code = int(bundle["versionCode"])
        print(f"Uploaded AAB bundle: versionCode={version_code}")

        updated_locales: list[str] = []
        if listings:
            updated_locales = sync_store_listings(service, args.package_name, edit_id, listings)

        screenshots_uploaded = 0
        target_locales = updated_locales or DEFAULT_LOCALES
        if args.screenshots_dir and args.screenshots_dir.is_dir():
            screenshots_uploaded = sync_phone_screenshots(
                service,
                args.package_name,
                edit_id,
                args.screenshots_dir,
                target_locales,
            )
        graphics_uploaded = sync_store_graphics(
            service,
            args.package_name,
            edit_id,
            target_locales,
            args.icon_path,
            args.feature_graphic_path,
        )

        effective_status, sent_for_review = commit_track_with_auto_fallback(
            service=service,
            package_name=args.package_name,
            edit_id=edit_id,
            track=args.track,
            requested_status=args.status,
            version_name=args.version_name,
            version_code=version_code,
            release_notes=release_notes,
        )
        write_github_outputs(
            args.github_output,
            {
                "effective_status": effective_status,
                "sent_for_review": "true" if sent_for_review else "false",
                "uploaded_version_code": str(version_code),
                "listings_updated": ",".join(updated_locales),
                "screenshots_uploaded": str(screenshots_uploaded),
                "graphics_uploaded": str(graphics_uploaded),
            },
        )
        print(
            f"SUCCESS: Committed versionCode={version_code} to track='{args.track}' "
            f"(effective_status='{effective_status}', sent_for_review={sent_for_review}, "
            f"listings={updated_locales}, screenshots_uploaded={screenshots_uploaded}, "
            f"graphics_uploaded={graphics_uploaded}).",
        )
        return 0
    except HttpError as err:
        print(f"::error::Google Play API error ({err.status_code}): {err}", file=sys.stderr)
        return 1


if __name__ == "__main__":
    raise SystemExit(main())
