package com.crowdin.platform

import com.crowdin.platform.data.DataManager
import com.crowdin.platform.data.LanguageDataCallback
import com.crowdin.platform.data.local.MemoryLocalRepository
import com.crowdin.platform.data.model.ManifestData
import com.crowdin.platform.data.model.SyncData
import com.crowdin.platform.data.remote.StringDataRemoteRepository
import com.crowdin.platform.data.remote.api.CrowdinDistributionApi
import okhttp3.ResponseBody
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.mockito.ArgumentMatchers
import org.mockito.Mockito.doAnswer
import org.mockito.Mockito.mock
import org.mockito.Mockito.never
import org.mockito.Mockito.timeout
import org.mockito.Mockito.verify
import org.mockito.Mockito.`when`
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response
import java.util.Locale

/**
 * With `persist(false)` translations live in memory only, but the sync state is kept in
 * preferences. After a restart the download must not be skipped as up to date.
 */
class NonPersistedSyncTest {
    private lateinit var preferences: InMemoryPreferences
    private lateinit var distributionApi: CrowdinDistributionApi
    private lateinit var callback: LanguageDataCallback
    private lateinit var defaultLocale: Locale

    @Before
    fun setUp() {
        defaultLocale = Locale.getDefault()
        Locale.setDefault(Locale("de", "DE"))
        preferences = InMemoryPreferences()
        distributionApi = mock(CrowdinDistributionApi::class.java)
        callback = mock(LanguageDataCallback::class.java)
        givenManifestResponse()
        givenStringFileResponse()

        // A previous app session already downloaded this manifest version.
        preferences.saveData(DataManager.SYNC_DATA, SyncData(MANIFEST_TIMESTAMP, "de-DE"))
        preferences.setLastUpdate(System.currentTimeMillis())
    }

    @After
    fun tearDown() {
        Locale.setDefault(defaultLocale)
    }

    @Test
    fun whenSyncStateIsKept_shouldSkipDownload() {
        givenRepository().fetchData(languageDataCallback = callback)

        verify(callback, timeout(TIMEOUT_MS)).onFailure(any())
        verify(distributionApi, never()).getResourceFile(any(), any(), any(), ArgumentMatchers.anyLong())
    }

    @Test
    fun whenSyncStateIsReset_shouldDownloadAgain() {
        givenDataManager().resetSyncState()

        givenRepository().fetchData(languageDataCallback = callback)

        verify(callback, timeout(TIMEOUT_MS)).onDataLoaded(any())
        verify(distributionApi).getResourceFile(any(), any(), any(), ArgumentMatchers.anyLong())
    }

    @Test
    fun whenSyncStateIsReset_shouldClearLastUpdate() {
        givenDataManager().resetSyncState()

        assertEquals(0L, preferences.getLastUpdate())
    }

    private fun givenRepository() = StringDataRemoteRepository(preferences, distributionApi, "hash", givenFailureTracker())

    private fun givenDataManager() =
        DataManager(
            givenRepository(),
            MemoryLocalRepository(),
            preferences,
            mock(LocalDataChangeObserver::class.java),
        )

    private fun givenManifestResponse() {
        val manifest =
            ManifestData(
                files = listOf("strings.xml"),
                timestamp = MANIFEST_TIMESTAMP,
                languages = listOf("de"),
                languageMapping = emptyMap(),
                content = mapOf("de" to listOf("/content/de/strings.xml")),
                mapping = emptyList(),
            )

        @Suppress("UNCHECKED_CAST")
        val call = mock(Call::class.java) as Call<ManifestData>
        `when`(distributionApi.getResourceManifest(any())).thenReturn(call)
        doAnswer {
            @Suppress("UNCHECKED_CAST")
            (it.getArgument(0, Callback::class.java) as Callback<ManifestData>).onResponse(call, Response.success(manifest))
        }.`when`(call).enqueue(any())
    }

    private fun givenStringFileResponse() {
        @Suppress("UNCHECKED_CAST")
        val call = mock(Call::class.java) as Call<ResponseBody>
        `when`(distributionApi.getResourceFile(any(), any(), any(), ArgumentMatchers.anyLong())).thenReturn(call)
        `when`(call.execute()).thenReturn(Response.success(StubResponseBody()))
    }

    private companion object {
        const val MANIFEST_TIMESTAMP = 123124154L
        const val TIMEOUT_MS = 2000L
    }
}
