package com.socialbazar.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.socialbazar.app.R
import com.socialbazar.app.data.model.BazarPage
import com.socialbazar.app.data.repository.BazarRepository
import com.socialbazar.app.ui.components.*
import com.socialbazar.app.ui.theme.*
import kotlinx.coroutines.launch

/**
 * Favorite screen matched faithfully to 1000080952.jpg (Card view) & 1000080953.jpg (List view).
 */
@Composable
fun FavoritesScreen(
    repository: BazarRepository,
    onOpenPageDetail: (String) -> Unit,
    onExplorePages: () -> Unit,
    onRequireLogin: () -> Unit
) {
    val scope = rememberCoroutineScope()
    var isLoading by remember { mutableStateOf(true) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var favorites by remember { mutableStateOf<List<BazarPage>>(emptyList()) }
    var isCardView by remember { mutableStateOf(true) }
    var selectedCategory by remember { mutableStateOf("All") }
    val categories = remember { listOf("All", "Restaurants", "Fashion", "Kids", "Gadgets", "Beauty") }

    fun load() {
        isLoading = true
        errorMessage = null
        scope.launch {
            repository.fetchFavorites()
                .onSuccess { favorites = it; isLoading = false }
                .onFailure { errorMessage = it.localizedMessage ?: "Failed to load favorites."; isLoading = false }
        }
    }

    LaunchedEffect(Unit) {
        if (!repository.isGuest()) load() else isLoading = false
    }

    val filtered = remember(favorites, selectedCategory) {
        if (selectedCategory == "All") favorites
        else favorites.filter { it.categoryBreadcrumb.lowercase().contains(selectedCategory.lowercase()) }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(SoftBg)
            .statusBarsPadding()
    ) {
        // Title + Card/List view toggle icon in top right
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Favorite",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                color = SlateInk
            )
            Icon(
                painter = painterResource(if (isCardView) R.drawable.ic_view_card else R.drawable.ic_view_grid),
                contentDescription = "Toggle Card or List view",
                tint = Orange600,
                modifier = Modifier
                    .size(26.dp)
                    .clickable { isCardView = !isCardView }
            )
        }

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

        when {
            repository.isGuest() -> EmptyStateView(
                illustration = EmptyIllustration.FAVORITES,
                title = "Sign in to save favorites",
                subtitle = "Keep your favorite social shops synced across devices.",
                actionLabel = "Login",
                onAction = onRequireLogin
            )
            isLoading -> AllPagesRowShimmer(count = 4)
            errorMessage != null -> ErrorStateView(
                title = "Could not load favorites",
                message = errorMessage ?: "Network error.",
                onRetry = { load() }
            )
            filtered.isEmpty() -> EmptyStateView(
                illustration = EmptyIllustration.FAVORITES,
                title = "No favorites yet",
                subtitle = "Tap the heart on any page to save it here.",
                actionLabel = "Explore Pages",
                onAction = onExplorePages
            )
            else -> LazyColumn(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                items(filtered, key = { it.id }) { page ->
                    if (isCardView) {
                        DraftRichFeedCard(
                            page = page,
                            isFavorite = true,
                            onClick = { onOpenPageDetail(page.id) },
                            onFavoriteClick = {
                                favorites = favorites.filterNot { it.id == page.id }
                                scope.launch { repository.toggleFavorite(page.id, false) }
                            }
                        )
                    } else {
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
