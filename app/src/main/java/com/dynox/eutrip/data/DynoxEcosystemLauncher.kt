package com.dynox.eutrip.data

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.runtime.Immutable
import com.dynox.eutrip.domain.AppLang

@Immutable
data class SisterApp(
    val packageId: String,
    val titlePl: String,
    val titleEn: String,
    val titleDe: String,
    val subtitlePl: String,
    val subtitleEn: String,
    val subtitleDe: String,
) {
    fun title(lang: AppLang): String = when (lang) {
        AppLang.PL -> titlePl
        AppLang.EN -> titleEn
        AppLang.DE -> titleDe
    }

    fun subtitle(lang: AppLang): String = when (lang) {
        AppLang.PL -> subtitlePl
        AppLang.EN -> subtitleEn
        AppLang.DE -> subtitleDe
    }
}

object DynoxEcosystemLauncher {
    const val DYNOX_PACKAGE = "com.michalk.elm327aiscanner"
    const val PRIVACY_URL_PL = "https://autoai-labs.com/pl/privacy/eutrip/"
    const val PRIVACY_URL_EN = "https://autoai-labs.com/privacy/eutrip/"

    val SISTER_APPS: List<SisterApp> = listOf(
        SisterApp(
            packageId = "com.dynox.dashguide",
            titlePl = "Dynox Kontrolki AI & OBD",
            titleEn = "Dynox AI Dash Lights & OBD",
            titleDe = "Dynox KI-Kontrollleuchten",
            subtitlePl = "Skaner kontrolek AI i słownik kodów OBD offline",
            subtitleEn = "Offline AI warning light scanner & OBD codes",
            subtitleDe = "Offline KI-Leuchtenscanner & OBD-Codes",
        ),
        SisterApp(
            packageId = "com.dynox.wheelcalc",
            titlePl = "Dynox Opony, ET & Spalanie",
            titleEn = "Dynox Tires, ET & Fuel",
            titleDe = "Dynox Reifen, ET & Verbrauch",
            subtitlePl = "Wizualizator felg AI, kalkulator ET, spalanie i LPG",
            subtitleEn = "AI rim visualizer, ET offset, fuel & LPG calculator",
            subtitleDe = "KI-Felgenvisualisierer, ET-Rechner & LPG",
        ),
        SisterApp(
            packageId = "com.dynox.servicebook",
            titlePl = "Dynox Dziennik Serwisowy",
            titleEn = "Dynox Service Book",
            titleDe = "Dynox Serviceheft",
            subtitlePl = "Terminy, skaner paragonów AI i eksport PDF",
            subtitleEn = "Reminders, AI receipt scanner & PDF export",
            subtitleDe = "Termine, KI-Belegscanner & PDF-Export",
        ),
        SisterApp(
            packageId = "com.dynox.level4x4",
            titlePl = "Dynox Poziomica 4x4 & Kamper",
            titleEn = "Dynox Level 4x4 & Camper",
            titleDe = "Dynox Wasserwaage 4x4",
            subtitlePl = "Kliny pod kampera, przechyłomierz 4×4 i G-Force",
            subtitleEn = "Camper ramps, 4×4 inclinometer & G-Force",
            subtitleDe = "Auffahrkeile, 4×4-Neigungsmesser & G-Force",
        ),
        SisterApp(
            packageId = "com.dynox.carimport",
            titlePl = "Dynox Import Auta & Umowa K/S",
            titleEn = "Dynox Car Import & Contract",
            titleDe = "Dynox Auto-Import & Vertrag",
            subtitlePl = "Akcyza 2026, PCC-3 i umowa kupna-sprzedaży PDF",
            subtitleEn = "2026 import tax, PCC-3 & PDF sale contract",
            subtitleDe = "Importsteuer 2026, PCC-3 & Kaufvertrag PDF",
        ),
        SisterApp(
            packageId = "com.dynox.crashreport",
            titlePl = "Dynox Stłuczka & Oświadczenie PDF",
            titleEn = "Dynox Crash Report PDF",
            titleDe = "Dynox Unfallbericht PDF",
            subtitlePl = "Oświadczenie sprawcy PDF, szkic kolizji i OCR polisy",
            subtitleEn = "PDF accident statement, sketch & policy OCR",
            subtitleDe = "PDF-Unfallbericht, Skizze & Policen-OCR",
        ),
    )

    fun isInstalled(context: Context, packageId: String): Boolean =
        runCatching { context.packageManager.getLaunchIntentForPackage(packageId) != null }.getOrDefault(false)

    fun openOrInstallApp(context: Context, packageId: String) {
        val launch = runCatching { context.packageManager.getLaunchIntentForPackage(packageId) }.getOrNull()
        if (launch != null) {
            launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            runCatching { context.startActivity(launch) }
            return
        }
        val market = Intent(
            Intent.ACTION_VIEW,
            Uri.parse("https://play.google.com/store/apps/details?id=$packageId"),
        ).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(market) }
    }

    fun dialEmergency(context: Context, number: String = "112") {
        val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:$number")).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(intent) }
    }

    fun openUrl(context: Context, url: String) {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(intent) }
    }
}
