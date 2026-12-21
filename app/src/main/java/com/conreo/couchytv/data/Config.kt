package com.conreo.couchytv.data

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.conreo.couchytv.R
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import androidx.compose.runtime.Immutable

@Serializable
data class CategoryCfg(
    val id: String,
    val name: String,
)

@Immutable
@Serializable
data class LauncherConfig(
    val categories: List<CategoryCfg> = listOf(
        CategoryCfg("streaming", "Streaming"),
        CategoryCfg("games", "Games"),
        CategoryCfg("music", "Music"),
        CategoryCfg("apps", "Apps"),
    ),
    /** package -> section ids the user assigned (an app may be in several) */
    val sections: Map<String, Set<String>> = emptyMap(),
    /** category id -> explicit package order */
    val order: Map<String, List<String>> = emptyMap(),
    val hidden: Set<String> = emptySet(),
    /** Apps shown in the dock (in this order); everything else lives behind "More". */
    val pinned: List<String> = emptyList(),
    val soundOn: Boolean = true,
    /** 0..100 */
    val soundVolume: Int = 60,
    /** 0 = fade, 1 = float, 2 = slide in */
    val wakeAnim: Int = 0,
    /** Minutes of no input before the idle screen; 0 = off */
    val idleMinutes: Int = 5,
    /** id of a depth wallpaper from assets/wallpapers/index.json; empty = off */
    val depthWall: String = "",
    /** 0 = auto (measured), 1 = light, 2 = balanced, 3 = enhanced */
    val perfMode: Int = 0,
    /** 0 = soft, 1 = normal, 2 = strong */
    val glassStrength: Int = 1,
    val parallax: Boolean = true,
    /** Big clock behind the subject on the home screen (needs a depth wallpaper). */
    val depthClock: Boolean = true,
    /** Clock look: 0 classic, 1 stretch (Apple-inspired), 2 tall, 3 duo (original) */
    val clockStyle: Int = 1,
    /** 0..3 = S, M, L, XL */
    val clockSize: Int = 1,
    /** 0 = style default, 1 light, 2 regular, 3 heavy */
    val clockWeight: Int = 0,
    /** 0..2 = normal, tall, extra tall (stretch / tall styles) */
    val clockStretch: Int = 1,
    /** 0 white, 1 wallpaper colour, 2 gold, 3 ice */
    val clockColor: Int = 0,
    val clockGlass: Boolean = true,
    /** 0 = style default, 1 = stacked (hours over minutes), 2 = one line */
    val clockLayout: Int = 0,
    /** 0 = follow the TV, 1 = 12 hour, 2 = 24 hour */
    val clockHours: Int = 0,
    val clockDate: Boolean = true,
    /** 0 = automatic (behind the subject), 1 high, 2 middle, 3 low */
    val clockPos: Int = 0,
    /** packages seen on the last scan — new installs are auto-added to the first section */
    val knownApps: Set<String> = emptySet(),
    val wallpaper: Int = 1, // Aurora
    val useCustomWallpaper: Boolean = false,
    /** video wallpaper: persisted content-URI of a local video, looped muted */
    val videoUri: String = "",
    val useVideoWallpaper: Boolean = false,
    /** built-in aerials source */
    val useBuiltinAerials: Boolean = false,
    /** which built-in collection (index into BuiltinAerials.SOURCES; 0 = all) */
    val builtinSource: Int = 0,
    /** video wallpaper playback speed: index into VIDEO_SPEEDS */
    val videoSpeed: Int = 3, // 1x
    val accent: Int = 0,
    /** Derive the active accent from the selected depth wallpaper when available. */
    val dynamicTheme: Boolean = false,
    /** Named home-screen snapshots, stored as serialised config documents. */
    val profiles: Map<String, String> = emptyMap(),
    val activeProfile: String = "Default",
    /** Recent launch history (newest first), capped by the launcher. */
    val recentApps: List<String> = emptyList(),
    /** Rotate through built-in wallpapers while the launcher is idle. */
    val wallpaperPlaylist: Boolean = false,
    val wallpaperPlaylistMinutes: Int = 30,
    /** Media-key shortcuts for the remote control. */
    val remoteShortcuts: Boolean = true,
    /** Optional city-based weather; empty city disables the ambient chip. */
    val weatherCity: String = "",
    val weatherEnabled: Boolean = false,
    val h24: Boolean = true,
    val showHidden: Boolean = false,
    val setupDone: Boolean = false,
    // ----- status bar -----
    val showStatusBar: Boolean = true,
    /** package of the app the VPN icon opens; empty = system VPN settings */
    val vpnApp: String = "",
    val showVpnButton: Boolean = true,
    /** wrap the status-bar icons in the same glass panel as dock mode */
    val statusBarGlass: Boolean = true,
    /** index into DATE_FORMATS; 0 = no date shown */
    val dateFormat: Int = 0,
    // ----- display options -----
    /** wallpaper dimming: 0 = top & bottom, 1 = top, 2 = bottom, 3 = full, 4 = off */
    val scrimMode: Int = 1, // Top
    val showCategoryNames: Boolean = true,
    val showAppLabels: Boolean = true,
    /** spacing step 0..4 (see GAP_SIZES) */
    val spacing: Int = 1, // Small
    /** icon size step 0..4 (see ICON_SIZES) */
    val iconScale: Int = 1, // Small
    /** icon/panel corner roundness step 0..4 (see CORNER_RADII) */
    val cornerRadius: Int = 3, // Large
    /** UI scale: 0 = Auto (compact high-DPI TVs), 1..5 = fixed (see UI_SCALES) */
    val uiScale: Int = 0, // Auto
    /** language code (e.g. "fr", "de"); empty = system default */
    val language: String = "",
    /** 0 = carousel (fixed selection), 1 = grid, 2 = dock */
    val layout: Int = 2, // Dock
)

