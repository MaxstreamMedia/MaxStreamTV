package com.nuvio.tv.core.plugin

import com.nuvio.tv.ui.screens.omni.OmniBridge
import com.nuvio.tv.ui.screens.omni.OmniCatalogRow
import com.nuvio.tv.ui.screens.omni.OmniMediaDetail
import com.nuvio.tv.ui.screens.omni.OmniMediaItem
import com.nuvio.tv.ui.screens.omni.OmniProviderInfo
import com.nuvio.tv.ui.screens.omni.OmniStreamLink
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class OmniBridgeImpl @Inject constructor() : OmniBridge {
    override val isSupported: Boolean = false
    override suspend fun listProviders(): List<OmniProviderInfo> = emptyList()
    override suspend fun loadHome(scraperId: String): Result<List<OmniCatalogRow>> =
        Result.failure(UnsupportedOperationException("Cloudstream Omni requires the full build"))
    override suspend fun search(scraperId: String, query: String): Result<List<OmniMediaItem>> =
        Result.failure(UnsupportedOperationException("Cloudstream Omni requires the full build"))
    override suspend fun loadDetail(scraperId: String, url: String): Result<OmniMediaDetail> =
        Result.failure(UnsupportedOperationException("Cloudstream Omni requires the full build"))
    override suspend fun loadLinks(scraperId: String, dataUrl: String): Result<List<OmniStreamLink>> =
        Result.failure(UnsupportedOperationException("Cloudstream Omni requires the full build"))
}

@Module
@InstallIn(SingletonComponent::class)
abstract class OmniBridgeModule {
    @Binds
    @Singleton
    abstract fun bindOmniBridge(impl: OmniBridgeImpl): OmniBridge
}
