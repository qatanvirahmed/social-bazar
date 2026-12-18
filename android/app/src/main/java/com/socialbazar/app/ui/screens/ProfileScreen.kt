package com.socialbazar.app.ui.screens

import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.socialbazar.app.R
import com.socialbazar.app.data.model.SubmissionItem
import com.socialbazar.app.data.model.SubmissionStatus
import com.socialbazar.app.data.repository.BazarRepository
import com.socialbazar.app.data.util.LocaleHelper
import com.socialbazar.app.ui.components.*
import com.socialbazar.app.ui.theme.*
import kotlinx.coroutines.launch

/**
 * My Profile matched faithfully to draft screenshot 1000080955.jpg,
 * seamlessly including Gamification, 3x rewarded ad, My Submissions, and Account Deletion.
 */
@Composable
fun ProfileScreen(
    repository: BazarRepository,
    onOpenSubmitPage: () -> Unit,
    onRequireLogin: () -> Unit,
    onSignedOut: () -> Unit
) {
    val scope = rememberCoroutineScope()
    val user = repository.currentUser
    var currentLang by remember { mutableStateOf(LocaleHelper.currentLanguage()) }
    var submissions by remember { mutableStateOf<List<SubmissionItem>>(emptyList()) }
    var adsWatchedToday by remember { mutableIntStateOf(0) }
    var currentXp by remember { mutableIntStateOf(120) }
    var showSettingsSheet by remember { mutableStateOf(false) }
    var showDeleteDialog by remember { mutableStateOf(false) }
    var deleteError by remember { mutableStateOf<String?>(null) }
    var statusMessage by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(user?.uid) {
        if (user != null) {
            repository.observeMySubmissions().collect { res -> res.onSuccess { submissions = it } }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(SoftBg)
            .statusBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Header: My Profile + orange pencil Edit icon
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "My Profile",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                color = SlateInk
            )
            IconButton(onClick = {
                if (user == null) onRequireLogin() else showSettingsSheet = true
            }) {
                Icon(
                    painter = painterResource(R.drawable.ic_edit_pencil),
                    contentDescription = "Edit Profile",
                    tint = Orange600,
                    modifier = Modifier.size(22.dp)
                )
            }
        }

        if (user == null) {
            EmptyStateView(
                illustration = EmptyIllustration.SUBMISSIONS,
                title = "Browsing as Guest",
                subtitle = "Login to manage your profile, submit pages, and track XP.",
                actionLabel = "Login",
                onAction = onRequireLogin
            )
        } else {
            // Soft White Avatar Card
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .softElevatedCard(RoundedCornerShape(18.dp), elevation = 10.dp)
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(62.dp)
                        .clip(CircleShape)
                        .background(Orange100),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = (user.displayName ?: user.email ?: "U").first().uppercase(),
                        style = MaterialTheme.typography.headlineMedium,
                        color = Orange800,
                        fontWeight = FontWeight.Bold
                    )
                }
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = user.displayName ?: "Social Bazar Member",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = SlateInk
                    )
                    Text(
                        text = user.email ?: "",
                        style = MaterialTheme.typography.bodySmall,
                        color = SlateMuted
                    )
                }
            }
        }

        // Grouped Soft White Settings Card (matches 1000080955.jpg)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .softElevatedCard(RoundedCornerShape(18.dp), elevation = 10.dp)
                .padding(vertical = 4.dp)
        ) {
            ProfileMenuRow(R.drawable.ic_user_circle, "Personal information") {
                if (user == null) onRequireLogin() else showSettingsSheet = true
            }
            ProfileRowDivider()
            ProfileMenuRow(R.drawable.ic_plus, "Submit a Page") {
                if (user == null) onRequireLogin() else onOpenSubmitPage()
            }
            ProfileRowDivider()
            ProfileMenuRow(
                iconRes = R.drawable.ic_globe,
                label = "Language",
                trailingValue = if (currentLang == LocaleHelper.LANG_BN) "বাংলা" else "English (US)"
            ) {
                val next = if (currentLang == LocaleHelper.LANG_EN) LocaleHelper.LANG_BN else LocaleHelper.LANG_EN
                currentLang = next
                LocaleHelper.setLanguage(next)
            }
            ProfileRowDivider()
            ProfileMenuRow(R.drawable.ic_shield_check, "Privacy Policy") {
                statusMessage = "Privacy Policy available at social-bazar-web.vercel.app."
            }
            ProfileRowDivider()
            ProfileMenuRow(R.drawable.ic_info, "Help center") {
                statusMessage = "Contact Social Bazar support for listing inquiries."
            }
            ProfileRowDivider()
            ProfileMenuRow(R.drawable.ic_settings, "Setting") {
                if (user == null) onRequireLogin() else showSettingsSheet = true
            }
        }

        // Compact Gamification + 3x Rewarded Ad Card (same soft white style)
        if (user != null) {
            val level = (currentXp / 200 + 1).coerceIn(1, 5)
            val progress = ((currentXp % 200) / 200f).coerceIn(0f, 1f)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .softElevatedCard(RoundedCornerShape(18.dp), elevation = 8.dp)
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(painterResource(R.drawable.ic_trophy), null, tint = Orange600, modifier = Modifier.size(18.dp))
                        Text("Level $level / 5", style = MaterialTheme.typography.titleSmall.tabular(), color = SlateInk)
                    }
                    Text("$currentXp XP", style = MaterialTheme.typography.labelMedium.tabular(), color = Teal700)
                }
                LinearProgressIndicator(
                    progress = { progress },
                    modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp)),
                    color = Orange600,
                    trackColor = Orange100
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Rewarded Ad: $adsWatchedToday / 3 today",
                        style = MaterialTheme.typography.bodySmall.tabular(),
                        color = SlateMuted
                    )
                    Text(
                        text = "Watch +15 XP",
                        style = MaterialTheme.typography.labelMedium,
                        color = if (adsWatchedToday < 3) Orange600 else SlateSubtle,
                        modifier = Modifier.clickable(enabled = adsWatchedToday < 3) {
                            scope.launch {
                                repository.claimRewardedAdXp()
                                    .onSuccess { xp ->
                                        adsWatchedToday++
                                        currentXp = if (xp > 0) xp else currentXp + 15
                                        statusMessage = "Bonus XP awarded."
                                    }
                                    .onFailure { statusMessage = it.localizedMessage ?: "Ad unavailable." }
                            }
                        }
                    )
                }
            }

            // Compact My Submissions Card
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .softElevatedCard(RoundedCornerShape(18.dp), elevation = 8.dp)
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("My Submissions", style = MaterialTheme.typography.titleSmall, color = SlateInk)
                if (submissions.isEmpty()) {
                    Text("No pages submitted yet.", style = MaterialTheme.typography.bodySmall, color = SlateMuted)
                } else {
                    submissions.forEach { sub ->
                        val (bg, fg) = when (sub.status) {
                            SubmissionStatus.APPROVED -> PastelMintBg to PastelMintFg
                            SubmissionStatus.PENDING -> PastelAmberBg to PastelAmberFg
                            SubmissionStatus.NEEDS_INFO -> Orange100 to Orange800
                            SubmissionStatus.REJECTED -> DangerBg to DangerRed
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(sub.pageName, style = MaterialTheme.typography.bodyMedium, color = SlateInk)
                                Text(sub.categoryBreadcrumb, style = MaterialTheme.typography.labelSmall, color = SlateMuted)
                            }
                            Box(
                                modifier = Modifier.clip(RoundedCornerShape(50)).background(bg).padding(horizontal = 9.dp, vertical = 3.dp)
                            ) {
                                Text(sub.status.label, style = MaterialTheme.typography.labelSmall, color = fg)
                            }
                        }
                    }
                }
            }
        }

        if (statusMessage != null) {
            Text(statusMessage ?: "", style = MaterialTheme.typography.bodySmall, color = Teal700)
        }

        if (user != null) {
            Spacer(modifier = Modifier.height(4.dp))
            OrangeGlowButton(
                text = "Logout",
                onClick = { repository.signOut(); onSignedOut() }
            )
        }
        Spacer(modifier = Modifier.height(12.dp))
    }

    if (showSettingsSheet) {
        AlertDialog(
            onDismissRequest = { showSettingsSheet = false },
            containerColor = PureWhite,
            title = { Text("Account Settings", color = SlateInk) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Manage your account preferences or permanently delete your account per Play Store policy.", style = MaterialTheme.typography.bodySmall, color = SlateMuted)
                    TextButton(onClick = { showSettingsSheet = false; deleteError = null; showDeleteDialog = true }) {
                        Icon(painterResource(R.drawable.ic_trash), null, tint = DangerRed, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Delete Account", color = DangerRed)
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showSettingsSheet = false }) { Text("Close", color = Orange600) }
            }
        )
    }

    if (showDeleteDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            containerColor = PureWhite,
            title = { Text("Delete Account?", color = SlateInk) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("This permanently removes your profile, favorites, and account data. This cannot be undone.", color = SlateMuted)
                    if (deleteError != null) {
                        Text(deleteError ?: "", style = MaterialTheme.typography.bodySmall, color = DangerRed)
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        scope.launch {
                            repository.deleteAccount()
                                .onSuccess { showDeleteDialog = false; onSignedOut() }
                                .onFailure { deleteError = it.localizedMessage ?: "Account deletion failed." }
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = DangerRed)
                ) { Text("Delete Permanently") }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteDialog = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun ProfileMenuRow(
    @DrawableRes iconRes: Int,
    label: String,
    trailingValue: String? = null,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 18.dp, vertical = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Icon(
            painter = painterResource(iconRes),
            contentDescription = null,
            tint = Orange600,
            modifier = Modifier.size(22.dp)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Medium,
            color = SlateInk,
            modifier = Modifier.weight(1f)
        )
        if (trailingValue != null) {
            Text(
                text = trailingValue,
                style = MaterialTheme.typography.bodySmall,
                color = Orange600,
                fontWeight = FontWeight.Medium
            )
        }
    }
}

@Composable
private fun ProfileRowDivider() {
    HorizontalDivider(
        modifier = Modifier.padding(horizontal = 18.dp),
        thickness = 1.dp,
        color = Color_Divider
    )
}

private val Color_Divider = androidx.compose.ui.graphics.Color(0xFFF3F4F6)
