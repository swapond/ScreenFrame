package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.templates.DesignTemplate
import com.example.data.templates.TemplateCatalog
import com.example.ui.components.LiquidGlassChip
import com.example.ui.components.LiquidGlassIconButton
import com.example.ui.components.LiquidGlassPanel
import com.example.ui.components.LiquidGlassPillButton
import com.example.ui.components.StudioAtmosphereBackdrop
import com.example.ui.theme.IceBlue
import com.example.ui.theme.MutedSlate
import com.example.ui.theme.Obsidian
import com.example.ui.theme.PlatinumWhite
import com.example.ui.theme.SilverText

@Composable
fun TemplateLibraryScreen(
    useFullGlass: Boolean,
    onBack: () -> Unit,
    onUseTemplate: (templateId: String, uris: List<Uri>) -> Unit
) {
    val categories = remember {
        listOf("All", "App Store", "Play Store", "Multi-Device", "Tablet", "Social", "4K UHD")
    }
    var activeCategory by remember { mutableStateOf("All") }
    var pendingTemplateId by remember { mutableStateOf<String?>(null) }

    val filtered = remember(activeCategory) {
        if (activeCategory == "All") TemplateCatalog.templates
        else TemplateCatalog.templates.filter { it.category == activeCategory }
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(2)
    ) { uris ->
        val tid = pendingTemplateId
        if (tid != null && uris.isNotEmpty()) {
            onUseTemplate(tid, uris)
        }
        pendingTemplateId = null
    }

    StudioAtmosphereBackdrop {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .widthIn(max = 860.dp)
                .align(Alignment.TopCenter)
                .padding(horizontal = 20.dp, vertical = 14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                LiquidGlassIconButton(
                    icon = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = stringResource(R.string.back),
                    onClick = onBack,
                    testTag = "templates_back_button"
                )
                Spacer(Modifier.width(8.dp))
                Column {
                    Text(
                        text = "Template Library",
                        style = MaterialTheme.typography.headlineMedium,
                        color = PlatinumWhite
                    )
                    Text(
                        text = "Reusable App Store, Play Store & 4K compositions",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MutedSlate
                    )
                }
            }

            Spacer(Modifier.height(14.dp))

            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(categories) { cat ->
                    LiquidGlassChip(
                        label = cat,
                        selected = activeCategory == cat,
                        onClick = { activeCategory = cat }
                    )
                }
            }

            Spacer(Modifier.height(14.dp))

            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(14.dp),
                contentPadding = PaddingValues(bottom = 24.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                items(filtered, key = { it.id }) { template ->
                    TemplateCard(
                        template = template,
                        useFullGlass = useFullGlass,
                        onUseWithSample = { onUseTemplate(template.id, emptyList()) },
                        onUseWithMyScreenshot = {
                            pendingTemplateId = template.id
                            photoPickerLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun TemplateCard(
    template: DesignTemplate,
    useFullGlass: Boolean,
    onUseWithSample: () -> Unit,
    onUseWithMyScreenshot: () -> Unit
) {
    val accent = Color(template.accentHex)
    val secondary = Color(template.secondaryHex)

    LiquidGlassPanel(
        useFullGlass = useFullGlass,
        shape = RoundedCornerShape(24.dp),
        contentPadding = PaddingValues(16.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onUseWithSample)
            .testTag("template_card_${template.id}")
    ) {
        Column {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Vector preview thumbnail illustrating frame + background palette
                Box(
                    modifier = Modifier
                        .size(width = 84.dp, height = 108.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(
                            Brush.linearGradient(
                                listOf(Obsidian, secondary.copy(alpha = 0.65f), accent.copy(alpha = 0.35f))
                            )
                        )
                        .border(1.dp, accent.copy(alpha = 0.45f), RoundedCornerShape(16.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(modifier = Modifier.fillMaxSize().padding(12.dp)) {
                        val phoneW = size.width * 0.64f
                        val phoneH = size.height * 0.72f
                        val left = (size.width - phoneW) / 2f
                        val top = size.height * 0.22f
                        drawRoundRect(
                            color = Color(0xFF141824),
                            topLeft = Offset(left, top),
                            size = Size(phoneW, phoneH),
                            cornerRadius = CornerRadius(10f, 10f)
                        )
                        drawRoundRect(
                            color = accent,
                            topLeft = Offset(left, top),
                            size = Size(phoneW, phoneH),
                            cornerRadius = CornerRadius(10f, 10f),
                            style = Stroke(width = 3f)
                        )
                    }
                }

                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = template.category.uppercase(),
                            style = MaterialTheme.typography.labelMedium,
                            color = accent
                        )
                        Text(
                            text = "• ${template.badge}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MutedSlate
                        )
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = template.title,
                        style = MaterialTheme.typography.titleLarge,
                        color = PlatinumWhite,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = template.subtitle,
                        style = MaterialTheme.typography.bodyMedium,
                        color = SilverText
                    )
                }
            }

            Spacer(Modifier.height(14.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                LiquidGlassPillButton(
                    text = "Pick Screenshot",
                    icon = Icons.Rounded.AddPhotoAlternate,
                    isPrimary = false,
                    onClick = onUseWithMyScreenshot,
                    modifier = Modifier.weight(1f)
                )
                LiquidGlassPillButton(
                    text = "Use Template",
                    icon = Icons.Rounded.AutoAwesome,
                    isPrimary = true,
                    onClick = onUseWithSample,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}
