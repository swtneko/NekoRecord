package tcuongdz.neko.record.data

import kotlin.math.roundToInt
import kotlinx.serialization.Serializable
import tcuongdz.neko.record.ui.archive.ArchiveTheme

/** Look of the app. A theme change needs an app restart. */
@Serializable
enum class AppTheme {
    /** Material 3, Pixel look with dynamic color. */
    MATERIAL,

    /** Liquid glass: translucent surfaces, soft gradients and iPhone-like spacing. */
    LIQUID_GLASS,

    /** Anime game look: dark arcade surfaces with neon pink and violet accents. */
    ANIME,

    /** Cute look: cream paper, pastel cards, round font. */
    CUTE,

    /** Bento: warm paper page, pastel tiles, pill tabs on top. */
    BENTO,

    /**
     * A whole look from the Neko Archive website: its colors, background art,
     * top bar, tab bar, corners and type. The exact one is [Settings.archiveTheme].
     */
    ARCHIVE
}

/** Light or dark look. */
@Serializable
enum class DisplayMode {
    /** Follow the phone setting. */
    SYSTEM,

    /** Always light. */
    LIGHT,

    /** Always dark. */
    DARK
}

/** Color palettes for the Cute theme (copied from NekoAutolive web UI). */
@Serializable
enum class CuteColorTheme(val label: String, val swatchHex: Long) {
    CREAM("Kem Sữa", 0xFFFFE9C7),
    PEACH("Hồng Đào", 0xFFFFC4BD),
    MATCHA("Xanh Matcha", 0xFFBFE0A6),
    TARO("Tím Khoai", 0xFFD5C7F6),
    BUTTER("Vàng Bơ", 0xFFFFE08A),
    SODA("Kem Soda", 0xFFB7E1F3),
    COCOA("Cacao Đêm", 0xFF5A463C)
}

/** Background patterns for the Cute theme (copied from NekoAutolive web UI). */
@Serializable
enum class CutePattern(val label: String) {
    DOTS("Chấm bi"),
    GRID("Ô vuông"),
    NONE("Trơn")
}

/** What the app sends the picture to. */
@Serializable
enum class StreamMode {
    /** Save an MP4 file on the phone (screen recording). */
    SCREEN_RECORD,

    /** Push to your own RTMP server. */
    CUSTOM_RTMP,

    /** Push to a YouTube live broadcast made by the app. */
    YOUTUBE
}

/** How the app knows the TikTok live has ended. */
@Serializable
enum class EndDetectMode {
    /** Ask TikTok again and again. */
    OFFLINE_POLL,

    /** Read the screen with text recognition. */
    SCREEN_TEXT
}

/** How the app restarts the phone. */
@Serializable
enum class RebootMethod {
    ROOT,
    ADB,
    DEVICE_OWNER,
    NONE
}

/** Color used by the dim overlay. */
@Serializable
enum class DimColor(val label: String, val color: Long) {
    BLACK("Đen", 0xFF000000),
    DARK_BLUE("Xanh đậm", 0xFF0A1020),
    DARK_GRAY("Xám đậm", 0xFF121212),
    DARK_GREEN("Xanh lá đậm", 0xFF0B1A0F),
    DARK_PURPLE("Tím đậm", 0xFF120A1A)
}

@Serializable
enum class AudioSource {
    NONE,
    MIC,
    INTERNAL,
    SYSTEM_AND_MIC
}

/** Picture orientation of the recording and the stream. */
@Serializable
enum class Orientation {
    /** Vertical video. The frame takes the phone screen ratio. */
    PORTRAIT,

    /** Horizontal video. The frame takes the phone screen ratio. */
    LANDSCAPE
}

@Serializable
data class QualitySettings(
    val orientation: Orientation = Orientation.PORTRAIT,
    val videoWidth: Int = 1080,
    val videoHeight: Int = 1920,
    val fps: Int = 30,
    val bitrateKbps: Int = 10000,
    val keyframeSeconds: Int = 2,
    val audioSource: AudioSource = AudioSource.INTERNAL,
    val adaptiveBitrate: Boolean = true,
    val minBitrateKbps: Int = 2000,
    val maxBitrateKbps: Int = 10000
)

