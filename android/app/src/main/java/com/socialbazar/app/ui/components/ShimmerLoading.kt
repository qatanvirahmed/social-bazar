package com.socialbazar.app.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.unit.dp
import com.socialbazar.app.ui.theme.ShimmerBaseDark
import com.socialbazar.app.ui.theme.ShimmerBaseLight
import com.socialbazar.app.ui.theme.ShimmerHighlightDark
import com.socialbazar.app.ui.theme.ShimmerHighlightLight

@Composable
fun rememberShimmerBrush(): Brush {
    val dark = isSystemInDarkTheme()
    val base = if (dark) ShimmerBaseDark else ShimmerBaseLight
    val highlight = if (dark) ShimmerHighlightDark else ShimmerHighlightLight
    val transition = rememberInfiniteTransition(label = "shimmer")
    val x = transition.animateFloat(
        initialValue = 0f,
        targetValue = 1200f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1100, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "shimmerOffset"
    )
    return Brush.linearGradient(
        colors = listOf(base, highlight, base),
        start = Offset(x.value - 350f, 0f),
        end = Offset(x.value, 250f)
    )
}

@Composable
private fun ShimmerBox(
    modifier: Modifier,
    brush: Brush,
    cornerRadius: Int = 8
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(cornerRadius.dp))
            .background(brush)
    )
}

@Composable
fun HomeFeedShimmer(modifier: Modifier = Modifier) {
    val brush = rememberShimmerBrush()
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        ShimmerBox(Modifier.fillMaxWidth().height(50.dp), brush, 24)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            repeat(4) {
                ShimmerBox(Modifier.width(88.dp).height(32.dp), brush, 16)
            }
        }
        ShimmerBox(Modifier.fillMaxWidth().height(92.dp), brush, 16)
        ShimmerBox(Modifier.width(130.dp).height(20.dp), brush, 6)
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            repeat(2) {
                Column(
                    modifier = Modifier
                        .width(220.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(MaterialTheme.colorScheme.surface)
                        .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(16.dp))
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    ShimmerBox(Modifier.fillMaxWidth().height(104.dp), brush, 12)
                    ShimmerBox(Modifier.fillMaxWidth(0.75f).height(16.dp), brush, 6)
                    ShimmerBox(Modifier.fillMaxWidth(0.5f).height(12.dp), brush, 6)
                }
            }
        }
    }
}

@Composable
fun AllPagesRowShimmer(count: Int = 6, modifier: Modifier = Modifier) {
    val brush = rememberShimmerBrush()
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        repeat(count) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(MaterialTheme.colorScheme.surface)
                    .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(16.dp))
                    .padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(56.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(brush)
                )
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ShimmerBox(Modifier.fillMaxWidth(0.65f).height(15.dp), brush, 6)
                    ShimmerBox(Modifier.fillMaxWidth(0.45f).height(12.dp), brush, 6)
                    ShimmerBox(Modifier.width(90.dp).height(18.dp), brush, 9)
                }
            }
        }
    }
}

@Composable
fun TrendingGridShimmer(modifier: Modifier = Modifier) {
    val brush = rememberShimmerBrush()
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        repeat(3) {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                repeat(2) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(16.dp))
                            .background(MaterialTheme.colorScheme.surface)
                            .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(16.dp))
                            .padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ShimmerBox(Modifier.fillMaxWidth().height(110.dp), brush, 12)
                        ShimmerBox(Modifier.fillMaxWidth(0.8f).height(14.dp), brush, 6)
                        ShimmerBox(Modifier.fillMaxWidth(0.55f).height(12.dp), brush, 6)
                    }
                }
            }
        }
    }
}

@Composable
fun PageDetailShimmer(modifier: Modifier = Modifier) {
    val brush = rememberShimmerBrush()
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        ShimmerBox(Modifier.fillMaxWidth().height(200.dp), brush, 0)
        Column(
            modifier = Modifier.padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Box(Modifier.size(56.dp).clip(CircleShape).background(brush))
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    ShimmerBox(Modifier.width(180.dp).height(20.dp), brush, 6)
                    ShimmerBox(Modifier.width(120.dp).height(14.dp), brush, 6)
                }
            }
            ShimmerBox(Modifier.fillMaxWidth().height(100.dp), brush, 16)
            ShimmerBox(Modifier.fillMaxWidth().height(84.dp), brush, 16)
            ShimmerBox(Modifier.fillMaxWidth().height(84.dp), brush, 16)
        }
    }
}
