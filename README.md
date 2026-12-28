# Dynox Podróż Autem & Przepisy UE (`com.dynox.eutrip`)

Offline companion app for driving across Europe: road rules for 12 countries, official 2026 e-vignette prices & route cost estimator, Polish 2026 speeding fine tariff with recidivism 2× & penalty points, and a persistent pre-trip checklist.

## Key Properties

- **100% offline**: Zero runtime permissions, zero `INTERNET` permission, zero ads, zero accounts, zero tracking.
- **Official sources only**: Direct links to official government/operator toll portals (no broker/reseller domains):
  - EU rules: [europa.eu (Your Europe)](https://europa.eu/youreurope/citizens/travel/driving-abroad/road-rules-and-safety/index_en.htm)
  - PL: [etoll.gov.pl](https://etoll.gov.pl/) · [gov.pl points check](https://www.gov.pl/web/gov/sprawdz-swoje-punkty-karne)
  - DE: [autobahn.de](https://www.autobahn.de/)
  - CZ: [edalnice.gov.cz](https://edalnice.gov.cz/)
  - SK: [eznamka.sk](https://eznamka.sk/)
  - AT: [shop.asfinag.at](https://shop.asfinag.at/)
  - HR: [hac.hr](https://www.hac.hr/)
  - IT: [autostrade.it](https://www.autostrade.it/)
  - FR: [vinci-autoroutes.com](https://www.vinci-autoroutes.com/fr/) · [certificat-air.gouv.fr](https://www.certificat-air.gouv.fr/)
  - CH: [via.admin.ch](https://via.admin.ch/)
  - SI: [evinjeta.dars.si](https://evinjeta.dars.si/)
  - HU: [ematrica.nemzetiutdij.hu](https://ematrica.nemzetiutdij.hu/)
  - NL: [rijksoverheid.nl](https://www.rijksoverheid.nl/onderwerpen/verkeersveiligheid)
- **Languages**: Polish (`pl-PL`), English (`en-US`), German (`de-DE`) with instant in-app switching.
- **Catalog**: `app/src/main/assets/eu_trip_catalog.json` (versioned & dated, shown inside the app).

## Automated Monitoring & Checks

The app itself never accesses the network. Instead, `.github/workflows/catalog-monitor.yml` runs every Monday at 07:00 UTC (and via `workflow_dispatch`) to execute `scripts/check_catalog_sources.py --live`:
- Validates catalog schema and rejects known broker/reseller domains.
- Checks freshness (`lastVerifiedDate` ≤ 180 days).
- Verifies HTTP reachability of every official URL (WAF `403`/`429` = soft warning; `404`/`410`/`5xx`/DNS = error).
- Opens or updates a single GitHub Issue when an official link breaks or data becomes stale.

## Local Development

```powershell
# Python catalog monitor tests + live URL check
python -m unittest discover -s scripts -p "test_*.py" -v
python scripts/check_catalog_sources.py --live

# Android verification gate
.\gradlew.bat :app:detektMain :app:lintDebug :app:testDebugUnitTest :app:assembleDebug :app:assembleRelease --no-daemon "-Pkotlin.compiler.execution.strategy=in-process"
```

## Privacy Policy

- PL: `https://autoai-labs.com/pl/privacy/eutrip/`
- EN: `https://autoai-labs.com/privacy/eutrip/`
