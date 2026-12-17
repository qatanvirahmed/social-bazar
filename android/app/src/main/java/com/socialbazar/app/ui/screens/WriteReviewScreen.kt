package com.socialbazar.app.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.socialbazar.app.R
import com.socialbazar.app.data.model.VerificationBadge
import com.socialbazar.app.data.repository.AuthRepository
import com.socialbazar.app.data.repository.BazarRepository
import com.socialbazar.app.ui.theme.BrandOrange
import com.socialbazar.app.ui.theme.BrandOrangeContainer
import com.socialbazar.app.ui.theme.BrandTeal
import com.socialbazar.app.ui.theme.BrandTealContainer
import com.socialbazar.app.ui.theme.SurfaceBorder
import com.socialbazar.app.ui.theme.SurfaceOffWhite
import com.socialbazar.app.ui.theme.SurfaceWhite
import com.socialbazar.app.ui.theme.TextMuted
import com.socialbazar.app.util.ImageProofProcessor
import com.socialbazar.app.util.ProcessedProofImage
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WriteReviewScreen(
    pageId: String,
    pageName: String,
    authRepository: AuthRepository,
    bazarRepository: BazarRepository,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var rating by remember { mutableIntStateOf(5) }
    var comment by remember { mutableStateOf("") }
    var processedProof by remember { mutableStateOf<ProcessedProofImage?>(null) }
    var processingProof by remember { mutableStateOf(false) }
    var submitting by remember { mutableStateOf(false) }
    var feedback by remember { mutableStateOf<String?>(null) }

    val successProofMsg = stringResource(R.string.review_success_proof)
    val successUnconfirmedMsg = stringResource(R.string.review_success_unconfirmed)

    val proofPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri != null) {
            processingProof = true
            scope.launch {
                try {
                    processedProof = ImageProofProcessor.processProof(context, uri)
                } catch (e: Exception) {
                    feedback = e.localizedMessage
                }
                processingProof = false
            }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.review_title)) },
                navigationIcon = {
                    TextButton(onClick = onBack) { Text("Back", color = BrandTeal) }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = SurfaceWhite)
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(SurfaceOffWhite)
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(pageName, style = MaterialTheme.typography.titleLarge)

            // Instant publish disclaimer + clear poster responsibility warning
            Surface(
                color = BrandOrangeContainer,
                border = BorderStroke(1.dp, BrandOrange.copy(alpha = 0.4f)),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            painter = painterResource(R.drawable.ic_unconfirmed),
                            contentDescription = null,
                            tint = BrandOrange,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.review_disclaimer_title),
                            style = MaterialTheme.typography.titleMedium,
                            color = BrandOrange,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = stringResource(R.string.review_disclaimer_body),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }

            // Star Rating Selector
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = SurfaceWhite,
                border = BorderStroke(1.dp, SurfaceBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(stringResource(R.string.review_rating_prompt), style = MaterialTheme.typography.bodyMedium)
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        (1..5).forEach { star ->
                            Icon(
                                painter = painterResource(
                                    if (star <= rating) R.drawable.ic_star_filled else R.drawable.ic_star_outline
                                ),
                                contentDescription = "$star stars",
                                tint = if (star <= rating) BrandOrange else TextMuted,
                                modifier = Modifier
                                    .size(36.dp)
                                    .clickable { rating = star }
                            )
                        }
                    }
                }
            }

            OutlinedTextField(
                value = comment,
                onValueChange = { comment = it },
                placeholder = { Text(stringResource(R.string.review_comment_hint)) },
                modifier = Modifier.fillMaxWidth(),
                minLines = 4
            )

            // Private Proof Upload (Client-side WebP <300KB + EXIF stripped + SHA-256)
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = SurfaceWhite,
                border = BorderStroke(1.dp, SurfaceBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(stringResource(R.string.review_proof_title), style = MaterialTheme.typography.titleMedium)
                    Text(stringResource(R.string.review_proof_desc), style = MaterialTheme.typography.bodyMedium, color = TextMuted)

                    OutlinedButton(
                        onClick = { proofPicker.launch("image/*") },
                        enabled = !processingProof,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        if (processingProof) {
                            CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                        } else {
                            Icon(painterResource(R.drawable.ic_upload), null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(stringResource(R.string.review_proof_attach))
                        }
                    }

                    processedProof?.let { proof ->
                        Surface(color = BrandTealContainer, shape = RoundedCornerShape(8.dp), modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(10.dp)) {
                                Text(
                                    text = stringResource(R.string.review_proof_ready, proof.sizeKb),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = BrandTeal
                                )
                                Text(
                                    text = "SHA-256: ${proof.sha256Hex.take(18)}…",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = BrandTeal
                                )
                            }
                        }
                    }
                }
            }

            feedback?.let { msg ->
                Surface(color = BrandTealContainer, shape = RoundedCornerShape(10.dp), modifier = Modifier.fillMaxWidth()) {
                    Text(msg, modifier = Modifier.padding(12.dp), color = BrandTeal)
                }
            }

            Button(
                onClick = {
                    val user = authRepository.currentUser ?: return@Button
                    submitting = true
                    scope.launch {
                        bazarRepository.submitReview(
                            pageId = pageId,
                            userId = user.uid,
                            userName = user.displayName ?: "Member",
                            rating = rating,
                            comment = comment,
                            proof = processedProof
                        ).onSuccess { badge ->
                            feedback = if (badge == VerificationBadge.PROOF_PENDING) {
                                successProofMsg
                            } else {
                                successUnconfirmedMsg
                            }
                            comment = ""
                            processedProof = null
                        }.onFailure {
                            feedback = it.localizedMessage
                        }
                        submitting = false
                    }
                },
                enabled = comment.isNotBlank() && !submitting && !processingProof,
                modifier = Modifier.fillMaxWidth().height(50.dp),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = BrandOrange)
            ) {
                if (submitting) CircularProgressIndicator(modifier = Modifier.size(18.dp), color = SurfaceWhite, strokeWidth = 2.dp)
                else Text(stringResource(R.string.review_submit))
            }
        }
    }
}
