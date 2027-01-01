@file:OptIn(androidx.tv.material3.ExperimentalTvMaterial3Api::class)

package com.nuvio.tv.ui.screens.home

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.tv.material3.Button
import androidx.tv.material3.ClickableSurfaceDefaults
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Surface
import androidx.tv.material3.SurfaceDefaults
import androidx.tv.material3.Text
import com.nuvio.tv.core.billing.EntitlementRepository
import com.nuvio.tv.core.qr.QrCodeGenerator
import com.nuvio.tv.ui.theme.NuvioColors

private data class TvHomePlanOption(
    val code: String,
    val title: String,
    val price: String,
    val amountInr: Int,
    val summary: String,
)

private val TV_HOME_PLAN_OPTIONS = listOf(
    TvHomePlanOption("base_29", "Base Managed", "₹29 / mo", 29, "1 cloud profile · Curated catalogs & Omni servers"),
    TvHomePlanOption("plus_39", "Plus (+BYOC)", "₹39 / mo", 39, "2 cloud profiles · Custom sources & full sync"),
    TvHomePlanOption("family_59", "Family", "₹59 / mo", 59, "4 cloud profiles · Multi-device streaming"),
)

@Composable
fun HomePlanActivationPanel(
    onRefreshSync: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val entitlement by EntitlementRepository.entitlement.collectAsState()
    var selectedPlan by remember { mutableStateOf<TvHomePlanOption?>(null) }
    val isExpired = entitlement.status.equals("expired", ignoreCase = true) ||
        entitlement.status.equals("canceled", ignoreCase = true)

    Box(
        modifier = modifier.fillMaxSize().padding(48.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(0.82f),
            verticalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            Text(
                text = if (isExpired) "Your MaxStream plan has expired" else "Activate a MaxStream Plan",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                color = NuvioColors.TextPrimary,
            )
            Text(
                text = if (isExpired) {
                    "Scan & pay via UPI to restore your catalogs, Omni servers, and cloud sync."
                } else {
                    "No catalogs are active on your account yet. Select a plan below or Refresh Sync."
                },
                style = MaterialTheme.typography.bodyLarge,
                color = NuvioColors.TextSecondary,
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                TV_HOME_PLAN_OPTIONS.forEach { plan ->
                    Surface(
                        onClick = { selectedPlan = plan },
                        shape = ClickableSurfaceDefaults.shape(RoundedCornerShape(16.dp)),
                        colors = ClickableSurfaceDefaults.colors(
                            containerColor = NuvioColors.BackgroundCard,
                            focusedContainerColor = NuvioColors.Primary.copy(alpha = 0.22f),
                        ),
                        modifier = Modifier.weight(1f),
                    ) {
                        Column(
                            modifier = Modifier.padding(20.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text(
                                text = plan.title,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = NuvioColors.TextPrimary,
                            )
                            Text(
                                text = plan.price,
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = NuvioColors.Primary,
                            )
                            Text(
                                text = plan.summary,
                                style = MaterialTheme.typography.bodySmall,
                                color = NuvioColors.TextSecondary,
                            )
                        }
                    }
                }
            }
            Button(onClick = onRefreshSync) {
                Text("Refresh Sync")
            }
        }
    }

    selectedPlan?.let { plan ->
        val upiUri = "upi://pay?pa=8239983037@mbk&pn=Abhishek%20Sharma&am=${plan.amountInr}&cu=INR&tn=MaxStream%20${plan.code}"
        val qrBitmap = remember(upiUri) { QrCodeGenerator.generate(upiUri, size = 360) }
        Dialog(onDismissRequest = { selectedPlan = null }) {
            Surface(
                shape = RoundedCornerShape(18.dp),
                colors = SurfaceDefaults.colors(containerColor = NuvioColors.BackgroundElevated),
                modifier = Modifier.padding(24.dp),
            ) {
                Column(
                    modifier = Modifier.padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Text(
                        text = "Activate ${plan.title} (${plan.price})",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = NuvioColors.TextPrimary,
                    )
                    Box(
                        modifier = Modifier
                            .size(210.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(Color.White)
                            .padding(10.dp),
                    ) {
                        Image(
                            bitmap = qrBitmap.asImageBitmap(),
                            contentDescription = "UPI QR Code",
                            modifier = Modifier.fillMaxSize(),
                        )
                    }
                    Text(
                        text = "Scan with PhonePe / GPay / Paytm · UPI: 8239983037@mbk",
                        style = MaterialTheme.typography.bodyMedium,
                        color = NuvioColors.TextSecondary,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Button(onClick = {
                            selectedPlan = null
                            onRefreshSync()
                        }) {
                            Text("I've Paid · Refresh")
                        }
                        Spacer(Modifier.width(4.dp))
                        Button(onClick = { selectedPlan = null }) {
                            Text("Close")
                        }
                    }
                }
            }
        }
    }
}
