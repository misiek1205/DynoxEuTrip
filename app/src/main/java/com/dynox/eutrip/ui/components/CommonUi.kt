package com.dynox.eutrip.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.dynox.eutrip.R

object EuTripTestTags {
    const val NAV_COUNTRIES = "nav_countries"
    const val NAV_VIGNETTES = "nav_vignettes"
    const val NAV_FINES = "nav_fines"
    const val NAV_MORE = "nav_more"
    const val LIST_VIGNETTES = "list_vignettes"
    const val LIST_FINES = "list_fines"
    const val LIST_MORE = "list_more"

    const val MODE_CAR = "mode_car"
    const val MODE_TRAILER = "mode_trailer"
    const val SPEED_MOTORWAY = "speed_motorway"
    const val SPEED_NO_LIMIT_NOTE = "speed_no_limit_note"
    const val COUNTRY_SELECTOR_CARD = "country_selector_card"
    const val COUNTRY_PICKER_SHEET = "country_picker_sheet"
    const val COUNTRY_OPTION_PREFIX = "country_option_"

    const val VIG_TOTAL = "vig_total"
    const val VIG_TRAILER_SWITCH = "vig_trailer_switch"
    const val VIG_RESET_BTN = "vig_reset_btn"
    const val VIG_TOGGLE_PREFIX = "vig_toggle_"

    const val FINE_BRACKET_PREFIX = "fine_bracket_"
    const val FINE_RECIDIVISM_SWITCH = "fine_recidivism_switch"
    const val FINE_RESULT_AMOUNT = "fine_result_amount"
    const val FINE_RESULT_POINTS = "fine_result_points"
    const val FINE_LICENSE_LOSS_ALERT = "fine_license_loss_alert"

    const val CHECKLIST_HEADER = "checklist_header"
    const val CHECKLIST_RESET_BTN = "checklist_reset_btn"
    const val CHECKLIST_ITEM_PREFIX = "checklist_item_"
    const val LANG_PL = "lang_pl"
    const val LANG_EN = "lang_en"
    const val LANG_DE = "lang_de"
    const val PRIVACY_ROW = "privacy_row"
    const val OFFICIAL_EU_SOURCE_ROW = "official_eu_source_row"
}

@Composable
fun SectionCard(
    modifier: Modifier = Modifier,
    containerColor: Color = MaterialTheme.colorScheme.surfaceContainer,
    borderColor: Color = MaterialTheme.colorScheme.outlineVariant,
    content: @Composable ColumnScope.() -> Unit,
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = containerColor,
        border = BorderStroke(1.dp, borderColor),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            content = content,
        )
    }
}

@Composable
fun SpeedBadgeTile(
    label: String,
    valueText: String,
    isUnlimited: Boolean,
    modifier: Modifier = Modifier,
) {
    val ringColor = if (isUnlimited) MaterialTheme.colorScheme.primary else Color(0xFFDC2626)
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
            .semantics(mergeDescendants = true) {}
            .padding(vertical = 10.dp, horizontal = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Surface(
            modifier = Modifier.size(52.dp),
            shape = CircleShape,
            color = if (isUnlimited) MaterialTheme.colorScheme.primaryContainer else Color.White,
            border = BorderStroke(3.dp, ringColor),
        ) {
            Box(contentAlignment = Alignment.Center) {
                Text(
                    text = valueText,
                    style = if (isUnlimited) {
                        MaterialTheme.typography.labelSmall
                    } else {
                        MaterialTheme.typography.titleMedium
                    },
                    fontWeight = FontWeight.ExtraBold,
                    color = if (isUnlimited) MaterialTheme.colorScheme.onPrimaryContainer else Color(0xFF0F172A),
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                )
            }
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            lineHeight = 13.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            maxLines = 2,
        )
    }
}

@Composable
fun DynoxPromoCard(
    isInstalled: Boolean,
    onAction: () -> Unit,
    modifier: Modifier = Modifier,
) {
    SectionCard(
        modifier = modifier,
        containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
        borderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.55f),
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = Icons.Rounded.Speed,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(28.dp),
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.dynox_promo_tag),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    text = stringResource(R.string.more_dynox_title),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                )
            }
        }
        Text(
            text = stringResource(R.string.more_dynox_body),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(modifier = Modifier.height(2.dp))
        Button(
            onClick = onAction,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(
                text = stringResource(
                    if (isInstalled) R.string.dynox_promo_cta_open else R.string.dynox_promo_cta_install,
                ),
            )
        }
    }
}
