package com.socialbazar.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.unit.sp
import androidx.paging.LoadState
import androidx.paging.compose.collectAsLazyPagingItems
import com.socialbazar.app.R
import com.socialbazar.app.data.model.SortOption
import com.socialbazar.app.data.model.TaxonomyCatalog
import com.socialbazar.app.data.repository.BazarRepository
import com.socialbazar.app.ui.components.PageCard
import com.socialbazar.app.ui.theme.BrandOrange
import com.socialbazar.app.ui.theme.BrandOrangeContainer
import com.socialbazar.app.ui.theme.BrandTeal
import com.socialbazar.app.ui.theme.BrandTealContainer
import com.socialbazar.app.ui.theme.SurfaceOffWhite
import com.socialbazar.app.ui.theme.SurfaceWhite
import com.socialbazar.app.ui.theme.TextMuted

@Composable
fun AllPagesScreen(
    repository: BazarRepository,
    onPageClick: (String) -> Unit,
    isTrendingDefault: Boolean
) {
    var searchQuery by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf<String?>(null) }
    var selectedSubCategory by remember { mutableStateOf<String?>(null) }
    var selectedTag by remember { mutableStateOf<String?>(null) }
    var sortOption by remember {
        mutableStateOf(if (isTrendingDefault) SortOption.MOST_REVIEWED else SortOption.TOP_RATED)
    }
    var sortMenuExpanded by remember { mutableStateOf(false) }
    var selectedLetter by remember { mutableStateOf<String?>(null) }

    val pagesFlow = remember(searchQuery, selectedCategory, selectedSubCategory, selectedTag, sortOption, selectedLetter) {
        repository.pagedPages(
            searchQuery = searchQuery,
            category = selectedCategory,
            subCategory = selectedSubCategory,
            tag = selectedTag,
            sortOption = sortOption,
            azLetter = selectedLetter
        )
    }
    val lazyPagingItems = pagesFlow.collectAsLazyPagingItems()

    val currentCategoryNode = TaxonomyCatalog.categories.firstOrNull { it.name == selectedCategory }
    val subCategories = currentCategoryNode?.subCategories?.keys?.toList().orEmpty()
    val tags = if (selectedSubCategory != null) {
        currentCategoryNode?.subCategories?.get(selectedSubCategory).orEmpty()
    } else emptyList()

    val alphabet = ('A'..'Z').map { it.toString() }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(SurfaceOffWhite)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(SurfaceWhite)
                .padding(horizontal = 16.dp, vertical = 12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(if (isTrendingDefault) R.string.nav_trending else R.string.all_pages_title),
                    style = MaterialTheme.typography.headlineMedium
                )
                Box {
                    OutlinedButton(onClick = { sortMenuExpanded = true }) {
                        Text(stringResource(R.string.sort_label))
                    }
                    DropdownMenu(
                        expanded = sortMenuExpanded,
                        onDismissRequest = { sortMenuExpanded = false }
                    ) {
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.sort_top_rated)) },
                            onClick = { sortOption = SortOption.TOP_RATED; selectedLetter = null; sortMenuExpanded = false }
                        )
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.sort_most_reviewed)) },
                            onClick = { sortOption = SortOption.MOST_REVIEWED; selectedLetter = null; sortMenuExpanded = false }
                        )
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.sort_newest)) },
                            onClick = { sortOption = SortOption.NEWEST; selectedLetter = null; sortMenuExpanded = false }
                        )
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.sort_az)) },
                            onClick = { sortOption = SortOption.A_Z; sortMenuExpanded = false }
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text(stringResource(R.string.home_search_hint)) },
                leadingIcon = {
                    Icon(
                        painter = painterResource(R.drawable.ic_search),
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(8.dp))
            // Level 1: Category chips
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    FilterChip(
                        selected = selectedCategory == null,
                        onClick = {
                            selectedCategory = null
                            selectedSubCategory = null
                            selectedTag = null
                        },
                        label = { Text(stringResource(R.string.filter_all)) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = BrandOrangeContainer,
                            selectedLabelColor = BrandOrange
                        )
                    )
                }
                items(TaxonomyCatalog.categories) { cat ->
                    FilterChip(
                        selected = selectedCategory == cat.name,
                        onClick = {
                            selectedCategory = cat.name
                            selectedSubCategory = null
                            selectedTag = null
                        },
                        label = { Text(cat.name) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = BrandOrangeContainer,
                            selectedLabelColor = BrandOrange
                        )
                    )
                }
            }

            // Level 2: Sub-category chips
            if (subCategories.isNotEmpty()) {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(subCategories) { sub ->
                        FilterChip(
                            selected = selectedSubCategory == sub,
                            onClick = {
                                selectedSubCategory = if (selectedSubCategory == sub) null else sub
                                selectedTag = null
                            },
                            label = { Text(sub) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = BrandTealContainer,
                                selectedLabelColor = BrandTeal
                            )
                        )
                    }
                }
            }

            // Level 3: Micro-category Tags chips
            if (tags.isNotEmpty()) {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(tags) { tag ->
                        FilterChip(
                            selected = selectedTag == tag,
                            onClick = { selectedTag = if (selectedTag == tag) null else tag },
                            label = { Text(tag) }
                        )
                    }
                }
            }
        }

        Row(modifier = Modifier.weight(1f)) {
            // Paging 3 list
            LazyColumn(
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(count = lazyPagingItems.itemCount) { index ->
                    lazyPagingItems[index]?.let { page ->
                        PageCard(page = page, onClick = { onPageClick(page.id) })
                    }
                }

                when (lazyPagingItems.loadState.refresh) {
                    is LoadState.Loading -> item {
                        Box(modifier = Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator(color = BrandOrange)
                        }
                    }
                    is LoadState.Error -> item {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(stringResource(R.string.error_generic), color = TextMuted)
                            Spacer(modifier = Modifier.height(8.dp))
                            Button(onClick = { lazyPagingItems.retry() }) {
                                Text(stringResource(R.string.retry))
                            }
                        }
                    }
                    else -> if (lazyPagingItems.itemCount == 0) {
                        item {
                            Text(
                                text = stringResource(R.string.empty_pages),
                                modifier = Modifier.padding(24.dp),
                                color = TextMuted
                            )
                        }
                    }
                }
            }

            // A–Z Quick Jump Bar
            LazyColumn(
                modifier = Modifier
                    .width(26.dp)
                    .fillMaxHeight()
                    .background(SurfaceWhite)
                    .padding(vertical = 6.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                items(alphabet) { letter ->
                    val active = selectedLetter == letter
                    Text(
                        text = letter,
                        fontSize = 10.sp,
                        fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                        color = if (active) BrandOrange else TextMuted,
                        modifier = Modifier
                            .clickable {
                                selectedLetter = if (active) null else letter
                                sortOption = SortOption.A_Z
                            }
                            .padding(horizontal = 4.dp, vertical = 1.dp)
                    )
                }
            }
        }
    }
}
