package com.socialbazar.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.socialbazar.app.R
import com.socialbazar.app.data.model.PageSortOption
import com.socialbazar.app.ui.theme.*

/** Clean white Sort by bottom sheet matching 1000080949.jpg verbatim. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SortByBottomSheet(
    selectedOption: PageSortOption,
    onSelect: (PageSortOption) -> Unit,
    onClear: () -> Unit,
    onDismiss: () -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        containerColor = PureWhite,
        dragHandle = null
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 20.dp)
                .padding(bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.clear),
                    style = MaterialTheme.typography.bodyMedium,
                    color = SlateMuted,
                    modifier = Modifier.clickable { onClear(); onDismiss() }
                )
                Text(
                    text = "Sort by",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = SlateInk
                )
                IconButton(onClick = onDismiss, modifier = Modifier.size(28.dp)) {
                    Icon(
                        painter = painterResource(R.drawable.ic_close),
                        contentDescription = "Close",
                        tint = SlateInk,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(4.dp))

            PageSortOption.entries.forEach { option ->
                val isSelected = option == selectedOption
                val shape = RoundedCornerShape(14.dp)
                val rowMod = if (isSelected) {
                    Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .shadow(10.dp, shape, ambientColor = OrangeGlow, spotColor = OrangeGlow)
                        .clip(shape)
                        .background(Orange600)
                } else {
                    Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .clip(shape)
                        .background(InputFill)
                }

                Row(
                    modifier = rowMod
                        .clickable { onSelect(option); onDismiss() }
                        .padding(horizontal = 18.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = option.label,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                        color = if (isSelected) PureWhite else SlateInk
                    )
                    if (isSelected) {
                        Icon(
                            painter = painterResource(R.drawable.ic_check),
                            contentDescription = null,
                            tint = PureWhite,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}
