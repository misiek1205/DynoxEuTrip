#!/usr/bin/env python3
"""Validate DynoxEuTrip offline catalog schema, block broker domains, check freshness & live HTTP."""

from __future__ import annotations

import argparse
import datetime as dt
import json
import socket
import sys
import urllib.error
import urllib.parse
import urllib.request
from pathlib import Path

REQUIRED_COUNTRIES = {"PL", "DE", "CZ", "SK", "AT", "HR", "IT", "FR", "CH", "SI", "HU", "NL"}
BLOCKED_BROKER_DOMAINS = (
    "vintrica.com",
    "tollhopper.com",
    "autopay.pl",
    "winiety24",
    "e-winiety.pl",
    "vignettes.eu",
    "tolltickets.com",
)
MAX_AGE_DAYS = 180
SOFT_WAF_CODES = {403, 429}
SOFT_TIMEOUT_WAF_HOSTS = {"evinjeta.dars.si"}


def validate_catalog(data: dict, today: dt.date | None = None) -> tuple[list[str], list[str]]:
    errors: list[str] = []
    warnings: list[str] = []
    today = today or dt.date.today()

    for key in ("catalogVersion", "lastVerifiedDate", "yourEuropeUrl", "polishPointsUrl", "fxToPln", "countries", "polishSpeedFines"):
        if key not in data:
            errors.append(f"Missing top-level key: {key}")
    if errors:
        return errors, warnings

    try:
        verified = dt.date.fromisoformat(data["lastVerifiedDate"])
        age = (today - verified).days
        if age > MAX_AGE_DAYS:
            errors.append(f"Catalog is stale: lastVerifiedDate={verified} ({age} days old > {MAX_AGE_DAYS})")
        elif age > MAX_AGE_DAYS - 30:
            warnings.append(f"Catalog verification approaching limit: {age} days old")
    except ValueError:
        errors.append(f"Invalid lastVerifiedDate: {data.get('lastVerifiedDate')}")

    countries = data["countries"]
    codes = {c.get("code") for c in countries}
    missing = REQUIRED_COUNTRIES - codes
    if missing:
        errors.append(f"Missing required countries: {sorted(missing)}")

    urls = collect_urls(data)
    for url in urls:
        parsed = urllib.parse.urlparse(url)
        if parsed.scheme != "https" or not parsed.netloc:
            errors.append(f"Non-HTTPS or invalid URL: {url}")
        host = parsed.netloc.lower()
        for broker in BLOCKED_BROKER_DOMAINS:
            if broker in host:
                errors.append(f"Forbidden third-party broker/reseller URL detected: {url}")

    for c in countries:
        code = c.get("code", "?")
        sc = c.get("speedCar", {})
        if not all(k in sc for k in ("urban", "rural", "express", "motorway")):
            errors.append(f"{code}: incomplete speedCar")
        vig = c.get("vignette", {})
        if vig.get("tollType") == "E_VIGNETTE" and not vig.get("tiers"):
            errors.append(f"{code}: E_VIGNETTE must have at least one price tier")
        for tier in vig.get("tiers", []):
            if tier.get("price", 0) <= 0:
                errors.append(f"{code}: invalid non-positive tier price {tier}")

    fines = data["polishSpeedFines"]
    if len(fines) < 10:
        errors.append(f"polishSpeedFines expected >= 10 brackets, got {len(fines)}")

    return errors, warnings


def collect_urls(data: dict) -> list[str]:
    seen: list[str] = []
    for raw in (data.get("yourEuropeUrl"), data.get("polishPointsUrl")):
        if raw and raw not in seen:
            seen.append(raw)
    for c in data.get("countries", []):
        for raw in (c.get("rulesSourceUrl"), c.get("vignette", {}).get("officialUrl")):
            if raw and raw not in seen:
                seen.append(raw)
    return seen


def classify_http_result(
    url: str,
    status: int | None,
    err_msg: str | None = None,
    is_timeout: bool = False,
    dns_ok: bool = False,
) -> tuple[str, str]:
    if status is not None:
        if 200 <= status < 400:
            return "OK", f"HTTP {status} -> {url}"
        if status in SOFT_WAF_CODES:
            return "WARN", f"HTTP {status} (WAF/bot filter, verify manually) -> {url}"
        return "ERROR", f"HTTP {status} -> {url}"
    host = urllib.parse.urlparse(url).netloc.lower()
    if is_timeout and dns_ok and host in SOFT_TIMEOUT_WAF_HOSTS:
        return "WARN", f"Timeout from cloud runner (DNS OK, known WAF/geo-filtered host; verify manually) -> {url}"
    return "ERROR", f"Network/DNS error ({err_msg}) -> {url}"


def _is_dns_resolvable(host: str) -> bool:
    try:
        socket.getaddrinfo(host, 443)
        return True
    except OSError:
        return False


def _is_timeout_error(err: BaseException) -> bool:
    if isinstance(err, (TimeoutError, socket.timeout)):
        return True
    if isinstance(err, urllib.error.URLError) and isinstance(err.reason, (TimeoutError, socket.timeout)):
        return True
    return "timed out" in str(err).lower()


def check_url_live(url: str, timeout: int = 15, retries: int = 2) -> tuple[str, str]:
    req = urllib.request.Request(
        url,
        headers={
            "User-Agent": (
                "Mozilla/5.0 (X11; Linux x86_64) AppleWebKit/537.36 "
                "(KHTML, like Gecko) Chrome/131.0.0.0 Safari/537.36"
            ),
            "Accept": "text/html,application/xhtml+xml",
            "Accept-Language": "en-US,en;q=0.9",
        },
        method="GET",
    )
    last_err: BaseException | None = None
    for attempt in range(max(1, retries)):
        try:
            with urllib.request.urlopen(req, timeout=timeout) as resp:
                return classify_http_result(url, resp.status)
        except urllib.error.HTTPError as e:
            return classify_http_result(url, e.code)
        except Exception as e:  # noqa: BLE001
            last_err = e
            if not _is_timeout_error(e) or attempt + 1 >= max(1, retries):
                break
    is_timeout = last_err is not None and _is_timeout_error(last_err)
    host = urllib.parse.urlparse(url).netloc.lower()
    dns_ok = _is_dns_resolvable(host) if is_timeout and host else False
    return classify_http_result(url, None, str(last_err), is_timeout=is_timeout, dns_ok=dns_ok)


def main(argv: list[str] | None = None) -> int:
    parser = argparse.ArgumentParser(description="Validate DynoxEuTrip official catalog and source URLs.")
    parser.add_argument(
        "--catalog",
        type=Path,
        default=Path("app/src/main/assets/eu_trip_catalog.json"),
    )
    parser.add_argument("--live", action="store_true", help="Also verify live HTTP reachability of official URLs.")
    parser.add_argument("--offline-only", action="store_true", help="Skip live HTTP checks.")
    args = parser.parse_args(argv)

    data = json.loads(args.catalog.read_text(encoding="utf-8"))
    errors, warnings = validate_catalog(data)

    if args.live and not args.offline_only:
        for url in collect_urls(data):
            level, msg = check_url_live(url)
            print(f"[{level}] {msg}")
            if level == "ERROR":
                errors.append(msg)
            elif level == "WARN":
                warnings.append(msg)

    for w in warnings:
        print(f"WARN: {w}")
    if errors:
        for e in errors:
            print(f"ERROR: {e}", file=sys.stderr)
        return 1

    print(
        f"OK: catalog v{data['catalogVersion']} (verified {data['lastVerifiedDate']}, "
        f"{len(data['countries'])} countries, {len(collect_urls(data))} official URLs)",
    )
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
