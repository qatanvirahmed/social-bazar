package com.socialbazar.app.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.socialbazar.app.R
import com.socialbazar.app.data.model.BazarPage
import com.socialbazar.app.ui.theme.*
import java.util.Locale

/** Soft warm elevation shadow matching the user's draft screenshots. */
fun Modifier.softElevatedCard(
    shape: Shape = RoundedCornerShape(18.dp),
    elevation: Dp = 10.dp
): Modifier = this
    .shadow(
        elevation = elevation,
        shape = shape,
        ambientColor = SoftShadowColor,
        spotColor = SoftShadowColor
    )
    .clip(shape)
    .background(PureWhite)

/** Full-width vibrant orange button with soft orange glow shadow. */
@Composable
fun OrangeGlowButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    isLoading: Boolean = false
) {
    val shape = RoundedCornerShape(14.dp)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(52.dp)
            .shadow(
                elevation = if (enabled) 12.dp else 0.dp,
                shape = shape,
                ambientColor = OrangeGlow,
                spotColor = OrangeGlow
            )
            .clip(shape)
            .background(if (enabled) Orange600 else Orange300)
            .clickable(enabled = enabled && !isLoading, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        if (isLoading) {
            CircularProgressIndicator(
                modifier = Modifier.size(22.dp),
                strokeWidth = 2.dp,
                color = PureWhite
            )
        } else {
            Text(
                text = text,
                style = MaterialTheme.typography.labelLarge,
                color = PureWhite,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

/** Rounded warm orange `<` back button from 1000080948 / 1000080951. */
@Composable
fun OrangeBackButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(14.dp)
    Box(
        modifier = modifier
            .size(42.dp)
            .shadow(8.dp, shape, ambientColor = OrangeGlow, spotColor = OrangeGlow)
            .clip(shape)
            .background(Orange600)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            painter = painterResource(R.drawable.ic_chevron_left),
            contentDescription = "Back",
            tint = PureWhite,
            modifier = Modifier.size(20.dp)
        )
    }
}

/** Soft grey borderless input field (#F3F4F6) with floating top label pill when focused/filled (1000080945). */
@Composable
fun DraftInputField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    isPassword: Boolean = false,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    singleLine: Boolean = true,
    minLines: Int = 1
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isFocused by interactionSource.collectIsFocusedAsState()
    var passwordVisible by remember { mutableStateOf(false) }
    val showFloating = isFocused || value.isNotEmpty()

    Box(modifier = modifier.fillMaxWidth().padding(top = 8.dp)) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = if (minLines > 1) (minLines * 28 + 24).dp else 54.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(InputFill)
                .padding(horizontal = 16.dp, vertical = 14.dp),
            contentAlignment = if (minLines > 1) Alignment.TopStart else Alignment.CenterStart
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = if (minLines > 1) Alignment.Top else Alignment.CenterVertically
            ) {
                Box(modifier = Modifier.weight(1f)) {
                    if (value.isEmpty() && !isFocused) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.bodyMedium,
                            color = SlateSubtle
                        )
                    }
                    BasicTextField(
                        value = value,
                        onValueChange = onValueChange,
                        textStyle = MaterialTheme.typography.bodyMedium.copy(color = SlateInk),
                        singleLine = singleLine,
                        minLines = minLines,
                        cursorBrush = SolidColor(Orange600),
                        keyboardOptions = keyboardOptions,
                        interactionSource = interactionSource,
                        visualTransformation = if (isPassword && !passwordVisible) PasswordVisualTransformation() else VisualTransformation.None,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                if (isPassword) {
                    IconButton(
                        onClick = { passwordVisible = !passwordVisible },
                        modifier = Modifier.size(28.dp)
                    ) {
                        Icon(
                            painter = painterResource(if (passwordVisible) R.drawable.ic_eye else R.drawable.ic_eye_off),
                            contentDescription = "Toggle password",
                            tint = SlateMuted,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
        if (showFloating) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = SlateMuted,
                modifier = Modifier
                    .padding(start = 14.dp)
                    .offset(y = (-8).dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(InputFill)
                    .padding(horizontal = 6.dp, vertical = 1.dp)
            )
        }
    }
}

/** Pastel category pill matching mint/amber/sky pills in 1000080947 & 1000080953. */
@Composable
fun PastelCategoryBadge(
    label: String,
    modifier: Modifier = Modifier
) {
    val (bg, fg) = when (label.lowercase(Locale.ROOT).trim()) {
        "kids", "baby", "baby shop", "park" -> PastelMintBg to PastelMintFg
        "restaurants", "restaurant", "resturant", "food", "fashion" -> PastelAmberBg to PastelAmberFg
        "gadgets", "electronics", "beauty", "tech" -> PastelSkyBg to PastelSkyFg
        else -> PastelMintBg to PastelMintFg
    }
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .background(bg)
            .padding(horizontal = 9.dp, vertical = 3.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = fg,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/** Category icon pill chip matching 1000080947 & 1000080948. */
@Composable
fun CategoryIconChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    @DrawableRes val iconRes = when (label.lowercase(Locale.ROOT)) {
        "all" -> R.drawable.ic_cat_all
        "restaurants", "food" -> R.drawable.ic_cat_food
        "fashion" -> R.drawable.ic_cat_fashion
        "kids", "baby" -> R.drawable.ic_cat_kids
        "gadgets", "electronics" -> R.drawable.ic_cat_tech
        "beauty" -> R.drawable.ic_cat_beauty
        else -> R.drawable.ic_cat_all
    }
    val shape = RoundedCornerShape(14.dp)
    val base = if (selected) {
        modifier
            .shadow(10.dp, shape, ambientColor = OrangeGlow, spotColor = OrangeGlow)
            .clip(shape)
            .background(Orange600)
    } else {
        modifier.softElevatedCard(shape = shape, elevation = 4.dp)
    }

    Row(
        modifier = base
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Icon(
            painter = painterResource(iconRes),
            contentDescription = null,
            tint = if (selected) PureWhite else SlateMuted,
            modifier = Modifier.size(16.dp)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = if (selected) PureWhite else SlateMuted,
            maxLines = 1
        )
    }
}

/** Home Top Rated horizontal photo card matching 1000080947. */
@Composable
fun DraftTopRatedCard(
    page: BazarPage,
    onClick: () -> Unit,
    onFavoriteClick: () -> Unit,
    isFavorite: Boolean = false,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .width(236.dp)
            .softElevatedCard(RoundedCornerShape(18.dp), elevation = 10.dp)
            .clickable(onClick = onClick)
            .padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(116.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(Orange50)
        ) {
            if (page.coverImageUrl.isNotBlank()) {
                AsyncImage(
                    model = page.coverImageUrl,
                    contentDescription = page.name,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                Icon(
                    painter = painterResource(R.drawable.ic_social_bazar_logo),
                    contentDescription = null,
                    modifier = Modifier.size(46.dp).align(Alignment.Center)
                )
            }
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(8.dp)
                    .size(34.dp)
                    .softElevatedCard(RoundedCornerShape(10.dp), elevation = 4.dp)
                    .clickable(onClick = onFavoriteClick),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    painter = painterResource(if (isFavorite) R.drawable.ic_heart_filled else R.drawable.ic_heart_outline),
                    contentDescription = "Favorite",
                    tint = Orange600,
                    modifier = Modifier.size(18.dp)
                )
            }
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            PageLogoBox(page = page, size = 44.dp)
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = page.name,
                    style = MaterialTheme.typography.titleSmall,
                    color = SlateInk,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Icon(painterResource(R.drawable.ic_pin), null, tint = SlateMuted, modifier = Modifier.size(12.dp))
                    Text(
                        text = page.location,
                        style = MaterialTheme.typography.bodySmall,
                        color = SlateMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                DraftMetaRatingRow(page)
            }
        }
    }
}

/** Compact horizontal list row card matching Recommended (1000080947) & Favorite List (1000080953). */
@Composable
fun DraftRecommendedRow(
    page: BazarPage,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .softElevatedCard(RoundedCornerShape(18.dp), elevation = 8.dp)
            .clickable(onClick = onClick)
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        PageLogoBox(page = page, size = 56.dp)
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = page.name,
                    style = MaterialTheme.typography.titleSmall,
                    color = SlateInk,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
                PastelCategoryBadge(page.primaryCategory)
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Icon(painterResource(R.drawable.ic_pin), null, tint = SlateMuted, modifier = Modifier.size(12.dp))
                Text(
                    text = page.location,
                    style = MaterialTheme.typography.bodySmall,
                    color = SlateMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            DraftMetaRatingRow(page)
        }
        Box(
            modifier = Modifier
                .size(30.dp)
                .clip(RoundedCornerShape(9.dp))
                .border(1.dp, SlateBorder, RoundedCornerShape(9.dp)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_chevron_right),
                contentDescription = null,
                tint = SlateMuted,
                modifier = Modifier.size(16.dp)
            )
        }
    }
}

