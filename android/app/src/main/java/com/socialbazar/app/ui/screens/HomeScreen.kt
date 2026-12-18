package com.socialbazar.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.socialbazar.app.R
import com.socialbazar.app.data.model.HomeFeedData
import com.socialbazar.app.data.model.PageSortOption
import com.socialbazar.app.data.repository.BazarRepository
import com.socialbazar.app.ui.components.*
import com.socialbazar.app.ui.theme.*
import kotlinx.coroutines.launch

/**
 * Full approved HomeScreen matching the interactive prototype:
 * - SWR `observeHomeFeedSwr()` (instant cached frame, shimmer only when cache is empty)
 * - Optimistic Favorite heart toggle with automatic rollback + Snackbar on failure
 * - All 13 Categories + View all -> AllCategoriesScreen
 * - Browse All Pages (A-Z) card + Sponsored + Top Rated + Most Liked + New & Emerging + Recommended + Ad slot
 * - Floating orange Submit pill with SINGLE `+` icon (no duplicate `++`)
 * - Stable `key` and `contentType` on every LazyRow / LazyColumn item
 */
@Composable
fun HomeScreen(
    repository: BazarRepository,
    isOffline: Boolean = false,
    onOpenAllPages: (String?) -> Unit,
    onOpenAllCategories: () -> Unit,
    onOpenSearch: () -> Unit,
    onOpenPageDetail: (String) -> Unit,
    onOpenSubmitPage: () -> Unit,
    onOpenAlerts: () -> Unit,
    onRequireLogin: () -> Unit
) {
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    var isLoading by remember { mutableStateOf(true) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var feed by remember { mutableStateOf<HomeFeedData?>(null) }
    var selectedCategory by remember { mutableStateOf("All") }
    var activeSort by remember { mutableStateOf(PageSortOption.MOST_LIKED) }
    var showSortSheet by remember { mutableStateOf(false) }
    var favIds by remember { mutableStateOf<Set<String>>(emptySet()) }
    var reloadTrigger by remember { mutableIntStateOf(0) }

    LaunchedEffect(reloadTrigger) {
        if (feed == null) isLoading = true
        errorMessage = null
        repository.observeHomeFeedSwr().collect { result ->
            result.onSuccess { data ->
                feed = data
                isLoading = false
                errorMessage = null
            }.onFailure { err ->
                if (feed == null) {
                    errorMessage = err.localizedMessage ?: "Unable to sync live Firestore feed."
                }
                isLoading = false
            }
        }
    }

    fun toggleFavoriteOptimistic(pageId: String) {
        if (repository.isGuest()) {
            onRequireLogin()
            return
        }
        val wasFav = pageId in favIds
        val nextFav = !wasFav
        // Optimistic immediate flip
        favIds = if (nextFav) favIds + pageId else favIds - pageId
        scope.launch {
            repository.toggleFavorite(pageId, nextFav).onFailure { err ->
                // Automatic rollback on Firestore failure
                favIds = if (wasFav) favIds + pageId else favIds - pageId
                snackbarHostState.showSnackbar(
                    err.localizedMessage ?: "Failed to update favorite. Please try again."
                )
            }
        }
    }

    Scaffold(
        containerColor = SoftBg,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        floatingActionButton = {
            Row(
                modifier = Modifier
                    .shadow(12.dp, RoundedCornerShape(50), ambientColor = OrangeGlow, spotColor = OrangeGlow)
                    .clip(RoundedCornerShape(50))
                    .background(Orange600)
                    .clickable(onClick = onOpenSubmitPage)
                    .padding(horizontal = 16.dp, vertical = 11.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_plus),
                    contentDescription = null,
                    tint = PureWhite,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = stringResource(R.string.action_submit),
                    style = MaterialTheme.typography.labelLarge,
                    color = PureWhite,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .statusBarsPadding()
        ) {
            OfflineBanner(visible = isOffline)

            // Header: Good Morning! + orange pin + Dhaka + circular white Bell button
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "Good Morning!",
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold,
                        color = SlateInk
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.ic_pin),
                            contentDescription = null,
                            tint = Orange600,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = "Dhaka",
                            style = MaterialTheme.typography.bodySmall,
                            color = Orange600,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .softElevatedCard(CircleShape, elevation = 6.dp)
                        .clickable(onClick = onOpenAlerts),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_bell),
                        contentDescription = "Alerts",
                        tint = SlateInk,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            // Rounded white Search Page bar + detached orange filter button
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .padding(bottom = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp)
                        .softElevatedCard(RoundedCornerShape(25.dp), elevation = 8.dp)
                        .clickable(onClick = onOpenSearch)
                        .padding(horizontal = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_search),
                        contentDescription = null,
                        tint = Orange600,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "Search Page",
                        style = MaterialTheme.typography.bodyMedium,
                        color = SlateMuted
                    )
                }
                Box(
                    modifier = Modifier
                        .size(50.dp)
                        .shadow(10.dp, RoundedCornerShape(16.dp), ambientColor = OrangeGlow, spotColor = OrangeGlow)
                        .clip(RoundedCornerShape(16.dp))
                        .background(Orange600)
                        .clickable { showSortSheet = true },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_filter_sliders),
                        contentDescription = "Sort & Filter",
                        tint = PureWhite,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }

            when {
                isLoading && feed == null -> HomeFeedShimmer()
                errorMessage != null && feed == null -> ErrorStateView(
                    title = "Could not load home feed",
                    message = errorMessage ?: "Network or Firestore error.",
                    onRetry = { reloadTrigger++ }
                )
                feed != null -> {
                    val data = feed!!
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(bottom = 92.dp),
                        verticalArrangement = Arrangement.spacedBy(20.dp)
                    ) {
                        // All 13 Categories + View all -> AllCategoriesScreen
                        item(key = "sec_categories", contentType = "categories") {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                SectionHeaderRow("Categories", onViewAll = onOpenAllCategories)
                                LazyRow(
                                    contentPadding = PaddingValues(horizontal = 16.dp),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    items(
                                        items = data.categories,
                                        key = { it },
                                        contentType = { "category_chip" }
                                    ) { cat ->
                                        CategoryIconChip(
                                            label = cat,
                                            selected = selectedCategory == cat,
                                            onClick = {
                                                selectedCategory = cat
                                                if (cat != "All") onOpenAllPages(cat)
                                            }
                                        )
                                    }
                                }
                            }
                        }

                        // Prominent Browse All Pages (A-Z) entry card
                        item(key = "sec_browse_all", contentType = "browse_all") {
                            BrowseAllFeatureCard(
                                onClick = { onOpenAllPages(null) },
                                modifier = Modifier.padding(horizontal = 16.dp)
                            )
                        }

                        // Sponsored
                        if (data.sponsored.isNotEmpty()) {
                            item(key = "sec_sponsored", contentType = "carousel") {
                                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    SectionHeaderRow("Sponsored", onViewAll = { onOpenAllPages(null) })
                                    LazyRow(
                                        contentPadding = PaddingValues(horizontal = 16.dp),
                                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                                    ) {
                                        items(data.sponsored, key = { "sp_${it.id}" }, contentType = { "page_card" }) { page ->
                                            DraftTopRatedCard(
                                                page = page,
                                                isFavorite = page.id in favIds,
                                                onClick = { onOpenPageDetail(page.id) },
                                                onFavoriteClick = { toggleFavoriteOptimistic(page.id) }
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // Top Rated
                        if (data.topRated.isNotEmpty()) {
                            item(key = "sec_top_rated", contentType = "carousel") {
                                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    SectionHeaderRow("Top Rated", onViewAll = { onOpenAllPages(null) })
                                    LazyRow(
                                        contentPadding = PaddingValues(horizontal = 16.dp),
                                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                                    ) {
                                        items(data.topRated, key = { "tr_${it.id}" }, contentType = { "page_card" }) { page ->
                                            DraftTopRatedCard(
                                                page = page,
                                                isFavorite = page.id in favIds,
                                                onClick = { onOpenPageDetail(page.id) },
                                                onFavoriteClick = { toggleFavoriteOptimistic(page.id) }
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // Clean Native Ad Slot Card
                        item(key = "sec_ad_slot", contentType = "ad_slot") {
                            AdSlotCard(modifier = Modifier.padding(horizontal = 16.dp))
                        }

                        // Most Liked
                        if (data.mostLiked.isNotEmpty()) {
                            item(key = "sec_most_liked", contentType = "list_section") {
                                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    SectionHeaderRow("Most Liked", onViewAll = { onOpenAllPages(null) })
                                    Column(
                                        modifier = Modifier.padding(horizontal = 16.dp),
                                        verticalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        data.mostLiked.take(3).forEach { page ->
                                            key("ml_${page.id}") {
                                                DraftRecommendedRow(
                                                    page = page,
                                                    onClick = { onOpenPageDetail(page.id) }
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        // New & Emerging
                        if (data.newEmerging.isNotEmpty()) {
                            item(key = "sec_new_emerging", contentType = "carousel") {
                                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    SectionHeaderRow("New & Emerging", onViewAll = { onOpenAllPages(null) })
                                    LazyRow(
                                        contentPadding = PaddingValues(horizontal = 16.dp),
                                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                                    ) {
                                        items(data.newEmerging, key = { "ne_${it.id}" }, contentType = { "page_card" }) { page ->
                                            DraftTopRatedCard(
                                                page = page,
                                                isFavorite = page.id in favIds,
                                                onClick = { onOpenPageDetail(page.id) },
                                                onFavoriteClick = { toggleFavoriteOptimistic(page.id) }
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // Recommended
                        if (data.recommended.isNotEmpty()) {
                            item(key = "sec_recommended", contentType = "list_section") {
                                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    SectionHeaderRow("Recommended", onViewAll = { onOpenAllPages(null) })
                                    Column(
                                        modifier = Modifier.padding(horizontal = 16.dp),
                                        verticalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        data.recommended.take(4).forEach { page ->
                                            key("rc_${page.id}") {
                                                DraftRecommendedRow(
                                                    page = page,
                                                    onClick = { onOpenPageDetail(page.id) }
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showSortSheet) {
        SortByBottomSheet(
            selectedOption = activeSort,
            onSelect = { activeSort = it; onOpenAllPages(null) },
            onClear = { activeSort = PageSortOption.MOST_LIKED },
            onDismiss = { showSortSheet = false }
        )
    }
}
