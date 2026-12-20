package com.example.model

import com.squareup.moshi.JsonClass
import java.util.UUID

enum class CanvasPreset(
    val displayName: String,
    val category: String,
    val width: Int,
    val height: Int
) {
    APP_STORE_6_7("App Store 6.7\"", "Store Promo", 1290, 2796),
    PLAY_STORE_PORTRAIT("Play Store 9:16", "Store Promo", 1080, 1920),
    PLAY_FEATURE_GRAPHIC("Play Feature 1024×500", "Store Promo", 1024, 500),
    SOCIAL_PORTRAIT_4_5("Social 4:5", "Social", 1080, 1350),
    SOCIAL_SQUARE("Square 1:1", "Social", 1080, 1080),
    SOCIAL_WIDE_16_9("Widescreen 16:9", "Social", 1920, 1080),
    UHD_4K_PORTRAIT("4K Vertical", "4K UHD", 2160, 3840),
    UHD_4K_LANDSCAPE("4K Cinema", "4K UHD", 3840, 2160),
    CUSTOM("Custom Size", "Custom", 1440, 2560)
}

enum class BackgroundType(val label: String) {
    SOLID("Solid"),
    LINEAR_GRADIENT("Linear"),
    RADIAL_GRADIENT("Radial"),
    MESH_GRADIENT("Mesh"),
    BLURRED_SCREENSHOT("Blur Shot"),
    CUSTOM_IMAGE("Photo"),
    TRANSPARENT("Transparent")
}

enum class DeviceCategory(val label: String, val aspectRatio: Float) {
    SMARTPHONE("Phone", 9f / 19.5f),
    TABLET("Tablet", 3f / 4.2f)
}

enum class DeviceFrameStyle(val label: String, val subtitle: String) {
    TITANIUM_BEZEL("Titanium", "Brushed metal rim & bezel"),
    STUDIO_CLAY("Studio Clay", "Matte sculpted silhouette"),
    LIQUID_GLASS_FRAME("Glass Rim", "Refractive translucent shell"),
    FRAMELESS("Frameless", "Edge-to-edge rounded card")
}

enum class CutoutStyle(val label: String) {
    DYNAMIC_ISLAND("Pill"),
    CENTER_PUNCH("Punch"),
    NONE("Clean")
}

enum class LayerKind {
    DEVICE,
    TEXT
}

enum class RedactionMode(val label: String) {
    BLUR("Blur"),
    SOLID_MASK("Solid")
}

enum class RedactionShapeType(val label: String) {
    RECTANGLE("Box"),
    BRUSH("Brush")
}

enum class TextAlignOption(val label: String) {
    LEFT("Left"),
    CENTER("Center"),
    RIGHT("Right")
}

enum class FontStyleOption(val label: String, val key: String) {
    SPACE_GROTESK("Space Grotesk", "space_grotesk"),
    PLUS_JAKARTA("Plus Jakarta", "plus_jakarta"),
    PLAYFAIR("Playfair Serif", "playfair"),
    JETBRAINS_MONO("JetBrains Mono", "jetbrains_mono")
}

enum class ExportFormat(val label: String, val extension: String, val mimeType: String) {
    PNG("PNG", "png", "image/png"),
    JPEG("JPEG", "jpg", "image/jpeg"),
    WEBP("WebP", "webp", "image/webp")
}

@JsonClass(generateAdapter = true)
data class NormalizedPoint(
    val x: Float,
    val y: Float
)

@JsonClass(generateAdapter = true)
data class RedactionItem(
    val id: String = UUID.randomUUID().toString(),
    val shapeType: RedactionShapeType = RedactionShapeType.RECTANGLE,
    val mode: RedactionMode = RedactionMode.BLUR,
    val rectLeft: Float = 0.1f,
    val rectTop: Float = 0.1f,
    val rectRight: Float = 0.5f,
    val rectBottom: Float = 0.2f,
    val brushPoints: List<NormalizedPoint> = emptyList(),
    val brushWidth: Float = 0.055f,
    val maskColor: Long = 0xFF08090D,
    val blurIntensity: Float = 24f
)

