package com.socialbazar.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.socialbazar.app.R
import com.socialbazar.app.data.model.Review
import com.socialbazar.app.data.model.ShopPage
import com.socialbazar.app.data.repository.AuthRepository
import com.socialbazar.app.data.repository.BazarRepository
import com.socialbazar.app.ui.components.RatingSummaryLabel
import com.socialbazar.app.ui.components.TagPill
import com.socialbazar.app.ui.components.VerificationBadgeChip
import com.socialbazar.app.ui.theme.BrandOrange
import com.socialbazar.app.ui.theme.BrandOrangeContainer
import com.socialbazar.app.ui.theme.BrandTeal
import com.socialbazar.app.ui.theme.StatusDanger
import com.socialbazar.app.ui.theme.SurfaceBorder
import com.socialbazar.app.ui.theme.SurfaceOffWhite
import com.socialbazar.app.ui.theme.SurfaceWhite
import com.socialbazar.app.ui.theme.TextMuted
import com.socialbazar.app.util.FacebookUrlNormalizer
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun PageDetailScreen(
    pageId: String,
    authRepository: AuthRepository,
    bazarRepository: BazarRepository,
    onBack: () -> Unit,
    onWriteReview: (String) -> Unit,
    onRequireLogin: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var page by remember { mutableStateOf<ShopPage?>(null) }
    var reviews by remember { mutableStateOf<List<Review>>(emptyList()) }
    var isFav by remember { mutableStateOf(false) }
    var loading by remember { mutableStateOf(true) }
    var showReportDialog by remember { mutableStateOf(false) }
    var reportReason by remember { mutableStateOf("") }
    var reportNotice by remember { mutableStateOf<String?>(null) }

    val reportSentText = stringResource(R.string.detail_report_sent)

    LaunchedEffect(pageId) {
        page = bazarRepository.getPageDetail(pageId)
        reviews = bazarRepository.getReviewsForPage(pageId)
        authRepository.currentUser?.uid?.let { uid ->
            isFav = bazarRepository.isFavorite(uid, pageId)
        }
        loading = false
    }

    if (showReportDialog) {
        AlertDialog(
            onDismissRequest = { showReportDialog = false },
            title = { Text(stringResource(R.string.detail_report_dialog_title)) },
            text = {
                OutlinedTextField(
                    value = reportReason,
                    onValueChange = { reportReason = it },
                    placeholder = { Text(stringResource(R.string.detail_report_reason_hint)) },
                    modifier = Modifier.fillMaxWidth(),
                    minLines = 3
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        val uid = authRepository.currentUser?.uid ?: return@Button
                        showReportDialog = false
                        scope.launch {
                            bazarRepository.submitReport(uid, pageId, reportReason)
                            reportReason = ""
                            reportNotice = reportSentText
                        }
                    },
                    enabled = reportReason.isNotBlank(),
                    colors = ButtonDefaults.buttonColors(containerColor = StatusDanger)
                ) {
                    Text(stringResource(R.string.detail_report_submit))
                }
            },
            dismissButton = {
                TextButton(onClick = { showReportDialog = false }) {
                    Text(stringResource(R.string.cancel))
                }
            }
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(page?.name ?: stringResource(R.string.app_name), maxLines = 1) },
                navigationIcon = {
                    TextButton(onClick = onBack) { Text("Back", color = BrandTeal) }
                },
                actions = {
                    IconButton(onClick = {
                        val uid = authRepository.currentUser?.uid
                        val currentPage = page
                        if (uid == null) {
                            onRequireLogin()
                        } else if (currentPage != null) {
                            scope.launch {
                                bazarRepository.toggleFavorite(uid, currentPage, isFav)
                                isFav = !isFav
                            }
                        }
                    }) {
                        Icon(
                            painter = painterResource(
                                if (isFav) R.drawable.ic_favorite_filled else R.drawable.ic_favorite_border
                            ),
                            contentDescription = stringResource(R.string.detail_favorite),
                            tint = if (isFav) BrandOrange else MaterialTheme.colorScheme.onSurface
                        )
                    }
                    IconButton(onClick = {
                        if (authRepository.isSignedIn) showReportDialog = true else onRequireLogin()
                    }) {
                        Icon(
                            painter = painterResource(R.drawable.ic_report),
                            contentDescription = stringResource(R.string.detail_report),
                            tint = StatusDanger
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = SurfaceWhite)
            )
        }
    ) { padding ->
        if (loading) {
            Box(modifier = Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = BrandOrange)
            }
            return@Scaffold
        }

        val currentPage = page ?: ShopPage(id = pageId, name = "Shop Page")

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .background(SurfaceOffWhite)
                .padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            reportNotice?.let { msg ->
                item {
                    Surface(
                        color = BrandOrangeContainer,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(msg, modifier = Modifier.padding(12.dp), color = BrandOrange)
                    }
                }
            }

            // Hero Card (Always opens in-app — never straight to Facebook)
            item {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = SurfaceWhite,
                    border = BorderStroke(1.dp, SurfaceBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        if (currentPage.coverImageUrl.isNotBlank()) {
                            AsyncImage(
                                model = currentPage.coverImageUrl,
                                contentDescription = currentPage.name,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(180.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(SurfaceOffWhite),
                                contentScale = ContentScale.Crop
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                        }

                        Text(currentPage.name, style = MaterialTheme.typography.headlineMedium)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = listOfNotNull(
                                currentPage.category.takeIf { it.isNotBlank() },
                                currentPage.subCategory.takeIf { it.isNotBlank() }
                            ).joinToString(" · "),
                            style = MaterialTheme.typography.bodyMedium,
                            color = BrandTeal,
                            fontWeight = FontWeight.SemiBold
                        )
                        Spacer(modifier = Modifier.height(8.dp))

                        // Explicit "No review yet" state when reviewCount == 0 (never "0.0")
                        RatingSummaryLabel(
                            weightedRating = currentPage.weightedRating,
                            reviewCount = currentPage.reviewCount
                        )

                        if (currentPage.tags.isNotEmpty()) {
                            Spacer(modifier = Modifier.height(10.dp))
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                currentPage.tags.forEach { TagPill(it) }
                            }
                        }

                        if (currentPage.description.isNotBlank()) {
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(currentPage.description, style = MaterialTheme.typography.bodyLarge)
                        }

                        if (currentPage.location.isNotBlank()) {
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(currentPage.location, style = MaterialTheme.typography.bodyMedium, color = TextMuted)
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        // Quick Actions: Call, WhatsApp, Open on Facebook (deep link w/ browser fallback)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            if (currentPage.phone.isNotBlank()) {
                                OutlinedButton(
                                    onClick = { FacebookUrlNormalizer.dialPhone(context, currentPage.phone) },
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(10.dp)
                                ) {
                                    Icon(painterResource(R.drawable.ic_phone), null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(stringResource(R.string.detail_call))
                                }
                            }
                            val waNumber = currentPage.whatsapp.ifBlank { currentPage.phone }
                            if (waNumber.isNotBlank()) {
                                OutlinedButton(
                                    onClick = { FacebookUrlNormalizer.openWhatsApp(context, waNumber) },
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(10.dp)
                                ) {
                                    Icon(painterResource(R.drawable.ic_whatsapp), null, modifier = Modifier.size(16.dp), tint = BrandTeal)
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(stringResource(R.string.detail_whatsapp), color = BrandTeal)
                                }
                            }
                        }

                        if (currentPage.facebookUrl.isNotBlank()) {
                            Spacer(modifier = Modifier.height(8.dp))
                            OutlinedButton(
                                onClick = { FacebookUrlNormalizer.openFacebookPage(context, currentPage.facebookUrl) },
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Icon(painterResource(R.drawable.ic_facebook), null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(stringResource(R.string.detail_open_facebook))
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))
                        Button(
                            onClick = { onWriteReview(currentPage.name) },
                            modifier = Modifier.fillMaxWidth().height(48.dp),
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = BrandOrange)
                        ) {
                            Text(stringResource(R.string.detail_write_review))
                        }
                    }
                }
            }

            // Rating breakdown
            item {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = SurfaceWhite,
                    border = BorderStroke(1.dp, SurfaceBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(stringResource(R.string.detail_rating_breakdown), style = MaterialTheme.typography.titleMedium)
                        Spacer(modifier = Modifier.height(8.dp))
                        if (!currentPage.hasReviews) {
                            Text(
                                text = stringResource(R.string.detail_no_review_yet),
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextMuted
                            )
                        } else {
                            (5 downTo 1).forEach { star ->
                                val count = currentPage.ratingDistribution[star.toString()] ?: 0
                                val fraction = if (currentPage.reviewCount > 0) count.toFloat() / currentPage.reviewCount else 0f
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(vertical = 3.dp)
                                ) {
                                    Text("$star", style = MaterialTheme.typography.labelLarge, modifier = Modifier.width(16.dp))
                                    Icon(painterResource(R.drawable.ic_star_filled), null, modifier = Modifier.size(14.dp), tint = BrandOrange)
                                    Spacer(modifier = Modifier.width(8.dp))
                                    LinearProgressIndicator(
                                        progress = { fraction },
                                        modifier = Modifier.weight(1f).height(8.dp).clip(RoundedCornerShape(4.dp)),
                                        color = BrandOrange,
                                        trackColor = SurfaceOffWhite
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("$count", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.width(24.dp))
                                }
                            }
                        }
                    }
                }
            }

            item {
                Text(stringResource(R.string.detail_reviews_title), style = MaterialTheme.typography.titleLarge)
            }

            if (reviews.isEmpty()) {
                item {
                    Text(stringResource(R.string.detail_no_review_yet), color = TextMuted)
                }
            } else {
                items(reviews, key = { it.id }) { review ->
                    ReviewCard(review = review)
                }
            }
        }
    }
}

@Composable
private fun ReviewCard(review: Review) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = SurfaceWhite,
        border = BorderStroke(1.dp, SurfaceBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(review.userName, style = MaterialTheme.typography.titleMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                    repeat(5) { idx ->
                        Icon(
                            painter = painterResource(
                                if (idx < review.rating) R.drawable.ic_star_filled else R.drawable.ic_star_outline
                            ),
                            contentDescription = null,
                            modifier = Modifier.size(14.dp),
                            tint = if (idx < review.rating) BrandOrange else TextMuted
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(6.dp))
            VerificationBadgeChip(badge = review.verificationStatus)
            Spacer(modifier = Modifier.height(8.dp))
            Text(review.comment, style = MaterialTheme.typography.bodyLarge)
        }
    }
}
