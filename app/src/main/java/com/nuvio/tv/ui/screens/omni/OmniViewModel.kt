package com.nuvio.tv.ui.screens.omni

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.jan.supabase.postgrest.Postgrest
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class OmniUiState(
    val isSupported: Boolean = false,
    val providers: List<OmniProviderInfo> = emptyList(),
    val providerLabels: Map<String, String> = emptyMap(),
    val providerTags: Map<String, String?> = emptyMap(),
    val selectedProvider: OmniProviderInfo? = null,
    val homeRows: List<OmniCatalogRow> = emptyList(),
    val searchResults: List<OmniMediaItem> = emptyList(),
    val activeQuery: String = "",
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
    val activeItem: OmniMediaItem? = null,
    val activeDetail: OmniMediaDetail? = null,
    val loadingDetail: Boolean = false,
    val streamLinks: List<OmniStreamLink> = emptyList(),
    val loadingLinks: Boolean = false,
    val detailError: String? = null,
)

@HiltViewModel
class OmniViewModel @Inject constructor(
    private val omniBridge: OmniBridge,
    private val postgrest: Postgrest,
) : ViewModel() {
    private val _uiState = MutableStateFlow(OmniUiState(isSupported = omniBridge.isSupported))
    val uiState: StateFlow<OmniUiState> = _uiState.asStateFlow()

    init {
        refreshProviders()
    }

    fun refreshProviders() {
        if (!omniBridge.isSupported) return
        viewModelScope.launch {
            OmniSourceOverridesRepository.refresh(postgrest)
            val raw = omniBridge.listProviders()
            val resolved = OmniSourceOverridesRepository.resolveProviders(raw)
            val loaded = resolved.map { it.provider }
            val labels = resolved.associate { it.provider.scraperId to it.displayLabel }
            val tags = resolved.associate { it.provider.scraperId to it.tags }
            val selected = _uiState.value.selectedProvider?.let { cur ->
                loaded.firstOrNull { it.scraperId == cur.scraperId }
            } ?: loaded.firstOrNull()
            _uiState.update {
                it.copy(
                    providers = loaded,
                    providerLabels = labels,
                    providerTags = tags,
                    selectedProvider = selected,
                )
            }
            if (_uiState.value.activeQuery.isNotBlank()) {
                search(_uiState.value.activeQuery)
            } else {
                loadHome(selected)
            }
        }
    }

    fun selectProvider(provider: OmniProviderInfo) {
        _uiState.update { it.copy(selectedProvider = provider) }
        if (_uiState.value.activeQuery.isNotBlank()) {
            search(_uiState.value.activeQuery)
        } else {
            loadHome(provider)
        }
    }

    private fun loadHome(provider: OmniProviderInfo?) {
        if (provider == null) return
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            omniBridge.loadHome(provider.scraperId)
                .onSuccess { rows ->
                    _uiState.update { it.copy(isLoading = false, homeRows = rows) }
                }
                .onFailure { err ->
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            homeRows = emptyList(),
                            errorMessage = err.message ?: "Failed to load ${provider.name}",
                        )
                    }
                }
        }
    }

    fun search(query: String) {
        val clean = query.trim()
        val provider = _uiState.value.selectedProvider
        _uiState.update { it.copy(activeQuery = clean) }
        if (clean.isBlank()) {
            _uiState.update { it.copy(searchResults = emptyList()) }
            loadHome(provider)
            return
        }
        if (provider == null) return
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            omniBridge.search(provider.scraperId, clean)
                .onSuccess { items ->
                    _uiState.update { it.copy(isLoading = false, searchResults = items) }
                }
                .onFailure { err ->
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            searchResults = emptyList(),
                            errorMessage = err.message ?: "Search failed",
                        )
                    }
                }
        }
    }

    fun openItem(item: OmniMediaItem) {
        _uiState.update {
            it.copy(
                activeItem = item,
                activeDetail = null,
                streamLinks = emptyList(),
                detailError = null,
                loadingDetail = true,
            )
        }
        viewModelScope.launch {
            omniBridge.loadDetail(item.scraperId, item.url)
                .onSuccess { detail ->
                    _uiState.update { it.copy(activeDetail = detail, loadingDetail = false) }
                    val direct = detail.directDataUrl
                    if (detail.episodes.isEmpty() && !direct.isNullOrBlank()) {
                        loadEpisodeLinks(item.scraperId, direct)
                    }
                }
                .onFailure { err ->
                    _uiState.update {
                        it.copy(
                            loadingDetail = false,
                            detailError = err.message ?: "Failed to load details",
                        )
                    }
                }
        }
    }

    fun loadEpisodeLinks(scraperId: String, dataUrl: String) {
        _uiState.update { it.copy(loadingLinks = true, detailError = null) }
        viewModelScope.launch {
            omniBridge.loadLinks(scraperId, dataUrl)
                .onSuccess { links ->
                    _uiState.update { it.copy(loadingLinks = false, streamLinks = links) }
                }
                .onFailure { err ->
                    _uiState.update {
                        it.copy(
                            loadingLinks = false,
                            detailError = err.message ?: "Failed to extract streams",
                        )
                    }
                }
        }
    }

    fun dismissDetail() {
        _uiState.update {
            it.copy(
                activeItem = null,
                activeDetail = null,
                streamLinks = emptyList(),
                detailError = null,
                loadingDetail = false,
                loadingLinks = false,
            )
        }
    }
}
