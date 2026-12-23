package com.example.ui

import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Redo
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CenterFocusStrong
import androidx.compose.material.icons.rounded.ContentCut
import androidx.compose.material.icons.rounded.CropSquare
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.DoorFront
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.GridOn
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.MeetingRoom
import androidx.compose.material.icons.rounded.NearMe
import androidx.compose.material.icons.rounded.OpenInFull
import androidx.compose.material.icons.rounded.Rectangle
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Straighten
import androidx.compose.material.icons.rounded.Window
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.PlanExporter
import com.example.model.DimensionFormatter
import com.example.model.EditorTool
import com.example.model.RoomType

private data class ToolNavItem(
    val tool: EditorTool,
    val label: String,
    val contentDesc: String,
    val icon: ImageVector,
    val testTag: String
)

private val EditorTools = listOf(
    ToolNavItem(EditorTool.SELECT, "Select", "Select", Icons.Rounded.NearMe, "tool_select"),
    ToolNavItem(EditorTool.DRAW_ROOM, "Room", "Draw Room", Icons.Rounded.Rectangle, "tool_room"),
    ToolNavItem(EditorTool.PLACE_DOOR, "Door", "Door Selection", Icons.Rounded.DoorFront, "tool_door"),
    ToolNavItem(EditorTool.PLACE_WINDOW, "Window", "Place Window", Icons.Rounded.Window, "tool_window"),
    ToolNavItem(EditorTool.WALL_REMOVE, "Cut", "Wall Remove", Icons.Rounded.ContentCut, "tool_wall_remove"),
    ToolNavItem(EditorTool.WALL_EXTEND, "Extend", "Wall Extension", Icons.Rounded.OpenInFull, "tool_wall_extend"),
    ToolNavItem(EditorTool.MEASURE, "Measure", "Measure", Icons.Rounded.Straighten, "tool_measure")
)

