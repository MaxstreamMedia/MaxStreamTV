@file:OptIn(androidx.tv.material3.ExperimentalTvMaterial3Api::class)

package com.nuvio.tv.ui.screens.settings

import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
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
import androidx.tv.material3.ClickableSurfaceDefaults
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Surface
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
    val tagline: String,
    val features: List<String>,
)

private val TV_PLANS = listOf(
    TvPlanTier(
        code = "free",
        title = "Free",
        price = "₹0 / mo",
        tagline = "1 profile · Basic access",
        features = listOf("1 local & cloud profile", "Managed catalog & playback"),
    ),
    TvPlanTier(
        code = "base_29",
        title = "Base Managed",
        price = "₹29 / mo",
        tagline = "1 cloud profile · Managed sync",
        features = listOf("1 managed cloud profile", "Curated sources synced across devices"),
    ),
    TvPlanTier(
        code = "plus_39",
        title = "Plus (+BYOC)",
        price = "₹39 / mo",
        tagline = "2 cloud profiles · Custom sources",
        features = listOf("Up to 2 synced cloud profiles", "Curated + custom BYOC source support"),
    ),
    TvPlanTier(
        code = "family_59",
        title = "Family (4 Profiles)",
        price = "₹59 / mo",
        tagline = "4 cloud profiles · Full family sync",
        features = listOf("Up to 4 synced cloud profiles with PIN lock", "Priority cloud sync across all devices"),
    ),
)

@Composable
fun PlanSettingsContent(
    initialFocusRequester: FocusRequester? = null,
    viewModel: PlanSettingsViewModel = hiltViewModel(),
) {
    val entitlement by EntitlementRepository.entitlement.collectAsState()
    var expandedCode by remember { mutableStateOf<String?>(entitlement.planCode) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            SettingsDetailHeader(
                title = "MaxStream Plan",
                subtitle = "Your cloud profile plan, device sync, and expandable tier details.",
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
                                text = if (entitlement.isActive) "Active subscription" else "Free tier · Select a plan below to expand",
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
                        "Sync Mode",
                        if (entitlement.allowCustomAddons || entitlement.isAdmin) "Custom + Managed" else "Managed Cloud",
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
            val isExpanded = expandedCode == tier.code

            Surface(
                onClick = { expandedCode = if (isExpanded) null else tier.code },
                modifier = Modifier.fillMaxWidth(),
                colors = ClickableSurfaceDefaults.colors(
                    containerColor = NuvioTheme.colors.BackgroundCard,
                    focusedContainerColor = NuvioTheme.colors.FocusBackground,
                ),
                shape = ClickableSurfaceDefaults.shape(RoundedCornerShape(NuvioTheme.radii.md)),
                scale = ClickableSurfaceDefaults.scale(focusedScale = 1.01f),
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = tier.title,
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = NuvioTheme.colors.TextPrimary,
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = tier.tagline,
                                style = MaterialTheme.typography.bodySmall,
                                color = NuvioTheme.colors.TextSecondary,
                            )
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text(
                                text = if (isCurrent) "${tier.price} · Current" else tier.price,
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = if (isCurrent) NuvioTheme.colors.Primary else NuvioTheme.colors.TextSecondary,
                            )
                            Icon(
                                imageVector = if (isExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                contentDescription = null,
                                tint = NuvioTheme.colors.TextSecondary,
                            )
                        }
                    }

                    AnimatedVisibility(visible = isExpanded) {
                        Column(modifier = Modifier.padding(top = 12.dp)) {
                            HorizontalDivider(color = NuvioTheme.colors.Border)
                            Spacer(modifier = Modifier.height(10.dp))
                            tier.features.forEach { feature ->
                                Row(
                                    modifier = Modifier.padding(vertical = 3.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.CheckCircle,
                                        contentDescription = null,
                                        tint = NuvioTheme.colors.Primary,
                                        modifier = Modifier.size(16.dp),
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = feature,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = NuvioTheme.colors.TextPrimary,
                                    )
                                }
                            }
                        }
                    }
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
