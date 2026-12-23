package tcuongdz.neko.record.data

import kotlinx.serialization.Serializable

/** Look of the app. A theme change needs an app restart. */
@Serializable
enum class AppTheme {
    /** Material 3, Pixel look with dynamic color. */
    MATERIAL,

    /** Cute look: cream paper, pastel cards, round font. */
    CUTE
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
    SHIZUKU,
    DEVICE_OWNER,
    NONE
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
    /** Vertical video (9:16). */
    PORTRAIT,

    /** Horizontal video (16:9). */
    LANDSCAPE
}

@Serializable
data class QualitySettings(
    val orientation: Orientation = Orientation.PORTRAIT,
    val videoWidth: Int = 1080,
    val videoHeight: Int = 1920,
    val fps: Int = 30,
    val bitrateKbps: Int = 2500,
    val keyframeSeconds: Int = 2,
    val audioSource: AudioSource = AudioSource.INTERNAL,
    val adaptiveBitrate: Boolean = true,
    val minBitrateKbps: Int = 600,
    val maxBitrateKbps: Int = 6000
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
    val streamQuality: QualitySettings = QualitySettings(
        videoWidth = 1280,
        videoHeight = 720
    ),

    // ---- YouTube ----
    val ytClientId: String = "",
    val ytClientSecret: String = "",
    val ytRefreshToken: String = "",
    val ytTitle: String = "TikTok live",
    val ytDescription: String = "",
    val ytStreamName: String = "nekorecord",
    val ytPrivacy: String = "unlisted",
    val ytResolution: String = "720p",
    val ytAutoStart: Boolean = true,
    val ytAutoStop: Boolean = true,
    val ytFrameRate: String = "30fps",

    // ---- end detection ----
    val endMode: EndDetectMode = EndDetectMode.OFFLINE_POLL,
    val endChecks: Int = 5,
    val endMarkers: String = "live has ended\nđã kết thúc\nstream ended",
    val endCheckIntervalSeconds: Int = 5,

    // ---- after the end ----
    val rebootAfterEnd: Boolean = false,
    val rebootMethod: RebootMethod = RebootMethod.NONE,
    val rebootDelaySeconds: Int = 10,

    // ---- floating ball ----
    val floatingBallEnabled: Boolean = false,

    // ---- app update ----
    val updateCheckIntervalDays: Int = 3,
    val lastUpdateCheckMillis: Long = 0L,

    // ---- tutorial ----
    val tutorialSeen: Boolean = false,

    // ---- look ----
    val appTheme: AppTheme = AppTheme.MATERIAL,
    val displayMode: DisplayMode = DisplayMode.SYSTEM,
    val cuteColorTheme: CuteColorTheme = CuteColorTheme.CREAM,
    val cutePattern: CutePattern = CutePattern.DOTS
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