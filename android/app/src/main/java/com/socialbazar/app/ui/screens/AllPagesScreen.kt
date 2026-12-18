package com.socialbazar.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.paging.LoadState
import androidx.paging.compose.collectAsLazyPagingItems
import com.socialbazar.app.data.model.PageSortOption
import com.socialbazar.app.data.repository.BazarRepository
import com.socialbazar.app.ui.components.*
import com.socialbazar.app.ui.theme.*
import kotlinx.coroutines.launch

/**
 * Top Rated / All Pages feed matched to draft screenshot 1000080948.jpg,
 * preserving Paging 3 live Firestore sync & A-Z quick-jump bar.
 */
@Composable
fun AllPagesScreen(
    repository: BazarRepository,
    initialCategory: String? = null,
    onBack: () -> Unit,
    onOpenPageDetail: (String) -> Unit,
    onRequireLogin: () -> Unit
) {
    val scope = rememberCoroutineScope()
    val listState = rememberLazyListState()
    var selectedCategory by remember { mutableStateOf(initialCategory ?: "All") }
    var sortOption by remember { mutableStateOf(PageSortOption.TOP_RATED) }
    var activeLetter by remember { mutableStateOf<Char?>(null) }
    var favIds by remember { mutableStateOf<Set<String>>(emptySet()) }
    val categories = remember { listOf("All", "Restaurants", "Fashion", "Kids", "Gadgets", "Beauty") }
    val alphabet = remember { ('A'..'Z').toList() }

    val pagingFlow = remember(sortOption, selectedCategory) {
        repository.getAllPagesFlow(
            searchQuery = "",
            sortOption = sortOption,
            verifiedOnly = false,
            categoryFilter = if (selectedCategory == "All") null else selectedCategory
        )
    }
    val pagedItems = pagingFlow.collectAsLazyPagingItems()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(SoftBg)
            .statusBarsPadding()
    ) {
        // Rounded orange `<` back button + bold title
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            OrangeBackButton(onClick = onBack)
            Text(
                text = if (selectedCategory == "All") "Top Rated" else selectedCategory,
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                color = SlateInk
            )
        }

        // Category icon pills
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.padding(bottom = 12.dp)
        ) {
            items(categories) { cat ->
                CategoryIconChip(
                    label = cat,
                    selected = selectedCategory == cat,
                    onClick = { selectedCategory = cat }
                )
            }
        }

        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            when (val refresh = pagedItems.loadState.refresh) {
                is LoadState.Loading -> AllPagesRowShimmer(count = 5, modifier = Modifier.padding(top = 8.dp))
                is LoadState.Error -> ErrorStateView(
                    title = "Could not load pages",
                    message = refresh.error.localizedMessage ?: "Firestore query error.",
                    onRetry = { pagedItems.retry() }
                )
                is LoadState.NotLoading -> {
                    if (pagedItems.itemCount == 0) {
                        EmptyStateView(
                            illustration = EmptyIllustration.SEARCH,
                            title = "No pages found",
                            subtitle = "Try selecting another category.",
                            actionLabel = "Show All",
                            onAction = { selectedCategory = "All"; activeLetter = null }
                        )
                    } else {
                        LazyColumn(
                            state = listState,
                            contentPadding = PaddingValues(start = 16.dp, end = 30.dp, top = 6.dp, bottom = 24.dp),
                            verticalArrangement = Arrangement.spacedBy(16.dp),
                            modifier = Modifier.fillMaxSize()
                        ) {
                            items(pagedItems.itemCount) { index ->
                                val page = pagedItems[index]
                                if (page != null) {
                                    val isFav = page.id in favIds
                                    DraftRichFeedCard(
                                        page = page,
                                        isFavorite = isFav,
                                        onClick = { onOpenPageDetail(page.id) },
                                        onFavoriteClick = {
                                            if (repository.isGuest()) onRequireLogin()
                                            else {
                                                val next = !isFav
                                                favIds = if (next) favIds + page.id else favIds - page.id
                                                scope.launch { repository.toggleFavorite(page.id, next) }
                                            }
                                        }
                                    )
                                }
                            }
                            if (pagedItems.loadState.append is LoadState.Loading) {
                                item {
                                    Box(Modifier.fillMaxWidth().padding(14.dp), contentAlignment = Alignment.Center) {
                                        CircularProgressIndicator(Modifier.size(22.dp), strokeWidth = 2.dp, color = Orange600)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Clean A-Z quick-jump sidebar
            Column(
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .padding(end = 3.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(PureWhite.copy(alpha = 0.85f))
                    .padding(vertical = 4.dp, horizontal = 3.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                alphabet.forEach { ch ->
                    Text(
                        text = ch.toString(),
                        style = MaterialTheme.typography.labelSmall,
                        color = if (activeLetter == ch) Orange600 else SlateSubtle,
                        modifier = Modifier
                            .clickable {
                                activeLetter = ch
                                sortOption = PageSortOption.ALPHABETICAL
                                scope.launch {
                                    val idx = (0 until pagedItems.itemCount).firstOrNull {
                                        pagedItems[it]?.firstLetter == ch
                                    }
                                    if (idx != null) listState.animateScrollToItem(idx)
                                }
                            }
                            .padding(vertical = 0.5.dp, horizontal = 2.dp)
                    )
                }
            }
        }
    }
}
