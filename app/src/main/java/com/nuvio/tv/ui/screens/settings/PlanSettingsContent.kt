@file:OptIn(androidx.tv.material3.ExperimentalTvMaterial3Api::class)

package com.nuvio.tv.ui.screens.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.tv.material3.Button
import androidx.tv.material3.ButtonDefaults
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import com.nuvio.tv.core.billing.EntitlementRepository
import com.nuvio.tv.ui.theme.NuvioTheme
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.jan.supabase.postgrest.Postgrest
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class PlanSettingsViewModel @Inject constructor(
    private val postgrest: Postgrest,
) : ViewModel() {
    fun refreshPlan() {
        viewModelScope.launch {
            EntitlementRepository.refresh(postgrest)
        }
    }
}

private data class TvPlanTier(
    val code: String,
    val title: String,
    val price: String,
    val summary: String,
)

private val TV_PLANS = listOf(
    TvPlanTier("free", "Free", "₹0 / mo", "1 profile · Managed add-ons only"),
    TvPlanTier("base_29", "Base Managed", "₹29 / mo", "1 cloud profile · Curated add-ons synced across devices"),
    TvPlanTier("plus_39", "Plus (+BYOC)", "₹39 / mo", "2 cloud profiles · Custom add-on & extension URLs enabled"),
    TvPlanTier("family_59", "Family (4 Profiles)", "₹59 / mo", "4 cloud profiles · Full cross-device sync + BYOC enabled"),
)

@Composable
fun PlanSettingsContent(
    initialFocusRequester: FocusRequester? = null,
    viewModel: PlanSettingsViewModel = hiltViewModel(),
) {
    val entitlement by EntitlementRepository.entitlement.collectAsState()

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item {
            SettingsDetailHeader(
                title = "MaxStream Plan",
                subtitle = "Your cloud profile plan, device sync, and add-on access.",
            )
        }

        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = NuvioTheme.colors.BackgroundCard),
                shape = RoundedCornerShape(NuvioTheme.radii.md),
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = entitlement.displayPlanName,
                                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                color = NuvioTheme.colors.TextPrimary,
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = if (entitlement.isActive) "Active subscription" else "Free tier",
                                style = MaterialTheme.typography.bodyMedium,
                                color = NuvioTheme.colors.TextSecondary,
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))
                    HorizontalDivider(color = NuvioTheme.colors.Border)
                    Spacer(modifier = Modifier.height(14.dp))

                    TvPlanDetailRow("Profile Limit", "${entitlement.maxProfiles} profile(s)")
                    Spacer(modifier = Modifier.height(8.dp))
                    TvPlanDetailRow(
                        "Add-ons",
                        if (entitlement.allowCustomAddons) "Custom + Managed" else "Managed by MaxStream",
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    TvPlanDetailRow(
                        "Extensions",
                        if (entitlement.allowCustomPlugins) "Custom + Managed" else "Managed by MaxStream",
                    )
                    entitlement.currentPeriodEnd?.takeIf { it.isNotBlank() }?.let { end ->
                        Spacer(modifier = Modifier.height(8.dp))
                        TvPlanDetailRow("Renews / Expires", end.substringBefore('T'))
                    }

                    Spacer(modifier = Modifier.height(16.dp))
                    Button(
                        onClick = { viewModel.refreshPlan() },
                        modifier = if (initialFocusRequester != null) {
                            Modifier.focusRequester(initialFocusRequester)
                        } else {
                            Modifier
                        },
                        colors = ButtonDefaults.colors(
                            containerColor = NuvioTheme.colors.Primary,
                            contentColor = NuvioTheme.colors.OnPrimary,
                            focusedContainerColor = NuvioTheme.colors.FocusBackground,
                            focusedContentColor = NuvioTheme.colors.Primary,
                        ),
                    ) {
                        Text("Refresh Plan Status")
                    }
                }
            }
        }

        items(TV_PLANS, key = { it.code }) { tier ->
            val isCurrent = entitlement.planCode.equals(tier.code, ignoreCase = true) ||
                (!entitlement.isActive && tier.code == "free")
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = NuvioTheme.colors.BackgroundCard),
                shape = RoundedCornerShape(NuvioTheme.radii.md),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(18.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = tier.title,
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = NuvioTheme.colors.TextPrimary,
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = tier.summary,
                            style = MaterialTheme.typography.bodySmall,
                            color = NuvioTheme.colors.TextSecondary,
                        )
                    }
                    Text(
                        text = if (isCurrent) "${tier.price} · Current" else tier.price,
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = if (isCurrent) NuvioTheme.colors.Primary else NuvioTheme.colors.TextSecondary,
                    )
                }
            }
        }
    }
}

@Composable
private fun TvPlanDetailRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = NuvioTheme.colors.TextSecondary,
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
            color = NuvioTheme.colors.TextPrimary,
        )
    }
}
