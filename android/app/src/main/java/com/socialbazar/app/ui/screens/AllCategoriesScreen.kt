package com.socialbazar.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.socialbazar.app.data.model.AppCategories
import com.socialbazar.app.ui.components.OrangeBackButton
import com.socialbazar.app.ui.components.PastelCategoryBadge
import com.socialbazar.app.ui.components.softElevatedCard
import com.socialbazar.app.ui.theme.*

@Composable
fun AllCategoriesScreen(
    onBack: () -> Unit,
    onSelectCategory: (String) -> Unit
) {
    val items = AppCategories.ALL_13.filter { it != "All" }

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
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            OrangeBackButton(onClick = onBack)
            Text(
                text = "All Categories",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                color = SlateInk
            )
        }

        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            items(
                items = items,
                key = { it },
                contentType = { "category_tile" }
            ) { cat ->
                val subCount = AppCategories.SUBCATEGORIES[cat]?.size ?: 0
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .softElevatedCard(RoundedCornerShape(18.dp), elevation = 6.dp)
                        .clickable { onSelectCategory(cat) }
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    PastelCategoryBadge(label = cat)
                    Text(
                        text = "$subCount sub-categories",
                        style = MaterialTheme.typography.bodySmall.tabular(),
                        color = SlateMuted
                    )
                }
            }
        }
    }
}
