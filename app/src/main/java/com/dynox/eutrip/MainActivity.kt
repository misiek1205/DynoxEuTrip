package com.dynox.eutrip

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.dynox.eutrip.data.DataStoreEuTripPreferences
import com.dynox.eutrip.data.DynoxEcosystemLauncher
import com.dynox.eutrip.domain.EuTripCatalogParser
import com.dynox.eutrip.ui.EuTripApp

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val rawCatalog = assets.open("eu_trip_catalog.json").bufferedReader().use { it.readText() }
        val catalog = EuTripCatalogParser.parse(rawCatalog)
        val preferences = DataStoreEuTripPreferences(applicationContext)
        val dynoxInstalled = DynoxEcosystemLauncher.isInstalled(this, DynoxEcosystemLauncher.DYNOX_PACKAGE)

        setContent {
            EuTripApp(
                catalog = catalog,
                preferences = preferences,
                isDynoxInstalled = dynoxInstalled,
                onOpenDynox = {
                    DynoxEcosystemLauncher.openOrInstallApp(this, DynoxEcosystemLauncher.DYNOX_PACKAGE)
                },
            )
        }
    }
}
