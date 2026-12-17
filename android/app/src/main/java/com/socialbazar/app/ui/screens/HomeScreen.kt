package com.socialbazar.app.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.socialbazar.app.R
import com.socialbazar.app.data.model.HomeFeed
import com.socialbazar.app.data.model.ShopPage
import com.socialbazar.app.data.repository.BazarRepository
import com.socialbazar.app.ui.components.AdBannerPlaceholder
import com.socialbazar.app.ui.components.AdNativePlaceholder
import com.socialbazar.app.ui.components.PageCard
import com.socialbazar.app.ui.components.SectionHeader
import com.socialbazar.app.ui.theme.BrandOrange
import com.socialbazar.app.ui.theme.BrandTeal
import com.socialbazar.app.ui.theme.SurfaceBorder
import com.socialbazar.app.ui.theme.SurfaceOffWhite
import com.socialbazar.app.ui.theme.SurfaceWhite
import com.socialbazar.app.ui.theme.TextMuted

@Composable
fun HomeScreen(
    repository: BazarRepository,
    onPageClick: (String) -> Unit,
    onSeeAllClick: () -> Unit,
    onSubmitPageClick: () -> Unit
) {
    var feed by remember { mutableStateOf<HomeFeed?>(null) }
    var loading by remember { mutableStateOf(true) }

    LaunchedEffect(Unit) {
        feed = repository.fetchHomeFeed()
        loading = false
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(SurfaceOffWhite),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Image(
                        painter = painterResource(R.drawable.ic_social_bazar_logo),
                        contentDescription = null,
                        modifier = Modifier.size(34.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Social ", style = MaterialTheme.typography.headlineMedium, color = BrandOrange)
                    Text("Bazar", style = MaterialTheme.typography.headlineMedium, color = BrandTeal)
                }
                Button(
                    onClick = onSubmitPageClick,
                    colors = ButtonDefaults.buttonColors(containerColor = BrandOrange),
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_add),
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(stringResource(R.string.home_submit_page), style = MaterialTheme.typography.labelLarge)
                }
            }
        }

        // Quick search entry that opens All Pages
        item {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onSeeAllClick),
                shape = RoundedCornerShape(12.dp),
                color = SurfaceWhite,
                border = androidx.compose.foundation.BorderStroke(1.dp, SurfaceBorder)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_search),
                        contentDescription = null,
                        tint = TextMuted,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = stringResource(R.string.home_search_hint),
                        style = MaterialTheme.typography.bodyLarge,
                        color = TextMuted
                    )
                }
            }
        }

        // Top banner ad slot placeholder
        item { AdBannerPlaceholder() }

        if (loading) {
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 32.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    CircularProgressIndicator(color = BrandOrange)
                }
            }
        } else {
            val data = feed ?: HomeFeed()

            item {
                HomeCarouselSection(
                    title = stringResource(R.string.home_top_rated),
                    pages = data.topRated,
                    onSeeAllClick = onSeeAllClick,
                    onPageClick = onPageClick
                )
            }

            item {
                HomeCarouselSection(
                    title = stringResource(R.string.home_sponsored),
                    pages = data.sponsored,
                    onSeeAllClick = onSeeAllClick,
                    onPageClick = onPageClick
                )
            }

            item { AdNativePlaceholder() }

            item {
                HomeCarouselSection(
                    title = stringResource(R.string.home_most_liked),
                    pages = data.mostLiked,
                    onSeeAllClick = onSeeAllClick,
                    onPageClick = onPageClick
                )
            }

            item {
                HomeCarouselSection(
                    title = stringResource(R.string.home_new_emerging),
                    pages = data.newEmerging,
                    onSeeAllClick = onSeeAllClick,
                    onPageClick = onPageClick
                )
            }

            item {
                HomeCarouselSection(
                    title = stringResource(R.string.home_recommended),
                    pages = data.recommended,
                    onSeeAllClick = onSeeAllClick,
                    onPageClick = onPageClick
                )
            }
        }
    }
}

@Composable
private fun HomeCarouselSection(
    title: String,
    pages: List<ShopPage>,
    onSeeAllClick: () -> Unit,
    onPageClick: (String) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        SectionHeader(
            title = title,
            actionLabel = stringResource(R.string.home_see_all),
            onAction = onSeeAllClick
        )
        if (pages.isEmpty()) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                color = SurfaceWhite,
                border = androidx.compose.foundation.BorderStroke(1.dp, SurfaceBorder)
            ) {
                Text(
                    text = "Feed will populate from meta/home_feed once Cloud Functions pre-compute runs.",
                    modifier = Modifier.padding(14.dp),
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextMuted,
                    fontWeight = FontWeight.Normal
                )
            }
        } else {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                items(pages, key = { it.id }) { page ->
                    PageCard(
                        page = page,
                        compact = true,
                        onClick = { onPageClick(page.id) }
                    )
                }
            }
        }
    }
}
