package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.core.WasmdroidProtocol
import com.example.model.SnapshotLook
import com.example.model.SnapshotResolution
import com.example.model.VirtualNote
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

private val Context.wasmdroidDataStore: DataStore<Preferences> by preferencesDataStore(name = "wasmdroid_prefs")

@Serializable
data class PersistedNote(
    val id: String,
    val title: String,
    val body: String,
    val updatedAtLabel: String
)

data class WasmdroidPersistedState(
    val resolution: SnapshotResolution = SnapshotResolution.RES_1080,
    val look: SnapshotLook = SnapshotLook.DARK_4,
    val serverBaseUrl: String = WasmdroidProtocol.DEFAULT_BASE_URL,
    val wispEnabled: Boolean = true,
    val snapshotCached: Boolean = false,
    val best2048Score: Int = 0,
    val notes: List<VirtualNote> = defaultNotes(),
    val safTreeUris: Set<String> = emptySet(),
    val selectedWorkUserId: Int = -1
)

private fun defaultNotes(): List<VirtualNote> = listOf(
    VirtualNote(
        id = "note-1",
        title = "LineageOS 24 on unkernel",
        body = "arm64 guest running on WASM JIT with virglrenderer WebGL2 acceleration. Snapshot cached at 618 MB.",
        updatedAtLabel = "Sun, Dec 6"
    ),
    VirtualNote(
        id = "note-2",
        title = "Shizuku Work Profile Tips",
        body = "Use Work Space -> Repair GMS & Keyboards to enable Play Services, WebView, and IMEs inside User 10 on FlymeOS.",
        updatedAtLabel = "Today"
    )
)

class WasmdroidPreferences(private val context: Context) {
    private val json = Json { ignoreUnknownKeys = true }

    private object Keys {
        val RESOLUTION = stringPreferencesKey("resolution")
        val LOOK = stringPreferencesKey("look")
        val SERVER_URL = stringPreferencesKey("server_url")
        val WISP_ENABLED = booleanPreferencesKey("wisp_enabled")
        val SNAPSHOT_CACHED = booleanPreferencesKey("snapshot_cached")
        val BEST_2048 = intPreferencesKey("best_2048")
        val NOTES_JSON = stringPreferencesKey("notes_json")
        val SAF_TREE_URIS = stringSetPreferencesKey("saf_tree_uris")
        val SELECTED_WORK_USER_ID = intPreferencesKey("selected_work_user_id")
    }

    val stateFlow: Flow<WasmdroidPersistedState> = context.wasmdroidDataStore.data.map { prefs ->
        val res = SnapshotResolution.entries.firstOrNull { it.label == prefs[Keys.RESOLUTION] }
            ?: SnapshotResolution.RES_1080
        val look = SnapshotLook.entries.firstOrNull { it.key == prefs[Keys.LOOK] }
            ?: SnapshotLook.DARK_4
        val notesRaw = prefs[Keys.NOTES_JSON]
        val parsedNotes = if (notesRaw.isNullOrBlank()) {
            defaultNotes()
        } else {
            runCatching {
                json.decodeFromString<List<PersistedNote>>(notesRaw)
                    .map { VirtualNote(it.id, it.title, it.body, it.updatedAtLabel) }
            }.getOrElse { defaultNotes() }
        }
        WasmdroidPersistedState(
            resolution = res,
            look = look,
            serverBaseUrl = prefs[Keys.SERVER_URL] ?: WasmdroidProtocol.DEFAULT_BASE_URL,
            wispEnabled = prefs[Keys.WISP_ENABLED] ?: true,
            snapshotCached = prefs[Keys.SNAPSHOT_CACHED] ?: false,
            best2048Score = prefs[Keys.BEST_2048] ?: 0,
            notes = parsedNotes,
            safTreeUris = prefs[Keys.SAF_TREE_URIS] ?: emptySet(),
            selectedWorkUserId = prefs[Keys.SELECTED_WORK_USER_ID] ?: -1
        )
    }

    suspend fun setSnapshotProfile(resolution: SnapshotResolution, look: SnapshotLook) {
        context.wasmdroidDataStore.edit { prefs ->
            prefs[Keys.RESOLUTION] = resolution.label
            prefs[Keys.LOOK] = look.key
        }
    }

    suspend fun setServerBaseUrl(url: String) {
        context.wasmdroidDataStore.edit { prefs ->
            prefs[Keys.SERVER_URL] = url.trim().ifEmpty { WasmdroidProtocol.DEFAULT_BASE_URL }
        }
    }

    suspend fun setWispEnabled(enabled: Boolean) {
        context.wasmdroidDataStore.edit { prefs ->
            prefs[Keys.WISP_ENABLED] = enabled
        }
    }

    suspend fun setSnapshotCached(cached: Boolean) {
        context.wasmdroidDataStore.edit { prefs ->
            prefs[Keys.SNAPSHOT_CACHED] = cached
        }
    }

    suspend fun setBest2048Score(score: Int) {
        context.wasmdroidDataStore.edit { prefs ->
            val current = prefs[Keys.BEST_2048] ?: 0
            if (score > current) prefs[Keys.BEST_2048] = score
        }
    }

    suspend fun saveNotes(notes: List<VirtualNote>) {
        val serialized = json.encodeToString(
            notes.map { PersistedNote(it.id, it.title, it.body, it.updatedAtLabel) }
        )
        context.wasmdroidDataStore.edit { prefs ->
            prefs[Keys.NOTES_JSON] = serialized
        }
    }

    suspend fun addSafTreeUri(uriString: String) {
        context.wasmdroidDataStore.edit { prefs ->
            val current = prefs[Keys.SAF_TREE_URIS] ?: emptySet()
            prefs[Keys.SAF_TREE_URIS] = current + uriString
        }
    }

    suspend fun removeSafTreeUri(uriString: String) {
        context.wasmdroidDataStore.edit { prefs ->
            val current = prefs[Keys.SAF_TREE_URIS] ?: emptySet()
            prefs[Keys.SAF_TREE_URIS] = current - uriString
        }
    }

    suspend fun setSelectedWorkUserId(userId: Int) {
        context.wasmdroidDataStore.edit { prefs ->
            prefs[Keys.SELECTED_WORK_USER_ID] = userId
        }
    }
}