@Composable
fun FloorPlanEditorScreen(
    viewModel: FloorPlanViewModel,
    onNavigateBack: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current

    if (onNavigateBack != null) {
        androidx.activity.compose.BackHandler(onBack = onNavigateBack)
    }

    var showRoomEditSheet by remember { mutableStateOf(false) }
    var showLandSheet by remember { mutableStateOf(false) }
    var showRoomBuilderSheet by remember { mutableStateOf(false) }
    var showPlansSheet by remember { mutableStateOf(false) }
    var canvasWidthPx by remember { mutableFloatStateOf(1080f) }
    var canvasHeightPx by remember { mutableFloatStateOf(1600f) }
    var basePxPerMeter by remember { mutableFloatStateOf(100f) }
    var didInitialFit by remember { mutableStateOf(false) }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val isExpandedLayout = maxWidth >= 720.dp

        Scaffold(
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            bottomBar = {
                if (!isExpandedLayout) {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.97f),
                        tonalElevation = 4.dp
                    ) {
                        EditorTools.forEach { item ->
                            NavigationBarItem(
                                selected = uiState.activeTool == item.tool,
                                onClick = { viewModel.selectTool(item.tool) },
                                icon = { Icon(item.icon, contentDescription = item.contentDesc) },
                                label = {
                                    Text(
                                        text = item.label,
                                        maxLines = 1,
                                        softWrap = false,
                                        fontSize = 10.sp,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                },
                                modifier = Modifier.testTag(item.testTag)
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (isExpandedLayout) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surface,
                        modifier = Modifier
                            .fillMaxHeight()
                            .statusBarsPadding()
                            .navigationBarsPadding()
                    ) {
                        Spacer(Modifier.height(12.dp))
                        EditorTools.forEach { item ->
                            NavigationRailItem(
                                selected = uiState.activeTool == item.tool,
                                onClick = { viewModel.selectTool(item.tool) },
                                icon = { Icon(item.icon, contentDescription = item.contentDesc) },
                                label = { Text(item.label, maxLines = 1) },
                                modifier = Modifier.testTag(item.testTag)
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                    // 1. Full-bleed interactive 2D drafting canvas
                    FloorPlanCanvas(
                        uiState = uiState,
                        onCanvasSizeMeasured = { w, h, basePx ->
                            canvasWidthPx = w
                            canvasHeightPx = h
                            basePxPerMeter = basePx
                            if (!didInitialFit) {
                                didInitialFit = true
                                viewModel.fitToPlan(w, h, basePx)
                            }
                        },
                        onTapWorld = { pt, rad -> viewModel.onCanvasTap(pt, rad) },
                        onDragStartWorld = { pt, rad -> viewModel.onDragStart(pt, rad) },
                        onDragMoveWorld = { delta, curr -> viewModel.onDragMove(delta, curr) },
                        onDragEndWorld = { viewModel.onDragEnd() },
                        isDraggingItem = { viewModel.isDraggingCanvasItem() },
                        onCameraTransform = { zoomDelta, panDelta ->
                            viewModel.updateCamera(zoomDelta, panDelta)
                        }
                    )

                    // 2. Top Drafting Header + Quick Land/Room Action Pills + Tool Context Strip
                    Column(
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .fillMaxWidth()
                            .statusBarsPadding()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        TopDraftingBar(
                            uiState = uiState,
                            onNavigateBack = onNavigateBack,
                            onUndo = viewModel::undo,
                            onRedo = viewModel::redo,
                            onToggleUnit = viewModel::toggleUnitSystem,
                            onToggleBlueprint = viewModel::toggleBlueprintMode,
                            onOpenPlans = { showPlansSheet = true }
                        )

                        QuickBuilderStrip(
                            uiState = uiState,
                            onOpenLandSheet = { showLandSheet = true },
                            onOpenRoomBuilder = { showRoomBuilderSheet = true }
                        )

                        ToolContextStrip(
                            uiState = uiState,
                            onSelectRoomType = viewModel::setActiveRoomType,
                            onDropQuickRoom = viewModel::addQuickRoom,
                            onOpenDoorPanel = viewModel::openDoorPanelForCreate,
                            onFinishWallExtend = viewModel::cancelWallExtend,
                            onDismissHint = viewModel::clearStatusBanner
                        )
                    }

                    // 3. Right-edge Camera & Grid Controls
                    Column(
                        modifier = Modifier
                            .align(Alignment.CenterEnd)
                            .padding(end = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        horizontalAlignment = Alignment.End
                    ) {
                        Surface(
                            shape = RoundedCornerShape(24.dp),
                            tonalElevation = 4.dp,
                            shadowElevation = 4.dp,
                            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f)
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                IconButton(
                                    onClick = viewModel::zoomIn,
                                    modifier = Modifier.testTag("zoom_in_button")
                                ) {
                                    Icon(Icons.Rounded.Add, contentDescription = "Zoom in")
                                }
                                IconButton(
                                    onClick = { viewModel.fitToPlan(canvasWidthPx, canvasHeightPx, basePxPerMeter) },
                                    modifier = Modifier.testTag("fit_plan_button")
                                ) {
                                    Icon(Icons.Rounded.CenterFocusStrong, contentDescription = "Fit plan to screen")
                                }
                                IconButton(
                                    onClick = viewModel::zoomOut,
                                    modifier = Modifier.testTag("zoom_out_button")
                                ) {
                                    Icon(Icons.Rounded.Remove, contentDescription = "Zoom out")
                                }
                            }
                        }

                        Surface(
                            shape = CircleShape,
                            tonalElevation = 4.dp,
                            shadowElevation = 4.dp,
                            color = if (uiState.snapToGrid) {
                                MaterialTheme.colorScheme.primaryContainer
                            } else {
                                MaterialTheme.colorScheme.surface.copy(alpha = 0.92f)
                            }
                        ) {
                            IconButton(
                                onClick = viewModel::toggleSnapToGrid,
                                modifier = Modifier.testTag("toggle_snap_button")
                            ) {
                                Icon(
                                    Icons.Rounded.GridOn,
                                    contentDescription = "Toggle grid snap",
                                    tint = if (uiState.snapToGrid) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    }
                                )
                            }
                        }
                    }

                    // 4. Bottom Docked Tool Panels & Contextual Selection Inspector (above Bottom Toolbar)
                    val showDoorPanel = uiState.isDoorPanelOpen
                    val showWallPanel = uiState.isWallRemovePanelOpen && !showDoorPanel
                    val showWallExtendPanel = uiState.isWallExtendPanelOpen && !showDoorPanel && !showWallPanel
                    val showSelectionBar = !showDoorPanel && !showWallPanel && !showWallExtendPanel && (
                        uiState.selectedRoom != null ||
                            uiState.selectedOpening != null ||
                            uiState.selectedDimension != null
                        )

                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 8.dp)
                    ) {
                        androidx.compose.animation.AnimatedVisibility(
                            visible = showDoorPanel,
                            enter = slideInVertically { it / 2 } + fadeIn(),
                            exit = slideOutVertically { it / 2 } + fadeOut()
                        ) {
                            DoorSelectionPanel(
                                activeKind = uiState.activeDoorKind,
                                activeWidthMeters = uiState.activeDoorWidthMeters,
                                swingInward = uiState.activeDoorSwingInward,
                                swingFlip = uiState.activeDoorSwingFlip,
                                editingOpening = uiState.editingOpening,
                                unitSystem = uiState.unitSystem,
                                onSelectKind = viewModel::setActiveDoorKind,
                                onClose = viewModel::closeDoorPanel,
                                onAddDoor = viewModel::armAddDoor,
                                onUpdateDoor = viewModel::applyDoorEdit,
                                onDeleteOpening = viewModel::deleteOpeningById
                            )
                        }

                        androidx.compose.animation.AnimatedVisibility(
                            visible = showWallPanel,
                            enter = slideInVertically { it / 2 } + fadeIn(),
                            exit = slideOutVertically { it / 2 } + fadeOut()
                        ) {
                            WallRemovePanel(
                                selectedTarget = uiState.selectedWallTarget,
                                unitSystem = uiState.unitSystem,
                                onRangeChange = viewModel::updateSelectedWallRange,
                                onRemoveClick = viewModel::removeSelectedWallSegment,
                                onCancelClick = viewModel::cancelWallRemove
                            )
                        }

                        androidx.compose.animation.AnimatedVisibility(
                            visible = showWallExtendPanel,
                            enter = slideInVertically { it / 2 } + fadeIn(),
                            exit = slideOutVertically { it / 2 } + fadeOut()
                        ) {
                            val t = uiState.extendWallTarget
                            val overlaps = t != null && com.example.model.PlanGeometry.overlapsExistingWall(
                                isHorizontal = t.isHorizontal,
                                coordMeters = t.coordMeters,
                                startMeters = t.previewStartMeters,
                                endMeters = t.previewEndMeters,
                                rooms = uiState.rooms,
                                removedWalls = uiState.removedWalls,
                                extendedWalls = uiState.extendedWalls
                            )
                            WallExtendPanel(
                                target = t,
                                overlapsExisting = overlaps,
                                unitSystem = uiState.unitSystem,
                                onDirectionChange = viewModel::setExtendWallDirection,
                                onLengthChange = viewModel::setExtendWallLength,
                                onExtendClick = viewModel::confirmExtendWall,
                                onCancelClick = viewModel::cancelWallExtend
                            )
                        }

                        androidx.compose.animation.AnimatedVisibility(
                            visible = showSelectionBar,
                            enter = slideInVertically { it / 2 } + fadeIn(),
                            exit = slideOutVertically { it / 2 } + fadeOut()
                        ) {
                            SelectedElementBar(
                                selectedRoom = uiState.selectedRoom,
                                selectedOpening = uiState.selectedOpening,
                                selectedDimension = uiState.selectedDimension,
                                unitSystem = uiState.unitSystem,
                                onEditRoomClick = { showRoomEditSheet = true },
                                onDuplicateRoomClick = viewModel::duplicateSelectedRoom,
                                onFlipDoorClick = viewModel::flipSelectedDoorSwing,
                                onChangeOpeningWidth = { newW ->
                                    val op = uiState.selectedOpening ?: return@SelectedElementBar
                                    viewModel.updateSelectedOpening(op.kind, newW, op.swingInward, op.swingFlip)
                                },
                                onCycleDoorKind = {
                                    val op = uiState.selectedOpening ?: return@SelectedElementBar
                                    viewModel.openDoorPanelForEdit(op)
                                },
                                onDeleteClick = viewModel::deleteSelection
                            )
                        }
                    }
                }
            }
        }
    }

    if (showLandSheet) {
        LandSizeBottomSheet(
            landSize = uiState.landSize,
            builtAreaSqMeters = uiState.totalAreaSqMeters,
            unitSystem = uiState.unitSystem,
            onDismiss = { showLandSheet = false },
            onApply = { w, l, show ->
                viewModel.updateLandSize(w, l, show)
                viewModel.fitToPlan(canvasWidthPx, canvasHeightPx, basePxPerMeter)
            }
        )
    }

    if (showRoomBuilderSheet) {
        RoomBuilderBottomSheet(
            unitSystem = uiState.unitSystem,
            onDismiss = { showRoomBuilderSheet = false },
            onAddRoom = { type, name, w, l, attachBath, bw, bl, corner ->
                viewModel.addConfiguredRoom(type, name, w, l, attachBath, bw, bl, corner)
            }
        )
    }

    if (showRoomEditSheet) {
        val room = uiState.selectedRoom
        if (room != null) {
            RoomEditorBottomSheet(
                room = room,
                unitSystem = uiState.unitSystem,
                onDismiss = { showRoomEditSheet = false },
                onApply = viewModel::updateSelectedRoom
            )
        } else {
            showRoomEditSheet = false
        }
    }

    if (showPlansSheet) {
        PlansAndExportSheet(
            planName = uiState.planName,
            savedPlans = uiState.savedPlans,
            onDismiss = { showPlansSheet = false },
            onRenamePlan = viewModel::updatePlanName,
            onSavePlan = viewModel::saveCurrentPlan,
            onLoadTemplate = { tpl ->
                viewModel.loadTemplate(tpl)
                viewModel.fitToPlan(canvasWidthPx, canvasHeightPx, basePxPerMeter)
            },
            onLoadSavedPlan = { meta ->
                viewModel.loadSavedPlan(meta)
                viewModel.fitToPlan(canvasWidthPx, canvasHeightPx, basePxPerMeter)
            },
            onDeleteSavedPlan = viewModel::deleteSavedPlan,
            onExportPng = { PlanExporter.sharePlanPng(context, uiState) },
            onExportJson = { PlanExporter.sharePlanJson(context, uiState, viewModel.exportPlanJson()) }
        )
    }
}

