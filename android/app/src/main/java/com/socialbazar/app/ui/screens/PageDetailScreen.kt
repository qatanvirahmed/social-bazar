package com.socialbazar.app.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.socialbazar.app.R
import com.socialbazar.app.data.model.BazarPage
import com.socialbazar.app.data.model.Review
import com.socialbazar.app.data.repository.BazarRepository
import com.socialbazar.app.ui.components.*
import com.socialbazar.app.ui.theme.*
import kotlinx.coroutines.launch
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PageDetailScreen(
    pageId: String,
    repository: BazarRepository,
    onBack: () -> Unit,
    onWriteReview: (String) -> Unit,
    onRequireLogin: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var isLoading by remember { mutableStateOf(true) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var page by remember { mutableStateOf<BazarPage?>(null) }
    var reviews by remember { mutableStateOf<List<Review>>(emptyList()) }
    var isFavorite by remember { mutableStateOf(false) }
    var showDisputeSheet by remember { mutableStateOf(false) }
    var disputeReason by remember { mutableStateOf("Fake or misleading listing") }
    var disputeDetails by remember { mutableStateOf("") }
    var disputeStatus by remember { mutableStateOf<String?>(null) }

    fun load() {
        isLoading = true
        errorMessage = null
        scope.launch {
            val detailResult = repository.fetchPageDetail(pageId)
            detailResult.onSuccess { p ->
                page = p
                launch { repository.observePageReviews(pageId).collect { res -> res.onSuccess { reviews = it } } }
                isLoading = false
            }.onFailure {
                errorMessage = it.localizedMessage ?: "Failed to load page details."
                isLoading = false
            }
        }
    }

    LaunchedEffect(pageId) { load() }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(page?.name ?: "Page Detail", maxLines = 1) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(painter = painterResource(R.drawable.ic_arrow_back), contentDescription = "Back")
                    }
                },
                actions = {
                    IconButton(onClick = {
                        if (repository.isGuest()) onRequireLogin()
                        else {
                            val next = !isFavorite
                            isFavorite = next
                            scope.launch { repository.toggleFavorite(pageId, next) }
                        }
                    }) {
                        Icon(
                            painter = painterResource(if (isFavorite) R.drawable.ic_heart_filled else R.drawable.ic_heart_outline),
                            contentDescription = "Favorite",
                            tint = if (isFavorite) Orange600 else MaterialTheme.colorScheme.onSurface
                        )
                    }
                    IconButton(onClick = {
                        if (repository.isGuest()) onRequireLogin()
                        else showDisputeSheet = true
                    }) {
                        Icon(painter = painterResource(R.drawable.ic_flag), contentDescription = "Dispute")
                    }
                }
            )
        },
        bottomBar = {
            val p = page
            if (p != null) {
                Surface(color = MaterialTheme.colorScheme.surface, shadowElevation = 0.dp) {
                    Column {
                        HorizontalDivider(thickness = 1.dp, color = MaterialTheme.colorScheme.outline)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .navigationBarsPadding()
                                .padding(horizontal = 16.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedButton(
                                onClick = {
                                    if (p.phone.isNotBlank()) {
                                        context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:${p.phone}")))
                                    }
                                },
                                enabled = p.phone.isNotBlank(),
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Icon(painterResource(R.drawable.ic_phone), null, Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Call")
                            }
                            OutlinedButton(
                                onClick = {
                                    val digits = p.whatsapp.filter { it.isDigit() }
                                    if (digits.isNotEmpty()) {
                                        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://wa.me/$digits")))
                                    }
                                },
                                enabled = p.whatsapp.isNotBlank(),
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Icon(painterResource(R.drawable.ic_whatsapp), null, Modifier.size(16.dp), tint = Teal700)
                                Spacer(Modifier.width(6.dp))
                                Text("WhatsApp")
                            }
                            Button(
                                onClick = {
                                    if (p.facebookUrl.isNotBlank()) {
                                        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(p.facebookUrl)))
                                    }
                                },
                                enabled = p.facebookUrl.isNotBlank(),
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Icon(painterResource(R.drawable.ic_facebook), null, Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Facebook")
                            }
                        }
                    }
                }
            }
        }
    ) { padding ->
        Box(modifier = Modifier.fillMaxSize().padding(padding)) {
            when {
                isLoading -> PageDetailShimmer()
                errorMessage != null -> ErrorStateView(
                    title = "Could not load page",
                    message = errorMessage ?: "Network error.",
                    onRetry = { load() }
                )
                page != null -> {
                    val p = page!!
                    LazyColumn(
                        contentPadding = PaddingValues(bottom = 24.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        item {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(190.dp)
                                    .background(Orange50)
                            ) {
                                if (p.coverImageUrl.isNotBlank()) {
                                    AsyncImage(
                                        model = p.coverImageUrl,
                                        contentDescription = p.name,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                } else {
                                    Icon(
                                        painterResource(R.drawable.ic_social_bazar_logo),
                                        contentDescription = null,
                                        modifier = Modifier.size(64.dp).align(Alignment.Center)
                                    )
                                }
                                if (p.isSponsored) {
                                    SponsoredPill(modifier = Modifier.align(Alignment.TopEnd).padding(12.dp))
                                }
                            }
                        }

                        item {
                            Column(
                                modifier = Modifier.padding(horizontal = 16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text(p.name, style = MaterialTheme.typography.headlineMedium, modifier = Modifier.weight(1f))
                                    if (p.hasReviews) TrustBadgePill(p.trustStatus)
                                }
                                MicroCategoryChip(label = p.categoryBreadcrumb)
                                if (p.description.isNotBlank()) {
                                    Text(p.description, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }

                        // Rating Breakdown Histogram
                        item {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp)
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(MaterialTheme.colorScheme.surface)
                                    .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(16.dp))
                                    .padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    if (p.hasReviews) {
                                        Column {
                                            Text(
                                                text = String.format(Locale.US, "%.1f", p.averageRating),
                                                style = MaterialTheme.typography.displaySmall.tabular(),
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                            Text(
                                                text = "${p.reviewCount} reviews",
                                                style = MaterialTheme.typography.bodySmall.tabular(),
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    } else {
                                        Column {
                                            Text(
                                                text = stringResource(R.string.no_review_yet),
                                                style = MaterialTheme.typography.titleMedium,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                            Text(
                                                text = "Be the first buyer to share feedback",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                    Button(
                                        onClick = {
                                            if (repository.isGuest()) onRequireLogin()
                                            else onWriteReview(p.id)
                                        },
                                        shape = RoundedCornerShape(12.dp)
                                    ) {
                                        Text("Write Review")
                                    }
                                }
                                if (p.hasReviews) {
                                    (5 downTo 1).forEach { star ->
                                        val count = p.ratingBreakdown[star] ?: 0
                                        val fraction = if (p.reviewCount > 0) count.toFloat() / p.reviewCount.toFloat() else 0f
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Text("$star", style = MaterialTheme.typography.labelSmall.tabular(), modifier = Modifier.width(12.dp))
                                            LinearProgressIndicator(
                                                progress = { fraction },
                                                modifier = Modifier.weight(1f).height(8.dp).clip(RoundedCornerShape(4.dp)),
                                                color = Orange600,
                                                trackColor = SlateSurfaceVariant
                                            )
                                            Text("$count", style = MaterialTheme.typography.labelSmall.tabular(), modifier = Modifier.width(24.dp))
                                        }
                                    }
                                }
                            }
                        }

                        item {
                            Text(
                                text = "Reviews",
                                style = MaterialTheme.typography.headlineSmall,
                                modifier = Modifier.padding(horizontal = 16.dp)
                            )
                        }

                        if (reviews.isEmpty()) {
                            item {
                                EmptyStateView(
                                    illustration = EmptyIllustration.REVIEWS,
                                    title = "No reviews yet",
                                    subtitle = "Have you ordered from this page? Share an honest review to help others."
                                )
                            }
                        } else {
                            items(reviews, key = { it.id }) { review ->
                                ReviewCardItem(
                                    review = review,
                                    modifier = Modifier.padding(horizontal = 16.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showDisputeSheet) {
        ModalBottomSheet(
            onDismissRequest = { showDisputeSheet = false },
            shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp).padding(bottom = 32.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text("Report / Dispute Page", style = MaterialTheme.typography.headlineSmall)
                listOf("Fake or misleading listing", "Duplicate page", "Incorrect contact details", "Suspicious activity").forEach { reason ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        RadioButton(selected = disputeReason == reason, onClick = { disputeReason = reason })
                        Text(reason, style = MaterialTheme.typography.bodyMedium)
                    }
                }
                OutlinedTextField(
                    value = disputeDetails,
                    onValueChange = { disputeDetails = it },
                    label = { Text("Additional details") },
                    minLines = 3,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                if (disputeStatus != null) {
                    Text(disputeStatus ?: "", style = MaterialTheme.typography.bodySmall, color = Teal700)
                }
                Button(
                    onClick = {
                        scope.launch {
                            repository.submitDispute(pageId, disputeReason, disputeDetails)
                                .onSuccess { disputeStatus = "Dispute submitted for moderator review." }
                                .onFailure { disputeStatus = it.localizedMessage ?: "Failed to submit dispute." }
                        }
                    },
                    modifier = Modifier.fillMaxWidth().height(48.dp),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text("Submit Dispute")
                }
            }
        }
    }
}

@Composable
private fun ReviewCardItem(review: Review, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(MaterialTheme.colorScheme.surface)
            .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(16.dp))
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Box(
                    modifier = Modifier.size(32.dp).clip(CircleShape).background(Teal50),
                    contentAlignment = Alignment.Center
                ) {
                    Text(review.authorName.firstOrNull()?.uppercase() ?: "U", style = MaterialTheme.typography.labelMedium, color = Teal700)
                }
                Column {
                    Text(review.authorName, style = MaterialTheme.typography.titleSmall)
                    Text("Level ${review.authorLevel}", style = MaterialTheme.typography.labelSmall.tabular(), color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            TrustBadgePill(review.trustStatus)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
            repeat(5) { idx ->
                Icon(
                    painter = painterResource(if (idx < review.rating) R.drawable.ic_star_filled else R.drawable.ic_star_outline),
                    contentDescription = null,
                    tint = if (idx < review.rating) Orange600 else SlateSubtle,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
        Text(review.comment, style = MaterialTheme.typography.bodyMedium)
    }
}
