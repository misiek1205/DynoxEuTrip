#!/usr/bin/env python3
"""Unit tests for zero-touch release automation scripts."""

from __future__ import annotations

import json
import tempfile
import unittest
from pathlib import Path
from unittest.mock import MagicMock, patch

from scripts import check_catalog_sources, prepare_auto_release, upload_to_play

SAMPLE_GRADLE = """
android {
    defaultConfig {
        applicationId = "com.dynox.eutrip"
        minSdk = 26
        targetSdk = 36
        val defaultVersionCode = 1
        val defaultVersionName = "1.0.0"
        versionCode = providers.gradleProperty("versionCode").map(String::toInt).getOrElse(defaultVersionCode)
        versionName = providers.gradleProperty("versionName").getOrElse(defaultVersionName)
    }
}
"""


class PrepareAutoReleaseTests(unittest.TestCase):
    def test_parse_and_update_gradle_version(self) -> None:
        code, name = prepare_auto_release.parse_gradle_version(SAMPLE_GRADLE)
        self.assertEqual((code, name), (1, "1.0.0"))

        updated = prepare_auto_release.update_gradle_version(SAMPLE_GRADLE, 5, "1.2.0")
        self.assertEqual(prepare_auto_release.parse_gradle_version(updated), (5, "1.2.0"))

    def test_determine_bump_kind_and_semver(self) -> None:
        self.assertEqual(
            prepare_auto_release.determine_bump_kind("auto", ["fix: trailer label", "chore(release): bump [skip ci]"]),
            "patch",
        )
        self.assertEqual(
            prepare_auto_release.determine_bump_kind("auto", ["feat(trailer): add hitch adjust"]),
            "minor",
        )
        self.assertEqual(
            prepare_auto_release.determine_bump_kind("auto", ["feat!: new calibration schema"]),
            "major",
        )
        self.assertEqual(prepare_auto_release.bump_semver("1.0.0", "patch"), "1.0.1")
        self.assertEqual(prepare_auto_release.bump_semver("1.0.4", "minor"), "1.1.0")
        self.assertEqual(prepare_auto_release.bump_semver("1.2.3", "major"), "2.0.0")
        self.assertEqual(prepare_auto_release.bump_semver("1.2.3", "none"), "1.2.3")

    def test_format_release_notes_respects_play_500_char_limit_and_all_locales(self) -> None:
        commits = [
            "chore(release): bump version to v1.0.1 (build 2) [skip ci]",
            "Merge pull request #2 from misiek1205/feat/test",
            "feat(trailer): Add 3-point hitch mode (#2)",
            "fix(tilt): Symmetric danger arc (#3)",
            "fix(tilt): Symmetric danger arc",
        ]
        pl_notes = prepare_auto_release.format_release_notes("1.1.0", commits, "pl-PL")
        en_notes = prepare_auto_release.format_release_notes("1.1.0", commits, "en-US")
        de_notes = prepare_auto_release.format_release_notes("1.1.0", commits, "de-DE")

        for note in (pl_notes, en_notes, de_notes):
            self.assertLessEqual(len(note), 500)
            self.assertNotIn("[skip ci]", note)
            self.assertEqual(note.count("Symmetric danger arc"), 1)
        self.assertTrue(pl_notes.startswith("Dynox Podróż UE & Winiety v1.1.0"))
        self.assertTrue(en_notes.startswith("Dynox Car Import & Contract v1.1.0"))
        self.assertTrue(de_notes.startswith("Dynox Autoimport & Kaufvertrag v1.1.0"))

    def test_main_dry_run_does_not_mutate_files(self) -> None:
        with tempfile.TemporaryDirectory() as tmp:
            root = Path(tmp)
            gradle = root / "build.gradle.kts"
            gradle.write_text(SAMPLE_GRADLE, encoding="utf-8")
            notes_dir = root / "release-notes"
            gh_out = root / "gh_output.txt"

            exit_code = prepare_auto_release.main(
                [
                    "--gradle-file",
                    str(gradle),
                    "--release-notes-dir",
                    str(notes_dir),
                    "--repo-root",
                    str(root),
                    "--bump",
                    "patch",
                    "--github-output",
                    str(gh_out),
                    "--dry-run",
                ],
            )
            self.assertEqual(exit_code, 0)
            self.assertEqual(gradle.read_text(encoding="utf-8"), SAMPLE_GRADLE)
            self.assertFalse(notes_dir.exists())
            out_text = gh_out.read_text(encoding="utf-8")
            self.assertIn("code=2", out_text)
            self.assertIn("name=1.0.1", out_text)


