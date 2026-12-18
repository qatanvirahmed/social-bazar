package com.socialbazar.app.ui.screens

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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.SubcomposeAsyncImage
import com.socialbazar.app.R
import com.socialbazar.app.data.model.AppCategories
import com.socialbazar.app.data.model.DuplicateMatch
import com.socialbazar.app.data.repository.BazarRepository
import com.socialbazar.app.ui.components.*
import com.socialbazar.app.ui.theme.*
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Full SubmitPageScreen matching the approved prototype:
 * - Page Name *, Facebook Page URL * (with live O(1) duplicate check)
 * - Dependent Category * -> Sub-category * dropdowns
 * - Tags (multi-chip input), Location / Area, Short Description
 * - NEW Optional Picture / Logo URL field with helper text, gentle URL check, and live Coil preview + monogram fallback
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SubmitPageScreen(
    repository: BazarRepository,
    onBack: () -> Unit,
    onViewExistingPage: (String) -> Unit,
    onSubmitted: () -> Unit
) {
    val scope = rememberCoroutineScope()
    val categoryKeys = remember { AppCategories.SUBCATEGORIES.keys.toList() }

    var pageName by remember { mutableStateOf("") }
    var facebookUrl by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var whatsapp by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf(categoryKeys.first()) }
    var selectedSubCategory by remember { mutableStateOf(AppCategories.SUBCATEGORIES[selectedCategory]?.first() ?: "General") }
    var catExpanded by remember { mutableStateOf(false) }
    var subExpanded by remember { mutableStateOf(false) }
    var tagInput by remember { mutableStateOf("") }
    var tags by remember { mutableStateOf<List<String>>(emptyList()) }
    var location by remember { mutableStateOf("Dhaka") }
    var description by remember { mutableStateOf("") }
    var optionalLogoUrl by remember { mutableStateOf("") }

    var duplicateMatch by remember { mutableStateOf<DuplicateMatch?>(null) }
    var isSubmitting by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    val trimmedLogo = optionalLogoUrl.trim()
    val logoUrlValid = trimmedLogo.isEmpty() ||
        trimmedLogo.startsWith("https://", ignoreCase = true) ||
        trimmedLogo.startsWith("http://", ignoreCase = true)

    // Live O(1) duplicate detection on Facebook URL / Phone
    LaunchedEffect(facebookUrl, phone) {
        if (facebookUrl.length < 8 && phone.filter { it.isDigit() }.length < 10) {
            duplicateMatch = null
            return@LaunchedEffect
        }
        delay(400)
        repository.checkDuplicatePage(facebookUrl, phone)
            .onSuccess { duplicateMatch = it }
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
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            OrangeBackButton(onClick = onBack)
            Text(
                text = "Submit a Page",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                color = SlateInk
            )
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            if (duplicateMatch != null) {
                val match = duplicateMatch!!
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(Orange50)
                        .border(1.dp, Orange300, RoundedCornerShape(16.dp))
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(painterResource(R.drawable.ic_warning), null, tint = Orange700, modifier = Modifier.size(18.dp))
                        Text("Possible Duplicate Detected", style = MaterialTheme.typography.titleSmall, color = Orange800)
                    }
                    Text(
                        text = "${match.existingPageName} is already listed (matched by ${match.matchedBy}).",
                        style = MaterialTheme.typography.bodySmall,
                        color = SlateInk
                    )
                    OutlinedButton(
                        onClick = { onViewExistingPage(match.existingPageId) },
                        shape = RoundedCornerShape(10.dp)
                    ) { Text("View Existing Page") }
                }
            }

            DraftInputField(value = pageName, onValueChange = { pageName = it }, label = "Page Name *")
            DraftInputField(value = facebookUrl, onValueChange = { facebookUrl = it }, label = "Facebook Page URL *")

            // Dependent Category -> Sub-category dropdowns
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Box(modifier = Modifier.weight(1f)) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(InputFill)
                            .clickable { catExpanded = true }
                            .padding(horizontal = 14.dp, vertical = 12.dp)
                    ) {
                        Text("Category *", style = MaterialTheme.typography.labelSmall, color = SlateMuted)
                        Text(selectedCategory, style = MaterialTheme.typography.bodySmall, color = SlateInk, maxLines = 1)
                    }
                    DropdownMenu(expanded = catExpanded, onDismissRequest = { catExpanded = false }) {
                        categoryKeys.forEach { cat ->
                            DropdownMenuItem(
                                text = { Text(cat) },
                                onClick = {
                                    selectedCategory = cat
                                    selectedSubCategory = AppCategories.SUBCATEGORIES[cat]?.first() ?: "General"
                                    catExpanded = false
                                }
                            )
                        }
                    }
                }
                Box(modifier = Modifier.weight(1f)) {
                    val subs = AppCategories.SUBCATEGORIES[selectedCategory] ?: listOf("General")
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(InputFill)
                            .clickable { subExpanded = true }
                            .padding(horizontal = 14.dp, vertical = 12.dp)
                    ) {
                        Text("Sub-category *", style = MaterialTheme.typography.labelSmall, color = SlateMuted)
                        Text(selectedSubCategory, style = MaterialTheme.typography.bodySmall, color = SlateInk, maxLines = 1)
                    }
                    DropdownMenu(expanded = subExpanded, onDismissRequest = { subExpanded = false }) {
                        subs.forEach { sub ->
                            DropdownMenuItem(
                                text = { Text(sub) },
                                onClick = { selectedSubCategory = sub; subExpanded = false }
                            )
                        }
                    }
                }
            }

            // Multi-chip Tags input
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Box(modifier = Modifier.weight(1f)) {
                    DraftInputField(value = tagInput, onValueChange = { tagInput = it }, label = "Tags (tap Add)")
                }
                TextButton(onClick = {
                    val cleaned = tagInput.split(";").map { it.trim() }.filter { it.isNotEmpty() }
                    if (cleaned.isNotEmpty()) {
                        tags = (tags + cleaned).distinct()
                        tagInput = ""
                    }
                }) { Text("Add", color = Orange600) }
            }
            if (tags.isNotEmpty()) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    tags.forEach { tag ->
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(Orange50)
                                .clickable { tags = tags - tag }
                                .padding(horizontal = 10.dp, vertical = 4.dp)
                        ) {
                            Text("$tag  x", style = MaterialTheme.typography.labelSmall, color = Orange700)
                        }
                    }
                }
            }

            DraftInputField(value = location, onValueChange = { location = it }, label = "Location / Area")
            DraftInputField(value = phone, onValueChange = { phone = it }, label = "Phone Number (Optional)")
            DraftInputField(value = whatsapp, onValueChange = { whatsapp = it }, label = "WhatsApp Number (Optional)")
            DraftInputField(
                value = description,
                onValueChange = { description = it },
                label = "Short Description",
                singleLine = false,
                minLines = 3
            )

            // NEW Optional Picture / Logo URL field with helper text & live Coil preview
            DraftInputField(
                value = optionalLogoUrl,
                onValueChange = { optionalLogoUrl = it },
                label = stringResource(R.string.picture_url_label)
            )
            Text(
                text = if (!logoUrlValid) stringResource(R.string.picture_url_invalid) else stringResource(R.string.picture_url_helper),
                style = MaterialTheme.typography.bodySmall,
                color = if (!logoUrlValid) DangerRed else SlateMuted,
                modifier = Modifier.padding(horizontal = 4.dp)
            )
            if (trimmedLogo.isNotEmpty() && logoUrlValid) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .softElevatedCard(RoundedCornerShape(14.dp), elevation = 4.dp)
                        .padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(50.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(Orange50),
                        contentAlignment = Alignment.Center
                    ) {
                        val monogram = pageName.trim().firstOrNull()?.uppercase() ?: "S"
                        SubcomposeAsyncImage(
                            model = trimmedLogo,
                            contentDescription = "Logo preview",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize(),
                            error = {
                                Text(monogram, style = MaterialTheme.typography.titleMedium, color = Orange700, fontWeight = FontWeight.Bold)
                            },
                            loading = {
                                CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = Orange600)
                            }
                        )
                    }
                    Text(
                        text = "Live image preview (falls back to monogram if link fails)",
                        style = MaterialTheme.typography.bodySmall,
                        color = SlateMuted
                    )
                }
            }

            if (errorMessage != null) {
                Text(errorMessage ?: "", style = MaterialTheme.typography.bodySmall, color = DangerRed)
            }

            Spacer(modifier = Modifier.height(6.dp))
            OrangeGlowButton(
                text = "Submit Page for Review",
                isLoading = isSubmitting,
                onClick = {
                    errorMessage = null
                    if (pageName.isBlank() || facebookUrl.isBlank()) {
                        errorMessage = "Page name and Facebook URL are required."
                        return@OrangeGlowButton
                    }
                    if (!logoUrlValid) {
                        errorMessage = "Please enter a valid https:// or http:// image URL, or leave it blank."
                        return@OrangeGlowButton
                    }
                    isSubmitting = true
                    scope.launch {
                        repository.submitNewPage(
                            name = pageName,
                            facebookUrl = facebookUrl,
                            phone = phone,
                            whatsapp = whatsapp,
                            categoryPath = listOf(selectedCategory, selectedSubCategory),
                            tags = tags,
                            location = location,
                            description = description,
                            optionalLogoUrl = trimmedLogo
                        )
                            .onSuccess { isSubmitting = false; onSubmitted() }
                            .onFailure { isSubmitting = false; errorMessage = it.localizedMessage ?: "Submission failed." }
                    }
                }
            )
        }
    }
}
