package com.socialbazar.app.ui.screens

import androidx.annotation.DrawableRes
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.socialbazar.app.R
import com.socialbazar.app.ui.theme.Orange600
import com.socialbazar.app.ui.theme.SlateBorder
import kotlinx.coroutines.launch

private data class OnboardingSlide(
    @DrawableRes val illustrationRes: Int,
    val title: String,
    val description: String
)

private val onboardingSlides = listOf(
    OnboardingSlide(
        R.drawable.ill_onboarding_discover,
        "Discover Trusted Social Shops",
        "Browse verified Facebook and social commerce pages organized by micro-categories."
    ),
    OnboardingSlide(
        R.drawable.ill_onboarding_trust,
        "Real Reviews With Trust Badges",
        "Spot Verified Reviews backed by private proof uploads, not anonymous hype."
    ),
    OnboardingSlide(
        R.drawable.ill_onboarding_community,
        "Build a Safer Marketplace",
        "Submit pages with duplicate protection, leave honest feedback, and earn community XP."
    )
)

@Composable
fun OnboardingScreen(onFinish: () -> Unit) {
    val pagerState = rememberPagerState(pageCount = { onboardingSlides.size })
    val scope = rememberCoroutineScope()
    val isLast = pagerState.currentPage == onboardingSlides.lastIndex

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .safeDrawingPadding()
            .padding(horizontal = 24.dp, vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End
        ) {
            TextButton(onClick = onFinish) {
                Text(stringResource(R.string.skip))
            }
        }

        HorizontalPager(
            state = pagerState,
            modifier = Modifier.weight(1f).fillMaxWidth()
        ) { index ->
            val slide = onboardingSlides[index]
            Column(
                modifier = Modifier.fillMaxSize(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Image(
                    painter = painterResource(slide.illustrationRes),
                    contentDescription = slide.title,
                    modifier = Modifier.size(210.dp)
                )
                Spacer(modifier = Modifier.height(28.dp))
                Text(
                    text = slide.title,
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = slide.description,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 12.dp)
                )
            }
        }

        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(vertical = 20.dp)
        ) {
            repeat(onboardingSlides.size) { i ->
                val active = i == pagerState.currentPage
                Box(
                    modifier = Modifier
                        .height(8.dp)
                        .width(if (active) 28.dp else 8.dp)
                        .animateContentSize()
                        .clip(RoundedCornerShape(50))
                        .background(if (active) Orange600 else SlateBorder)
                )
            }
        }

        Button(
            onClick = {
                if (isLast) onFinish()
                else scope.launch { pagerState.animateScrollToPage(pagerState.currentPage + 1) }
            },
            modifier = Modifier.fillMaxWidth().height(50.dp),
            shape = RoundedCornerShape(14.dp)
        ) {
            Text(stringResource(if (isLast) R.string.get_started else R.string.next))
        }
        Spacer(modifier = Modifier.height(8.dp))
    }
}
