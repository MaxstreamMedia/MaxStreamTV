package com.nuvio.tv.ui.screens.omni

import android.util.Log
import io.github.jan.supabase.postgrest.Postgrest
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

private const val TAG = "OmniSourceOverrides"

@Serializable
data class OmniSourceOverride(
    @SerialName("source_key") val sourceKey: String = "",
    @SerialName("repo_url") val repoUrl: String? = null,
    @SerialName("display_alias") val displayAlias: String? = null,
    @SerialName("tags") val tags: String? = null,
    @SerialName("icon_url") val iconUrl: String? = null,
    @SerialName("enabled") val enabled: Boolean = true,
)

object OmniSourceOverridesRepository {
    private const val GLOBAL_MODE_KEY = "__global_display_mode__"
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val _overrides = MutableStateFlow<List<OmniSourceOverride>>(emptyList())
    val overrides: StateFlow<List<OmniSourceOverride>> = _overrides.asStateFlow()

    @Volatile
    private var loadedOnce = false

    fun refreshAsync(postgrest: Postgrest) {
        scope.launch {
            refresh(postgrest)
        }
    }

    suspend fun refresh(postgrest: Postgrest, force: Boolean = false): List<OmniSourceOverride> =
        withContext(Dispatchers.IO) {
            if (loadedOnce && !force) return@withContext _overrides.value
            runCatching {
                val rows = postgrest["omni_source_overrides"]
                    .select()
                    .decodeList<OmniSourceOverride>()
                _overrides.value = rows
                loadedOnce = true
            }.onFailure { error ->
                Log.w(TAG, "Failed to refresh omni overrides: ${error.message}")
            }
            _overrides.value
        }

    fun isIconGridMode(list: List<OmniSourceOverride> = _overrides.value): Boolean =
        list.firstOrNull { it.sourceKey == GLOBAL_MODE_KEY }
            ?.displayAlias
            ?.equals("icon_grid", ignoreCase = true) == true

    fun findOverride(
        scraperId: String,
        name: String,
        list: List<OmniSourceOverride> = _overrides.value,
    ): OmniSourceOverride? {
        val rules = list.filter { it.sourceKey != GLOBAL_MODE_KEY }
        val shortId = scraperId.substringAfterLast(':')
        return rules.firstOrNull {
            it.sourceKey.equals(scraperId, ignoreCase = true) ||
                it.sourceKey.equals(shortId, ignoreCase = true) ||
                it.sourceKey.equals(name, ignoreCase = true)
        }
    }

    fun isAllowed(
        scraperId: String,
        name: String,
        repoUrl: String? = null,
        list: List<OmniSourceOverride> = _overrides.value,
    ): Boolean {
        val rules = list.filter { it.sourceKey != GLOBAL_MODE_KEY }
        if (rules.isEmpty()) return true
        val matched = findOverride(scraperId, name, rules)
        if (matched != null) return matched.enabled
        val cleanRepo = repoUrl?.trim().orEmpty()
        if (cleanRepo.isNotBlank()) {
            val repoManaged = rules.any { !it.repoUrl.isNullOrBlank() && it.repoUrl.trim().equals(cleanRepo, ignoreCase = true) }
            if (repoManaged) return false
        }
        return true
    }

    fun filterProviders(
        providers: List<OmniProviderInfo>,
        repoUrlResolver: (OmniProviderInfo) -> String? = { null },
        list: List<OmniSourceOverride> = _overrides.value,
    ): List<OmniProviderInfo> =
        providers.filter { provider ->
            isAllowed(
                scraperId = provider.scraperId,
                name = provider.name,
                repoUrl = repoUrlResolver(provider),
                list = list,
            )
        }
}