@JsonClass(generateAdapter = true)
data class ShadowEffect(
    val enabled: Boolean = true,
    val blurRadius: Float = 44f,
    val offsetX: Float = 0f,
    val offsetY: Float = 26f,
    val opacity: Float = 0.55f,
    val color: Long = 0xFF000000,
    val glowEnabled: Boolean = false,
    val glowColor: Long = 0xFF7DD3FC,
    val glowRadius: Float = 48f,
    val glowOpacity: Float = 0.45f
)

@JsonClass(generateAdapter = true)
data class PerspectiveSpec(
    val tiltX: Float = 0f,
    val tiltY: Float = 0f
)

@JsonClass(generateAdapter = true)
data class DeviceLayerProps(
    val imageUriOrRes: String,
    val category: DeviceCategory = DeviceCategory.SMARTPHONE,
    val frameStyle: DeviceFrameStyle = DeviceFrameStyle.TITANIUM_BEZEL,
    val cutoutStyle: CutoutStyle = CutoutStyle.CENTER_PUNCH,
    val frameColor: Long = 0xFF2B2F3C,
    val cornerRadiusRatio: Float = 0.11f,
    val bezelWidthRatio: Float = 0.042f,
    val shadow: ShadowEffect = ShadowEffect(),
    val perspective: PerspectiveSpec = PerspectiveSpec(),
    val redactions: List<RedactionItem> = emptyList()
)

@JsonClass(generateAdapter = true)
data class TextLayerProps(
    val text: String = "Ordinary screenshots.\nExtraordinary presentations.",
    val isSubtitle: Boolean = false,
    val fontStyle: FontStyleOption = FontStyleOption.SPACE_GROTESK,
    val fontSizeSp: Float = 48f,
    val isBold: Boolean = true,
    val textColor: Long = 0xFFF5F5F7,
    val alignment: TextAlignOption = TextAlignOption.CENTER,
    val letterSpacing: Float = 0f,
    val lineHeightMultiplier: Float = 1.15f,
    val maxWidthFraction: Float = 0.86f,
    val shadowEnabled: Boolean = true
)

@JsonClass(generateAdapter = true)
data class SceneLayer(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val kind: LayerKind,
    val visible: Boolean = true,
    val locked: Boolean = false,
    val centerX: Float = 0.5f,
    val centerY: Float = 0.55f,
    val scale: Float = 0.56f,
    val rotationDeg: Float = 0f,
    val deviceProps: DeviceLayerProps? = null,
    val textProps: TextLayerProps? = null
)

@JsonClass(generateAdapter = true)
data class BackgroundSpec(
    val type: BackgroundType = BackgroundType.MESH_GRADIENT,
    val primaryColor: Long = 0xFF0A0F1D,
    val secondaryColor: Long = 0xFF1E2B4E,
    val tertiaryColor: Long = 0xFF3A245C,
    val quaternaryColor: Long = 0xFF0F172A,
    val gradientAngle: Float = 135f,
    val blurRadius: Float = 36f,
    val imagePath: String? = null,
    val darkenOverlay: Float = 0.15f
)

@JsonClass(generateAdapter = true)
data class ProjectScene(
    val canvasWidth: Int = CanvasPreset.PLAY_STORE_PORTRAIT.width,
    val canvasHeight: Int = CanvasPreset.PLAY_STORE_PORTRAIT.height,
    val presetName: String = CanvasPreset.PLAY_STORE_PORTRAIT.displayName,
    val background: BackgroundSpec = BackgroundSpec(),
    val layers: List<SceneLayer> = emptyList(),
    val extractedPalette: List<Long> = listOf(
        0xFF7DD3FC,
        0xFFA78BFA,
        0xFF1E293B,
        0xFF34D399,
        0xFFF5F5F7
    )
)

const val BUNDLED_SAMPLE_SCREEN_KEY = "bundled://sample_app_screen"
const val BUNDLED_GLASS_HERO_KEY = "bundled://glass_hero"
