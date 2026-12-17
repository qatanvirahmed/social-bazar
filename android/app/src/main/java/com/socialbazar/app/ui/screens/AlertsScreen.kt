package com.socialbazar.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.socialbazar.app.R
import com.socialbazar.app.data.model.AlertItem
import com.socialbazar.app.data.repository.AuthRepository
import com.socialbazar.app.data.repository.BazarRepository
import com.socialbazar.app.ui.theme.BrandOrange
import com.socialbazar.app.ui.theme.SurfaceBorder
import com.socialbazar.app.ui.theme.SurfaceOffWhite
import com.socialbazar.app.ui.theme.SurfaceWhite
import com.socialbazar.app.ui.theme.TextMuted

@Composable
fun AlertsScreen(
    authRepository: AuthRepository,
    bazarRepository: BazarRepository,
    onRequireLogin: () -> Unit
) {
    val uid = authRepository.currentUser?.uid
    var alerts by remember { mutableStateOf<List<AlertItem>>(emptyList()) }
    var loading by remember { mutableStateOf(uid != null) }

    LaunchedEffect(uid) {
        if (uid != null) {
            alerts = bazarRepository.fetchAlerts(uid)
            loading = false
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(SurfaceOffWhite)
    ) {
        Text(
            text = stringResource(R.string.nav_alerts),
            style = MaterialTheme.typography.headlineMedium,
            modifier = Modifier
                .fillMaxWidth()
                .background(SurfaceWhite)
                .padding(16.dp)
        )

        if (uid == null) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(24.dp)) {
                    Text(stringResource(R.string.auth_required_desc), color = TextMuted)
                    Spacer(modifier = Modifier.height(12.dp))
                    Button(onClick = onRequireLogin) { Text(stringResource(R.string.auth_sign_in)) }
                }
            }
        } else if (loading) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = BrandOrange)
            }
        } else if (alerts.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(stringResource(R.string.alerts_empty), color = TextMuted)
            }
        } else {
            LazyColumn(
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(alerts, key = { it.id }) { alert ->
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = SurfaceWhite,
                        border = BorderStroke(1.dp, SurfaceBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Text(alert.title, style = MaterialTheme.typography.titleMedium)
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(alert.message, style = MaterialTheme.typography.bodyMedium, color = TextMuted)
                        }
                    }
                }
            }
        }
    }
}