/** Rich vertical banner card matching Top Rated (1000080948) & Favorite Card view (1000080952). */
@Composable
fun DraftRichFeedCard(
    page: BazarPage,
    onClick: () -> Unit,
    onFavoriteClick: () -> Unit,
    isFavorite: Boolean = false,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .softElevatedCard(RoundedCornerShape(18.dp), elevation = 10.dp)
            .clickable(onClick = onClick)
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            PageLogoBox(page = page, size = 48.dp)
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = page.name,
                    style = MaterialTheme.typography.titleSmall,
                    color = SlateInk,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Icon(painterResource(R.drawable.ic_pin), null, tint = SlateMuted, modifier = Modifier.size(12.dp))
                    Text(page.location, style = MaterialTheme.typography.bodySmall, color = SlateMuted, maxLines = 1)
                }
                DraftMetaRatingRow(page)
            }
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(11.dp))
                    .background(SoftPeachBg)
                    .clickable(onClick = onFavoriteClick),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    painter = painterResource(if (isFavorite) R.drawable.ic_heart_filled else R.drawable.ic_heart_outline),
                    contentDescription = "Favorite",
                    tint = Orange600,
                    modifier = Modifier.size(18.dp)
                )
            }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(148.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(Orange50)
        ) {
            if (page.coverImageUrl.isNotBlank()) {
                AsyncImage(
                    model = page.coverImageUrl,
                    contentDescription = page.name,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                Icon(
                    painter = painterResource(R.drawable.ic_social_bazar_logo),
                    contentDescription = null,
                    modifier = Modifier.size(54.dp).align(Alignment.Center)
                )
            }
            if (page.isSponsored) {
                SponsoredPill(modifier = Modifier.align(Alignment.TopStart).padding(8.dp))
            }
        }

        if (page.description.isNotBlank()) {
            Text(
                text = page.description,
                style = MaterialTheme.typography.bodySmall,
                color = SlateMuted,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun PageLogoBox(page: BazarPage, size: Dp) {
    Box(
        modifier = Modifier
            .size(size)
            .clip(RoundedCornerShape(12.dp))
            .background(Orange50),
        contentAlignment = Alignment.Center
    ) {
        if (page.logoUrl.isNotBlank()) {
            AsyncImage(
                model = page.logoUrl,
                contentDescription = page.name,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Text(
                text = page.firstLetter.toString(),
                style = MaterialTheme.typography.titleMedium,
                color = Orange700,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
fun DraftMetaRatingRow(page: BazarPage) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        if (page.hasReviews) {
            Icon(painterResource(R.drawable.ic_star_filled), null, tint = StarGold, modifier = Modifier.size(13.dp))
            Text(
                text = String.format(Locale.US, "%.1f", page.averageRating),
                style = MaterialTheme.typography.labelSmall.tabular(),
                color = SlateInk,
                fontWeight = FontWeight.SemiBold
            )
        } else {
            Text(
                text = "No review yet",
                style = MaterialTheme.typography.labelSmall,
                color = SlateMuted
            )
        }
        Text(
            text = "|",
            style = MaterialTheme.typography.labelSmall,
            color = SlateBorder
        )
        Text(
            text = page.formattedLikes,
            style = MaterialTheme.typography.labelSmall.tabular(),
            color = SlateMuted
        )
    }
}

@Composable
fun SectionHeaderRow(
    title: String,
    onViewAll: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth().padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(title, style = MaterialTheme.typography.headlineSmall, color = SlateInk)
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            modifier = Modifier.clickable(onClick = onViewAll)
        ) {
            Text("View all", style = MaterialTheme.typography.labelMedium, color = Orange600)
            Icon(
                painter = painterResource(R.drawable.ic_arrow_right),
                contentDescription = null,
                tint = Orange600,
                modifier = Modifier.size(14.dp)
            )
        }
    }
}
