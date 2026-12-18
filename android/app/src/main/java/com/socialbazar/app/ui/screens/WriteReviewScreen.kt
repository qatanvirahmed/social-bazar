package com.socialbazar.app.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.socialbazar.app.R
import com.socialbazar.app.data.repository.BazarRepository
import com.socialbazar.app.data.util.ProcessedProof
import com.socialbazar.app.data.util.WebpProofProcessor
import com.socialbazar.app.ui.theme.*
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WriteReviewScreen(
    pageId: String,
    repository: BazarRepository,
    onBack: () -> Unit,
    onSubmitted: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var rating by remember { mutableIntStateOf(0) }
    var comment by remember { mutableStateOf("") }
    var proof by remember { mutableStateOf<ProcessedProof?>(null) }
    var proofError by remember { mutableStateOf<String?>(null) }
    var isSubmitting by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    val imagePicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        if (uri != null) {
            proofError = null
            WebpProofProcessor.process(context, uri)
                .onSuccess { proof = it }
                .onFailure { proofError = it.localizedMessage ?: "Could not process image." }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Write a Review") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(painterResource(R.drawable.ic_arrow_back), contentDescription = "Back")
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Instant-Publish Transparency Card
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(Teal50)
                    .border(1.dp, Teal100, RoundedCornerShape(14.dp))
                    .padding(12.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.Top
            ) {
                Icon(painterResource(R.drawable.ic_info), null, tint = Teal700, modifier = Modifier.size(18.dp))
                Text(
                    text = "Reviews publish immediately as Unconfirmed until our moderators verify your attached proof.",
                    style = MaterialTheme.typography.bodySmall,
                    color = Teal800
                )
            }

            // Interactive Star Picker
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(MaterialTheme.colorScheme.surface)
                    .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(16.dp))
                    .padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("Rate your experience", style = MaterialTheme.typography.titleMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    (1..5).forEach { star ->
                        IconButton(onClick = { rating = star }, modifier = Modifier.size(44.dp)) {
                            Icon(
                                painter = painterResource(if (star <= rating) R.drawable.ic_star_filled else R.drawable.ic_star_outline),
                                contentDescription = "$star stars",
                                tint = if (star <= rating) Orange600 else SlateSubtle,
                                modifier = Modifier.size(34.dp)
                            )
                        }
                    }
                }
            }

            OutlinedTextField(
                value = comment,
                onValueChange = { comment = it },
                label = { Text("Share details of your order") },
                minLines = 4,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )

            // Private WebP Proof Upload Dropzone
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(MaterialTheme.colorScheme.surface)
                    .border(1.dp, if (proof != null) Teal300 else MaterialTheme.colorScheme.outline, RoundedCornerShape(16.dp))
                    .clickable { imagePicker.launch("image/*") }
                    .padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(Teal50)
                        .padding(horizontal = 10.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(painterResource(R.drawable.ic_lock), null, tint = Teal700, modifier = Modifier.size(13.dp))
                    Text("Private Proof Upload", style = MaterialTheme.typography.labelSmall, color = Teal700)
                }
                Icon(
                    painter = painterResource(if (proof != null) R.drawable.ic_check else R.drawable.ic_upload),
                    contentDescription = null,
                    tint = if (proof != null) Teal700 else Orange600,
                    modifier = Modifier.size(28.dp)
                )
                if (proof != null) {
                    val p = proof!!
                    Text("Ready as private WebP (${p.sizeKb} KB)", style = MaterialTheme.typography.titleSmall, color = Teal700)
                    Text(
                        text = "${p.width}x${p.height} px - EXIF/GPS metadata stripped",
                        style = MaterialTheme.typography.labelSmall.tabular(),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    Text("Tap to attach receipt or chat screenshot", style = MaterialTheme.typography.titleSmall)
                    Text(
                        text = "Auto-converted to WebP with EXIF stripped. Visible only to moderators.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            if (proofError != null) {
                Text(proofError ?: "", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
            }

            // Poster Responsibility Warning
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(Orange50)
                    .border(1.dp, Orange100, RoundedCornerShape(12.dp))
                    .padding(12.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(painterResource(R.drawable.ic_warning), null, tint = Orange700, modifier = Modifier.size(16.dp))
                Text(
                    text = "You are responsible for ensuring your review is truthful and does not expose others' private data.",
                    style = MaterialTheme.typography.bodySmall,
                    color = Orange800
                )
            }

            if (errorMessage != null) {
                Text(errorMessage ?: "", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
            }

            Button(
                onClick = {
                    errorMessage = null
                    if (rating == 0) {
                        errorMessage = "Please select a star rating."
                        return@Button
                    }
                    if (comment.trim().length < 10) {
                        errorMessage = "Please write at least 10 characters about your experience."
                        return@Button
                    }
                    isSubmitting = true
                    scope.launch {
                        repository.submitReview(pageId, rating, comment, proof?.bytes)
                            .onSuccess { isSubmitting = false; onSubmitted() }
                            .onFailure { isSubmitting = false; errorMessage = it.localizedMessage ?: "Failed to publish review." }
                    }
                },
                enabled = !isSubmitting,
                modifier = Modifier.fillMaxWidth().height(50.dp),
                shape = RoundedCornerShape(12.dp)
            ) {
                if (isSubmitting) {
                    CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
                } else {
                    Text("Publish Review")
                }
            }
        }
    }
}
