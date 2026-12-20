package com.example.data.templates

import com.example.model.BUNDLED_GLASS_HERO_KEY
import com.example.model.BUNDLED_SAMPLE_SCREEN_KEY
import com.example.model.BackgroundSpec
import com.example.model.BackgroundType
import com.example.model.CanvasPreset
import com.example.model.CutoutStyle
import com.example.model.DeviceCategory
import com.example.model.DeviceFrameStyle
import com.example.model.DeviceLayerProps
import com.example.model.FontStyleOption
import com.example.model.LayerKind
import com.example.model.PerspectiveSpec
import com.example.model.ProjectScene
import com.example.model.SceneLayer
import com.example.model.ShadowEffect
import com.example.model.TextAlignOption
import com.example.model.TextLayerProps
import java.util.UUID

data class DesignTemplate(
    val id: String,
    val title: String,
    val subtitle: String,
    val category: String,
    val badge: String,
    val accentHex: Long,
    val secondaryHex: Long,
    val buildScene: (importedPaths: List<String>) -> ProjectScene
)

object TemplateCatalog {

    val templates: List<DesignTemplate> = listOf(
        DesignTemplate(
            id = "app_store_hero",
            title = "App Store 6.7\" Hero",
            subtitle = "Titanium frame, bold editorial headline & mesh aura",
            category = "App Store",
            badge = "1290×2796",
            accentHex = 0xFF7DD3FC,
            secondaryHex = 0xFFA78BFA
        ) { paths ->
            val primaryShot = paths.firstOrNull() ?: BUNDLED_SAMPLE_SCREEN_KEY
            ProjectScene(
                canvasWidth = CanvasPreset.APP_STORE_6_7.width,
                canvasHeight = CanvasPreset.APP_STORE_6_7.height,
                presetName = CanvasPreset.APP_STORE_6_7.displayName,
                background = BackgroundSpec(
                    type = BackgroundType.MESH_GRADIENT,
                    primaryColor = 0xFF0A1022,
                    secondaryColor = 0xFF1E3A5F,
                    tertiaryColor = 0xFF3E2468,
                    quaternaryColor = 0xFF0D1426
                ),
                layers = listOf(
                    SceneLayer(
                        id = UUID.randomUUID().toString(),
                        name = "Headline",
                        kind = LayerKind.TEXT,
                        centerX = 0.5f,
                        centerY = 0.145f,
                        scale = 1f,
                        textProps = TextLayerProps(
                            text = "Track Every\nMilestone Clearly",
                            fontStyle = FontStyleOption.SPACE_GROTESK,
                            fontSizeSp = 54f,
                            isBold = true,
                            textColor = 0xFFF5F5F7,
                            alignment = TextAlignOption.CENTER
                        )
                    ),
                    SceneLayer(
                        id = UUID.randomUUID().toString(),
                        name = "Subtitle",
                        kind = LayerKind.TEXT,
                        centerX = 0.5f,
                        centerY = 0.245f,
                        scale = 1f,
                        textProps = TextLayerProps(
                            text = "Real-time analytics built for calm daily focus.",
                            isSubtitle = true,
                            fontStyle = FontStyleOption.PLUS_JAKARTA,
                            fontSizeSp = 24f,
                            isBold = false,
                            textColor = 0xFFB8BDC9,
                            alignment = TextAlignOption.CENTER
                        )
                    ),
                    SceneLayer(
                        id = UUID.randomUUID().toString(),
                        name = "Primary Phone",
                        kind = LayerKind.DEVICE,
                        centerX = 0.5f,
                        centerY = 0.63f,
                        scale = 0.74f,
                        deviceProps = DeviceLayerProps(
                            imageUriOrRes = primaryShot,
                            category = DeviceCategory.SMARTPHONE,
                            frameStyle = DeviceFrameStyle.TITANIUM_BEZEL,
                            cutoutStyle = CutoutStyle.DYNAMIC_ISLAND,
                            frameColor = 0xFF2D3342,
                            shadow = ShadowEffect(
                                enabled = true,
                                blurRadius = 56f,
                                offsetY = 32f,
                                opacity = 0.65f,
                                glowEnabled = true,
                                glowColor = 0xFF7DD3FC,
                                glowRadius = 52f,
                                glowOpacity = 0.30f
                            )
                        )
                    )
                )
            )
        },

        DesignTemplate(
            id = "play_store_portrait",
            title = "Play Store Showcase",
            subtitle = "Studio Clay frame with subtle 3D tilt & soft glow",
            category = "Play Store",
            badge = "1080×1920",
            accentHex = 0xFFA78BFA,
            secondaryHex = 0xFF34D399
        ) { paths ->
            val primaryShot = paths.firstOrNull() ?: BUNDLED_SAMPLE_SCREEN_KEY
            ProjectScene(
                canvasWidth = CanvasPreset.PLAY_STORE_PORTRAIT.width,
                canvasHeight = CanvasPreset.PLAY_STORE_PORTRAIT.height,
                presetName = CanvasPreset.PLAY_STORE_PORTRAIT.displayName,
                background = BackgroundSpec(
                    type = BackgroundType.LINEAR_GRADIENT,
                    primaryColor = 0xFF101321,
                    secondaryColor = 0xFF2B2250,
                    gradientAngle = 150f
                ),
                layers = listOf(
                    SceneLayer(
                        id = UUID.randomUUID().toString(),
                        name = "Feature Headline",
                        kind = LayerKind.TEXT,
                        centerX = 0.5f,
                        centerY = 0.14f,
                        scale = 1f,
                        textProps = TextLayerProps(
                            text = "Designed for Speed",
                            fontStyle = FontStyleOption.SPACE_GROTESK,
                            fontSizeSp = 48f,
                            isBold = true,
                            textColor = 0xFFF5F5F7
                        )
                    ),
                    SceneLayer(
                        id = UUID.randomUUID().toString(),
                        name = "Clay Phone",
                        kind = LayerKind.DEVICE,
                        centerX = 0.5f,
                        centerY = 0.59f,
                        scale = 0.68f,
                        rotationDeg = -4f,
                        deviceProps = DeviceLayerProps(
                            imageUriOrRes = primaryShot,
                            category = DeviceCategory.SMARTPHONE,
                            frameStyle = DeviceFrameStyle.STUDIO_CLAY,
                            cutoutStyle = CutoutStyle.CENTER_PUNCH,
                            frameColor = 0xFFE2E4EC,
                            perspective = PerspectiveSpec(tiltX = 8f, tiltY = -12f),
                            shadow = ShadowEffect(
                                enabled = true,
                                blurRadius = 52f,
                                offsetX = 16f,
                                offsetY = 30f,
                                opacity = 0.6f,
                                glowEnabled = true,
                                glowColor = 0xFFA78BFA,
                                glowRadius = 46f,
                                glowOpacity = 0.25f
                            )
                        )
                    )
                )
            )
        },

        DesignTemplate(
            id = "play_feature_graphic",
            title = "Play Feature Banner",
            subtitle = "1024×500 horizontal store banner with dual angle",
            category = "Play Store",
            badge = "1024×500",
            accentHex = 0xFF38BDF8,
            secondaryHex = 0xFF1E293B
        ) { paths ->
            val shot = paths.firstOrNull() ?: BUNDLED_SAMPLE_SCREEN_KEY
            ProjectScene(
                canvasWidth = CanvasPreset.PLAY_FEATURE_GRAPHIC.width,
                canvasHeight = CanvasPreset.PLAY_FEATURE_GRAPHIC.height,
                presetName = CanvasPreset.PLAY_FEATURE_GRAPHIC.displayName,
                background = BackgroundSpec(
                    type = BackgroundType.CUSTOM_IMAGE,
                    imagePath = BUNDLED_GLASS_HERO_KEY,
                    darkenOverlay = 0.22f
                ),
                layers = listOf(
                    SceneLayer(
                        id = UUID.randomUUID().toString(),
                        name = "Banner Title",
                        kind = LayerKind.TEXT,
                        centerX = 0.32f,
                        centerY = 0.42f,
                        scale = 1f,
                        textProps = TextLayerProps(
                            text = "ScreenFrame\nStudio",
                            fontStyle = FontStyleOption.SPACE_GROTESK,
                            fontSizeSp = 40f,
                            isBold = true,
                            textColor = 0xFFF5F5F7,
                            alignment = TextAlignOption.LEFT,
                            maxWidthFraction = 0.48f
                        )
                    ),
                    SceneLayer(
                        id = UUID.randomUUID().toString(),
                        name = "Banner Tagline",
                        kind = LayerKind.TEXT,
                        centerX = 0.32f,
                        centerY = 0.67f,
                        scale = 1f,
                        textProps = TextLayerProps(
                            text = "Studio mockups in seconds.",
                            isSubtitle = true,
                            fontStyle = FontStyleOption.PLUS_JAKARTA,
                            fontSizeSp = 19f,
                            isBold = false,
                            textColor = 0xFF7DD3FC,
                            alignment = TextAlignOption.LEFT,
                            maxWidthFraction = 0.48f
                        )
                    ),
                    SceneLayer(
                        id = UUID.randomUUID().toString(),
                        name = "Hero Phone",
                        kind = LayerKind.DEVICE,
                        centerX = 0.74f,
                        centerY = 0.56f,
                        scale = 0.26f,
                        rotationDeg = 8f,
                        deviceProps = DeviceLayerProps(
                            imageUriOrRes = shot,
                            category = DeviceCategory.SMARTPHONE,
                            frameStyle = DeviceFrameStyle.TITANIUM_BEZEL,
                            frameColor = 0xFF282C38,
                            perspective = PerspectiveSpec(tiltX = 6f, tiltY = -14f)
                        )
                    )
                )
            )
        },

        DesignTemplate(
            id = "dual_device_duo",
            title = "Dual Device Duo",
            subtitle = "Multi-device composition for launch carousels",
            category = "Multi-Device",
            badge = "1290×2796",
            accentHex = 0xFF7DD3FC,
            secondaryHex = 0xFF34D399
        ) { paths ->
            val shot1 = paths.getOrNull(0) ?: BUNDLED_SAMPLE_SCREEN_KEY
            val shot2 = paths.getOrNull(1) ?: shot1
            ProjectScene(
                canvasWidth = CanvasPreset.APP_STORE_6_7.width,
                canvasHeight = CanvasPreset.APP_STORE_6_7.height,
                presetName = CanvasPreset.APP_STORE_6_7.displayName,
                background = BackgroundSpec(
                    type = BackgroundType.MESH_GRADIENT,
                    primaryColor = 0xFF09121B,
                    secondaryColor = 0xFF13414E,
                    tertiaryColor = 0xFF282050,
                    quaternaryColor = 0xFF0A0D14
                ),
                layers = listOf(
                    SceneLayer(
                        id = UUID.randomUUID().toString(),
                        name = "Duo Headline",
                        kind = LayerKind.TEXT,
                        centerX = 0.5f,
                        centerY = 0.14f,
                        scale = 1f,
                        textProps = TextLayerProps(
                            text = "Every Screen\nIn Sync",
                            fontStyle = FontStyleOption.SPACE_GROTESK,
                            fontSizeSp = 52f,
                            isBold = true
                        )
                    ),
                    SceneLayer(
                        id = UUID.randomUUID().toString(),
                        name = "Back Device",
                        kind = LayerKind.DEVICE,
                        centerX = 0.66f,
                        centerY = 0.58f,
                        scale = 0.54f,
                        rotationDeg = 8f,
                        deviceProps = DeviceLayerProps(
                            imageUriOrRes = shot2,
                            frameStyle = DeviceFrameStyle.STUDIO_CLAY,
                            frameColor = 0xFF202330
                        )
                    ),
                    SceneLayer(
                        id = UUID.randomUUID().toString(),
                        name = "Front Device",
                        kind = LayerKind.DEVICE,
                        centerX = 0.36f,
                        centerY = 0.64f,
                        scale = 0.58f,
                        rotationDeg = -6f,
                        deviceProps = DeviceLayerProps(
                            imageUriOrRes = shot1,
                            frameStyle = DeviceFrameStyle.TITANIUM_BEZEL,
                            frameColor = 0xFF343A4A,
                            shadow = ShadowEffect(
                                enabled = true,
                                blurRadius = 56f,
                                offsetY = 30f,
                                opacity = 0.7f
                            )
                        )
                    )
                )
            )
        },

        DesignTemplate(
            id = "tablet_studio_desk",
            title = "Tablet Studio Stage",
            subtitle = "Wide tablet frame over blurred screenshot aura",
            category = "Tablet",
            badge = "1080×1350",
            accentHex = 0xFFA78BFA,
            secondaryHex = 0xFF7DD3FC
        ) { paths ->
            val shot = paths.firstOrNull() ?: BUNDLED_SAMPLE_SCREEN_KEY
            ProjectScene(
                canvasWidth = CanvasPreset.SOCIAL_PORTRAIT_4_5.width,
                canvasHeight = CanvasPreset.SOCIAL_PORTRAIT_4_5.height,
                presetName = CanvasPreset.SOCIAL_PORTRAIT_4_5.displayName,
                background = BackgroundSpec(
                    type = BackgroundType.BLURRED_SCREENSHOT,
                    blurRadius = 42f,
                    darkenOverlay = 0.32f
                ),
                layers = listOf(
                    SceneLayer(
                        id = UUID.randomUUID().toString(),
                        name = "Editorial Title",
                        kind = LayerKind.TEXT,
                        centerX = 0.5f,
                        centerY = 0.14f,
                        scale = 1f,
                        textProps = TextLayerProps(
                            text = "Crafted for Big Screens",
                            fontStyle = FontStyleOption.PLAYFAIR,
                            fontSizeSp = 40f,
                            isBold = true
                        )
                    ),
                    SceneLayer(
                        id = UUID.randomUUID().toString(),
                        name = "Tablet Frame",
                        kind = LayerKind.DEVICE,
                        centerX = 0.5f,
                        centerY = 0.58f,
                        scale = 0.72f,
                        deviceProps = DeviceLayerProps(
                            imageUriOrRes = shot,
                            category = DeviceCategory.TABLET,
                            frameStyle = DeviceFrameStyle.TITANIUM_BEZEL,
                            cutoutStyle = CutoutStyle.NONE,
                            frameColor = 0xFF282D3A,
                            cornerRadiusRatio = 0.06f,
                            bezelWidthRatio = 0.036f
                        )
                    )
                )
            )
        },

        DesignTemplate(
            id = "frameless_liquid",
            title = "Frameless Social 1:1",
            subtitle = "Pure screenshot card with rounded glass rim & glow",
            category = "Social",
            badge = "1080×1080",
            accentHex = 0xFF34D399,
            secondaryHex = 0xFF7DD3FC
        ) { paths ->
            val shot = paths.firstOrNull() ?: BUNDLED_SAMPLE_SCREEN_KEY
            ProjectScene(
                canvasWidth = CanvasPreset.SOCIAL_SQUARE.width,
                canvasHeight = CanvasPreset.SOCIAL_SQUARE.height,
                presetName = CanvasPreset.SOCIAL_SQUARE.displayName,
                background = BackgroundSpec(
                    type = BackgroundType.RADIAL_GRADIENT,
                    primaryColor = 0xFF1D2842,
                    secondaryColor = 0xFF08090D
                ),
                layers = listOf(
                    SceneLayer(
                        id = UUID.randomUUID().toString(),
                        name = "Frameless Card",
                        kind = LayerKind.DEVICE,
                        centerX = 0.5f,
                        centerY = 0.52f,
                        scale = 0.42f,
                        deviceProps = DeviceLayerProps(
                            imageUriOrRes = shot,
                            frameStyle = DeviceFrameStyle.FRAMELESS,
                            cornerRadiusRatio = 0.10f,
                            shadow = ShadowEffect(
                                enabled = true,
                                blurRadius = 48f,
                                offsetY = 24f,
                                opacity = 0.58f,
                                glowEnabled = true,
                                glowColor = 0xFF7DD3FC,
                                glowRadius = 56f,
                                glowOpacity = 0.35f
                            )
                        )
                    )
                )
            )
        },

        DesignTemplate(
            id = "transparent_4k_sticker",
            title = "Transparent 4K Sticker",
            subtitle = "Clean alpha-channel mockup ready for decks & Figma",
            category = "4K UHD",
            badge = "2160×3840",
            accentHex = 0xFFF5F5F7,
            secondaryHex = 0xFF7DD3FC
        ) { paths ->
            val shot = paths.firstOrNull() ?: BUNDLED_SAMPLE_SCREEN_KEY
            ProjectScene(
                canvasWidth = CanvasPreset.UHD_4K_PORTRAIT.width,
                canvasHeight = CanvasPreset.UHD_4K_PORTRAIT.height,
                presetName = CanvasPreset.UHD_4K_PORTRAIT.displayName,
                background = BackgroundSpec(
                    type = BackgroundType.TRANSPARENT
                ),
                layers = listOf(
                    SceneLayer(
                        id = UUID.randomUUID().toString(),
                        name = "4K Titanium Phone",
                        kind = LayerKind.DEVICE,
                        centerX = 0.5f,
                        centerY = 0.5f,
                        scale = 0.72f,
                        deviceProps = DeviceLayerProps(
                            imageUriOrRes = shot,
                            frameStyle = DeviceFrameStyle.TITANIUM_BEZEL,
                            cutoutStyle = CutoutStyle.DYNAMIC_ISLAND,
                            frameColor = 0xFF2B303D,
                            perspective = PerspectiveSpec(tiltX = 4f, tiltY = -8f)
                        )
                    )
                )
            )
        }
    )

    fun getById(id: String): DesignTemplate? = templates.firstOrNull { it.id == id }
}
