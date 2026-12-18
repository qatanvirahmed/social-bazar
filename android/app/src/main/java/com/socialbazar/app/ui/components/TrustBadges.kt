package com.socialbazar.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.socialbazar.app.R
import com.socialbazar.app.data.model.TrustStatus
import com.socialbazar.app.ui.theme.*
import java.util.Locale

@Composable
fun TrustBadgePill(
    status: TrustStatus,
    modifier: Modifier = Modifier
) {
    val (labelRes, bg, border, fg, iconRes) = when (status) {
        TrustStatus.VERIFIED_REVIEW -> BadgeStyle(
            R.string.badge_verified, Teal50, Teal300, Teal700, R.drawable.ic_shield_check
        )
        TrustStatus.SUBMITTED_PROOF -> BadgeStyle(
            R.string.badge_proof_submitted, Orange50, Orange300, Orange700, R.drawable.ic_clock
        )
        TrustStatus.UNCONFIRMED, TrustStatus.NO_REVIEW -> BadgeStyle(
            R.string.badge_unconfirmed, SlateSurfaceVariant, SlateBorder, SlateMuted, R.drawable.ic_info
        )
    }

    Row(
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .background(bg)
            .border(1.dp, border, RoundedCornerShape(50))
            .padding(horizontal = 8.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Icon(
            painter = painterResource(iconRes),
            contentDescription = null,
            tint = fg,
            modifier = Modifier.size(13.dp)
        )
        Text(
            text = stringResource(labelRes),
            style = MaterialTheme.typography.labelSmall,
            color = fg
        )
    }
}

private data class BadgeStyle(
    val labelRes: Int,
    val bg: androidx.compose.ui.graphics.Color,
    val border: androidx.compose.ui.graphics.Color,
    val fg: androidx.compose.ui.graphics.Color,
    val iconRes: Int
)

/**
 * Displays tabular rating or explicit "No review yet" when reviewCount == 0 (never "0.0").
 */
@Composable
fun RatingDisplay(
    averageRating: Double,
    reviewCount: Int,
    modifier: Modifier = Modifier
) {
    if (reviewCount <= 0) {
        Text(
            text = stringResource(R.string.no_review_yet),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = modifier
        )
    } else {
        Row(
            modifier = modifier,
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_star_filled),
                contentDescription = null,
                tint = Orange600,
                modifier = Modifier.size(14.dp)
            )
            Text(
                text = String.format(Locale.US, "%.1f", averageRating),
                style = MaterialTheme.typography.labelMedium.tabular(),
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = "($reviewCount)",
                style = MaterialTheme.typography.labelSmall.tabular(),
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
