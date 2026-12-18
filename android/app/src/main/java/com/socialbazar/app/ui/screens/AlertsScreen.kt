package com.socialbazar.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.socialbazar.app.data.model.AlertItem
import com.socialbazar.app.data.repository.BazarRepository
import com.socialbazar.app.ui.components.*
import com.socialbazar.app.ui.theme.*

@Composable
fun AlertsScreen(
    repository: BazarRepository,
    onBack: () -> Unit,
    onOpenPageDetail: (String) -> Unit
) {
    var isLoading by remember { mutableStateOf(true) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var alerts by remember { mutableStateOf<List<AlertItem>>(emptyList()) }
    var retryKey by remember { mutableIntStateOf(0) }

    // Targeted realtime listener ONLY while AlertsScreen is active
    LaunchedEffect(retryKey) {
        isLoading = true
        errorMessage = null
        repository.observeAlerts().collect { result ->
            result.onSuccess { alerts = it; isLoading = false }
                .onFailure { errorMessage = it.localizedMessage ?: "Failed to load alerts."; isLoading = false }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(SoftBg)
            .statusBarsPadding()
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            OrangeBackButton(onClick = onBack)
            Text("Alerts", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold, color = SlateInk)
        }

        when {
            isLoading -> AllPagesRowShimmer(count = 5)
            errorMessage != null -> ErrorStateView(
                title = "Could not load alerts",
                message = errorMessage ?: "Network error.",
                onRetry = { retryKey++ }
            )
            alerts.isEmpty() -> EmptyStateView(
                illustration = EmptyIllustration.ALERTS,
                title = "No alerts yet",
                subtitle = "Updates about your submitted pages and verified reviews will appear here."
            )
            else -> LazyColumn(
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(items = alerts, key = { it.id }, contentType = { "alert_row" }) { alert ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .softElevatedCard(RoundedCornerShape(16.dp), elevation = 6.dp)
                            .clickable(enabled = alert.targetPageId != null) { alert.targetPageId?.let(onOpenPageDetail) }
                            .padding(14.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        if (alert.isUnread) {
                            Box(modifier = Modifier.padding(top = 6.dp).size(8.dp).clip(CircleShape).background(Orange600))
                        }
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(alert.title, style = MaterialTheme.typography.titleSmall, color = SlateInk)
                            Text(alert.body, style = MaterialTheme.typography.bodySmall, color = SlateMuted)
                        }
                    }
                }
            }
        }
    }
}
