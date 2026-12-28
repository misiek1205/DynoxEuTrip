package com.dynox.eutrip.domain

import androidx.compose.runtime.Immutable

enum class AppLang {
    PL,
    EN,
    DE,
}

enum class TollType {
    FREE,
    E_VIGNETTE,
    DISTANCE,
}

enum class VignetteDuration {
    ONE_DAY,
    TEN_DAYS,
    MONTH,
    YEAR,
}

@Immutable
data class SpeedLimits(
    val urban: Int,
    val rural: Int,
    val express: Int,
    /** -1 means no general statutory speed limit (e.g., German Autobahn). */
    val motorway: Int,
)

@Immutable
data class VignetteTier(
    val duration: VignetteDuration,
    val labelPl: String,
    val labelEn: String,
    val labelDe: String,
    val price: Double,
) {
    fun label(lang: AppLang): String = when (lang) {
        AppLang.PL -> labelPl
        AppLang.EN -> labelEn
        AppLang.DE -> labelDe
    }
}

@Immutable
data class VignetteInfo(
    val tollType: TollType,
    val portalName: String,
    val officialUrl: String,
    val currency: String,
    val notePl: String,
    val noteEn: String,
    val noteDe: String,
    val tiers: List<VignetteTier>,
    val trailerSecondVignette: Boolean,
) {
    fun note(lang: AppLang): String = when (lang) {
        AppLang.PL -> notePl
        AppLang.EN -> noteEn
        AppLang.DE -> noteDe
    }
}

@Immutable
data class CountryRule(
    val code: String,
    val flag: String,
    val namePl: String,
    val nameEn: String,
    val nameDe: String,
    val emergencyNote: String,
    val speedCar: SpeedLimits,
    val speedTrailer: SpeedLimits,
    val bacGeneral: Double,
    val bacNovice: Double,
    val drlPl: String,
    val drlEn: String,
    val drlDe: String,
    val equipmentPl: List<String>,
    val equipmentEn: List<String>,
    val equipmentDe: List<String>,
    val winterTiresPl: String,
    val winterTiresEn: String,
    val winterTiresDe: String,
    val ecoZonePl: String,
    val ecoZoneEn: String,
    val ecoZoneDe: String,
    val tipPl: String,
    val tipEn: String,
    val tipDe: String,
    val rulesSourceUrl: String,
    val vignette: VignetteInfo,
) {
    fun name(lang: AppLang): String = when (lang) {
        AppLang.PL -> namePl
        AppLang.EN -> nameEn
        AppLang.DE -> nameDe
    }

    fun drl(lang: AppLang): String = when (lang) {
        AppLang.PL -> drlPl
        AppLang.EN -> drlEn
        AppLang.DE -> drlDe
    }

    fun equipment(lang: AppLang): List<String> = when (lang) {
        AppLang.PL -> equipmentPl
        AppLang.EN -> equipmentEn
        AppLang.DE -> equipmentDe
    }

    fun winterTires(lang: AppLang): String = when (lang) {
        AppLang.PL -> winterTiresPl
        AppLang.EN -> winterTiresEn
        AppLang.DE -> winterTiresDe
    }

    fun ecoZone(lang: AppLang): String = when (lang) {
        AppLang.PL -> ecoZonePl
        AppLang.EN -> ecoZoneEn
        AppLang.DE -> ecoZoneDe
    }

    fun tip(lang: AppLang): String = when (lang) {
        AppLang.PL -> tipPl
        AppLang.EN -> tipEn
        AppLang.DE -> tipDe
    }
}

@Immutable
data class SpeedFineBracket(
    val id: String,
    val label: String,
    val minOver: Int,
    val maxOver: Int,
    val finePln: Int,
    val recidivismPln: Int?,
    val points: Int,
    val licenseLossRisk: Boolean,
)

@Immutable
data class CommonOffense(
    val titlePl: String,
    val titleEn: String,
    val titleDe: String,
    val fine: String,
    val points: Int,
) {
    fun title(lang: AppLang): String = when (lang) {
        AppLang.PL -> titlePl
        AppLang.EN -> titleEn
        AppLang.DE -> titleDe
    }
}

@Immutable
data class EuTripCatalog(
    val catalogVersion: String,
    val lastVerifiedDate: String,
    val fxReferenceDate: String,
    val yourEuropeUrl: String,
    val polishPointsUrl: String,
    val fxToPln: Map<String, Double>,
    val countries: List<CountryRule>,
    val polishSpeedFines: List<SpeedFineBracket>,
    val polishCommonOffenses: List<CommonOffense>,
)

@Immutable
data class TripChecklistItem(
    val id: String,
    val titlePl: String,
    val titleEn: String,
    val titleDe: String,
    val detailPl: String,
    val detailEn: String,
    val detailDe: String,
) {
    fun title(lang: AppLang): String = when (lang) {
        AppLang.PL -> titlePl
        AppLang.EN -> titleEn
        AppLang.DE -> titleDe
    }

    fun detail(lang: AppLang): String = when (lang) {
        AppLang.PL -> detailPl
        AppLang.EN -> detailEn
        AppLang.DE -> detailDe
    }
}

