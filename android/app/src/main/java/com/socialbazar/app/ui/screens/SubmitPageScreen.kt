package com.socialbazar.app.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.socialbazar.app.R
import com.socialbazar.app.data.model.TaxonomyCatalog
import com.socialbazar.app.data.repository.AuthRepository
import com.socialbazar.app.data.repository.BazarRepository
import com.socialbazar.app.ui.theme.BrandOrange
import com.socialbazar.app.ui.theme.BrandOrangeContainer
import com.socialbazar.app.ui.theme.BrandTeal
import com.socialbazar.app.ui.theme.BrandTealContainer
import com.socialbazar.app.ui.theme.SurfaceBorder
import com.socialbazar.app.ui.theme.SurfaceOffWhite
import com.socialbazar.app.ui.theme.SurfaceWhite
import com.socialbazar.app.util.FacebookUrlNormalizer
import com.socialbazar.app.util.ImageProofProcessor
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SubmitPageScreen(
    authRepository: AuthRepository,
    bazarRepository: BazarRepository,
    onBack: () -> Unit,
    onViewExistingPage: (String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var pageName by remember { mutableStateOf("") }
    var fbUrl by remember { mutableStateOf("") }
    var category by remember { mutableStateOf(TaxonomyCatalog.categories.first().name) }
    var subCategory by remember { mutableStateOf(TaxonomyCatalog.categories.first().subCategories.keys.first()) }
    var tagsText by remember { mutableStateOf("") }
    var location by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var coverBytes by remember { mutableStateOf<ByteArray?>(null) }

    var catExpanded by remember { mutableStateOf(false) }
    var subExpanded by remember { mutableStateOf(false) }

    var existingPageId by remember { mutableStateOf<String?>(null) }
    var checkingDuplicate by remember { mutableStateOf(false) }
    var submitting by remember { mutableStateOf(false) }
    var feedback by remember { mutableStateOf<String?>(null) }

    val submitSuccessMsg = stringResource(R.string.submit_success)

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                val processed = ImageProofProcessor.processProof(context, uri)
                coverBytes = processed.webpBytes
            }
        }
    }

    val subOptions = TaxonomyCatalog.categories
        .firstOrNull { it.name == category }
        ?.subCategories?.keys?.toList().orEmpty()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.submit_page_title)) },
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
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            OutlinedTextField(
                value = pageName,
                onValueChange = { pageName = it },
                label = { Text(stringResource(R.string.submit_page_name)) },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )

            OutlinedTextField(
                value = fbUrl,
                onValueChange = {
                    fbUrl = it
                    existingPageId = null
                },
                label = { Text(stringResource(R.string.submit_fb_url)) },
                supportingText = {
                    val key = FacebookUrlNormalizer.normalizeToKey(fbUrl)
                    if (key.isNotEmpty()) Text("Normalized key: $key", color = BrandTeal)
                },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )

            // O(1) duplicate check button against page_slugs/{normalizedFbKey}
            OutlinedButton(
                onClick = {
                    checkingDuplicate = true
                    scope.launch {
                        existingPageId = bazarRepository.checkExistingPageByUrl(fbUrl)
                        checkingDuplicate = false
                    }
                },
                enabled = FacebookUrlNormalizer.isValidFacebookUrl(fbUrl) && !checkingDuplicate,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(10.dp)
            ) {
                if (checkingDuplicate) {
                    CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                } else {
                    Text(stringResource(R.string.submit_check_duplicate))
                }
            }

            existingPageId?.let { duplicateId ->
                Surface(
                    color = BrandOrangeContainer,
                    border = BorderStroke(1.dp, BrandOrange),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text(stringResource(R.string.submit_duplicate_found), color = BrandOrange)
                        Spacer(modifier = Modifier.height(6.dp))
                        Button(
                            onClick = { onViewExistingPage(duplicateId) },
                            colors = ButtonDefaults.buttonColors(containerColor = BrandOrange)
                        ) {
                            Text(stringResource(R.string.submit_view_existing))
                        }
                    }
                }
            }

            // Category Dropdown
            ExposedDropdownMenuBox(expanded = catExpanded, onExpandedChange = { catExpanded = !catExpanded }) {
                OutlinedTextField(
                    value = category,
                    onValueChange = {},
                    readOnly = true,
                    label = { Text(stringResource(R.string.submit_category)) },
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = catExpanded) },
                    modifier = Modifier.menuAnchor().fillMaxWidth()
                )
                ExposedDropdownMenu(expanded = catExpanded, onDismissRequest = { catExpanded = false }) {
                    TaxonomyCatalog.categories.forEach { node ->
                        DropdownMenuItem(
                            text = { Text(node.name) },
                            onClick = {
                                category = node.name
                                subCategory = node.subCategories.keys.firstOrNull().orEmpty()
                                catExpanded = false
                            }
                        )
                    }
                }
            }

            // Sub-category Dropdown
            ExposedDropdownMenuBox(expanded = subExpanded, onExpandedChange = { subExpanded = !subExpanded }) {
                OutlinedTextField(
                    value = subCategory,
                    onValueChange = {},
                    readOnly = true,
                    label = { Text(stringResource(R.string.submit_subcategory)) },
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = subExpanded) },
                    modifier = Modifier.menuAnchor().fillMaxWidth()
                )
                ExposedDropdownMenu(expanded = subExpanded, onDismissRequest = { subExpanded = false }) {
                    subOptions.forEach { sub ->
                        DropdownMenuItem(
                            text = { Text(sub) },
                            onClick = {
                                subCategory = sub
                                subExpanded = false
                            }
                        )
                    }
                }
            }

            OutlinedTextField(
                value = tagsText,
                onValueChange = { tagsText = it },
                label = { Text(stringResource(R.string.submit_tags)) },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )

            OutlinedTextField(
                value = location,
                onValueChange = { location = it },
                label = { Text(stringResource(R.string.submit_location)) },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )

            OutlinedTextField(
                value = phone,
                onValueChange = { phone = it },
                label = { Text(stringResource(R.string.submit_phone)) },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )

            OutlinedTextField(
                value = description,
                onValueChange = { description = it },
                label = { Text(stringResource(R.string.submit_description)) },
                modifier = Modifier.fillMaxWidth(),
                minLines = 3
            )

            OutlinedButton(
                onClick = { photoPicker.launch("image/*") },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, SurfaceBorder)
            ) {
                Icon(painterResource(R.drawable.ic_upload), null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    if (coverBytes != null) "Cover photo attached (${coverBytes!!.size / 1024} KB WebP)"
                    else stringResource(R.string.submit_upload_photo)
                )
            }

            feedback?.let { msg ->
                Surface(color = BrandTealContainer, shape = RoundedCornerShape(10.dp), modifier = Modifier.fillMaxWidth()) {
                    Text(msg, modifier = Modifier.padding(12.dp), color = BrandTeal)
                }
            }

            val mandatoryValid = pageName.isNotBlank() &&
                FacebookUrlNormalizer.isValidFacebookUrl(fbUrl) &&
                tagsText.isNotBlank() &&
                existingPageId == null

            Button(
                onClick = {
                    val uid = authRepository.currentUser?.uid ?: return@Button
                    submitting = true
                    scope.launch {
                        val duplicate = bazarRepository.checkExistingPageByUrl(fbUrl)
                        if (duplicate != null) {
                            existingPageId = duplicate
                            submitting = false
                            return@launch
                        }
                        bazarRepository.submitNewPage(
                            userId = uid,
                            pageName = pageName,
                            facebookUrl = fbUrl,
                            category = category,
                            subCategory = subCategory,
                            tags = tagsText.split(","),
                            location = location,
                            phone = phone,
                            description = description,
                            coverBytes = coverBytes
                        ).onSuccess {
                            feedback = submitSuccessMsg
                            pageName = ""
                            fbUrl = ""
                            tagsText = ""
                        }.onFailure {
                            feedback = it.localizedMessage
                        }
                        submitting = false
                    }
                },
                enabled = mandatoryValid && !submitting,
                modifier = Modifier.fillMaxWidth().height(50.dp),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = BrandOrange)
            ) {
                if (submitting) CircularProgressIndicator(modifier = Modifier.size(18.dp), color = SurfaceWhite, strokeWidth = 2.dp)
                else Text(stringResource(R.string.submit_button))
            }
        }
    }
}
