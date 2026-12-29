package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.outlined.ContentCut
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.FolderCopy
import androidx.compose.material.icons.outlined.Movie
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.VideoLibrary
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ContentCut
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.engine.TimelineEngine
import com.example.model.CustomTemplateSummary
import com.example.model.DanteCatalogs
import com.example.model.HomeTab
import com.example.model.MediaAsset
import com.example.model.ProjectSort
import com.example.model.ProjectSummary
import com.example.ui.components.StudioPill
import com.example.ui.theme.DanteAccent
import com.example.ui.theme.DanteAccentBg
import com.example.ui.theme.DanteAccentSoft
import com.example.ui.theme.DanteAccentText
import com.example.ui.theme.DanteBg
import com.example.ui.theme.DanteDanger
import com.example.ui.theme.DanteHeroBg
import com.example.ui.theme.DanteHeroBorder
import com.example.ui.theme.DanteLine
import com.example.ui.theme.DanteMuted
import com.example.ui.theme.DanteNavBg
import com.example.ui.theme.DantePanel
import com.example.ui.theme.DantePanelAlt
import com.example.ui.theme.DanteText
import com.example.ui.viewmodel.DanteViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeShellScreen(
    viewModel: DanteViewModel,
    activeTab: HomeTab,
    projects: List<ProjectSummary>,
    customTemplates: List<CustomTemplateSummary> = emptyList(),
    mediaAssets: List<MediaAsset>,
    cacheSizeBytes: Long,
    settings: com.example.model.AppSettings,
) {
    var menuProject by remember { mutableStateOf<ProjectSummary?>(null) }
    var renameText by remember { mutableStateOf("") }
    var deleteConfirmProject by remember { mutableStateOf<ProjectSummary?>(null) }

    val navItems = remember {
        listOf(
            Triple(HomeTab.EDIT, Icons.Rounded.ContentCut, Icons.Outlined.ContentCut),
            Triple(HomeTab.TEMPLATE, Icons.Rounded.Dashboard, Icons.Outlined.Dashboard),
            Triple(HomeTab.LIBRARY, Icons.Rounded.VideoLibrary, Icons.Outlined.VideoLibrary),
            Triple(HomeTab.SETTINGS, Icons.Rounded.Settings, Icons.Outlined.Settings),
        )
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize().background(DanteBg)) {
        val useRail = maxWidth >= 720.dp

        if (useRail) {
            Row(modifier = Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing)) {
                NavigationRail(
                    containerColor = DanteNavBg,
                    contentColor = DanteText,
                    modifier = Modifier.fillMaxHeight(),
                ) {
                    Spacer(Modifier.height(12.dp))
                    navItems.forEach { (tab, activeIcon, idleIcon) ->
                        NavigationRailItem(
                            selected = activeTab == tab,
                            onClick = { viewModel.selectHomeTab(tab) },
                            icon = { Icon(if (activeTab == tab) activeIcon else idleIcon, contentDescription = tab.label) },
                            label = { Text(tab.label, fontSize = 11.sp, fontWeight = FontWeight.Bold) },
                            colors = NavigationRailItemDefaults.colors(
                                selectedIconColor = DanteAccent,
                                selectedTextColor = DanteAccent,
                                indicatorColor = DanteAccentBg,
                                unselectedIconColor = DanteMuted,
                                unselectedTextColor = DanteMuted,
                            ),
                        )
                    }
                }
                Box(modifier = Modifier.weight(1f).fillMaxHeight(), contentAlignment = Alignment.TopCenter) {
                    HomeTabContent(
                        activeTab = activeTab,
                        viewModel = viewModel,
                        projects = projects,
                        customTemplates = customTemplates,
                        mediaAssets = mediaAssets,
                        settings = settings,
                        cacheSizeBytes = cacheSizeBytes,
                        onOpenProjectMenu = { proj ->
                            menuProject = proj
                            renameText = proj.name
                        },
                        modifier = Modifier.widthIn(max = 920.dp).fillMaxSize(),
                    )
                }
            }
        } else {
            Scaffold(
                containerColor = DanteBg,
                contentWindowInsets = WindowInsets.safeDrawing,
                bottomBar = {
                    NavigationBar(
                        containerColor = DanteNavBg,
                        tonalElevation = 0.dp,
                        windowInsets = WindowInsets.navigationBars,
                    ) {
                        navItems.forEach { (tab, activeIcon, idleIcon) ->
                            NavigationBarItem(
                                selected = activeTab == tab,
                                onClick = { viewModel.selectHomeTab(tab) },
                                icon = { Icon(if (activeTab == tab) activeIcon else idleIcon, contentDescription = tab.label) },
                                label = { Text(tab.label, fontSize = 11.sp, fontWeight = FontWeight.Bold) },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = DanteAccent,
                                    selectedTextColor = DanteAccent,
                                    indicatorColor = DanteAccentBg,
                                    unselectedIconColor = DanteMuted,
                                    unselectedTextColor = DanteMuted,
                                ),
                                modifier = Modifier.testTag("home_tab_${tab.name.lowercase()}"),
                            )
                        }
                    }
                },
            ) { innerPadding ->
                HomeTabContent(
                    activeTab = activeTab,
                    viewModel = viewModel,
                    projects = projects,
                    customTemplates = customTemplates,
                    mediaAssets = mediaAssets,
                    settings = settings,
                    cacheSizeBytes = cacheSizeBytes,
                    onOpenProjectMenu = { proj ->
                        menuProject = proj
                        renameText = proj.name
                    },
                    modifier = Modifier.padding(innerPadding).fillMaxSize(),
                )
            }
        }
    }

    menuProject?.let { proj ->
        ModalBottomSheet(
            onDismissRequest = { menuProject = null },
            containerColor = DantePanel,
            contentColor = DanteText,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(proj.name, style = MaterialTheme.typography.titleLarge)
                OutlinedTextField(
                    value = renameText,
                    onValueChange = { renameText = it },
                    label = { Text("Nama proyek") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Button(
                    onClick = {
                        viewModel.renameProject(proj.id, renameText)
                        menuProject = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = DanteAccent, contentColor = DanteAccentText),
                    modifier = Modifier.fillMaxWidth().height(48.dp),
                ) {
                    Text("Ubah Nama", fontWeight = FontWeight.Bold)
                }
                OutlinedButton(
                    onClick = {
                        viewModel.duplicateProject(proj.id)
                        menuProject = null
                    },
                    border = BorderStroke(1.dp, DanteLine),
                    modifier = Modifier.fillMaxWidth().height(48.dp),
                ) {
                    Text("Duplikat Proyek", color = DanteText, fontWeight = FontWeight.Bold)
                }
                OutlinedButton(
                    onClick = {
                        viewModel.saveProjectAsTemplate(proj)
                        menuProject = null
                    },
                    border = BorderStroke(1.dp, DanteAccent.copy(alpha = 0.6f)),
                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("save_as_template_button"),
                ) {
                    Text("Simpan sebagai Template", color = DanteAccent, fontWeight = FontWeight.Bold)
                }
                TextButton(
                    onClick = {
                        menuProject = null
                        deleteConfirmProject = proj
                    },
                    modifier = Modifier.fillMaxWidth().height(48.dp),
                ) {
                    Text("Hapus Proyek", color = DanteDanger, fontWeight = FontWeight.Bold)
                }
            }
        }
    }

    deleteConfirmProject?.let { target ->
        AlertDialog(
            onDismissRequest = { deleteConfirmProject = null },
            containerColor = DantePanel,
            title = { Text("Hapus proyek?", color = DanteText) },
            text = { Text("Proyek \"${target.name}\" akan dihapus permanen dari perangkat.", color = DanteMuted) },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.deleteProject(target.id)
                    deleteConfirmProject = null
                }) {
                    Text("Hapus", color = DanteDanger, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { deleteConfirmProject = null }) {
                    Text("Batal", color = DanteMuted)
                }
            },
        )
    }
}

