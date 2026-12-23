package com.example.ui

import android.app.Application
import androidx.compose.ui.geometry.Offset
import androidx.lifecycle.AndroidViewModel
import com.example.data.PlanGenerator
import com.example.data.PlanRepository
import com.example.data.PlanTemplate
import com.example.data.PlanTemplates
import com.example.data.SavedPlanMeta
import com.example.model.AttachedBathCorner
import com.example.model.DimensionFormatter
import com.example.model.DimensionLine
import com.example.model.EditorTool
import com.example.model.HouseRequirements
import com.example.model.LandSize
import com.example.model.OpeningItem
import com.example.model.OpeningKind
import com.example.model.PlanGeometry
import com.example.model.PlanSnapshot
import com.example.model.ResizeHandle
import com.example.model.RoomItem
import com.example.model.RoomType
import com.example.model.Selection
import com.example.model.UnitSystem
import com.example.model.WallSide
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.util.UUID
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

data class DraftPreviewRoom(
    val x: Float,
    val y: Float,
    val width: Float,
    val height: Float
)

data class DraftPreviewMeasure(
    val start: Offset,
    val end: Offset
)

data class FloorPlanUiState(
    val planName: String = "2BHK Modern Residence",
    val requirements: HouseRequirements = HouseRequirements(),
    val landSize: LandSize = LandSize(),
    val rooms: List<RoomItem> = emptyList(),
    val openings: List<OpeningItem> = emptyList(),
    val dimensions: List<DimensionLine> = emptyList(),
    val activeTool: EditorTool = EditorTool.SELECT,
    val activeRoomType: RoomType = RoomType.HALL,
    val activeDoorKind: OpeningKind = OpeningKind.DOOR_SINGLE,
    val selection: Selection = Selection.None,
    val unitSystem: UnitSystem = UnitSystem.FEET,
    val snapToGrid: Boolean = true,
    val showGrid: Boolean = true,
    val showRoomDimensions: Boolean = true,
    val isBlueprintMode: Boolean = false,
    val zoom: Float = 0.85f,
    val panOffset: Offset = Offset.Zero,
    val draftRoom: DraftPreviewRoom? = null,
    val draftMeasure: DraftPreviewMeasure? = null,
    val canUndo: Boolean = false,
    val canRedo: Boolean = false,
    val savedPlans: List<SavedPlanMeta> = emptyList(),
    val statusBanner: String? = null
) {
    val totalAreaSqMeters: Float get() = rooms.sumOf { it.areaSqMeters.toDouble() }.toFloat()

    val selectedRoom: RoomItem?
        get() = (selection as? Selection.Room)?.let { sel -> rooms.find { it.id == sel.id } }

    val selectedOpening: OpeningItem?
        get() = (selection as? Selection.Opening)?.let { sel -> openings.find { it.id == sel.id } }

    val selectedDimension: DimensionLine?
        get() = (selection as? Selection.Dimension)?.let { sel -> dimensions.find { it.id == sel.id } }
}

class FloorPlanViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = PlanRepository(application.applicationContext)
    private val undoStack = ArrayDeque<PlanSnapshot>()
    private val redoStack = ArrayDeque<PlanSnapshot>()

    private var dragSnapshotBefore: PlanSnapshot? = null
    private var dragRoomStart: RoomItem? = null
    private var dragAccumulatedWorld = Offset.Zero
    private var activeResizeHandle: ResizeHandle? = null
    private var drawStartWorld: Offset? = null
    private var measureStartWorld: Offset? = null

    private val _uiState = MutableStateFlow(FloorPlanUiState())
    val uiState: StateFlow<FloorPlanUiState> = _uiState.asStateFlow()

    init {
        val initial = PlanTemplates.twoBhkResidence()
        _uiState.update {
            it.copy(
                planName = initial.planName,
                landSize = initial.landSize,
                rooms = initial.rooms,
                openings = initial.openings,
                dimensions = initial.dimensions,
                savedPlans = repository.listSavedPlans()
            )
        }
    }

    private fun currentSnapshot(): PlanSnapshot {
        val s = _uiState.value
        return PlanSnapshot(
            planName = s.planName,
            landSize = s.landSize,
            rooms = s.rooms,
            openings = s.openings,
            dimensions = s.dimensions
        )
    }

    private fun pushUndoSnapshot(snapshot: PlanSnapshot) {
        undoStack.addLast(snapshot)
        if (undoStack.size > 50) undoStack.removeFirst()
        redoStack.clear()
        _uiState.update {
            it.copy(canUndo = undoStack.isNotEmpty(), canRedo = false)
        }
    }

    private fun applySnapshot(snapshot: PlanSnapshot, clearSelection: Boolean = true) {
        _uiState.update {
            it.copy(
                planName = snapshot.planName,
                landSize = snapshot.landSize,
                rooms = snapshot.rooms,
                openings = snapshot.openings,
                dimensions = snapshot.dimensions,
                selection = if (clearSelection) Selection.None else it.selection,
                canUndo = undoStack.isNotEmpty(),
                canRedo = redoStack.isNotEmpty()
            )
        }
    }

    fun undo() {
        val prev = undoStack.removeLastOrNull() ?: return
        redoStack.addLast(currentSnapshot())
        applySnapshot(prev)
    }

    fun redo() {
        val next = redoStack.removeLastOrNull() ?: return
        undoStack.addLast(currentSnapshot())
        applySnapshot(next)
    }

    fun updateRequirements(transform: (HouseRequirements) -> HouseRequirements) {
        _uiState.update { it.copy(requirements = transform(it.requirements)) }
    }

    fun generatePlanFromRequirements() {
        val state = _uiState.value
        val generated = PlanGenerator.generateFromRequirements(state.requirements, state.unitSystem)
        undoStack.clear()
        redoStack.clear()
        _uiState.update {
            it.copy(
                planName = generated.planName,
                landSize = generated.landSize,
                rooms = generated.rooms,
                openings = generated.openings,
                dimensions = generated.dimensions,
                selection = Selection.None,
                activeTool = EditorTool.SELECT,
                canUndo = false,
                canRedo = false,
                statusBanner = "Generated ${generated.planName}"
            )
        }
    }

    fun toggleFavoriteSavedPlan(meta: SavedPlanMeta) {
        repository.toggleFavorite(meta.fileName)
        _uiState.update { it.copy(savedPlans = repository.listSavedPlans()) }
    }

    fun updateLandSize(widthMeters: Float, heightMeters: Float, showBoundary: Boolean = true) {
        pushUndoSnapshot(currentSnapshot())
        val updatedLand = LandSize(
            widthMeters = widthMeters.coerceIn(2.0f, 100.0f),
            heightMeters = heightMeters.coerceIn(2.0f, 100.0f),
            showBoundary = showBoundary
        )
        _uiState.update {
            it.copy(
                landSize = updatedLand,
                statusBanner = "Land size set to ${
                    DimensionFormatter.formatLengthCompact(updatedLand.widthMeters, it.unitSystem)
                } × ${
                    DimensionFormatter.formatLengthCompact(updatedLand.heightMeters, it.unitSystem)
                }"
            )
        }
    }

    fun selectTool(tool: EditorTool) {
        _uiState.update {
            it.copy(
                activeTool = tool,
                draftRoom = null,
                draftMeasure = null,
                statusBanner = null
            )
        }
    }

    fun setActiveRoomType(type: RoomType) {
        _uiState.update { it.copy(activeRoomType = type) }
    }

    fun setActiveDoorKind(kind: OpeningKind) {
        _uiState.update { it.copy(activeDoorKind = kind) }
    }

    fun toggleUnitSystem() {
        _uiState.update {
            val next = if (it.unitSystem == UnitSystem.FEET) UnitSystem.METERS else UnitSystem.FEET
            it.copy(unitSystem = next)
        }
    }

    fun toggleSnapToGrid() {
        _uiState.update { it.copy(snapToGrid = !it.snapToGrid) }
    }

    fun toggleShowGrid() {
        _uiState.update { it.copy(showGrid = !it.showGrid) }
    }

    fun toggleShowRoomDimensions() {
        _uiState.update { it.copy(showRoomDimensions = !it.showRoomDimensions) }
    }

    fun toggleBlueprintMode() {
        _uiState.update { it.copy(isBlueprintMode = !it.isBlueprintMode) }
    }

    fun clearStatusBanner() {
        _uiState.update { it.copy(statusBanner = null) }
    }

    fun updateCamera(zoomDelta: Float, panDeltaScreen: Offset) {
        _uiState.update { state ->
            val newZoom = (state.zoom * zoomDelta).coerceIn(0.30f, 3.2f)
            state.copy(
                zoom = newZoom,
                panOffset = state.panOffset + panDeltaScreen
            )
        }
    }

    fun zoomIn() {
        _uiState.update { it.copy(zoom = (it.zoom * 1.22f).coerceIn(0.30f, 3.2f)) }
    }

    fun zoomOut() {
        _uiState.update { it.copy(zoom = (it.zoom / 1.22f).coerceIn(0.30f, 3.2f)) }
    }

    fun fitToPlan(canvasWidthPx: Float, canvasHeightPx: Float, basePxPerMeter: Float) {
        val state = _uiState.value
        val bounds = PlanGeometry.computePlanBounds(state.rooms, state.dimensions, state.landSize)
        val availW = (canvasWidthPx * 0.76f).coerceAtLeast(120f)
        val availH = (canvasHeightPx * 0.62f).coerceAtLeast(120f)
        val zoomX = availW / (bounds.width * basePxPerMeter)
        val zoomY = availH / (bounds.height * basePxPerMeter)
        val targetZoom = min(zoomX, zoomY).coerceIn(0.35f, 1.8f)
        val pxPerMeter = basePxPerMeter * targetZoom
        val panX = -bounds.centerX * pxPerMeter
        val panY = -bounds.centerY * pxPerMeter
        _uiState.update {
            it.copy(zoom = targetZoom, panOffset = Offset(panX, panY))
        }
    }

    fun clearSelection() {
        _uiState.update { it.copy(selection = Selection.None) }
    }

    fun onCanvasTap(worldPoint: Offset, hitRadiusMeters: Float) {
        val state = _uiState.value
        when (state.activeTool) {
            EditorTool.SELECT -> {
                val op = PlanGeometry.hitTestOpening(worldPoint, state.rooms, state.openings, hitRadiusMeters)
                if (op != null) {
                    _uiState.update { it.copy(selection = Selection.Opening(op.id)) }
                    return
                }
                val dim = PlanGeometry.hitTestDimension(worldPoint, state.dimensions, hitRadiusMeters)
                if (dim != null) {
                    _uiState.update { it.copy(selection = Selection.Dimension(dim.id)) }
                    return
                }
                val room = PlanGeometry.hitTestRoom(worldPoint, state.rooms)
                if (room != null) {
                    _uiState.update { it.copy(selection = Selection.Room(room.id)) }
                    return
                }
                _uiState.update { it.copy(selection = Selection.None) }
            }

            EditorTool.PLACE_DOOR -> {
                placeOpeningNear(worldPoint, state.activeDoorKind, hitRadiusMeters.coerceAtLeast(0.85f))
            }

            EditorTool.PLACE_WINDOW -> {
                placeOpeningNear(worldPoint, OpeningKind.WINDOW, hitRadiusMeters.coerceAtLeast(0.85f))
            }

            EditorTool.DRAW_ROOM -> {
                val room = PlanGeometry.hitTestRoom(worldPoint, state.rooms)
                if (room != null) {
                    _uiState.update { it.copy(selection = Selection.Room(room.id)) }
                } else {
                    _uiState.update { it.copy(statusBanner = "Drag on the grid to draw a room") }
                }
            }

            EditorTool.MEASURE -> {
                _uiState.update { it.copy(statusBanner = "Drag between two points to measure") }
            }
        }
    }

    private fun placeOpeningNear(worldPoint: Offset, kind: OpeningKind, maxDist: Float) {
        val state = _uiState.value
        if (state.rooms.isEmpty()) {
            _uiState.update { it.copy(statusBanner = "Draw a room first before placing openings") }
            return
        }
        val snap = PlanGeometry.findNearestWall(worldPoint, state.rooms, maxDist)
        if (snap == null) {
            _uiState.update { it.copy(statusBanner = "Tap closer to a room wall to place") }
            return
        }
        val defaultWidth = when (kind) {
            OpeningKind.DOOR_SINGLE -> 0.9f
            OpeningKind.DOOR_DOUBLE -> 1.5f
            OpeningKind.DOOR_SLIDING -> 1.6f
            OpeningKind.WINDOW -> 1.4f
        }
        pushUndoSnapshot(currentSnapshot())
        val newOpening = OpeningItem(
            id = "op_${UUID.randomUUID().toString().take(8)}",
            roomId = snap.roomId,
            wallSide = snap.wallSide,
            offsetRatio = snap.offsetRatio,
            widthMeters = defaultWidth,
            kind = kind
        )
        _uiState.update {
            it.copy(
                openings = it.openings + newOpening,
                selection = Selection.Opening(newOpening.id),
                statusBanner = null
            )
        }
    }

    fun onDragStart(worldPoint: Offset, hitRadiusMeters: Float) {
        val state = _uiState.value
        dragSnapshotBefore = null
        dragRoomStart = null
        dragAccumulatedWorld = Offset.Zero
        activeResizeHandle = null
        drawStartWorld = null
        measureStartWorld = null

        when (state.activeTool) {
            EditorTool.SELECT -> {
                val selectedRoom = state.selectedRoom
                if (selectedRoom != null) {
                    val handle = PlanGeometry.hitTestHandle(worldPoint, selectedRoom, hitRadiusMeters)
                    if (handle != null) {
                        activeResizeHandle = handle
                        dragRoomStart = selectedRoom
                        dragSnapshotBefore = currentSnapshot()
                        return
                    }
                }

                val hitOpening = PlanGeometry.hitTestOpening(worldPoint, state.rooms, state.openings, hitRadiusMeters)
                if (hitOpening != null) {
                    _uiState.update { it.copy(selection = Selection.Opening(hitOpening.id)) }
                    dragSnapshotBefore = currentSnapshot()
                    return
                }

                val hitRoom = PlanGeometry.hitTestRoom(worldPoint, state.rooms)
                if (hitRoom != null) {
                    _uiState.update { it.copy(selection = Selection.Room(hitRoom.id)) }
                    dragRoomStart = hitRoom
                    dragSnapshotBefore = currentSnapshot()
                    return
                }
            }

            EditorTool.DRAW_ROOM -> {
                val snapped = Offset(
                    DimensionFormatter.snapValue(worldPoint.x, state.unitSystem, state.snapToGrid),
                    DimensionFormatter.snapValue(worldPoint.y, state.unitSystem, state.snapToGrid)
                )
                drawStartWorld = snapped
                _uiState.update {
                    it.copy(draftRoom = DraftPreviewRoom(snapped.x, snapped.y, 0f, 0f))
                }
            }

            EditorTool.MEASURE -> {
                val snapped = PlanGeometry.snapToRoomCornerOrGrid(
                    worldPoint = worldPoint,
                    rooms = state.rooms,
                    unit = state.unitSystem,
                    snapEnabled = state.snapToGrid
                )
                measureStartWorld = snapped
                _uiState.update {
                    it.copy(draftMeasure = DraftPreviewMeasure(snapped, snapped))
                }
            }

            EditorTool.PLACE_DOOR, EditorTool.PLACE_WINDOW -> Unit
        }
    }

    fun onDragMove(worldDelta: Offset, currentWorldPoint: Offset) {
        val state = _uiState.value
        when (state.activeTool) {
            EditorTool.SELECT -> {
                val selOpening = state.selectedOpening
                if (selOpening != null && dragSnapshotBefore != null && dragRoomStart == null) {
                    val hostRoom = state.rooms.find { it.id == selOpening.roomId } ?: return
                    val newRatio = PlanGeometry.projectPointToWallRatio(
                        currentWorldPoint,
                        hostRoom,
                        selOpening.wallSide
                    )
                    _uiState.update { s ->
                        s.copy(
                            openings = s.openings.map {
                                if (it.id == selOpening.id) it.copy(offsetRatio = newRatio) else it
                            }
                        )
                    }
                    return
                }

                val baseRoom = dragRoomStart ?: return
                dragAccumulatedWorld += worldDelta

                val handle = activeResizeHandle
                if (handle != null) {
                    val minSize = 1.0f
                    var left = baseRoom.x
                    var top = baseRoom.y
                    var right = baseRoom.right
                    var bottom = baseRoom.bottom

                    when (handle) {
                        ResizeHandle.TOP_LEFT -> {
                            left = DimensionFormatter.snapValue(
                                min(baseRoom.x + dragAccumulatedWorld.x, right - minSize),
                                state.unitSystem,
                                state.snapToGrid
                            )
                            top = DimensionFormatter.snapValue(
                                min(baseRoom.y + dragAccumulatedWorld.y, bottom - minSize),
                                state.unitSystem,
                                state.snapToGrid
                            )
                        }
                        ResizeHandle.TOP_RIGHT -> {
                            right = DimensionFormatter.snapValue(
                                max(baseRoom.right + dragAccumulatedWorld.x, left + minSize),
                                state.unitSystem,
                                state.snapToGrid
                            )
                            top = DimensionFormatter.snapValue(
                                min(baseRoom.y + dragAccumulatedWorld.y, bottom - minSize),
                                state.unitSystem,
                                state.snapToGrid
                            )
                        }
                        ResizeHandle.BOTTOM_LEFT -> {
                            left = DimensionFormatter.snapValue(
                                min(baseRoom.x + dragAccumulatedWorld.x, right - minSize),
                                state.unitSystem,
                                state.snapToGrid
                            )
                            bottom = DimensionFormatter.snapValue(
                                max(baseRoom.bottom + dragAccumulatedWorld.y, top + minSize),
                                state.unitSystem,
                                state.snapToGrid
                            )
                        }
                        ResizeHandle.BOTTOM_RIGHT -> {
                            right = DimensionFormatter.snapValue(
                                max(baseRoom.right + dragAccumulatedWorld.x, left + minSize),
                                state.unitSystem,
                                state.snapToGrid
                            )
                            bottom = DimensionFormatter.snapValue(
                                max(baseRoom.bottom + dragAccumulatedWorld.y, top + minSize),
                                state.unitSystem,
                                state.snapToGrid
                            )
                        }
                    }

                    val updated = baseRoom.copy(
                        x = left,
                        y = top,
                        width = (right - left).coerceAtLeast(minSize),
                        height = (bottom - top).coerceAtLeast(minSize)
                    )
                    _uiState.update { s ->
                        s.copy(rooms = s.rooms.map { if (it.id == updated.id) updated else it })
                    }
                } else {
                    val newX = DimensionFormatter.snapValue(
                        baseRoom.x + dragAccumulatedWorld.x,
                        state.unitSystem,
                        state.snapToGrid
                    )
                    val newY = DimensionFormatter.snapValue(
                        baseRoom.y + dragAccumulatedWorld.y,
                        state.unitSystem,
                        state.snapToGrid
                    )
                    val updated = baseRoom.copy(x = newX, y = newY)
                    _uiState.update { s ->
                        s.copy(rooms = s.rooms.map { if (it.id == updated.id) updated else it })
                    }
                }
            }

            EditorTool.DRAW_ROOM -> {
                val start = drawStartWorld ?: return
                val endX = DimensionFormatter.snapValue(currentWorldPoint.x, state.unitSystem, state.snapToGrid)
                val endY = DimensionFormatter.snapValue(currentWorldPoint.y, state.unitSystem, state.snapToGrid)
                val left = min(start.x, endX)
                val top = min(start.y, endY)
                val width = abs(endX - start.x)
                val height = abs(endY - start.y)
                _uiState.update {
                    it.copy(draftRoom = DraftPreviewRoom(left, top, width, height))
                }
            }

            EditorTool.MEASURE -> {
                val start = measureStartWorld ?: return
                var end = PlanGeometry.snapToRoomCornerOrGrid(
                    worldPoint = currentWorldPoint,
                    rooms = state.rooms,
                    unit = state.unitSystem,
                    snapEnabled = state.snapToGrid
                )
                end = PlanGeometry.snapOrthogonalIfClose(start, end)
                _uiState.update {
                    it.copy(draftMeasure = DraftPreviewMeasure(start, end))
                }
            }

            EditorTool.PLACE_DOOR, EditorTool.PLACE_WINDOW -> Unit
        }
    }

    fun onDragEnd() {
        val state = _uiState.value
        when (state.activeTool) {
            EditorTool.SELECT -> {
                val before = dragSnapshotBefore
                if (before != null && before != currentSnapshot()) {
                    pushUndoSnapshot(before)
                }
            }

            EditorTool.DRAW_ROOM -> {
                val draft = state.draftRoom
                if (draft != null && draft.width >= 0.75f && draft.height >= 0.75f) {
                    pushUndoSnapshot(currentSnapshot())
                    val count = state.rooms.count { it.type == state.activeRoomType } + 1
                    val roomName = if (count == 1) {
                        state.activeRoomType.displayName
                    } else {
                        "${state.activeRoomType.displayName} $count"
                    }
                    val newRoom = RoomItem(
                        id = "rm_${UUID.randomUUID().toString().take(8)}",
                        name = roomName,
                        type = state.activeRoomType,
                        x = draft.x,
                        y = draft.y,
                        width = draft.width,
                        height = draft.height
                    )
                    _uiState.update {
                        it.copy(
                            rooms = it.rooms + newRoom,
                            selection = Selection.Room(newRoom.id),
                            draftRoom = null,
                            activeTool = EditorTool.SELECT
                        )
                    }
                } else {
                    _uiState.update { it.copy(draftRoom = null) }
                }
            }

            EditorTool.MEASURE -> {
                val draft = state.draftMeasure
                if (draft != null) {
                    val dim = DimensionLine(
                        id = "dm_${UUID.randomUUID().toString().take(8)}",
                        startX = draft.start.x,
                        startY = draft.start.y,
                        endX = draft.end.x,
                        endY = draft.end.y
                    )
                    if (dim.lengthMeters >= 0.25f) {
                        pushUndoSnapshot(currentSnapshot())
                        _uiState.update {
                            it.copy(
                                dimensions = it.dimensions + dim,
                                selection = Selection.Dimension(dim.id),
                                draftMeasure = null
                            )
                        }
                    } else {
                        _uiState.update { it.copy(draftMeasure = null) }
                    }
                }
            }

            EditorTool.PLACE_DOOR, EditorTool.PLACE_WINDOW -> Unit
        }

        dragSnapshotBefore = null
        dragRoomStart = null
        dragAccumulatedWorld = Offset.Zero
        activeResizeHandle = null
        drawStartWorld = null
        measureStartWorld = null
    }

    fun isDraggingCanvasItem(): Boolean {
        val state = _uiState.value
        return when (state.activeTool) {
            EditorTool.DRAW_ROOM -> drawStartWorld != null
            EditorTool.MEASURE -> measureStartWorld != null
            EditorTool.SELECT -> dragSnapshotBefore != null
            else -> false
        }
    }

    fun addQuickRoom(type: RoomType) {
        val (w, h) = when (type) {
            RoomType.HALL -> 4.877f to 3.658f     // 16' x 12'
            RoomType.LIVING -> 5.0f to 4.0f
            RoomType.BEDROOM -> 3.658f to 3.658f  // 12' x 12'
            RoomType.KITCHEN -> 3.048f to 3.048f  // 10' x 10'
            RoomType.BATHROOM -> 2.134f to 1.829f // 7' x 6'
            RoomType.DINING -> 3.5f to 3.25f
            RoomType.STUDY -> 3.25f to 3.0f
            RoomType.BALCONY -> 4.0f to 1.75f
            RoomType.HALLWAY -> 4.0f to 1.5f
            RoomType.POOJA -> 1.829f to 1.524f    // 6' x 5'
            RoomType.PARKING -> 3.048f to 4.877f  // 10' x 16'
            RoomType.GARDEN -> 4.0f to 2.5f
            RoomType.STORE -> 2.134f to 2.134f    // 7' x 7'
        }
        addConfiguredRoom(
            type = type,
            name = "",
            widthMeters = w,
            heightMeters = h,
            attachBathroom = false,
            bathWidthMeters = 0f,
            bathHeightMeters = 0f,
            bathCorner = AttachedBathCorner.BOTTOM_RIGHT
        )
    }

    fun addConfiguredRoom(
        type: RoomType,
        name: String,
        widthMeters: Float,
        heightMeters: Float,
        attachBathroom: Boolean = false,
        bathWidthMeters: Float = 1.829f,
        bathHeightMeters: Float = 1.524f,
        bathCorner: AttachedBathCorner = AttachedBathCorner.BOTTOM_RIGHT
    ) {
        val state = _uiState.value
        pushUndoSnapshot(currentSnapshot())

        val safeW = widthMeters.coerceIn(1.0f, 30.0f)
        val safeH = heightMeters.coerceIn(1.0f, 30.0f)

        val nextPos = computeNextRoomPosition(state, safeW, safeH)
        val count = state.rooms.count { it.type == type } + 1
        val finalName = name.ifBlank {
            if (count == 1) type.displayName else "${type.displayName} $count"
        }

        val mainRoom = RoomItem(
            id = "rm_${UUID.randomUUID().toString().take(8)}",
            name = finalName,
            type = type,
            x = nextPos.x,
            y = nextPos.y,
            width = safeW,
            height = safeH
        )

        val newRooms = mutableListOf(mainRoom)
        val newOpenings = mutableListOf<OpeningItem>()

        if (attachBathroom) {
            val maxBathW = (safeW - 0.6f).coerceAtLeast(1.0f)
            val maxBathH = (safeH - 0.6f).coerceAtLeast(1.0f)
            val bw = bathWidthMeters.coerceIn(1.0f, maxBathW)
            val bh = bathHeightMeters.coerceIn(1.0f, maxBathH)

            val (bx, by, doorWall) = when (bathCorner) {
                AttachedBathCorner.BOTTOM_RIGHT -> Triple(
                    mainRoom.right - bw,
                    mainRoom.bottom - bh,
                    WallSide.LEFT
                )
                AttachedBathCorner.TOP_RIGHT -> Triple(
                    mainRoom.right - bw,
                    mainRoom.y,
                    WallSide.LEFT
                )
                AttachedBathCorner.BOTTOM_LEFT -> Triple(
                    mainRoom.x,
                    mainRoom.bottom - bh,
                    WallSide.RIGHT
                )
                AttachedBathCorner.TOP_LEFT -> Triple(
                    mainRoom.x,
                    mainRoom.y,
                    WallSide.RIGHT
                )
            }

            val bathRoom = RoomItem(
                id = "rm_${UUID.randomUUID().toString().take(8)}",
                name = "Attached Bath",
                type = RoomType.BATHROOM,
                x = bx,
                y = by,
                width = bw,
                height = bh
            )
            val bathDoor = OpeningItem(
                id = "op_${UUID.randomUUID().toString().take(8)}",
                roomId = bathRoom.id,
                wallSide = doorWall,
                offsetRatio = 0.5f,
                widthMeters = min(0.76f, (bh - 0.25f).coerceAtLeast(0.55f)),
                kind = OpeningKind.DOOR_SINGLE,
                swingInward = true
            )
            newRooms.add(bathRoom)
            newOpenings.add(bathDoor)
        }

        _uiState.update {
            it.copy(
                rooms = it.rooms + newRooms,
                openings = it.openings + newOpenings,
                selection = Selection.Room(mainRoom.id),
                activeTool = EditorTool.SELECT,
                statusBanner = if (attachBathroom) {
                    "Added $finalName with Attached Bath"
                } else {
                    "Added $finalName"
                }
            )
        }
    }

    private fun computeNextRoomPosition(
        state: FloorPlanUiState,
        newWidth: Float,
        newHeight: Float
    ): Offset {
        if (state.rooms.isEmpty()) {
            return Offset(0f, 0f)
        }
        val maxExistingRight = state.rooms.maxOf { it.right }
        val maxExistingBottom = state.rooms.maxOf { it.bottom }
        val minExistingTop = state.rooms.minOf { it.y }

        // Prefer placing inside Land boundary if room fits cleanly beside existing rooms
        val landW = state.landSize.widthMeters
        if (maxExistingRight + newWidth <= landW + 0.5f) {
            return Offset(
                DimensionFormatter.snapValue(maxExistingRight, state.unitSystem, state.snapToGrid),
                DimensionFormatter.snapValue(minExistingTop, state.unitSystem, state.snapToGrid)
            )
        }
        // Otherwise place cleanly in a new row below existing rooms
        return Offset(
            0f,
            DimensionFormatter.snapValue(maxExistingBottom, state.unitSystem, state.snapToGrid)
        )
    }

    fun updateSelectedRoom(name: String, type: RoomType, widthMeters: Float, heightMeters: Float) {
        val sel = _uiState.value.selectedRoom ?: return
        pushUndoSnapshot(currentSnapshot())
        val updated = sel.copy(
            name = name.ifBlank { type.displayName },
            type = type,
            width = widthMeters.coerceIn(1.0f, 30.0f),
            height = heightMeters.coerceIn(1.0f, 30.0f)
        )
        _uiState.update { s ->
            s.copy(rooms = s.rooms.map { if (it.id == updated.id) updated else it })
        }
    }

    fun duplicateSelectedRoom() {
        val sel = _uiState.value.selectedRoom ?: return
        pushUndoSnapshot(currentSnapshot())
        val copyRoom = sel.copy(
            id = "rm_${UUID.randomUUID().toString().take(8)}",
            name = "${sel.name} Copy",
            x = sel.x + sel.width + 0.25f
        )
        _uiState.update {
            it.copy(
                rooms = it.rooms + copyRoom,
                selection = Selection.Room(copyRoom.id)
            )
        }
    }

    fun updateSelectedOpening(kind: OpeningKind, widthMeters: Float, swingInward: Boolean, swingFlip: Boolean) {
        val sel = _uiState.value.selectedOpening ?: return
        pushUndoSnapshot(currentSnapshot())
        val updated = sel.copy(
            kind = kind,
            widthMeters = widthMeters.coerceIn(0.5f, 3.6f),
            swingInward = swingInward,
            swingFlip = swingFlip
        )
        _uiState.update { s ->
            s.copy(openings = s.openings.map { if (it.id == updated.id) updated else it })
        }
    }

    fun flipSelectedDoorSwing() {
        val sel = _uiState.value.selectedOpening ?: return
        pushUndoSnapshot(currentSnapshot())
        val nextInward = if (!sel.swingFlip) sel.swingInward else !sel.swingInward
        val nextFlip = !sel.swingFlip
        val updated = sel.copy(swingInward = nextInward, swingFlip = nextFlip)
        _uiState.update { s ->
            s.copy(openings = s.openings.map { if (it.id == updated.id) updated else it })
        }
    }

    fun deleteSelection() {
        val state = _uiState.value
        when (val sel = state.selection) {
            Selection.None -> return
            is Selection.Room -> {
                pushUndoSnapshot(currentSnapshot())
                _uiState.update { s ->
                    s.copy(
                        rooms = s.rooms.filterNot { it.id == sel.id },
                        openings = s.openings.filterNot { it.roomId == sel.id },
                        selection = Selection.None
                    )
                }
            }
            is Selection.Opening -> {
                pushUndoSnapshot(currentSnapshot())
                _uiState.update { s ->
                    s.copy(
                        openings = s.openings.filterNot { it.id == sel.id },
                        selection = Selection.None
                    )
                }
            }
            is Selection.Dimension -> {
                pushUndoSnapshot(currentSnapshot())
                _uiState.update { s ->
                    s.copy(
                        dimensions = s.dimensions.filterNot { it.id == sel.id },
                        selection = Selection.None
                    )
                }
            }
        }
    }

    fun updatePlanName(newName: String) {
        _uiState.update { it.copy(planName = newName.ifBlank { "Untitled Floor Plan" }) }
    }

    fun loadTemplate(template: PlanTemplate) {
        pushUndoSnapshot(currentSnapshot())
        val snap = template.snapshot
        _uiState.update {
            it.copy(
                planName = snap.planName,
                landSize = snap.landSize,
                rooms = snap.rooms,
                openings = snap.openings,
                dimensions = snap.dimensions,
                selection = Selection.None,
                panOffset = Offset.Zero,
                zoom = 0.85f,
                statusBanner = "Loaded ${template.title}"
            )
        }
    }

    fun saveCurrentPlan() {
        val snap = currentSnapshot()
        repository.savePlan(snap)
        _uiState.update {
            it.copy(
                savedPlans = repository.listSavedPlans(),
                statusBanner = "Saved \"${snap.planName}\""
            )
        }
    }

    fun loadSavedPlan(meta: SavedPlanMeta) {
        val snap = repository.loadPlan(meta.fileName) ?: return
        pushUndoSnapshot(currentSnapshot())
        _uiState.update {
            it.copy(
                planName = snap.planName,
                landSize = snap.landSize,
                rooms = snap.rooms,
                openings = snap.openings,
                dimensions = snap.dimensions,
                selection = Selection.None,
                statusBanner = "Opened \"${snap.planName}\""
            )
        }
    }

    fun deleteSavedPlan(meta: SavedPlanMeta) {
        repository.deletePlan(meta.fileName)
        _uiState.update { it.copy(savedPlans = repository.listSavedPlans()) }
    }

    fun exportPlanJson(): String = repository.toJson(currentSnapshot())
}
