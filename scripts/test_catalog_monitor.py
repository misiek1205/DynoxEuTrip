from __future__ import annotations

import datetime as dt
import json
import unittest
from pathlib import Path

from scripts import check_catalog_sources as monitor


class CatalogMonitorTests(unittest.TestCase):
    def _load_real(self) -> dict:
        path = Path("app/src/main/assets/eu_trip_catalog.json")
        return json.loads(path.read_text(encoding="utf-8"))

    def test_real_catalog_is_valid_and_fresh(self) -> None:
        data = self._load_real()
        today = dt.date.fromisoformat(data["lastVerifiedDate"])
        errors, _ = monitor.validate_catalog(data, today=today)
        self.assertEqual(errors, [])

    def test_rejects_broker_domain(self) -> None:
        data = self._load_real()
        data["countries"][2]["vignette"]["officialUrl"] = "https://www.vintrica.com/czech"
        errors, _ = monitor.validate_catalog(data, today=dt.date.fromisoformat(data["lastVerifiedDate"]))
        self.assertTrue(any("broker" in e.lower() for e in errors))

    def test_flags_stale_catalog(self) -> None:
        data = self._load_real()
        future = dt.date.fromisoformat(data["lastVerifiedDate"]) + dt.timedelta(days=200)
        errors, _ = monitor.validate_catalog(data, today=future)
        self.assertTrue(any("stale" in e.lower() for e in errors))

    def test_classifies_waf_403_as_warn_and_404_as_error(self) -> None:
        self.assertEqual(monitor.classify_http_result("https://a.gov", 200)[0], "OK")
        self.assertEqual(monitor.classify_http_result("https://a.gov", 403)[0], "WARN")
        self.assertEqual(monitor.classify_http_result("https://a.gov", 429)[0], "WARN")
        self.assertEqual(monitor.classify_http_result("https://a.gov", 404)[0], "ERROR")
        self.assertEqual(monitor.classify_http_result("https://a.gov", None, "DNS fail")[0], "ERROR")

    def test_classifies_known_waf_timeout_vs_dns_error(self) -> None:
        self.assertEqual(
            monitor.classify_http_result("https://evinjeta.dars.si/", None, "timed out", is_timeout=True, dns_ok=True)[0],
            "WARN",
        )
        self.assertEqual(
            monitor.classify_http_result("https://evinjeta.dars.si/", None, "timed out", is_timeout=True, dns_ok=False)[0],
            "ERROR",
        )
        self.assertEqual(
            monitor.classify_http_result("https://edalnice.gov.cz/", None, "timed out", is_timeout=True, dns_ok=True)[0],
            "ERROR",
        )


if __name__ == "__main__":
    unittest.main()