@Composable
private fun HomeTabContent(
    activeTab: HomeTab,
    viewModel: DanteViewModel,
    projects: List<ProjectSummary>,
    customTemplates: List<CustomTemplateSummary>,
    mediaAssets: List<MediaAsset>,
    settings: com.example.model.AppSettings,
    cacheSizeBytes: Long,
    onOpenProjectMenu: (ProjectSummary) -> Unit,
    modifier: Modifier = Modifier,
) {
    when (activeTab) {
        HomeTab.EDIT -> EditHomePane(
            viewModel = viewModel,
            projects = projects,
            onOpenProjectMenu = onOpenProjectMenu,
            modifier = modifier,
        )
        HomeTab.TEMPLATE -> TemplateScreen(
            viewModel = viewModel,
            customTemplates = customTemplates,
            modifier = modifier,
        )
        HomeTab.LIBRARY -> MediaLibraryScreen(
            viewModel = viewModel,
            mediaAssets = mediaAssets,
            modifier = modifier,
        )
        HomeTab.SETTINGS -> SettingsScreen(
            viewModel = viewModel,
            settings = settings,
            cacheSizeBytes = cacheSizeBytes,
            modifier = modifier,
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun EditHomePane(
    viewModel: DanteViewModel,
    projects: List<ProjectSummary>,
    onOpenProjectMenu: (ProjectSummary) -> Unit,
    modifier: Modifier = Modifier,
) {
    val visualPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(12)
    ) { uris ->
        if (uris.isNotEmpty()) {
            viewModel.createProjectFromUris(uris, name = "Video Baru")
        }
    }

    LazyColumn(
        modifier = modifier,
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        // Hero banner
        item {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = DanteHeroBg,
                border = BorderStroke(1.dp, DanteHeroBorder),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Box(
                    modifier = Modifier
                        .background(
                            Brush.linearGradient(
                                listOf(Color(0xFF0E232A), Color(0xFF101920), Color(0xFF0C1217))
                            )
                        )
                        .padding(20.dp),
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .background(DanteAccentBg, RoundedCornerShape(12.dp)),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Movie,
                                    contentDescription = "Dante Cut",
                                    tint = DanteAccent,
                                    modifier = Modifier.size(22.dp),
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Dante Cut", style = MaterialTheme.typography.headlineMedium)
                                Text(
                                    "v1.6.0 • Studio Native Android",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = DanteAccentSoft,
                                )
                            }
                        }
                        Text(
                            "Editor video offline. Semua proses tetap di perangkat.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = DanteMuted,
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .background(DanteAccentBg, RoundedCornerShape(999.dp))
                                    .padding(horizontal = 12.dp, vertical = 6.dp),
                            ) {
                                Text(
                                    "100% Offline • Tanpa Watermark",
                                    color = DanteAccentSoft,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                )
                            }
                        }
                    }
                }
            }
        }

        // Primary CTAs
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Surface(
                    onClick = {
                        visualPicker.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo)
                        )
                    },
                    shape = RoundedCornerShape(20.dp),
                    color = DanteAccent,
                    modifier = Modifier
                        .weight(1f)
                        .height(92.dp)
                        .testTag("new_video_button"),
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                        modifier = Modifier.padding(12.dp),
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, tint = DanteAccentText, modifier = Modifier.size(24.dp))
                        Spacer(Modifier.height(4.dp))
                        Text("Video Baru", color = DanteAccentText, fontWeight = FontWeight.ExtraBold, fontSize = 17.sp)
                    }
                }
                Surface(
                    onClick = { viewModel.selectHomeTab(HomeTab.TEMPLATE) },
                    shape = RoundedCornerShape(20.dp),
                    color = DantePanel,
                    border = BorderStroke(1.dp, DanteLine),
                    modifier = Modifier
                        .weight(1f)
                        .height(92.dp)
                        .testTag("open_templates_button"),
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                        modifier = Modifier.padding(12.dp),
                    ) {
                        Icon(Icons.Outlined.Dashboard, contentDescription = null, tint = DanteAccent, modifier = Modifier.size(22.dp))
                        Spacer(Modifier.height(6.dp))
                        Text("Template", color = DanteText, fontWeight = FontWeight.ExtraBold, fontSize = 17.sp)
                    }
                }
            }
        }

        // Instant Demo banner with bundled media
        item {
            Surface(
                onClick = { viewModel.createProjectWithSamples() },
                shape = RoundedCornerShape(16.dp),
                color = DantePanel,
                border = BorderStroke(1.dp, DanteHeroBorder),
                modifier = Modifier.fillMaxWidth().testTag("try_demo_button"),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .background(DanteAccentBg, RoundedCornerShape(12.dp)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(Icons.Rounded.PlayArrow, contentDescription = null, tint = DanteAccent)
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Mulai dengan Media Sampel", style = MaterialTheme.typography.titleMedium)
                        Text("Pantai Senja, Kota Malam & Beat 120 BPM siap pakai", style = MaterialTheme.typography.bodySmall)
                    }
                    Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null, tint = DanteMuted)
                }
            }
        }

        // Recent projects with search & sort (Concat feature)
        item {
            var searchQuery by remember { mutableStateOf("") }
            var sortMode by remember { mutableStateOf(ProjectSort.UPDATED) }
            val filteredProjects = remember(projects, searchQuery, sortMode) {
                val searched = if (searchQuery.isBlank()) projects else projects.filter {
                    it.name.contains(searchQuery, ignoreCase = true)
                }
                when (sortMode) {
                    ProjectSort.UPDATED -> searched.sortedByDescending { it.updatedAtMs }
                    ProjectSort.NAME -> searched.sortedBy { it.name.lowercase() }
                    ProjectSort.DURATION -> searched.sortedByDescending { it.durationMs }
                }
            }
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("Proyek Terbaru", style = MaterialTheme.typography.titleLarge)
                    Text("${filteredProjects.size} proyek", style = MaterialTheme.typography.labelMedium)
                }
                if (projects.isNotEmpty()) {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = { Text("Cari proyek...") },
                        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = DanteMuted) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("project_search_input"),
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(ProjectSort.entries) { mode ->
                            StudioPill(mode.label, selected = sortMode == mode, onClick = { sortMode = mode })
                        }
                    }
                }
                if (filteredProjects.isEmpty()) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = DantePanel,
                        border = BorderStroke(1.dp, DanteLine),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Icon(Icons.Outlined.FolderCopy, contentDescription = null, tint = DanteMuted)
                            Text(
                                if (projects.isEmpty()) "Belum ada proyek. Ketuk Video Baru atau Mulai dengan Media Sampel."
                                else "Tidak ada proyek yang cocok dengan pencarian \"$searchQuery\".",
                                style = MaterialTheme.typography.bodySmall,
                            )
                        }
                    }
                } else {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        items(filteredProjects, key = { it.id }) { proj ->
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = DantePanel,
                                border = BorderStroke(1.dp, DanteLine),
                                modifier = Modifier
                                    .width(176.dp)
                                    .clip(RoundedCornerShape(16.dp))
                                    .combinedClickable(
                                        onClick = { viewModel.openProject(proj) },
                                        onLongClick = { onOpenProjectMenu(proj) },
                                    ),
                            ) {
                                Column {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(94.dp)
                                            .background(DantePanelAlt),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        if (!proj.thumbnailUri.isNullOrBlank()) {
                                            AsyncImage(
                                                model = proj.thumbnailUri,
                                                contentDescription = proj.name,
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier.fillMaxSize(),
                                            )
                                        } else {
                                            Icon(Icons.Outlined.Movie, contentDescription = null, tint = DanteMuted, modifier = Modifier.size(28.dp))
                                        }
                                        Box(
                                            modifier = Modifier
                                                .align(Alignment.BottomStart)
                                                .padding(8.dp)
                                                .background(Color(0xB8000000), RoundedCornerShape(8.dp))
                                                .padding(horizontal = 6.dp, vertical = 2.dp),
                                        ) {
                                            Text(
                                                TimelineEngine.formatDuration(proj.durationMs),
                                                color = Color.White,
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.ExtraBold,
                                            )
                                        }
                                    }
                                    Row(
                                        modifier = Modifier.padding(10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(proj.name, fontWeight = FontWeight.Bold, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                            Text(
                                                TimelineEngine.formatResolutionBadge(proj.width, proj.height, proj.fps),
                                                style = MaterialTheme.typography.labelSmall,
                                                maxLines = 1,
                                            )
                                        }
                                        IconButton(
                                            onClick = { onOpenProjectMenu(proj) },
                                            modifier = Modifier.testTag("project_menu_${proj.id}"),
                                        ) {
                                            Icon(Icons.Rounded.MoreVert, contentDescription = "Menu ${proj.name}", tint = DanteMuted, modifier = Modifier.size(18.dp))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Quick tools 3x3 grid
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Alat Cepat", style = MaterialTheme.typography.titleLarge)
                val rows = DanteCatalogs.QUICK_TOOLS.chunked(3)
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    rows.forEach { rowTools ->
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            rowTools.forEach { tool ->
                                Surface(
                                    onClick = { viewModel.createProjectWithSamples(pendingToolId = tool.id) },
                                    shape = RoundedCornerShape(16.dp),
                                    color = DantePanel,
                                    border = BorderStroke(1.dp, DanteLine),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(86.dp)
                                        .testTag("quick_tool_${tool.id}"),
                                ) {
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.Center,
                                        modifier = Modifier.padding(8.dp),
                                    ) {
                                        Icon(tool.icon, contentDescription = tool.label, tint = DanteAccent, modifier = Modifier.size(22.dp))
                                        Spacer(Modifier.height(6.dp))
                                        Text(
                                            tool.label,
                                            color = DanteText,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 12.sp,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
