package com.example.ui.screens

import android.text.format.DateUtils
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesomeMosaic
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DriveFileRenameOutline
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Style
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.repository.ProjectSummary
import com.example.ui.components.LiquidGlassIconButton
import com.example.ui.components.LiquidGlassPanel
import com.example.ui.components.LiquidGlassPillButton
import com.example.ui.components.StudioAtmosphereBackdrop
import com.example.ui.theme.DangerCoral
import com.example.ui.theme.IceBlue
import com.example.ui.theme.MutedSlate
import com.example.ui.theme.Obsidian
import com.example.ui.theme.PlatinumWhite
import com.example.ui.theme.SilverText
import com.example.ui.theme.SurfaceElevated
import com.example.ui.theme.VioletAccent
import java.io.File

@Composable
fun HomeScreen(
    projects: List<ProjectSummary>,
    useFullGlass: Boolean,
    onNewBlankProject: () -> Unit,
    onOpenImporter: () -> Unit,
    onOpenTemplates: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenProject: (String) -> Unit,
    onDuplicateProject: (String) -> Unit,
    onRenameProject: (String, String) -> Unit,
    onDeleteProject: (String) -> Unit
) {
    var pendingDeleteProject by remember { mutableStateOf<ProjectSummary?>(null) }
    var pendingRenameProject by remember { mutableStateOf<ProjectSummary?>(null) }
    var renameInput by remember { mutableStateOf("") }

    StudioAtmosphereBackdrop {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding(),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = 164.dp),
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 900.dp)
            ) {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(30.dp)
                                        .clip(RoundedCornerShape(9.dp))
                                        .background(Brush.linearGradient(listOf(IceBlue, VioletAccent))),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.AutoAwesomeMosaic,
                                        contentDescription = null,
                                        tint = Obsidian,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                                Spacer(Modifier.width(10.dp))
                                Text(
                                    text = stringResource(R.string.app_name),
                                    style = MaterialTheme.typography.headlineMedium,
                                    color = PlatinumWhite
                                )
                            }
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = stringResource(R.string.tagline),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MutedSlate
                            )
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            LiquidGlassIconButton(
                                icon = Icons.Rounded.Style,
                                contentDescription = stringResource(R.string.browse_templates),
                                onClick = onOpenTemplates,
                                testTag = "home_templates_icon_button"
                            )
                            LiquidGlassIconButton(
                                icon = Icons.Rounded.Settings,
                                contentDescription = stringResource(R.string.settings),
                                onClick = onOpenSettings,
                                testTag = "home_settings_button"
                            )
                        }
                    }
                }

                // Studio Hero Card
                item(span = { GridItemSpan(maxLineSpan) }) {
                    LiquidGlassPanel(
                        useFullGlass = useFullGlass,
                        elevated = true,
                        accentRim = true,
                        shape = RoundedCornerShape(28.dp),
                        contentPadding = PaddingValues(0.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Box(modifier = Modifier.fillMaxWidth()) {
                            Image(
                                painter = painterResource(id = R.drawable.img_glass_hero_1797778802399),
                                contentDescription = null,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .matchParentSize()
                                    .alpha(0.28f)
                            )
                            Column(modifier = Modifier.padding(20.dp)) {
                                Text(
                                    text = "STUDIO WORKSPACE",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = IceBlue
                                )
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    text = "Craft store-ready mockups",
                                    style = MaterialTheme.typography.headlineMedium,
                                    color = PlatinumWhite,
                                    fontWeight = FontWeight.Bold
                                )
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = "Offline-first layer studio with Titanium & Clay frames, privacy redaction, and 4K export.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = SilverText
                                )
                                Spacer(Modifier.height(16.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    LiquidGlassPillButton(
                                        text = stringResource(R.string.import_screenshots),
                                        icon = Icons.Rounded.PhotoLibrary,
                                        onClick = onOpenImporter,
                                        isPrimary = true,
                                        testTag = "home_import_button",
                                        modifier = Modifier.weight(1f)
                                    )
                                    LiquidGlassPillButton(
                                        text = stringResource(R.string.browse_templates),
                                        icon = Icons.Rounded.Style,
                                        onClick = onOpenTemplates,
                                        isPrimary = false,
                                        testTag = "home_templates_button",
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                                Spacer(Modifier.height(10.dp))
                                LiquidGlassPillButton(
                                    text = "New Blank Canvas",
                                    icon = Icons.Rounded.Add,
                                    onClick = onNewBlankProject,
                                    isPrimary = false,
                                    testTag = "home_new_blank_button",
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                    }
                }

                item(span = { GridItemSpan(maxLineSpan) }) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = stringResource(R.string.recent_projects),
                            style = MaterialTheme.typography.titleLarge,
                            color = PlatinumWhite
                        )
                        Text(
                            text = "${projects.size} saved",
                            style = MaterialTheme.typography.labelMedium,
                            color = MutedSlate
                        )
                    }
                }

                if (projects.isEmpty()) {
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        LiquidGlassPanel(
                            useFullGlass = useFullGlass,
                            shape = RoundedCornerShape(24.dp),
                            contentPadding = PaddingValues(28.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(64.dp)
                                        .clip(CircleShape)
                                        .background(IceBlue.copy(alpha = 0.14f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.PhotoLibrary,
                                        contentDescription = null,
                                        tint = IceBlue,
                                        modifier = Modifier.size(30.dp)
                                    )
                                }
                                Spacer(Modifier.height(14.dp))
                                Text(
                                    text = stringResource(R.string.empty_projects_title),
                                    style = MaterialTheme.typography.titleLarge,
                                    color = PlatinumWhite
                                )
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    text = stringResource(R.string.empty_projects_subtitle),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = SilverText
                                )
                            }
                        }
                    }
                } else {
                    items(projects, key = { it.id }) { project ->
                        ProjectGridCard(
                            project = project,
                            useFullGlass = useFullGlass,
                            onOpen = { onOpenProject(project.id) },
                            onDuplicate = { onDuplicateProject(project.id) },
                            onRename = {
                                renameInput = project.name
                                pendingRenameProject = project
                            },
                            onDelete = { pendingDeleteProject = project }
                        )
                    }
                }

                item(span = { GridItemSpan(maxLineSpan) }) {
                    Spacer(Modifier.height(16.dp))
                }
            }
        }
    }

    pendingDeleteProject?.let { target ->
        AlertDialog(
            onDismissRequest = { pendingDeleteProject = null },
            containerColor = SurfaceElevated,
            title = { Text("Delete project?", color = PlatinumWhite) },
            text = {
                Text(
                    "\"${target.name}\" will be removed permanently from your local library.",
                    color = SilverText
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDeleteProject(target.id)
                        pendingDeleteProject = null
                    }
                ) {
                    Text(stringResource(R.string.delete), color = DangerCoral)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeleteProject = null }) {
                    Text(stringResource(R.string.cancel), color = SilverText)
                }
            }
        )
    }

    pendingRenameProject?.let { target ->
        AlertDialog(
            onDismissRequest = { pendingRenameProject = null },
            containerColor = SurfaceElevated,
            title = { Text("Rename project", color = PlatinumWhite) },
            text = {
                OutlinedTextField(
                    value = renameInput,
                    onValueChange = { renameInput = it },
                    singleLine = true,
                    label = { Text("Project title") }
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onRenameProject(target.id, renameInput)
                        pendingRenameProject = null
                    }
                ) {
                    Text(stringResource(R.string.confirm), color = IceBlue)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingRenameProject = null }) {
                    Text(stringResource(R.string.cancel), color = SilverText)
                }
            }
        )
    }
}

