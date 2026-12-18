package com.socialbazar.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.socialbazar.app.R
import com.socialbazar.app.data.model.BazarPage
import com.socialbazar.app.data.repository.BazarRepository
import com.socialbazar.app.ui.components.*
import com.socialbazar.app.ui.theme.*
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Search screen with 300ms debounced search filtering against local cached pages.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SearchScreen(
    repository: BazarRepository,
    onBack: () -> Unit,
    onOpenPageDetail: (String) -> Unit
) {
    val scope = rememberCoroutineScope()
    var query by remember { mutableStateOf("") }
    var debouncedQuery by remember { mutableStateOf("") }
    var cached by remember { mutableStateOf<List<BazarPage>>(repository.getLocalCachedPages()) }
    var isLoading by remember { mutableStateOf(cached.isEmpty()) }
    val previousSearches = remember {
        listOf("#eCommerce shop", "#SportsDigest", "#Healthcarebd", "#Fashion", "#KidsToys")
    }

    LaunchedEffect(Unit) {
        if (cached.isEmpty()) {
            scope.launch {
                repository.fetchTrendingPages(limit = 30)
                    .onSuccess { cached = it; isLoading = false }
                    .onFailure { isLoading = false }
            }
        }
    }

    // 300ms debounce before filtering
    LaunchedEffect(query) {
        delay(300L)
        debouncedQuery = query
    }

    val filtered = remember(debouncedQuery, cached) {
        val q = debouncedQuery.trim().removePrefix("#").lowercase()
        if (q.isEmpty()) cached.take(12)
        else cached.filter {
            it.name.lowercase().contains(q) ||
                it.categoryBreadcrumb.lowercase().contains(q) ||
                it.location.lowercase().contains(q) ||
                it.tags.any { tag -> tag.lowercase().contains(q) }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(SoftBg)
            .statusBarsPadding()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            OrangeBackButton(onClick = onBack)
            Row(
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .softElevatedCard(RoundedCornerShape(24.dp), elevation = 8.dp)
                    .padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(painterResource(R.drawable.ic_search), null, tint = Orange600, modifier = Modifier.size(18.dp))
                Box(modifier = Modifier.weight(1f)) {
                    if (query.isEmpty()) {
                        Text("Search Page", style = MaterialTheme.typography.bodyMedium, color = SlateMuted)
                    }
                    BasicTextField(
                        value = query,
                        onValueChange = { query = it },
                        singleLine = true,
                        textStyle = MaterialTheme.typography.bodyMedium.copy(color = SlateInk),
                        cursorBrush = SolidColor(Orange600),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                if (query.isNotEmpty()) {
                    Icon(
                        painter = painterResource(R.drawable.ic_close),
                        contentDescription = "Clear",
                        tint = SlateMuted,
                        modifier = Modifier.size(18.dp).clickable { query = "" }
                    )
                }
            }
        }

        LazyColumn(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item(key = "prev_searches", contentType = "hashtags") {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Previous Search", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = SlateInk)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        previousSearches.forEach { tag ->
                            Box(
                                modifier = Modifier
                                    .softElevatedCard(RoundedCornerShape(20.dp), elevation = 4.dp)
                                    .clickable { query = tag.removePrefix("#") }
                                    .padding(horizontal = 14.dp, vertical = 9.dp)
                            ) {
                                Text(tag, style = MaterialTheme.typography.bodySmall, color = SlateMuted)
                            }
                        }
                    }
                }
            }

            item(key = "results_header", contentType = "header") {
                Text(
                    text = if (debouncedQuery.isBlank()) "Suggested Pages" else "Results",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = SlateInk
                )
            }

            if (isLoading) {
                item(key = "shimmer", contentType = "shimmer") { AllPagesRowShimmer(count = 4) }
            } else if (filtered.isEmpty()) {
                item(key = "empty", contentType = "empty") {
                    EmptyStateView(
                        illustration = EmptyIllustration.SEARCH,
                        title = "No pages match \"$debouncedQuery\"",
                        subtitle = "Try another keyword or hashtag."
                    )
                }
            } else {
                items(items = filtered, key = { it.id }, contentType = { "search_row" }) { page ->
                    DraftRecommendedRow(page = page, onClick = { onOpenPageDetail(page.id) })
                }
            }
        }
    }
}
