package com.dynox.eutrip.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.Checkbox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.dynox.eutrip.BuildConfig
import com.dynox.eutrip.R
import com.dynox.eutrip.data.AppLanguageMode
import com.dynox.eutrip.data.AppTextSizeMode
import com.dynox.eutrip.data.AppThemeMode
import com.dynox.eutrip.data.DynoxEcosystemLauncher
import com.dynox.eutrip.data.UserPreferences
import com.dynox.eutrip.domain.AppLang
import com.dynox.eutrip.domain.EuTripCatalog
import com.dynox.eutrip.domain.TripChecklistCatalog
import com.dynox.eutrip.ui.components.DynoxPromoCard
import com.dynox.eutrip.ui.components.EuTripTestTags
import com.dynox.eutrip.ui.components.SectionCard

@Composable
fun MoreScreen(
    catalog: EuTripCatalog,
    prefs: UserPreferences,
    lang: AppLang,
    isDynoxInstalled: Boolean,
    onOpenDynox: () -> Unit,
    onToggleChecklist: (String) -> Unit,
    onClearChecklist: () -> Unit,
    onThemeChange: (AppThemeMode) -> Unit,
    onTextSizeChange: (AppTextSizeMode) -> Unit,
    onLanguageChange: (AppLanguageMode) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val items = TripChecklistCatalog.ITEMS
    val checkedCount = items.count { it.id in prefs.checkedChecklistIds }
    val privacyUrl = if (lang == AppLang.PL) {
        DynoxEcosystemLauncher.PRIVACY_URL_PL
    } else {
        DynoxEcosystemLauncher.PRIVACY_URL_EN
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag(EuTripTestTags.LIST_MORE),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Text(
                text = stringResource(R.string.more_title),
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
            )
        }

        item {
            SectionCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = stringResource(R.string.checklist_title, checkedCount, items.size),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.testTag(EuTripTestTags.CHECKLIST_HEADER),
                    )
                    if (checkedCount > 0) {
                        TextButton(
                            onClick = onClearChecklist,
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                            modifier = Modifier.testTag(EuTripTestTags.CHECKLIST_RESET_BTN),
                        ) {
                            Text(
                                text = stringResource(R.string.action_reset),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                    }
                }
                LinearProgressIndicator(
                    progress = { checkedCount.toFloat() / items.size.coerceAtLeast(1) },
                    modifier = Modifier.fillMaxWidth(),
                )
                items.forEachIndexed { idx, entry ->
                    val checked = entry.id in prefs.checkedChecklistIds
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onToggleChecklist(entry.id) }
                            .padding(vertical = 4.dp)
                            .testTag("${EuTripTestTags.CHECKLIST_ITEM_PREFIX}${entry.id}"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Checkbox(
                            checked = checked,
                            onCheckedChange = { onToggleChecklist(entry.id) },
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = entry.title(lang),
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold,
                                textDecoration = if (checked) TextDecoration.LineThrough else TextDecoration.None,
                                color = if (checked) {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                } else {
                                    MaterialTheme.colorScheme.onSurface
                                },
                            )
                            Text(
                                text = entry.detail(lang),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(
                                    alpha = if (checked) 0.7f else 1f,
                                ),
                            )
                        }
                    }
                    if (idx < items.lastIndex) {
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    }
                }
            }
        }

        item {
            DynoxPromoCard(
                isInstalled = isDynoxInstalled,
                onAction = onOpenDynox,
            )
        }

        item {
            SectionCard {
                Text(
                    text = stringResource(R.string.more_appearance),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                )
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    listOf(
                        AppThemeMode.SYSTEM to R.string.theme_system,
                        AppThemeMode.DARK to R.string.theme_dark,
                        AppThemeMode.LIGHT to R.string.theme_light,
                    ).forEachIndexed { index, (mode, labelRes) ->
                        SegmentedButton(
                            selected = prefs.themeMode == mode,
                            onClick = { onThemeChange(mode) },
                            shape = SegmentedButtonDefaults.itemShape(index = index, count = 3),
                        ) {
                            Text(stringResource(labelRes), maxLines = 1, softWrap = false)
                        }
                    }
                }

                Text(
                    text = stringResource(R.string.more_text_size),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                )
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    listOf(
                        AppTextSizeMode.STANDARD to R.string.text_size_standard,
                        AppTextSizeMode.LARGE to R.string.text_size_large,
                    ).forEachIndexed { index, (mode, labelRes) ->
                        SegmentedButton(
                            selected = prefs.textSizeMode == mode,
                            onClick = { onTextSizeChange(mode) },
                            shape = SegmentedButtonDefaults.itemShape(index = index, count = 2),
                        ) {
                            Text(stringResource(labelRes), maxLines = 1, softWrap = false)
                        }
                    }
                }

                Text(
                    text = stringResource(R.string.more_language),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                )
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    val langs = listOf(
                        Triple(AppLanguageMode.SYSTEM, R.string.lang_system, "lang_system"),
                        Triple(AppLanguageMode.PL, R.string.lang_pl, EuTripTestTags.LANG_PL),
                        Triple(AppLanguageMode.EN, R.string.lang_en, EuTripTestTags.LANG_EN),
                        Triple(AppLanguageMode.DE, R.string.lang_de, EuTripTestTags.LANG_DE),
                    )
                    langs.forEachIndexed { index, (mode, labelRes, tag) ->
                        SegmentedButton(
                            selected = prefs.languageMode == mode,
                            onClick = { onLanguageChange(mode) },
                            shape = SegmentedButtonDefaults.itemShape(index = index, count = langs.size),
                            modifier = Modifier.testTag(tag),
                        ) {
                            Text(stringResource(labelRes), maxLines = 1, softWrap = false)
                        }
                    }
                }
            }
        }

        item {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(top = 4.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Apps,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp),
                )
                Text(
                    text = stringResource(R.string.more_apps_title),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                )
            }
        }

        items(DynoxEcosystemLauncher.SISTER_APPS, key = { it.packageId }) { app ->
            SectionCard(
                modifier = Modifier.clickable {
                    DynoxEcosystemLauncher.openOrInstallApp(context, app.packageId)
                },
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = app.title(lang),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = app.subtitle(lang),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        }

        item {
            SectionCard {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.VerifiedUser,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp),
                    )
                    Text(
                        text = stringResource(R.string.more_offline_title),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                    )
                }
                Text(
                    text = stringResource(R.string.more_offline_body),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { DynoxEcosystemLauncher.openUrl(context, privacyUrl) }
                        .padding(vertical = 4.dp)
                        .testTag(EuTripTestTags.PRIVACY_ROW),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = stringResource(R.string.more_privacy_policy),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp),
                    )
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { DynoxEcosystemLauncher.openUrl(context, catalog.yourEuropeUrl) }
                        .padding(vertical = 4.dp)
                        .testTag(EuTripTestTags.OFFICIAL_EU_SOURCE_ROW),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = stringResource(R.string.more_eu_source_link),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp),
                    )
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Text(
                    text = stringResource(R.string.more_disclaimer_title),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = stringResource(R.string.more_disclaimer_body),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    text = stringResource(
                        R.string.more_version,
                        BuildConfig.VERSION_NAME,
                        catalog.catalogVersion,
                        catalog.lastVerifiedDate,
                    ),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}