@Composable
private fun ProjectGridCard(
    project: ProjectSummary,
    useFullGlass: Boolean,
    onOpen: () -> Unit,
    onDuplicate: () -> Unit,
    onRename: () -> Unit,
    onDelete: () -> Unit
) {
    var menuExpanded by remember { mutableStateOf(false) }

    LiquidGlassPanel(
        useFullGlass = useFullGlass,
        shape = RoundedCornerShape(22.dp),
        contentPadding = PaddingValues(12.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onOpen)
            .testTag("project_card_${project.id}")
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(0.86f)
                    .clip(RoundedCornerShape(16.dp))
                    .background(
                        Brush.linearGradient(
                            listOf(Obsidian, SurfaceElevated)
                        )
                    ),
                contentAlignment = Alignment.Center
            ) {
                val thumbFile = project.thumbnailPath?.let { File(it) }
                if (thumbFile != null && thumbFile.exists()) {
                    AsyncImage(
                        model = thumbFile,
                        contentDescription = project.name,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesomeMosaic,
                            contentDescription = null,
                            tint = IceBlue.copy(alpha = 0.7f),
                            modifier = Modifier.size(34.dp)
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = "${project.canvasWidth}×${project.canvasHeight}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MutedSlate
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(6.dp)
                ) {
                    LiquidGlassIconButton(
                        icon = Icons.Rounded.MoreVert,
                        contentDescription = "Project actions",
                        onClick = { menuExpanded = true }
                    )
                    DropdownMenu(
                        expanded = menuExpanded,
                        onDismissRequest = { menuExpanded = false },
                        containerColor = SurfaceElevated
                    ) {
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.rename), color = PlatinumWhite) },
                            leadingIcon = { Icon(Icons.Rounded.DriveFileRenameOutline, null, tint = IceBlue) },
                            onClick = {
                                menuExpanded = false
                                onRename()
                            }
                        )
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.duplicate), color = PlatinumWhite) },
                            leadingIcon = { Icon(Icons.Rounded.ContentCopy, null, tint = VioletAccent) },
                            onClick = {
                                menuExpanded = false
                                onDuplicate()
                            }
                        )
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.delete), color = DangerCoral) },
                            leadingIcon = { Icon(Icons.Rounded.DeleteOutline, null, tint = DangerCoral) },
                            onClick = {
                                menuExpanded = false
                                onDelete()
                            }
                        )
                    }
                }
            }

            Spacer(Modifier.height(10.dp))
            Text(
                text = project.name,
                style = MaterialTheme.typography.titleMedium,
                color = PlatinumWhite,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(2.dp))
            val relative = DateUtils.getRelativeTimeSpanString(
                project.updatedAt,
                System.currentTimeMillis(),
                DateUtils.MINUTE_IN_MILLIS
            ).toString()
            Text(
                text = "${project.layerCount} layers · $relative",
                style = MaterialTheme.typography.labelSmall,
                color = MutedSlate,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