@Serializable
data class Settings(
    // ---- source ----
    val tiktokUser: String = "",
    val pollSeconds: Int = 30,
    val openInTikTokApp: Boolean = true,

    // ---- output ----
    val streamMode: StreamMode = StreamMode.SCREEN_RECORD,
    val saveRecording: Boolean = true,
    val recordingLocationUri: String = "",

    // custom RTMP
    val rtmpUrl: String = "",
    val rtmpKey: String = "",

    // quality settings (separate for recording and livestream)
    val recordQuality: QualitySettings = QualitySettings(),
    val streamQuality: QualitySettings = QualitySettings(),

    // ---- YouTube ----
    val ytClientId: String = "",
    val ytClientSecret: String = "",
    val ytRefreshToken: String = "",
    val ytTitle: String = "TikTok live",
    val ytDescription: String = "",
    val ytStreamName: String = "nekorecord",
    val ytPrivacy: String = "unlisted",
    val ytAutoStart: Boolean = true,
    val ytAutoStop: Boolean = true,

    // ---- end detection ----
    val endMode: EndDetectMode = EndDetectMode.OFFLINE_POLL,
    val endChecks: Int = 3,
    val endMarkers: String = "LIVE has ended\nPhiên LIVE đã kết thúc",
    val endCheckIntervalSeconds: Int = 1,

    // ---- after the end ----
    val rebootAfterEnd: Boolean = false,
    val rebootMethod: RebootMethod = RebootMethod.NONE,
    val rebootDelaySeconds: Int = 10,

    // ---- remote control from another phone ----
    val remoteEnabled: Boolean = false,
    val remotePort: Int = 8765,
    val remoteToken: String = "",

    // ---- floating ball ----
    val floatingBallEnabled: Boolean = false,
    /** Size of the floating ball and its menu, 50-180 percent. */
    val floatingBallSizePercent: Int = 100,

    // ---- keep the screen on while the monitor runs ----
    val keepScreenOn: Boolean = false,

    // ---- screen dim ----
    val dimWhenPreparingLive: Boolean = true,
    val dimWhileLive: Boolean = true,
    val dimLevelPercent: Int = 92,
    val dimColor: DimColor = DimColor.BLACK,

    // ---- classic ADB connect (after `adb tcpip` from a computer) ----
    val adbHost: String = "127.0.0.1",
    val adbPort: Int = 5555,

    // ---- app update ----
    val updateCheckIntervalDays: Int = 3,
    val lastUpdateCheckMillis: Long = 0L,

    // ---- tutorial ----
    val tutorialSeen: Boolean = false,

    // ---- look ----
    val appTheme: AppTheme = AppTheme.MATERIAL,
    val displayMode: DisplayMode = DisplayMode.SYSTEM,
    /** "system" or a language code such as "en", "ja", "vi". */
    val language: String = "system",
    val cuteColorTheme: CuteColorTheme = CuteColorTheme.CREAM,
    val cutePattern: CutePattern = CutePattern.DOTS,
    /** Which Neko Archive web theme is on, when [appTheme] is [AppTheme.ARCHIVE]. */
    val archiveTheme: ArchiveTheme = ArchiveTheme.NOTEBOOK
) {
    val markers: List<String>
        get() = endMarkers.split("\n").map { it.trim() }.filter { it.isNotEmpty() }

    /** The screen is always needed: for the MP4 file, for RTMP and for YouTube. */
    val needCapture: Boolean
        get() = true

    val rtmpEndpoint: String
        get() {
            val base = rtmpUrl.trim().trimEnd('/')
            val key = rtmpKey.trim()
            if (base.isEmpty()) return ""
            return if (key.isEmpty()) base else "$base/$key"
        }

    val activeQuality: QualitySettings
        get() = if (streamMode == StreamMode.SCREEN_RECORD) recordQuality else streamQuality
}

/**
 * Keep the quality level (the short side) from the phone screen ratio.
 *
 * [aspectRatio] is the long side divided by the short side, always >= 1. The
 * long side is rounded up to an even number and stays between 160 and 4096 px.
 */
fun QualitySettings.fittedTo(aspectRatio: Float): QualitySettings {
    if (!aspectRatio.isFinite() || aspectRatio < 1f) return this
    val shortSide = minOf(videoWidth, videoHeight).coerceIn(160, 2160)
    val longSide = (shortSide * aspectRatio).roundToInt()
        .let { if (it % 2 == 0) it else it + 1 }
        .coerceIn(160, 4096)
    val portrait = orientation == Orientation.PORTRAIT
    return copy(
        videoWidth = if (portrait) shortSide else longSide,
        videoHeight = if (portrait) longSide else shortSide
    )
}