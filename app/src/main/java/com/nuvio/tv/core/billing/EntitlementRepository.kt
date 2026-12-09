package com.nuvio.tv.core.billing

import android.util.Log
import io.github.jan.supabase.postgrest.Postgrest
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

private const val TAG = "EntitlementRepository"

@Serializable
data class UserEntitlement(
    @SerialName("plan_code") val planCode: String = "free",
    @SerialName("status") val status: String = "inactive",
    @SerialName("max_profiles") val maxProfiles: Int = 1,
    @SerialName("allow_custom_addons") val allowCustomAddons: Boolean = false,
    @SerialName("allow_custom_plugins") val allowCustomPlugins: Boolean = false,
    @SerialName("current_period_end") val currentPeriodEnd: String? = null,
    @SerialName("is_active") val isActive: Boolean = false,
) {
    val isAdmin: Boolean
        get() = isActive && planCode.equals("admin", ignoreCase = true)

    val displayPlanName: String
        get() = when (planCode.lowercase()) {
            "base_29" -> "Base Plan (₹29/mo)"
            "plus_39" -> "Plus Plan (₹39/mo)"
            "family_59" -> "Family Plan (₹59/mo)"
            "admin" -> "Admin"
            else -> if (isActive) planCode else "Free"
        }
}

object EntitlementRepository {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val _entitlement = MutableStateFlow(UserEntitlement())
    val entitlement: StateFlow<UserEntitlement> = _entitlement.asStateFlow()

    fun refreshAsync(postgrest: Postgrest) {
        scope.launch {
            refresh(postgrest)
        }
    }

    suspend fun refresh(postgrest: Postgrest) {
        runCatching {
            val rows = postgrest.rpc("get_my_entitlement").decodeList<UserEntitlement>()
            _entitlement.value = rows.firstOrNull() ?: UserEntitlement()
        }.onFailure { error ->
            Log.w(TAG, "Failed to refresh entitlement: ${error.message}")
        }
    }

    fun clear() {
        _entitlement.value = UserEntitlement()
    }
}
