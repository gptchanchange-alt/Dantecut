package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.screens.EditorScreen
import com.example.ui.screens.HomeShellScreen
import com.example.ui.theme.DanteCutTheme
import com.example.ui.viewmodel.DanteViewModel

class MainActivity : ComponentActivity() {
    private val viewModel: DanteViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            DanteCutTheme {
                val inEditor by viewModel.inEditor.collectAsStateWithLifecycle()
                val homeTab by viewModel.homeTab.collectAsStateWithLifecycle()
                val projects by viewModel.projects.collectAsStateWithLifecycle()
                val customTemplates by viewModel.customTemplates.collectAsStateWithLifecycle()
                val mediaAssets by viewModel.mediaAssets.collectAsStateWithLifecycle()
                val settings by viewModel.settings.collectAsStateWithLifecycle()
                val cacheSizeBytes by viewModel.cacheSizeBytes.collectAsStateWithLifecycle()
                val activeProject by viewModel.activeProject.collectAsStateWithLifecycle()
                val timeline by viewModel.timeline.collectAsStateWithLifecycle()
                val playing by viewModel.playing.collectAsStateWithLifecycle()
                val canUndo by viewModel.canUndo.collectAsStateWithLifecycle()
                val canRedo by viewModel.canRedo.collectAsStateWithLifecycle()
                val activeDock by viewModel.activeDock.collectAsStateWithLifecycle()
                val drawMode by viewModel.drawMode.collectAsStateWithLifecycle()
                val drawColorHex by viewModel.drawColorHex.collectAsStateWithLifecycle()
                val drawWidthDp by viewModel.drawWidthDp.collectAsStateWithLifecycle()
                val exportSheetOpen by viewModel.exportSheetOpen.collectAsStateWithLifecycle()
                val exportState by viewModel.exportState.collectAsStateWithLifecycle()
                val voiceover by viewModel.voiceover.collectAsStateWithLifecycle()
                val toastMessage by viewModel.toastMessage.collectAsStateWithLifecycle()
                val isImporting by viewModel.isImporting.collectAsStateWithLifecycle()

                val snackbarHostState = remember { SnackbarHostState() }
                LaunchedEffect(toastMessage) {
                    toastMessage?.let {
                        snackbarHostState.showSnackbar(it)
                        viewModel.clearToast()
                    }
                }

                Box(modifier = Modifier.fillMaxSize()) {
                    Crossfade(targetState = inEditor && activeProject != null, label = "dante_root") { editing ->
                        val proj = activeProject
                        if (editing && proj != null) {
                            EditorScreen(
                                viewModel = viewModel,
                                project = proj,
                                timeline = timeline,
                                mediaAssets = mediaAssets,
                                playing = playing,
                                canUndo = canUndo,
                                canRedo = canRedo,
                                activeDock = activeDock,
                                drawMode = drawMode,
                                drawColorHex = drawColorHex,
                                drawWidthDp = drawWidthDp,
                                exportSheetOpen = exportSheetOpen,
                                exportState = exportState,
                                voiceover = voiceover,
                            )
                        } else {
                            HomeShellScreen(
                                viewModel = viewModel,
                                activeTab = homeTab,
                                projects = projects,
                                customTemplates = customTemplates,
                                mediaAssets = mediaAssets,
                                cacheSizeBytes = cacheSizeBytes,
                                settings = settings,
                            )
                        }
                    }

                    if (isImporting) {
                        androidx.compose.material3.Surface(
                            color = com.example.ui.theme.DantePanel.copy(alpha = 0.94f),
                            shape = androidx.compose.foundation.shape.RoundedCornerShape(16.dp),
                            border = androidx.compose.foundation.BorderStroke(1.dp, com.example.ui.theme.DanteAccent),
                            modifier = Modifier.align(Alignment.Center),
                        ) {
                            androidx.compose.foundation.layout.Row(
                                modifier = Modifier.padding(horizontal = 20.dp, vertical = 14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(12.dp),
                            ) {
                                androidx.compose.material3.CircularProgressIndicator(
                                    color = com.example.ui.theme.DanteAccent,
                                    strokeWidth = 3.dp,
                                    modifier = Modifier.padding(end = 2.dp),
                                )
                                androidx.compose.material3.Text(
                                    "Mengimpor media...",
                                    color = com.example.ui.theme.DanteText,
                                )
                            }
                        }
                    }

                    SnackbarHost(
                        hostState = snackbarHostState,
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .windowInsetsPadding(WindowInsets.navigationBars)
                            .padding(bottom = 72.dp),
                    )
                }
            }
        }
    }
}