const val LAYOUT_CAROUSEL = 0
const val LAYOUT_GRID = 1
const val LAYOUT_DOCK = 2

/** Status bar date formats (SimpleDateFormat patterns); index 0 = off. */
val DATE_FORMATS = listOf("", "EEE d", "EEE d MMM", "d MMM yyyy", "dd/MM", "MM/dd", "yyyy-MM-dd")

/** Sorted by user base — the display name is localized in the UI via string resource. */
val LANGUAGES = listOf(
    "",     // system default
    "zh", "es", "ja", "de", "fr",   // tier 1
    "pt", "ru", "ko", "ar", "it",   // tier 2
    "tr", "pl", "nl", "hi", "th", "in", "vi", // tier 3
)

private val Context.dataStore by preferencesDataStore(name = "launcher")
private val KEY_CONFIG = stringPreferencesKey("config")
private val json = Json { ignoreUnknownKeys = true }

class ConfigStore(private val context: Context) {

    val flow: Flow<LauncherConfig> = context.dataStore.data.map { prefs ->
        prefs[KEY_CONFIG]?.let {
            runCatching { json.decodeFromString<LauncherConfig>(it) }.getOrNull()
        } ?: LauncherConfig(categories = defaultCategories(context))
    }

    private fun defaultCategories(ctx: Context) = listOf(
        CategoryCfg("streaming", ctx.getString(R.string.cat_streaming)),
        CategoryCfg("games", ctx.getString(R.string.cat_games)),
        CategoryCfg("music", ctx.getString(R.string.cat_music)),
        CategoryCfg("apps", ctx.getString(R.string.cat_apps)),
    )

    suspend fun update(transform: (LauncherConfig) -> LauncherConfig) {
        context.dataStore.edit { prefs ->
            val current = prefs[KEY_CONFIG]?.let {
                runCatching { json.decodeFromString<LauncherConfig>(it) }.getOrNull()
            } ?: LauncherConfig()
            prefs[KEY_CONFIG] = json.encodeToString(transform(current))
        }
    }
}
