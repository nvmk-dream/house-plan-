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
import com.example.model.ExtendWallTarget
import com.example.model.HouseRequirements
import com.example.model.LandSize
import com.example.model.OpeningItem
import com.example.model.OpeningKind
import com.example.model.PlanGeometry
import com.example.model.PlanSnapshot
import com.example.model.ResizeHandle
import com.example.model.RoomItem
import com.example.model.RoomType
import com.example.model.SelectedWallTarget
import com.example.model.Selection
import com.example.model.UnitSystem
import com.example.model.WallCut
import com.example.model.WallExtension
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
    val removedWalls: List<WallCut> = emptyList(),
    val extendedWalls: List<WallExtension> = emptyList(),
    val facingDirection: com.example.model.FacingDirection = com.example.model.FacingDirection.EAST,
    val vastuEnabled: Boolean = true,
    val activeTool: EditorTool = EditorTool.SELECT,
    val activeRoomType: RoomType = RoomType.HALL,
    val activeDoorKind: OpeningKind = OpeningKind.DOOR_SINGLE,
    val activeDoorWidthMeters: Float = 0.9144f,
    val activeDoorSwingInward: Boolean = true,
    val activeDoorSwingFlip: Boolean = false,
    val isDoorPanelOpen: Boolean = false,
    val isDoorPlacementArmed: Boolean = false,
    val editingOpeningId: String? = null,
    val draftOpeningPreview: OpeningItem? = null,
    val selectedWallTarget: SelectedWallTarget? = null,
    val isWallRemovePanelOpen: Boolean = false,
    val extendWallTarget: ExtendWallTarget? = null,
    val isWallExtendPanelOpen: Boolean = false,
    val draftExtendLine: WallExtension? = null,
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

    val editingOpening: OpeningItem?
        get() = editingOpeningId?.let { id -> openings.find { it.id == id } }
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
    private var wallDragSegment: com.example.model.WallSegment? = null
    private var wallDragStartRatio: Float = 0f
    private var extendStartWorld: Offset? = null

    private val _uiState = MutableStateFlow(FloorPlanUiState())
    val uiState: StateFlow<FloorPlanUiState> = _uiState.asStateFlow()

    init {
        repository.ensureSeededPlans()
        val initial = PlanTemplates.twoBhkResidence()
        _uiState.update {
            it.copy(
                planName = initial.planName,
                landSize = initial.landSize,
                rooms = initial.rooms,
                openings = initial.openings,
                dimensions = initial.dimensions,
                removedWalls = initial.removedWalls,
                extendedWalls = initial.extendedWalls,
                facingDirection = initial.facingDirection,
                vastuEnabled = initial.vastuEnabled,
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
            dimensions = s.dimensions,
            removedWalls = s.removedWalls,
            extendedWalls = s.extendedWalls,
            facingDirection = s.facingDirection,
            vastuEnabled = s.vastuEnabled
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
                removedWalls = snapshot.removedWalls,
                extendedWalls = snapshot.extendedWalls,
                facingDirection = snapshot.facingDirection,
                vastuEnabled = snapshot.vastuEnabled,
                selectedWallTarget = null,
                extendWallTarget = null,
                draftExtendLine = null,
                draftOpeningPreview = null,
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
                removedWalls = generated.removedWalls,
                extendedWalls = generated.extendedWalls,
                facingDirection = generated.facingDirection,
                vastuEnabled = generated.vastuEnabled,
                selection = Selection.None,
                activeTool = EditorTool.SELECT,
                isDoorPanelOpen = false,
                isDoorPlacementArmed = false,
                editingOpeningId = null,
                draftOpeningPreview = null,
                isWallRemovePanelOpen = false,
                selectedWallTarget = null,
                isWallExtendPanelOpen = false,
                extendWallTarget = null,
                draftExtendLine = null,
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
        _uiState.update { state ->
            when (tool) {
                EditorTool.PLACE_DOOR -> state.copy(
                    activeTool = EditorTool.PLACE_DOOR,
                    isDoorPanelOpen = true,
                    isDoorPlacementArmed = false,
                    editingOpeningId = null,
                    draftOpeningPreview = null,
                    isWallRemovePanelOpen = false,
                    selectedWallTarget = null,
                    isWallExtendPanelOpen = false,
                    extendWallTarget = null,
                    draftExtendLine = null,
                    draftRoom = null,
                    draftMeasure = null,
                    statusBanner = null
                )

                EditorTool.WALL_REMOVE -> state.copy(
                    activeTool = EditorTool.WALL_REMOVE,
                    isWallRemovePanelOpen = true,
                    selectedWallTarget = null,
                    isWallExtendPanelOpen = false,
                    extendWallTarget = null,
                    draftExtendLine = null,
                    isDoorPanelOpen = false,
                    isDoorPlacementArmed = false,
                    editingOpeningId = null,
                    draftOpeningPreview = null,
                    selection = Selection.None,
                    draftRoom = null,
                    draftMeasure = null,
                    statusBanner = null
                )

                EditorTool.WALL_EXTEND -> state.copy(
                    activeTool = EditorTool.WALL_EXTEND,
                    isWallExtendPanelOpen = true,
                    extendWallTarget = null,
                    draftExtendLine = null,
                    isWallRemovePanelOpen = false,
                    selectedWallTarget = null,
                    isDoorPanelOpen = false,
                    isDoorPlacementArmed = false,
                    editingOpeningId = null,
                    draftOpeningPreview = null,
                    selection = Selection.None,
                    draftRoom = null,
                    draftMeasure = null,
                    statusBanner = null
                )

                else -> state.copy(
                    activeTool = tool,
                    isDoorPanelOpen = false,
                    isDoorPlacementArmed = false,
                    editingOpeningId = null,
                    draftOpeningPreview = null,
                    isWallRemovePanelOpen = false,
                    selectedWallTarget = null,
                    isWallExtendPanelOpen = false,
                    extendWallTarget = null,
                    draftExtendLine = null,
                    draftRoom = null,
                    draftMeasure = null,
                    statusBanner = null
                )
            }
        }
    }

    fun setActiveRoomType(type: RoomType) {
        _uiState.update { it.copy(activeRoomType = type) }
    }

    fun setActiveDoorKind(kind: OpeningKind) {
        val defaultW = defaultWidthForOpening(kind)
        _uiState.update {
            it.copy(
                activeDoorKind = kind,
                activeDoorWidthMeters = defaultW
            )
        }
    }

    private fun defaultWidthForOpening(kind: OpeningKind): Float = when (kind) {
        OpeningKind.DOOR_SINGLE -> 0.9144f   // 3 ft
        OpeningKind.DOOR_DOUBLE -> 1.524f    // 5 ft
        OpeningKind.DOOR_SLIDING -> 1.6764f  // 5.5 ft
        OpeningKind.DOOR_WOODEN -> 0.9144f   // 3 ft
        OpeningKind.DOOR_GLASS -> 1.2192f    // 4 ft
        OpeningKind.WINDOW -> 1.3716f        // 4.5 ft
    }

    fun openDoorPanelForCreate() {
        _uiState.update {
            it.copy(
                activeTool = EditorTool.PLACE_DOOR,
                isDoorPanelOpen = true,
                isDoorPlacementArmed = false,
                editingOpeningId = null,
                isWallRemovePanelOpen = false,
                selectedWallTarget = null
            )
        }
    }

    fun openDoorPanelForEdit(opening: OpeningItem) {
        _uiState.update {
            it.copy(
                isDoorPanelOpen = true,
                isDoorPlacementArmed = false,
                editingOpeningId = opening.id,
                activeDoorKind = opening.kind,
                activeDoorWidthMeters = opening.widthMeters,
                activeDoorSwingInward = opening.swingInward,
                activeDoorSwingFlip = opening.swingFlip,
                isWallRemovePanelOpen = false,
                selectedWallTarget = null
            )
        }
    }

    fun closeDoorPanel() {
        _uiState.update {
            it.copy(
                isDoorPanelOpen = false,
                editingOpeningId = null
            )
        }
    }

    fun armAddDoor(
        kind: OpeningKind,
        widthMeters: Float,
        swingInward: Boolean,
        swingFlip: Boolean
    ) {
        val safeW = widthMeters.coerceIn(0.45f, 3.6f)
        _uiState.update {
            it.copy(
                activeTool = EditorTool.PLACE_DOOR,
                activeDoorKind = kind,
                activeDoorWidthMeters = safeW,
                activeDoorSwingInward = swingInward,
                activeDoorSwingFlip = swingFlip,
                isDoorPanelOpen = false,
                isDoorPlacementArmed = true,
                editingOpeningId = null,
                statusBanner = "Tap or drag along any wall to place ${kind.label}"
            )
        }
    }

    fun applyDoorEdit(
        openingId: String,
        kind: OpeningKind,
        widthMeters: Float,
        swingInward: Boolean,
        swingFlip: Boolean
    ) {
        val safeW = widthMeters.coerceIn(0.45f, 3.6f)
        pushUndoSnapshot(currentSnapshot())
        _uiState.update { s ->
            s.copy(
                openings = s.openings.map {
                    if (it.id == openingId) {
                        it.copy(
                            kind = kind,
                            widthMeters = safeW,
                            swingInward = swingInward,
                            swingFlip = swingFlip
                        )
                    } else it
                },
                activeDoorKind = kind,
                activeDoorWidthMeters = safeW,
                activeDoorSwingInward = swingInward,
                activeDoorSwingFlip = swingFlip,
                isDoorPanelOpen = false,
                editingOpeningId = null
            )
        }
    }

    fun updateSelectedWallRange(startRatio: Float, endRatio: Float) {
        _uiState.update { s ->
            val current = s.selectedWallTarget ?: return@update s
            val clampedStart = startRatio.coerceIn(0f, 0.96f)
            val clampedEnd = endRatio.coerceIn((clampedStart + 0.04f).coerceAtMost(1f), 1f)
            s.copy(
                selectedWallTarget = current.copy(
                    selectionStartRatio = clampedStart,
                    selectionEndRatio = clampedEnd
                )
            )
        }
    }

    fun removeSelectedWallSegment() {
        val state = _uiState.value
        val target = state.selectedWallTarget ?: return
        val cutStart = target.cutStartMeters
        val cutEnd = target.cutEndMeters
        if (cutEnd - cutStart < 0.15f) return

        pushUndoSnapshot(currentSnapshot())
        val newCut = WallCut(
            id = "wc_${UUID.randomUUID().toString().take(8)}",
            isHorizontal = target.isHorizontal,
            coordMeters = target.coordMeters,
            startMeters = cutStart,
            endMeters = cutEnd
        )
        val roomMap = state.rooms.associateBy { it.id }
        val survivingOpenings = state.openings.filterNot { op ->
            val room = roomMap[op.roomId] ?: return@filterNot false
            PlanGeometry.isOpeningAffectedByWallCut(room, op, newCut)
        }
        val removedLenLabel = DimensionFormatter.formatLengthCompact(newCut.endMeters - newCut.startMeters, state.unitSystem)
        _uiState.update {
            it.copy(
                removedWalls = it.removedWalls + newCut,
                openings = survivingOpenings,
                selectedWallTarget = null,
                statusBanner = "Removed $removedLenLabel wall segment"
            )
        }
    }

    fun cancelWallRemove() {
        _uiState.update {
            it.copy(
                selectedWallTarget = null,
                isWallRemovePanelOpen = false,
                activeTool = EditorTool.SELECT,
                statusBanner = null
            )
        }
    }

    fun setExtendWallDirection(extendFromEnd: Boolean) {
        _uiState.update { s ->
            val current = s.extendWallTarget ?: return@update s
            s.copy(extendWallTarget = current.copy(extendFromEnd = extendFromEnd))
        }
    }

    fun setExtendWallLength(meters: Float) {
        val safeMeters = meters.coerceIn(0.15f, 30f)
        _uiState.update { s ->
            val current = s.extendWallTarget ?: return@update s
            s.copy(extendWallTarget = current.copy(extensionMeters = safeMeters))
        }
    }

    fun confirmExtendWall() {
        val state = _uiState.value
        val target = state.extendWallTarget ?: return
        if (target.extensionMeters < 0.15f) return

        pushUndoSnapshot(currentSnapshot())
        val extStart = min(target.previewStartMeters, target.previewEndMeters)
        val extEnd = max(target.previewStartMeters, target.previewEndMeters)
        val newExt = WallExtension(
            id = "we_${UUID.randomUUID().toString().take(8)}",
            isHorizontal = target.isHorizontal,
            coordMeters = target.coordMeters,
            startMeters = extStart,
            endMeters = extEnd
        )
        val cleanedCuts = PlanGeometry.subtractExtensionFromCuts(state.removedWalls, newExt)
        val extLenLabel = DimensionFormatter.formatLengthCompact(newExt.lengthMeters, state.unitSystem)
        _uiState.update {
            it.copy(
                removedWalls = cleanedCuts,
                extendedWalls = it.extendedWalls + newExt,
                extendWallTarget = null,
                isWallExtendPanelOpen = false,
                statusBanner = "Extended wall by $extLenLabel • Tap another wall or Done"
            )
        }
    }

    fun cancelWallExtend() {
        _uiState.update {
            it.copy(
                extendWallTarget = null,
                draftExtendLine = null,
                isWallExtendPanelOpen = false,
                activeTool = EditorTool.SELECT,
                statusBanner = null
            )
        }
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
        val bounds = PlanGeometry.computePlanBounds(state.rooms, state.dimensions, state.landSize, state.extendedWalls)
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
                val existingOp = PlanGeometry.hitTestOpening(worldPoint, state.rooms, state.openings, hitRadiusMeters)
                if (existingOp != null && existingOp.isDoor) {
                    _uiState.update {
                        it.copy(
                            selection = Selection.Opening(existingOp.id),
                            isDoorPanelOpen = false
                        )
                    }
                    return
                }
                placeOpeningNear(
                    worldPoint = worldPoint,
                    kind = state.activeDoorKind,
                    widthMeters = state.activeDoorWidthMeters,
                    swingInward = state.activeDoorSwingInward,
                    swingFlip = state.activeDoorSwingFlip,
                    maxDist = hitRadiusMeters.coerceAtLeast(0.85f)
                )
            }

            EditorTool.PLACE_WINDOW -> {
                placeOpeningNear(
                    worldPoint = worldPoint,
                    kind = OpeningKind.WINDOW,
                    widthMeters = 1.4f,
                    swingInward = true,
                    swingFlip = false,
                    maxDist = hitRadiusMeters.coerceAtLeast(0.85f)
                )
            }

            EditorTool.WALL_REMOVE -> {
                val wallSeg = PlanGeometry.findNearestSelectableWallSegment(
                    worldPoint = worldPoint,
                    rooms = state.rooms,
                    removedWalls = state.removedWalls,
                    maxDistanceMeters = hitRadiusMeters.coerceAtLeast(0.75f),
                    extendedWalls = state.extendedWalls
                )
                if (wallSeg != null) {
                    _uiState.update {
                        it.copy(
                            selectedWallTarget = SelectedWallTarget(
                                isHorizontal = wallSeg.isHorizontal,
                                coordMeters = wallSeg.coordMeters,
                                fullStartMeters = wallSeg.startMeters,
                                fullEndMeters = wallSeg.endMeters,
                                selectionStartRatio = 0f,
                                selectionEndRatio = 1f
                            ),
                            isWallRemovePanelOpen = true,
                            statusBanner = null
                        )
                    }
                } else {
                    _uiState.update {
                        it.copy(
                            selectedWallTarget = null,
                            statusBanner = "Tap directly on a wall to select it for removal"
                        )
                    }
                }
            }

            EditorTool.WALL_EXTEND -> {
                val wallSeg = PlanGeometry.findNearestSelectableWallSegment(
                    worldPoint = worldPoint,
                    rooms = state.rooms,
                    removedWalls = state.removedWalls,
                    maxDistanceMeters = hitRadiusMeters.coerceAtLeast(0.75f),
                    extendedWalls = state.extendedWalls
                )
                if (wallSeg != null) {
                    val ratio = PlanGeometry.projectPointAlongWallSegment(worldPoint, wallSeg)
                    val endBlocked = PlanGeometry.hasWallContinuationAt(
                        wallSeg.isHorizontal, wallSeg.coordMeters, wallSeg.endMeters, true,
                        state.rooms, state.removedWalls, state.extendedWalls
                    )
                    val startBlocked = PlanGeometry.hasWallContinuationAt(
                        wallSeg.isHorizontal, wallSeg.coordMeters, wallSeg.startMeters, false,
                        state.rooms, state.removedWalls, state.extendedWalls
                    )
                    val smartEnd = when {
                        endBlocked && !startBlocked -> false
                        startBlocked && !endBlocked -> true
                        else -> ratio >= 0.5f
                    }
                    val defaultExt = if (state.unitSystem == UnitSystem.FEET) 1.2192f else 1.0f
                    _uiState.update {
                        it.copy(
                            extendWallTarget = ExtendWallTarget(
                                isHorizontal = wallSeg.isHorizontal,
                                coordMeters = wallSeg.coordMeters,
                                wallStartMeters = wallSeg.startMeters,
                                wallEndMeters = wallSeg.endMeters,
                                extendFromEnd = smartEnd,
                                extensionMeters = defaultExt
                            ),
                            isWallExtendPanelOpen = true,
                            statusBanner = null
                        )
                    }
                } else {
                    _uiState.update {
                        it.copy(
                            extendWallTarget = null,
                            statusBanner = "Tap any wall end to extend, or drag from a corner"
                        )
                    }
                }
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

    private fun placeOpeningNear(
        worldPoint: Offset,
        kind: OpeningKind,
        widthMeters: Float,
        swingInward: Boolean,
        swingFlip: Boolean,
        maxDist: Float
    ) {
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
        pushUndoSnapshot(currentSnapshot())
        val newOpening = OpeningItem(
            id = "op_${UUID.randomUUID().toString().take(8)}",
            roomId = snap.roomId,
            wallSide = snap.wallSide,
            offsetRatio = snap.offsetRatio,
            widthMeters = widthMeters.coerceIn(0.45f, 3.6f),
            kind = kind,
            swingInward = swingInward,
            swingFlip = swingFlip
        )
        _uiState.update {
            it.copy(
                openings = it.openings + newOpening,
                selection = Selection.Opening(newOpening.id),
                isDoorPanelOpen = false,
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
        wallDragSegment = null
        extendStartWorld = null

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

            EditorTool.PLACE_DOOR -> {
                val hitOpening = PlanGeometry.hitTestOpening(worldPoint, state.rooms, state.openings, hitRadiusMeters)
                if (hitOpening != null && hitOpening.isDoor) {
                    _uiState.update { it.copy(selection = Selection.Opening(hitOpening.id)) }
                    dragSnapshotBefore = currentSnapshot()
                    return
                }
                val snap = PlanGeometry.findNearestWall(worldPoint, state.rooms, hitRadiusMeters.coerceAtLeast(0.85f))
                if (snap != null) {
                    val draft = OpeningItem(
                        id = "op_${UUID.randomUUID().toString().take(8)}",
                        roomId = snap.roomId,
                        wallSide = snap.wallSide,
                        offsetRatio = snap.offsetRatio,
                        widthMeters = state.activeDoorWidthMeters.coerceIn(0.45f, 3.6f),
                        kind = state.activeDoorKind,
                        swingInward = state.activeDoorSwingInward,
                        swingFlip = state.activeDoorSwingFlip
                    )
                    _uiState.update { it.copy(draftOpeningPreview = draft) }
                }
            }

            EditorTool.WALL_REMOVE -> {
                val wallSeg = PlanGeometry.findNearestSelectableWallSegment(
                    worldPoint = worldPoint,
                    rooms = state.rooms,
                    removedWalls = state.removedWalls,
                    maxDistanceMeters = hitRadiusMeters.coerceAtLeast(0.75f),
                    extendedWalls = state.extendedWalls
                )
                if (wallSeg != null) {
                    wallDragSegment = wallSeg
                    wallDragStartRatio = PlanGeometry.projectPointAlongWallSegment(worldPoint, wallSeg)
                    _uiState.update {
                        it.copy(
                            selectedWallTarget = SelectedWallTarget(
                                isHorizontal = wallSeg.isHorizontal,
                                coordMeters = wallSeg.coordMeters,
                                fullStartMeters = wallSeg.startMeters,
                                fullEndMeters = wallSeg.endMeters,
                                selectionStartRatio = 0f,
                                selectionEndRatio = 1f
                            ),
                            isWallRemovePanelOpen = true
                        )
                    }
                }
            }

            EditorTool.WALL_EXTEND -> {
                val snapped = PlanGeometry.snapToRoomCornerOrGrid(
                    worldPoint = worldPoint,
                    rooms = state.rooms,
                    unit = state.unitSystem,
                    snapEnabled = state.snapToGrid
                )
                extendStartWorld = snapped
                _uiState.update {
                    it.copy(
                        draftExtendLine = WallExtension(
                            id = "draft_ext",
                            isHorizontal = true,
                            coordMeters = snapped.y,
                            startMeters = snapped.x,
                            endMeters = snapped.x
                        )
                    )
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

            EditorTool.PLACE_WINDOW -> Unit
        }
    }

    fun onDragMove(worldDelta: Offset, currentWorldPoint: Offset) {
        val state = _uiState.value
        when (state.activeTool) {
            EditorTool.SELECT -> {
                val selOpening = state.selectedOpening
                if (selOpening != null && dragSnapshotBefore != null && dragRoomStart == null) {
                    moveOpeningToNearestWall(selOpening, currentWorldPoint, state.rooms)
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

            EditorTool.PLACE_DOOR -> {
                val selOpening = state.selectedOpening
                if (selOpening != null && dragSnapshotBefore != null) {
                    moveOpeningToNearestWall(selOpening, currentWorldPoint, state.rooms)
                    return
                }
                val draft = state.draftOpeningPreview ?: return
                val snap = PlanGeometry.findNearestWall(currentWorldPoint, state.rooms, 1.5f)
                if (snap != null) {
                    _uiState.update {
                        it.copy(
                            draftOpeningPreview = draft.copy(
                                roomId = snap.roomId,
                                wallSide = snap.wallSide,
                                offsetRatio = snap.offsetRatio
                            )
                        )
                    }
                }
            }

            EditorTool.WALL_REMOVE -> {
                val seg = wallDragSegment ?: return
                val currRatio = PlanGeometry.projectPointAlongWallSegment(currentWorldPoint, seg)
                val rMin = min(wallDragStartRatio, currRatio).coerceIn(0f, 0.96f)
                val rMax = max(wallDragStartRatio, currRatio).coerceIn(0f, 1f)
                val finalMax = if (rMax - rMin < 0.05f) (rMin + 0.05f).coerceAtMost(1f) else rMax
                _uiState.update {
                    it.copy(
                        selectedWallTarget = SelectedWallTarget(
                            isHorizontal = seg.isHorizontal,
                            coordMeters = seg.coordMeters,
                            fullStartMeters = seg.startMeters,
                            fullEndMeters = seg.endMeters,
                            selectionStartRatio = rMin,
                            selectionEndRatio = finalMax
                        )
                    )
                }
            }

            EditorTool.WALL_EXTEND -> {
                val start = extendStartWorld ?: return
                val snapped = PlanGeometry.snapToRoomCornerOrGrid(
                    worldPoint = currentWorldPoint,
                    rooms = state.rooms,
                    unit = state.unitSystem,
                    snapEnabled = state.snapToGrid
                )
                val dx = abs(snapped.x - start.x)
                val dy = abs(snapped.y - start.y)
                val preview = if (dx >= dy) {
                    WallExtension(
                        id = "draft_ext",
                        isHorizontal = true,
                        coordMeters = start.y,
                        startMeters = min(start.x, snapped.x),
                        endMeters = max(start.x, snapped.x)
                    )
                } else {
                    WallExtension(
                        id = "draft_ext",
                        isHorizontal = false,
                        coordMeters = start.x,
                        startMeters = min(start.y, snapped.y),
                        endMeters = max(start.y, snapped.y)
                    )
                }
                _uiState.update { it.copy(draftExtendLine = preview) }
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

            EditorTool.PLACE_WINDOW -> Unit
        }
    }

    private fun moveOpeningToNearestWall(
        selOpening: OpeningItem,
        currentWorldPoint: Offset,
        rooms: List<RoomItem>
    ) {
        val snap = PlanGeometry.findNearestWall(currentWorldPoint, rooms, maxDistanceMeters = 1.2f)
        if (snap != null) {
            _uiState.update { s ->
                s.copy(
                    openings = s.openings.map {
                        if (it.id == selOpening.id) {
                            it.copy(
                                roomId = snap.roomId,
                                wallSide = snap.wallSide,
                                offsetRatio = snap.offsetRatio
                            )
                        } else it
                    }
                )
            }
        } else {
            val hostRoom = rooms.find { it.id == selOpening.roomId } ?: return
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

            EditorTool.PLACE_DOOR -> {
                val before = dragSnapshotBefore
                if (before != null && before != currentSnapshot()) {
                    pushUndoSnapshot(before)
                } else {
                    val draft = state.draftOpeningPreview
                    if (draft != null) {
                        pushUndoSnapshot(currentSnapshot())
                        _uiState.update {
                            it.copy(
                                openings = it.openings + draft,
                                selection = Selection.Opening(draft.id),
                                draftOpeningPreview = null,
                                isDoorPanelOpen = false,
                                statusBanner = null
                            )
                        }
                    }
                }
            }

            EditorTool.WALL_REMOVE -> {
                wallDragSegment = null
            }

            EditorTool.WALL_EXTEND -> {
                val draft = state.draftExtendLine
                if (draft != null && draft.lengthMeters >= 0.25f) {
                    pushUndoSnapshot(currentSnapshot())
                    val added = draft.copy(id = "we_${UUID.randomUUID().toString().take(8)}")
                    val cleanedCuts = PlanGeometry.subtractExtensionFromCuts(state.removedWalls, added)
                    val lenLabel = DimensionFormatter.formatLengthCompact(added.lengthMeters, state.unitSystem)
                    _uiState.update {
                        it.copy(
                            removedWalls = cleanedCuts,
                            extendedWalls = it.extendedWalls + added,
                            draftExtendLine = null,
                            extendWallTarget = null,
                            isWallExtendPanelOpen = false,
                            statusBanner = "Extended wall ($lenLabel) • Tap another wall or Done"
                        )
                    }
                } else {
                    _uiState.update { it.copy(draftExtendLine = null) }
                }
                extendStartWorld = null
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

            EditorTool.PLACE_WINDOW -> Unit
        }

        dragSnapshotBefore = null
        dragRoomStart = null
        dragAccumulatedWorld = Offset.Zero
        activeResizeHandle = null
        drawStartWorld = null
        measureStartWorld = null
        wallDragSegment = null
        extendStartWorld = null
    }

    fun isDraggingCanvasItem(): Boolean {
        val state = _uiState.value
        return when (state.activeTool) {
            EditorTool.DRAW_ROOM -> drawStartWorld != null
            EditorTool.MEASURE -> measureStartWorld != null
            EditorTool.SELECT -> dragSnapshotBefore != null
            EditorTool.PLACE_DOOR -> dragSnapshotBefore != null || state.draftOpeningPreview != null
            EditorTool.WALL_REMOVE -> wallDragSegment != null
            EditorTool.WALL_EXTEND -> extendStartWorld != null
            EditorTool.PLACE_WINDOW -> false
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
            widthMeters = widthMeters.coerceIn(0.45f, 3.6f),
            swingInward = swingInward,
            swingFlip = swingFlip
        )
        _uiState.update { s ->
            s.copy(openings = s.openings.map { if (it.id == updated.id) updated else it })
        }
    }

    fun deleteOpeningById(openingId: String) {
        val exists = _uiState.value.openings.any { it.id == openingId }
        if (!exists) return
        pushUndoSnapshot(currentSnapshot())
        _uiState.update { s ->
            s.copy(
                openings = s.openings.filterNot { it.id == openingId },
                selection = if ((s.selection as? Selection.Opening)?.id == openingId) Selection.None else s.selection,
                isDoorPanelOpen = false,
                editingOpeningId = null
            )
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
                removedWalls = snap.removedWalls,
                extendedWalls = snap.extendedWalls,
                facingDirection = snap.facingDirection,
                vastuEnabled = snap.vastuEnabled,
                selectedWallTarget = null,
                extendWallTarget = null,
                draftExtendLine = null,
                isDoorPanelOpen = false,
                isWallRemovePanelOpen = false,
                isWallExtendPanelOpen = false,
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
                removedWalls = snap.removedWalls,
                extendedWalls = snap.extendedWalls,
                facingDirection = snap.facingDirection,
                vastuEnabled = snap.vastuEnabled,
                selectedWallTarget = null,
                extendWallTarget = null,
                draftExtendLine = null,
                isDoorPanelOpen = false,
                isWallRemovePanelOpen = false,
                isWallExtendPanelOpen = false,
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
