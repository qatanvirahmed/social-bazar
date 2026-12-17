package com.socialbazar.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.socialbazar.app.R
import com.socialbazar.app.data.model.LeaderboardEntry
import com.socialbazar.app.data.model.PageSubmission
import com.socialbazar.app.data.model.SubmissionStatus
import com.socialbazar.app.data.model.UserProfile
import com.socialbazar.app.data.repository.AuthRepository
import com.socialbazar.app.data.repository.BazarRepository
import com.socialbazar.app.data.repository.LocaleManager
import com.socialbazar.app.ui.theme.BrandOrange
import com.socialbazar.app.ui.theme.BrandOrangeContainer
import com.socialbazar.app.ui.theme.BrandTeal
import com.socialbazar.app.ui.theme.BrandTealContainer
import com.socialbazar.app.ui.theme.StatusDanger
import com.socialbazar.app.ui.theme.StatusDangerContainer
import com.socialbazar.app.ui.theme.SurfaceBorder
import com.socialbazar.app.ui.theme.SurfaceOffWhite
import com.socialbazar.app.ui.theme.SurfaceWhite
import com.socialbazar.app.ui.theme.TextMuted
import com.socialbazar.app.util.GamificationCalculator
import kotlinx.coroutines.launch

@Composable
fun ProfileScreen(
    authRepository: AuthRepository,
    bazarRepository: BazarRepository,
    onNavigateToAuth: () -> Unit,
    onRequireLogin: () -> Unit
) {
    val scope = rememberCoroutineScope()
    val currentUser = authRepository.currentUser
    var profile by remember { mutableStateOf<UserProfile?>(null) }
    var submissions by remember { mutableStateOf<List<PageSubmission>>(emptyList()) }
    var leaderboard by remember { mutableStateOf<List<LeaderboardEntry>>(emptyList()) }
    var currentLang by remember { mutableStateOf(LocaleManager.currentLanguage()) }
    var showDeleteDialog by remember { mutableStateOf(false) }

    LaunchedEffect(currentUser?.uid) {
        currentUser?.uid?.let { uid ->
            profile = bazarRepository.fetchUserProfile(uid)
            submissions = bazarRepository.fetchMySubmissions(uid)
        }
        leaderboard = bazarRepository.fetchLeaderboardPreview()
    }

    if (showDeleteDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            icon = {
                Icon(
                    painter = painterResource(R.drawable.ic_delete),
                    contentDescription = null,
                    tint = StatusDanger
                )
            },
            title = { Text(stringResource(R.string.delete_confirm_title)) },
            text = { Text(stringResource(R.string.delete_confirm_body)) },
            confirmButton = {
                Button(
                    onClick = {
                        showDeleteDialog = false
                        scope.launch {
                            authRepository.deleteAccountPermanently()
                            onNavigateToAuth()
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = StatusDanger)
                ) {
                    Text(stringResource(R.string.delete_confirm_button))
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteDialog = false }) {
                    Text(stringResource(R.string.cancel))
                }
            }
        )
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(SurfaceOffWhite),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Text(stringResource(R.string.nav_profile), style = MaterialTheme.typography.headlineMedium)
        }

        // User Card + Gamification Level Bar + Badges
        item {
            val pts = profile?.points ?: 0
            val levelInfo = GamificationCalculator.computeLevel(pts)
            val trustedBadge = GamificationCalculator.isTrustedReviewer(
                profile?.verifiedReviews ?: 0,
                profile?.rejectedProofs ?: 0
            )
            val topContributorBadge = GamificationCalculator.isTopContributor(
                profile?.approvedPages ?: 0,
                profile?.monthlyRank
            )

            Surface(
                shape = RoundedCornerShape(16.dp),
                color = SurfaceWhite,
                border = BorderStroke(1.dp, SurfaceBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = currentUser?.displayName ?: stringResource(R.string.guest_user),
                        style = MaterialTheme.typography.titleLarge
                    )
                    if (!currentUser?.email.isNullOrBlank()) {
                        Text(currentUser?.email.orEmpty(), style = MaterialTheme.typography.bodyMedium, color = TextMuted)
                    } else if (profile?.hasFacebookNoEmail == true) {
                        Text(stringResource(R.string.auth_fb_no_email_note), style = MaterialTheme.typography.bodyMedium, color = TextMuted)
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    if (currentUser == null) {
                        Button(
                            onClick = onRequireLogin,
                            colors = ButtonDefaults.buttonColors(containerColor = BrandOrange),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(stringResource(R.string.auth_sign_in))
                        }
                    } else {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                stringResource(R.string.profile_level, levelInfo.level),
                                style = MaterialTheme.typography.titleMedium,
                                color = BrandTeal
                            )
                            Text(
                                stringResource(R.string.profile_points, pts),
                                style = MaterialTheme.typography.titleMedium,
                                color = BrandOrange
                            )
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        LinearProgressIndicator(
                            progress = { levelInfo.progressFraction },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(10.dp)
                                .clip(RoundedCornerShape(5.dp)),
                            color = BrandOrange,
                            trackColor = SurfaceOffWhite
                        )

                        Spacer(modifier = Modifier.height(12.dp))
                        Text(stringResource(R.string.profile_badges), style = MaterialTheme.typography.labelLarge)
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            BadgePill(
                                label = stringResource(R.string.badge_trusted_reviewer),
                                unlocked = trustedBadge
                            )
                            BadgePill(
                                label = stringResource(R.string.badge_top_contributor),
                                unlocked = topContributorBadge
                            )
                        }
                    }
                }
            }
        }

        // Daily Rewarded Ad Slot (Max 3/day)
        if (currentUser != null) {
            item {
                val watched = profile?.rewardedAdsToday ?: 0
                val limitReached = watched >= GamificationCalculator.MAX_DAILY_REWARDED_ADS
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = SurfaceWhite,
                    border = BorderStroke(1.dp, SurfaceBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(stringResource(R.string.profile_rewarded_ad), style = MaterialTheme.typography.titleMedium)
                            Text(
                                stringResource(R.string.profile_rewarded_ad_status, watched),
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextMuted
                            )
                        }
                        Button(
                            onClick = {
                                scope.launch {
                                    bazarRepository.recordRewardedAdWatch(currentUser.uid, watched)
                                        .onSuccess { newCount ->
                                            profile = profile?.copy(
                                                rewardedAdsToday = newCount,
                                                points = (profile?.points ?: 0) + GamificationCalculator.POINTS_REWARDED_AD
                                            )
                                        }
                                }
                            },
                            enabled = !limitReached,
                            colors = ButtonDefaults.buttonColors(containerColor = BrandTeal)
                        ) {
                            Text(
                                stringResource(
                                    if (limitReached) R.string.profile_ad_limit_reached else R.string.profile_watch_ad
                                )
                            )
                        }
                    }
                }
            }
        }

        // In-app Language Switcher (English / Bengali via AppCompatDelegate)
        item {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = SurfaceWhite,
                border = BorderStroke(1.dp, SurfaceBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(painterResource(R.drawable.ic_language), null, modifier = Modifier.size(20.dp), tint = BrandTeal)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(stringResource(R.string.profile_language), style = MaterialTheme.typography.titleMedium)
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        FilterChip(
                            selected = currentLang == LocaleManager.LANG_EN,
                            onClick = {
                                currentLang = LocaleManager.LANG_EN
                                LocaleManager.setLanguage(LocaleManager.LANG_EN)
                            },
                            label = { Text(stringResource(R.string.lang_english)) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = BrandOrangeContainer,
                                selectedLabelColor = BrandOrange
                            )
                        )
                        FilterChip(
                            selected = currentLang == LocaleManager.LANG_BN,
                            onClick = {
                                currentLang = LocaleManager.LANG_BN
                                LocaleManager.setLanguage(LocaleManager.LANG_BN)
                            },
                            label = { Text(stringResource(R.string.lang_bengali)) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = BrandTealContainer,
                                selectedLabelColor = BrandTeal
                            )
                        )
                    }
                }
            }
        }

        // Monthly Leaderboard Preview
        item {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = SurfaceWhite,
                border = BorderStroke(1.dp, SurfaceBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(painterResource(R.drawable.ic_trophy), null, modifier = Modifier.size(20.dp), tint = BrandOrange)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(stringResource(R.string.profile_leaderboard), style = MaterialTheme.typography.titleMedium)
                    }
                    if (leaderboard.isEmpty()) {
                        Text("Leaderboard updates as members earn points.", style = MaterialTheme.typography.bodyMedium, color = TextMuted)
                    } else {
                        leaderboard.forEach { entry ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("#${entry.rank} ${entry.displayName} (L${entry.level})", style = MaterialTheme.typography.bodyLarge)
                                Text(stringResource(R.string.profile_points, entry.points), color = BrandOrange, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }
            }
        }

        // My Submissions Status List
        if (currentUser != null) {
            item {
                Text(stringResource(R.string.profile_my_submissions), style = MaterialTheme.typography.titleLarge)
            }
            if (submissions.isEmpty()) {
                item {
                    Text("No submitted pages yet.", style = MaterialTheme.typography.bodyMedium, color = TextMuted)
                }
            } else {
                items(submissions, key = { it.id }) { sub ->
                    val (bg, fg, statusLabel) = when (sub.status) {
                        SubmissionStatus.APPROVED -> Triple(BrandTealContainer, BrandTeal, R.string.status_approved)
                        SubmissionStatus.REJECTED -> Triple(StatusDangerContainer, StatusDanger, R.string.status_rejected)
                        SubmissionStatus.PENDING -> Triple(BrandOrangeContainer, BrandOrange, R.string.status_pending)
                    }
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = SurfaceWhite,
                        border = BorderStroke(1.dp, SurfaceBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(sub.pageName, style = MaterialTheme.typography.titleMedium)
                                Text(sub.category, style = MaterialTheme.typography.bodyMedium, color = TextMuted)
                            }
                            Surface(color = bg, shape = RoundedCornerShape(50)) {
                                Text(
                                    text = stringResource(statusLabel),
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                    color = fg,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }

            // Sign Out & Play Store compliant Account Deletion
            item {
                OutlinedButton(
                    onClick = {
                        authRepository.signOut()
                        onNavigateToAuth()
                    },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text(stringResource(R.string.auth_sign_out))
                }
            }
            item {
                TextButton(
                    onClick = { showDeleteDialog = true },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(painterResource(R.drawable.ic_delete), null, modifier = Modifier.size(18.dp), tint = StatusDanger)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(stringResource(R.string.profile_delete_account), color = StatusDanger)
                }
            }
        }
    }
}

@Composable
private fun BadgePill(label: String, unlocked: Boolean) {
    Surface(
        color = if (unlocked) BrandTealContainer else SurfaceOffWhite,
        shape = RoundedCornerShape(50),
        border = BorderStroke(1.dp, if (unlocked) BrandTeal else SurfaceBorder)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                painter = painterResource(if (unlocked) R.drawable.ic_verified else R.drawable.ic_unconfirmed),
                contentDescription = null,
                tint = if (unlocked) BrandTeal else TextMuted,
                modifier = Modifier.size(14.dp)
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = if (unlocked) BrandTeal else TextMuted
            )
        }
    }
}
