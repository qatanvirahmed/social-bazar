package com.socialbazar.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.socialbazar.app.data.model.BazarPage
import com.socialbazar.app.data.repository.BazarRepository
import com.socialbazar.app.ui.components.*
import com.socialbazar.app.ui.theme.*
import kotlinx.coroutines.launch

@Composable
fun TrendingScreen(
    repository: BazarRepository,
    onOpenPageDetail: (String) -> Unit,
    onRequireLogin: () -> Unit
) {
    val scope = rememberCoroutineScope()
    var isLoading by remember { mutableStateOf(true) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var pages by remember { mutableStateOf<List<BazarPage>>(emptyList()) }
    var selectedWindow by remember { mutableStateOf("This Week") }
    var favIds by remember { mutableStateOf<Set<String>>(emptySet()) }

    fun load() {
        isLoading = true
        errorMessage = null
        scope.launch {
            repository.fetchTrendingPages()
                .onSuccess { pages = it; isLoading = false }
                .onFailure { errorMessage = it.localizedMessage ?: "Failed to load trending pages."; isLoading = false }
        }
    }

    LaunchedEffect(Unit) { load() }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(SoftBg)
            .statusBarsPadding()
    ) {
        Text(
            text = "Trending",
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold,
            color = SlateInk,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp)
        )
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.padding(bottom = 12.dp)
        ) {
            items(listOf("Today", "This Week", "This Month")) { w ->
                CategoryIconChip(
                    label = w,
                    selected = selectedWindow == w,
                    onClick = { selectedWindow = w }
                )
            }
        }

        when {
            isLoading -> TrendingGridShimmer()
            errorMessage != null -> ErrorStateView(
                title = "Could not load trending pages",
                message = errorMessage ?: "Network error.",
                onRetry = { load() }
            )
            pages.isEmpty() -> EmptyStateView(
                illustration = EmptyIllustration.SEARCH,
                title = "No trending pages yet",
                subtitle = "Trending rankings update as shoppers like and review pages."
            )
            else -> LazyColumn(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                items(pages, key = { it.id }) { page ->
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
        }
    }
}
