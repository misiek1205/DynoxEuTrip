package com.dynox.eutrip.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.dynox.eutrip.R
import com.dynox.eutrip.data.DynoxEcosystemLauncher
import com.dynox.eutrip.domain.AppLang
import com.dynox.eutrip.domain.CountryRule
import com.dynox.eutrip.domain.EuTripCatalog
import com.dynox.eutrip.domain.TollType
import com.dynox.eutrip.domain.TripVignetteCalculator
import com.dynox.eutrip.domain.VignetteDuration
import com.dynox.eutrip.ui.components.EuTripTestTags
import com.dynox.eutrip.ui.components.SectionCard
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun VignettesScreen(
    catalog: EuTripCatalog,
    selectedCountryCodes: Set<String>,
    lang: AppLang,
    onToggleCountry: (String) -> Unit,
    onClearCountries: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    var durationName by rememberSaveable { mutableStateOf(VignetteDuration.TEN_DAYS.name) }
    val duration = runCatching { VignetteDuration.valueOf(durationName) }.getOrDefault(VignetteDuration.TEN_DAYS)
    var includeTrailer by rememberSaveable { mutableStateOf(false) }

    val summary = remember(catalog, selectedCountryCodes, duration, includeTrailer) {
        TripVignetteCalculator.calculate(
            countries = catalog.countries,
            selectedCodes = selectedCountryCodes,
            requestedDuration = duration,
            includeTrailer = includeTrailer,
            fxToPln = catalog.fxToPln,
        )
    }

    val eVignetteCountries = remember(catalog.countries) {
        catalog.countries.filter { it.vignette.tollType == TollType.E_VIGNETTE }
    }
    val otherCountries = remember(catalog.countries) {
        catalog.countries.filter { it.vignette.tollType != TollType.E_VIGNETTE }
    }

    Column(modifier = modifier.fillMaxSize()) {
        // Pinned live trip estimator header
        Surface(
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 2.dp,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.vig_title),
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                        )
                        if (summary.quotes.isNotEmpty()) {
                            Text(
                                text = summary.quotes.joinToString(" · ") { "${it.country.flag} ${it.country.code}" },
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    if (selectedCountryCodes.isNotEmpty()) {
                        TextButton(
                            onClick = onClearCountries,
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                            modifier = Modifier.testTag(EuTripTestTags.VIG_RESET_BTN),
                        ) {
                            Text(
                                text = stringResource(R.string.action_reset),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                    }
                }

                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        if (summary.quotes.isEmpty()) {
                            Text(
                                text = stringResource(R.string.vig_none_selected),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        } else {
                            Text(
                                text = stringResource(
                                    R.string.vig_est_total,
                                    summary.totalEur,
                                    summary.totalPln,
                                ),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.testTag(EuTripTestTags.VIG_TOTAL),
                            )
                            if (summary.quotes.any { it.trailerExtraIncluded }) {
                                Text(
                                    text = stringResource(R.string.vig_ch_trailer_note),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                            }
                            Text(
                                text = stringResource(R.string.vig_fx_note, catalog.fxReferenceDate),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }

                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            listOf(
                                VignetteDuration.ONE_DAY to R.string.vig_duration_1d,
                                VignetteDuration.TEN_DAYS to R.string.vig_duration_10d,
                                VignetteDuration.MONTH to R.string.vig_duration_1m,
                                VignetteDuration.YEAR to R.string.vig_duration_1y,
                            ).forEach { (dur, labelRes) ->
                                FilterChip(
                                    selected = duration == dur,
                                    onClick = { durationName = dur.name },
                                    label = { Text(stringResource(labelRes), maxLines = 1, softWrap = false) },
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = stringResource(R.string.vig_trailer_toggle),
                                style = MaterialTheme.typography.bodySmall,
                                modifier = Modifier.weight(1f),
                            )
                            Switch(
                                checked = includeTrailer,
                                onCheckedChange = { includeTrailer = it },
                                modifier = Modifier.testTag(EuTripTestTags.VIG_TRAILER_SWITCH),
                            )
                        }
                    }
                }
            }
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .testTag(EuTripTestTags.LIST_VIGNETTES),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                SectionCard(
                    containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.3f),
                    borderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.45f),
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Shield,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp),
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = stringResource(R.string.vig_warning_title),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(
                                text = stringResource(R.string.vig_warning_body),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }

            item {
                Text(
                    text = stringResource(R.string.vig_group_evig),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(top = 2.dp),
                )
            }

            items(eVignetteCountries, key = { it.code }) { country ->
                VignetteCountryCard(
                    country = country,
                    isSelected = country.code in selectedCountryCodes,
                    lang = lang,
                    onToggleSelect = { onToggleCountry(country.code) },
                    onOpenShop = { DynoxEcosystemLauncher.openUrl(context, country.vignette.officialUrl) },
                )
            }

            item {
                Text(
                    text = stringResource(R.string.vig_group_other),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(top = 6.dp),
                )
            }

            items(otherCountries, key = { it.code }) { country ->
                VignetteCountryCard(
                    country = country,
                    isSelected = false,
                    lang = lang,
                    onToggleSelect = {},
                    onOpenShop = { DynoxEcosystemLauncher.openUrl(context, country.vignette.officialUrl) },
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun VignetteCountryCard(
    country: CountryRule,
    isSelected: Boolean,
    lang: AppLang,
    onToggleSelect: () -> Unit,
    onOpenShop: () -> Unit,
) {
    val vig = country.vignette
    val isEVig = vig.tollType == TollType.E_VIGNETTE
    val badgeRes = when (vig.tollType) {
        TollType.E_VIGNETTE -> R.string.vig_evig_badge
        TollType.FREE -> R.string.vig_free_badge
        TollType.DISTANCE -> R.string.vig_distance_badge
    }
    SectionCard(
        borderColor = if (isEVig && isSelected) {
            MaterialTheme.colorScheme.primary
        } else {
            MaterialTheme.colorScheme.outlineVariant
        },
        containerColor = if (isEVig && isSelected) {
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.22f)
        } else {
            MaterialTheme.colorScheme.surfaceContainer
        },
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .then(if (isEVig) Modifier.clickable { onToggleSelect() } else Modifier),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.weight(1f),
            ) {
                if (isEVig) {
                    Checkbox(
                        checked = isSelected,
                        onCheckedChange = { onToggleSelect() },
                        modifier = Modifier.testTag("${EuTripTestTags.VIG_TOGGLE_PREFIX}${country.code}"),
                    )
                }
                Column {
                    Text(
                        text = "${country.flag} ${country.name(lang)}",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = vig.portalName,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = if (isEVig) {
                    MaterialTheme.colorScheme.primaryContainer
                } else {
                    MaterialTheme.colorScheme.surfaceContainerHigh
                },
            ) {
                Text(
                    text = stringResource(badgeRes),
                    style = MaterialTheme.typography.labelSmall,
                    color = if (isEVig) {
                        MaterialTheme.colorScheme.onPrimaryContainer
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                )
            }
        }

        if (vig.tiers.isNotEmpty()) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                vig.tiers.forEach { tier ->
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    ) {
                        Text(
                            text = "${tier.label(lang)}: ${formatLocalPrice(tier.price, vig.currency)}",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                        )
                    }
                }
            }
        }

        Text(
            text = vig.note(lang),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        OutlinedButton(
            onClick = onOpenShop,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                contentDescription = null,
                modifier = Modifier.size(16.dp),
            )
            Text(" " + stringResource(R.string.vig_open_shop) + " · " + vig.portalName, maxLines = 1)
        }
    }
}

private fun formatLocalPrice(amount: Double, currency: String): String = when (currency) {
    "EUR" -> String.format(Locale.US, "%.2f €", amount)
    "CHF" -> String.format(Locale.US, "%.0f CHF", amount)
    "CZK", "HUF" -> String.format(Locale.US, "%,.0f %s", amount, currency)
    else -> String.format(Locale.US, "%.2f %s", amount, currency)
}