class UploadToPlayTests(unittest.TestCase):
    def test_auto_status_falls_back_to_draft_for_draft_app(self) -> None:
        service = MagicMock()
        tracks_update = service.edits.return_value.tracks.return_value.update
        commit = service.edits.return_value.commit
        tracks_update.return_value.execute.side_effect = [
            RuntimeError("Only releases with status draft may be created on draft app."),
            {},
        ]
        commit.return_value.execute.return_value = {}

        effective, sent_for_review = upload_to_play.commit_track_with_auto_fallback(
            service=service,
            package_name="com.dynox.eutrip",
            edit_id="edit-123",
            track="production",
            requested_status="auto",
            version_name="1.0.1",
            version_code=2,
            release_notes=[{"language": "en-US", "text": "Bug fixes"}],
        )
        self.assertEqual(effective, "draft")
        self.assertTrue(sent_for_review)

    def test_real_play_store_listings_and_notes_respect_limits(self) -> None:
        listings = upload_to_play.load_store_listings(Path("play_store/listings"))
        self.assertEqual({item["language"] for item in listings}, {"pl-PL", "en-US", "de-DE"})
        notes = upload_to_play.load_release_notes(Path("play_store/release-notes"))
        self.assertEqual({item["language"] for item in notes}, {"pl-PL", "en-US", "de-DE"})

    def test_full_descriptions_include_non_gov_disclaimer_and_all_catalog_urls(self) -> None:
        catalog = json.loads(Path("app/src/main/assets/eu_trip_catalog.json").read_text(encoding="utf-8"))
        urls = check_catalog_sources.collect_urls(catalog)
        self.assertEqual(len(urls), 15)
        expected_disclaimer = {
            "pl-PL": "nie reprezentuje",
            "en-US": "not represent any government",
            "de-DE": "vertritt keine staatliche",
        }
        for locale, phrase in expected_disclaimer.items():
            desc = Path(f"play_store/listings/{locale}/full_description.txt").read_text(encoding="utf-8")
            self.assertLessEqual(len(desc), 4000, f"{locale} exceeds 4000 chars: {len(desc)}")
            self.assertIn(phrase, desc.lower(), f"{locale} missing non-government disclaimer")
            for url in urls:
                self.assertIn(url, desc, f"{locale} missing official URL: {url}")

    def test_check_auth_deletes_temporary_edit(self) -> None:
        service = MagicMock()
        service.edits.return_value.insert.return_value.execute.return_value = {"id": "temp-edit-1"}
        service.edits.return_value.tracks.return_value.list.return_value.execute.return_value = {"tracks": []}
        service.edits.return_value.bundles.return_value.list.return_value.execute.return_value = {
            "bundles": [{"versionCode": 1}],
        }
        summary = upload_to_play.check_auth(service, "com.dynox.eutrip")
        self.assertEqual(summary["max_version_code"], 1)
        service.edits.return_value.delete.assert_called_once_with(
            packageName="com.dynox.eutrip",
            editId="temp-edit-1",
        )

    def test_metadata_only_syncs_listings_and_screenshots_without_aab(self) -> None:
        service = MagicMock()
        service.edits.return_value.insert.return_value.execute.return_value = {"id": "meta-edit-1"}
        service.edits.return_value.commit.return_value.execute.return_value = {}
        with tempfile.TemporaryDirectory() as tmp:
            root = Path(tmp)
            shots = root / "screenshots"
            shots.mkdir()
            (shots / "01_hero.png").write_bytes(b"\x89PNG\r\n\x1a\n")
            gh_out = root / "gh_output.txt"
            with (
                patch.dict("os.environ", {"GOOGLE_PLAY_SERVICE_ACCOUNT_JSON": "{}"}, clear=False),
                patch.object(upload_to_play, "build_publisher_service", return_value=service),
                patch.dict(
                    "sys.modules",
                    {"googleapiclient.http": MagicMock(), "googleapiclient.errors": MagicMock(HttpError=RuntimeError)},
                ),
            ):
                rc = upload_to_play.main(
                    [
                        "--metadata-only",
                        "--package-name",
                        "com.dynox.eutrip",
                        "--listings-dir",
                        "play_store/listings",
                        "--screenshots-dir",
                        str(shots),
                        "--github-output",
                        str(gh_out),
                    ],
                )
            self.assertEqual(rc, 0)
            self.assertEqual(service.edits.return_value.bundles.return_value.upload.call_count, 0)
            self.assertEqual(service.edits.return_value.tracks.return_value.update.call_count, 0)
            self.assertEqual(service.edits.return_value.listings.return_value.update.call_count, 3)
            self.assertEqual(service.edits.return_value.images.return_value.upload.call_count, 3)
            service.edits.return_value.commit.assert_called_once()
            out_text = gh_out.read_text(encoding="utf-8")
            self.assertIn("effective_status=metadata-only", out_text)
            self.assertIn("screenshots_uploaded=3", out_text)


if __name__ == "__main__":
    unittest.main()