@Composable
private fun TopDraftingBar(
    uiState: FloorPlanUiState,
    onNavigateBack: (() -> Unit)?,
    onUndo: () -> Unit,
    onRedo: () -> Unit,
    onToggleUnit: () -> Unit,
    onToggleBlueprint: () -> Unit,
    onOpenPlans: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        tonalElevation = 5.dp,
        shadowElevation = 5.dp,
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = if (onNavigateBack != null) 4.dp else 14.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (onNavigateBack != null) {
                IconButton(
                    onClick = onNavigateBack,
                    modifier = Modifier.testTag("editor_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Back to Home"
                    )
                }
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = uiState.planName,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                val builtArea = DimensionFormatter.formatArea(uiState.totalAreaSqMeters, uiState.unitSystem)
                Text(
                    text = "${uiState.rooms.size} rooms • $builtArea",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Surface(
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.primaryContainer,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clip(RoundedCornerShape(10.dp))
                    .clickable(onClick = onToggleUnit)
                    .testTag("unit_toggle_button")
            ) {
                Box(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = uiState.unitSystem.shortLabel.uppercase(),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
            }

            IconButton(
                onClick = onUndo,
                enabled = uiState.canUndo,
                modifier = Modifier.testTag("undo_button")
            ) {
                Icon(Icons.AutoMirrored.Rounded.Undo, contentDescription = "Undo")
            }

            IconButton(
                onClick = onRedo,
                enabled = uiState.canRedo,
                modifier = Modifier.testTag("redo_button")
            ) {
                Icon(Icons.AutoMirrored.Rounded.Redo, contentDescription = "Redo")
            }

            IconButton(
                onClick = onToggleBlueprint,
                modifier = Modifier.testTag("blueprint_mode_button")
            ) {
                Icon(
                    imageVector = if (uiState.isBlueprintMode) Icons.Rounded.LightMode else Icons.Rounded.DarkMode,
                    contentDescription = "Toggle blueprint theme"
                )
            }

            IconButton(
                onClick = onOpenPlans,
                modifier = Modifier.testTag("open_plans_button")
            ) {
                Icon(Icons.Rounded.FolderOpen, contentDescription = "Templates and export")
            }
        }
    }
}

@Composable
private fun QuickBuilderStrip(
    uiState: FloorPlanUiState,
    onOpenLandSheet: () -> Unit,
    onOpenRoomBuilder: () -> Unit
) {
    val landW = DimensionFormatter.formatLengthCompact(uiState.landSize.widthMeters, uiState.unitSystem)
    val landL = DimensionFormatter.formatLengthCompact(uiState.landSize.heightMeters, uiState.unitSystem)
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Surface(
            shape = RoundedCornerShape(14.dp),
            tonalElevation = 4.dp,
            shadowElevation = 3.dp,
            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
            modifier = Modifier
                .weight(1f)
                .minimumInteractiveComponentSize()
                .clip(RoundedCornerShape(14.dp))
                .clickable(onClick = onOpenLandSheet)
                .testTag("land_size_button")
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 11.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Icon(
                    Icons.Rounded.CropSquare,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.tertiary,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = "Land: $landW × $landL",
                    style = MaterialTheme.typography.labelLarge,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        Surface(
            shape = RoundedCornerShape(14.dp),
            tonalElevation = 4.dp,
            shadowElevation = 3.dp,
            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.96f),
            modifier = Modifier
                .weight(1f)
                .minimumInteractiveComponentSize()
                .clip(RoundedCornerShape(14.dp))
                .clickable(onClick = onOpenRoomBuilder)
                .testTag("add_room_suite_button")
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 11.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Icon(
                    Icons.Rounded.MeetingRoom,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = "+ Room / Bath",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun ToolContextStrip(
    uiState: FloorPlanUiState,
    onSelectRoomType: (RoomType) -> Unit,
    onDropQuickRoom: (RoomType) -> Unit,
    onOpenDoorPanel: () -> Unit,
    onFinishWallExtend: () -> Unit,
    onDismissHint: () -> Unit
) {
    when (uiState.activeTool) {
        EditorTool.DRAW_ROOM -> {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(horizontal = 2.dp)
                ) {
                    items(RoomType.entries) { type ->
                        FilterChip(
                            selected = uiState.activeRoomType == type,
                            onClick = { onSelectRoomType(type) },
                            label = { Text(type.displayName) },
                            leadingIcon = {
                                Box(
                                    modifier = Modifier
                                        .size(10.dp)
                                        .clip(CircleShape)
                                        .background(type.accent)
                                )
                            }
                        )
                    }
                }
                HintBanner(
                    text = "Drag on grid to draw ${uiState.activeRoomType.displayName} • or tap +Drop",
                    actionLabel = "+ Drop",
                    onAction = { onDropQuickRoom(uiState.activeRoomType) }
                )
            }
        }

        EditorTool.PLACE_DOOR -> {
            if (!uiState.isDoorPanelOpen) {
                val widthLabel = DimensionFormatter.formatLengthCompact(uiState.activeDoorWidthMeters, uiState.unitSystem)
                HintBanner(
                    text = "Tap or drag along any wall to place ${uiState.activeDoorKind.label} ($widthLabel)",
                    actionLabel = "Doors",
                    onAction = onOpenDoorPanel
                )
            }
        }

        EditorTool.PLACE_WINDOW -> {
            HintBanner(text = "Tap on any room wall to place a window")
        }

        EditorTool.WALL_REMOVE -> {
            val banner = uiState.statusBanner
            if (banner != null) {
                HintBanner(text = banner, actionLabel = "OK", onAction = onDismissHint)
            } else if (uiState.selectedWallTarget == null) {
                HintBanner(text = "Tap or drag along a wall in the plan to select its removal length")
            }
        }

        EditorTool.WALL_EXTEND -> {
            val banner = uiState.statusBanner
            if (banner != null) {
                HintBanner(text = banner, actionLabel = "Done", onAction = onFinishWallExtend)
            } else if (uiState.extendWallTarget == null) {
                HintBanner(text = "Tap a wall end to extend, or drag from a corner to draw a wall extension")
            }
        }

        EditorTool.MEASURE -> {
            HintBanner(text = "Drag between corners or grid points to measure distance")
        }

        EditorTool.SELECT -> {
            uiState.statusBanner?.let { banner ->
                HintBanner(text = banner, actionLabel = "OK", onAction = onDismissHint)
            }
        }
    }
}

@Composable
private fun HintBanner(
    text: String,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.94f),
        tonalElevation = 2.dp
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = text,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSecondaryContainer,
                modifier = Modifier.weight(1f, fill = false)
            )
            if (actionLabel != null && onAction != null) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(8.dp))
                        .clickable(onClick = onAction)
                        .testTag("hint_action_button")
                ) {
                    Text(
                        text = actionLabel,
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSecondary,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }
            }
        }
    }
}
