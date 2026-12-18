package com.socialbazar.app.ui.components

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.socialbazar.app.R
import com.socialbazar.app.ui.navigation.NavRoutes
import com.socialbazar.app.ui.theme.Orange600
import com.socialbazar.app.ui.theme.PureWhite
import com.socialbazar.app.ui.theme.SlateMuted
import com.socialbazar.app.ui.theme.SoftShadowColor

data class BottomNavItem(
    val route: String,
    @StringRes val labelRes: Int,
    @DrawableRes val iconRes: Int
)

/** EXACTLY 4 clean tabs matching the draft screenshots: Home, Trending, Favorite, My Profile. */
val bottomNavItems = listOf(
    BottomNavItem(NavRoutes.HOME, R.string.nav_home, R.drawable.ic_nav_home),
    BottomNavItem(NavRoutes.TRENDING, R.string.nav_trending, R.drawable.ic_nav_trending),
    BottomNavItem(NavRoutes.FAVORITES, R.string.nav_favorite, R.drawable.ic_nav_favorites),
    BottomNavItem(NavRoutes.PROFILE, R.string.nav_profile, R.drawable.ic_nav_profile)
)

@Composable
fun SocialBazarBottomBar(
    currentRoute: String?,
    onNavigate: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .shadow(14.dp, ambientColor = SoftShadowColor, spotColor = SoftShadowColor)
            .background(PureWhite)
            .navigationBarsPadding()
            .height(66.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceEvenly
    ) {
        bottomNavItems.forEach { item ->
            val selected = currentRoute == item.route
            val tint = if (selected) Orange600 else SlateMuted
            Column(
                modifier = Modifier
                    .weight(1f)
                    .clickable(
                        indication = null,
                        interactionSource = remember { MutableInteractionSource() }
                    ) { onNavigate(item.route) }
                    .padding(vertical = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Icon(
                    painter = painterResource(item.iconRes),
                    contentDescription = stringResource(item.labelRes),
                    tint = tint,
                    modifier = Modifier.size(22.dp)
                )
                Text(
                    text = stringResource(item.labelRes),
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                    color = tint,
                    maxLines = 1
                )
            }
        }
    }
}