object TripChecklistCatalog {
    val ITEMS: List<TripChecklistItem> = listOf(
        TripChecklistItem(
            id = "docs",
            titlePl = "Dokumenty, OC i Zielona Karta",
            titleEn = "Documents, insurance & Green Card",
            titleDe = "Dokumente, Versicherung & Grüne Karte",
            detailPl = "Dowód rejestracyjny, prawo jazdy, polisa OC, EKUZ i Zielona Karta (poza UE/EOG).",
            detailEn = "Registration, driving license, motor policy, EHIC & Green Card (outside EU/EEA).",
            detailDe = "Zulassung, Führerschein, Versicherung, EHIC & Grüne Karte (außerhalb EU).",
        ),
        TripChecklistItem(
            id = "safety_kit",
            titlePl = "Trójkąt, kamizelki, apteczka i gaśnica",
            titleEn = "Triangle, hi-vis vests, first-aid & extinguisher",
            titleDe = "Warndreieck, Warnwesten, Verbandkasten & Löscher",
            detailPl = "W wielu krajach kamizelka musi być w kabinie dla każdego pasażera (HU, AT, IT).",
            detailEn = "Keep hi-vis vests inside the cabin for every passenger (HU, AT, IT).",
            detailDe = "Warnwesten griffbereit im Innenraum für alle Mitfahrer mitführen.",
        ),
        TripChecklistItem(
            id = "tires",
            titlePl = "Ciśnienie i bieżnik opon (+ koło/zestaw)",
            titleEn = "Tire pressure & tread (+ spare / kit)",
            titleDe = "Reifendruck & Profil (+ Ersatzrad / Pannenset)",
            detailPl = "Dopompuj opony pod pełny bagaż i sprawdź datę ważności zestawu naprawczego.",
            detailEn = "Set loaded tire pressure and check the repair sealant expiry date.",
            detailDe = "Reifendruck für volle Beladung anpassen und Pannenset-Datum prüfen.",
        ),
        TripChecklistItem(
            id = "fluids",
            titlePl = "Olej, płyn chłodniczy i hamulcowy",
            titleEn = "Engine oil, coolant & brake fluid",
            titleDe = "Motoröl, Kühl- & Bremsflüssigkeit",
            detailPl = "Sprawdź poziomy na zimnym silniku; weź małą butelkę oleju na dolewkę.",
            detailEn = "Check levels on a cold engine and pack a small top-up bottle of oil.",
            detailDe = "Füllstände bei kaltem Motor prüfen; kleine Flasche Öl mitnehmen.",
        ),
        TripChecklistItem(
            id = "wiper_lights",
            titlePl = "Płyn do spryskiwaczy i oświetlenie",
            titleEn = "Washer fluid & exterior lights",
            titleDe = "Scheibenwischwasser & Beleuchtung",
            detailPl = "Uzupełnij płyn (zimą mrozoodporny) i sprawdź światła mijania, stop oraz kierunkowskazy.",
            detailEn = "Top up fluid (winter mix in cold months) and verify headlights, brake & turn signals.",
            detailDe = "Wischwasser auffüllen und Abblend-, Brems- sowie Blinklichter testen.",
        ),
        TripChecklistItem(
            id = "vignettes",
            titlePl = "E-winiety kupione w oficjalnym sklepie",
            titleEn = "E-vignettes bought on official portals",
            titleDe = "E-Vignetten in offiziellen Portalen gekauft",
            detailPl = "Porównaj dokładnie numer rejestracyjny i datę startu — zero prowizji pośredników.",
            detailEn = "Double-check license plate spelling and start date — zero broker markup.",
            detailDe = "Kennzeichen und Startdatum genau prüfen — ohne Vermittlergebühren.",
        ),
        TripChecklistItem(
            id = "eco_stickers",
            titlePl = "Wlepki ekologiczne (Umwelt / Crit'Air / SCT)",
            titleEn = "Eco stickers (Umwelt / Crit'Air / LEZ)",
            titleDe = "Umweltplaketten (Umwelt / Crit'Air / LEZ)",
            detailPl = "Sprawdź strefy niskoemisyjne w miastach docelowych (DE, FR, IT ZTL, NL).",
            detailEn = "Verify low-emission zones in destination cities (DE, FR, IT ZTL, NL).",
            detailDe = "Umweltzonen in Zielstädten prüfen (DE, FR, IT ZTL, NL).",
        ),
        TripChecklistItem(
            id = "obd_scan",
            titlePl = "Szybki skan OBD2 w aplikacji Dynox",
            titleEn = "Quick OBD2 scan in Dynox",
            titleDe = "Schneller OBD2-Scan in Dynox",
            detailPl = "Sprawdź błędy ECU, temperaturę płynu chłodniczego i napięcie akumulatora przed trasą.",
            detailEn = "Check ECU fault codes, coolant temp & battery voltage before setting off.",
            detailDe = "ECU-Fehlercodes, Kühlmitteltemp. und Batteriespannung vor Abfahrt prüfen.",
        ),
    )
}
