package com.example.ui

import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateCentroid
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.core.content.res.ResourcesCompat
import com.example.R
import com.example.model.DimensionFormatter
import com.example.model.DimensionLine
import com.example.model.EditorTool
import com.example.model.FacingDirection
import com.example.model.OpeningItem
import com.example.model.OpeningKind
import com.example.model.PlanGeometry
import com.example.model.RoomItem
import com.example.model.Selection
import com.example.ui.theme.CanvasGridMajorDark
import com.example.ui.theme.CanvasGridMajorLight
import com.example.ui.theme.CanvasGridMinorDark
import com.example.ui.theme.CanvasGridMinorLight
import com.example.ui.theme.CanvasPaperDark
import com.example.ui.theme.CanvasPaperLight
import com.example.ui.theme.CanvasWallDark
import com.example.ui.theme.CanvasWallLight
import com.example.ui.theme.DraftingAmber
import com.example.ui.theme.DraftingAmberBright
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.hypot
import kotlin.math.sin

@Composable
fun FloorPlanCanvas(
    uiState: FloorPlanUiState,
    onCanvasSizeMeasured: (widthPx: Float, heightPx: Float, basePxPerMeter: Float) -> Unit,
    onTapWorld: (worldPoint: Offset, hitRadiusMeters: Float) -> Unit,
    onDragStartWorld: (worldPoint: Offset, hitRadiusMeters: Float) -> Unit,
    onDragMoveWorld: (worldDelta: Offset, currentWorld: Offset) -> Unit,
    onDragEndWorld: () -> Unit,
    isDraggingItem: () -> Boolean,
    onCameraTransform: (zoomDelta: Float, panDeltaScreen: Offset) -> Unit,
    modifier: Modifier = Modifier
) {
    val density = LocalDensity.current
    val context = LocalContext.current
    val basePxPerMeter = with(density) { 42f * this.density }

    val monoTypeface = remember {
        ResourcesCompat.getFont(context, R.font.jetbrains_mono) ?: Typeface.MONOSPACE
    }
    val headingTypeface = remember {
        ResourcesCompat.getFont(context, R.font.space_grotesk) ?: Typeface.DEFAULT_BOLD
    }

    val latestState by rememberUpdatedState(uiState)
    val latestOnTap by rememberUpdatedState(onTapWorld)
    val latestOnDragStart by rememberUpdatedState(onDragStartWorld)
    val latestOnDragMove by rememberUpdatedState(onDragMoveWorld)
    val latestOnDragEnd by rememberUpdatedState(onDragEndWorld)
    val latestIsDraggingItem by rememberUpdatedState(isDraggingItem)
    val latestOnCamera by rememberUpdatedState(onCameraTransform)

    val isBlueprint = uiState.isBlueprintMode
    val paperColor = if (isBlueprint) CanvasPaperDark else CanvasPaperLight
    val minorGridColor = if (isBlueprint) CanvasGridMinorDark else CanvasGridMinorLight
    val majorGridColor = if (isBlueprint) CanvasGridMajorDark else CanvasGridMajorLight
    val wallColor = if (isBlueprint) CanvasWallDark else CanvasWallLight
    val accentColor = MaterialTheme.colorScheme.primary
    val highlightColor = if (isBlueprint) DraftingAmberBright else DraftingAmber

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(paperColor)
            .testTag("floor_plan_canvas")
    ) {
        val widthPx = with(density) { maxWidth.toPx() }
        val heightPx = with(density) { maxHeight.toPx() }

        LaunchedEffect(widthPx, heightPx) {
            if (widthPx > 0f && heightPx > 0f) {
                onCanvasSizeMeasured(widthPx, heightPx, basePxPerMeter)
            }
        }

        val hitRadiusPx = with(density) { 24f * this.density }
        val touchSlopPx = with(density) { 6f * this.density }

        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(Unit) {
                    awaitEachGesture {
                        val firstDown = awaitFirstDown(requireUnconsumed = false)
                        val startScreen = firstDown.position
                        var prevScreen = startScreen
                        var movedPastSlop = false
                        var isMultiTouch = false
                        var startedItemDrag = false
                        var totalPanWhileUnclaimed = false

                        fun toWorld(screenPos: Offset, s: FloorPlanUiState): Offset {
                            val pxPerM = basePxPerMeter * s.zoom
                            val cx = size.width / 2f + s.panOffset.x
                            val cy = size.height / 2f + s.panOffset.y
                            return Offset((screenPos.x - cx) / pxPerM, (screenPos.y - cy) / pxPerM)
                        }

                        while (true) {
                            val event = awaitPointerEvent()
                            val activePointers = event.changes.filter { it.pressed }
                            if (activePointers.isEmpty()) {
                                if (!movedPastSlop && !isMultiTouch) {
                                    val s = latestState
                                    val pxPerM = basePxPerMeter * s.zoom
                                    latestOnTap(toWorld(startScreen, s), hitRadiusPx / pxPerM)
                                } else if (startedItemDrag) {
                                    latestOnDragEnd()
                                }
                                break
                            }

                            if (activePointers.size >= 2) {
                                if (startedItemDrag) {
                                    latestOnDragEnd()
                                    startedItemDrag = false
                                }
                                isMultiTouch = true
                                movedPastSlop = true
                                val zoomChange = event.calculateZoom()
                                val panChange = event.calculatePan()
                                if (zoomChange != 1f || panChange != Offset.Zero) {
                                    latestOnCamera(zoomChange, panChange)
                                }
                                event.changes.forEach { if (it.positionChanged()) it.consume() }
                                prevScreen = event.calculateCentroid(useCurrent = true)
                                continue
                            }

                            if (isMultiTouch) {
                                // Wait until all fingers lift after multi-touch
                                prevScreen = activePointers.first().position
                                continue
                            }

                            val change = activePointers.first()
                            val currentScreen = change.position
                            val distFromStart = hypot(
                                currentScreen.x - startScreen.x,
                                currentScreen.y - startScreen.y
                            )
                            val deltaScreen = currentScreen - prevScreen
                            prevScreen = currentScreen

                            if (!movedPastSlop && distFromStart > touchSlopPx) {
                                movedPastSlop = true
                                val s = latestState
                                val pxPerM = basePxPerMeter * s.zoom
                                val hitRadiusMeters = hitRadiusPx / pxPerM
                                if (s.activeTool == EditorTool.DRAW_ROOM ||
                                    s.activeTool == EditorTool.MEASURE ||
                                    s.activeTool == EditorTool.SELECT ||
                                    s.activeTool == EditorTool.PLACE_DOOR ||
                                    s.activeTool == EditorTool.WALL_REMOVE ||
                                    s.activeTool == EditorTool.WALL_EXTEND
                                ) {
                                    latestOnDragStart(toWorld(startScreen, s), hitRadiusMeters)
                                    startedItemDrag = latestIsDraggingItem()
                                    if (!startedItemDrag) {
                                        totalPanWhileUnclaimed = true
                                    }
                                } else {
                                    totalPanWhileUnclaimed = true
                                }
                            }

                            if (movedPastSlop && deltaScreen != Offset.Zero) {
                                val s = latestState
                                val pxPerM = basePxPerMeter * s.zoom
                                if (startedItemDrag) {
                                    latestOnDragMove(
                                        Offset(deltaScreen.x / pxPerM, deltaScreen.y / pxPerM),
                                        toWorld(currentScreen, s)
                                    )
                                } else if (totalPanWhileUnclaimed) {
                                    latestOnCamera(1f, deltaScreen)
                                }
                                change.consume()
                            }
                        }
                    }
                }
        ) {
            val pxPerMeter = basePxPerMeter * uiState.zoom
            val originX = size.width / 2f + uiState.panOffset.x
            val originY = size.height / 2f + uiState.panOffset.y

            fun worldToScreen(wx: Float, wy: Float): Offset =
                Offset(originX + wx * pxPerMeter, originY + wy * pxPerMeter)

            // 1. Engineering Grid
            if (uiState.showGrid) {
                drawEngineeringGrid(
                    uiState = uiState,
                    originX = originX,
                    originY = originY,
                    pxPerMeter = pxPerMeter,
                    minorColor = minorGridColor,
                    majorColor = majorGridColor
                )
            }

            // 1.5 Land / Plot Boundary
            if (uiState.landSize.showBoundary) {
                val landTl = worldToScreen(0f, 0f)
                val landSizePx = Size(
                    uiState.landSize.widthMeters * pxPerMeter,
                    uiState.landSize.heightMeters * pxPerMeter
                )
                val plotBorderColor = if (isBlueprint) Color(0xFF38BDF8) else Color(0xFF0F766E)
                val plotFillColor = if (isBlueprint) {
                    Color(0xFF10283E).copy(alpha = 0.45f)
                } else {
                    Color(0xFFECFDF5).copy(alpha = 0.42f)
                }
                drawRect(
                    color = plotFillColor,
                    topLeft = landTl,
                    size = landSizePx
                )
                drawRect(
                    color = plotBorderColor.copy(alpha = 0.85f),
                    topLeft = landTl,
                    size = landSizePx,
                    style = Stroke(
                        width = 2.4f * density.density,
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(18f, 10f))
                    )
                )

                val offsetPx = 22f * density.density
                val landWLabel = "Land W: ${DimensionFormatter.formatLengthCompact(uiState.landSize.widthMeters, uiState.unitSystem)}"
                val landLLabel = "Land L: ${DimensionFormatter.formatLengthCompact(uiState.landSize.heightMeters, uiState.unitSystem)}"
                drawDimensionCallout(
                    start = Offset(landTl.x, landTl.y - offsetPx),
                    end = Offset(landTl.x + landSizePx.width, landTl.y - offsetPx),
                    label = landWLabel,
                    lineColor = plotBorderColor,
                    badgeBgColor = plotBorderColor,
                    monoTypeface = monoTypeface,
                    densityScale = density.density
                )
                drawDimensionCallout(
                    start = Offset(landTl.x - offsetPx, landTl.y),
                    end = Offset(landTl.x - offsetPx, landTl.y + landSizePx.height),
                    label = landLLabel,
                    lineColor = plotBorderColor,
                    badgeBgColor = plotBorderColor,
                    monoTypeface = monoTypeface,
                    densityScale = density.density
                )

                // Facing Road Indicator + North Compass Badge
                val roadBadgeColor = if (isBlueprint) Color(0xFF0284C7) else Color(0xFF0A3987)
                val roadGap = 44f * density.density
                val roadCenter = when (uiState.facingDirection) {
                    FacingDirection.NORTH -> Offset(landTl.x + landSizePx.width / 2f, landTl.y - roadGap)
                    FacingDirection.SOUTH -> Offset(landTl.x + landSizePx.width / 2f, landTl.y + landSizePx.height + 20f * density.density)
                    FacingDirection.EAST -> Offset(landTl.x + landSizePx.width + 42f * density.density, landTl.y + landSizePx.height / 2f)
                    FacingDirection.WEST -> Offset(landTl.x - roadGap - 22f * density.density, landTl.y + landSizePx.height / 2f)
                }
                val roadLabel = if (uiState.vastuEnabled) {
                    "${uiState.facingDirection.label.uppercase()} ROAD • VASTU"
                } else {
                    "${uiState.facingDirection.label.uppercase()} ROAD"
                }
                drawFloatingBadge(
                    center = roadCenter,
                    text = roadLabel,
                    bgColor = roadBadgeColor,
                    monoTypeface = monoTypeface,
                    densityScale = density.density
                )

                // Compact North Compass Arrow outside Top-Right of Land
                val compassCenter = Offset(landTl.x + landSizePx.width + 24f * density.density, landTl.y + 18f * density.density)
                drawFloatingBadge(
                    center = compassCenter,
                    text = "N ↑",
                    bgColor = if (isBlueprint) Color(0xFF334155) else Color(0xFF1E293B),
                    monoTypeface = monoTypeface,
                    densityScale = density.density
                )
            }

            // 2. Rooms (Fill + Kept Wall Segments + Labels)
            val wallStrokePx = (4.5f * density.density * uiState.zoom).coerceIn(3f, 12f)
            val selectedRoomId = (uiState.selection as? Selection.Room)?.id

            uiState.rooms.forEach { room ->
                val isSelected = room.id == selectedRoomId
                val topLeft = worldToScreen(room.x, room.y)
                val roomSize = Size(room.width * pxPerMeter, room.height * pxPerMeter)

                val fillColor = if (isBlueprint) room.type.fillDark else room.type.fillLight
                drawRect(
                    color = fillColor.copy(alpha = if (isSelected) 0.92f else 0.78f),
                    topLeft = topLeft,
                    size = roomSize
                )

                drawRoomAnnotations(
                    room = room,
                    topLeft = topLeft,
                    roomSize = roomSize,
                    uiState = uiState,
                    isSelected = isSelected,
                    isBlueprint = isBlueprint,
                    accentColor = accentColor,
                    headingTypeface = headingTypeface,
                    monoTypeface = monoTypeface
                )
            }

            // Draw remaining wall segments cleanly (respecting removedWalls + extendedWalls)
            val wallSegments = PlanGeometry.computeRenderedWallSegments(uiState.rooms, uiState.removedWalls, uiState.extendedWalls)
            val extendWallColor = if (isBlueprint) Color(0xFF34D399) else Color(0xFF059669)
            wallSegments.forEach { seg ->
                val isRoomSel = seg.roomId == selectedRoomId
                val isExtendedWall = seg.roomId.startsWith("we_")
                val p1 = if (seg.isHorizontal) {
                    worldToScreen(seg.startMeters, seg.coordMeters)
                } else {
                    worldToScreen(seg.coordMeters, seg.startMeters)
                }
                val p2 = if (seg.isHorizontal) {
                    worldToScreen(seg.endMeters, seg.coordMeters)
                } else {
                    worldToScreen(seg.coordMeters, seg.endMeters)
                }
                val useExtendHighlight = isExtendedWall && uiState.activeTool == EditorTool.WALL_EXTEND
                drawLine(
                    color = when {
                        isRoomSel -> accentColor
                        useExtendHighlight -> extendWallColor
                        else -> wallColor
                    },
                    start = p1,
                    end = p2,
                    strokeWidth = when {
                        isRoomSel -> wallStrokePx * 1.25f
                        isExtendedWall -> wallStrokePx * 1.15f
                        else -> wallStrokePx
                    },
                    cap = StrokeCap.Square
                )
                if (isExtendedWall) {
                    if (useExtendHighlight) {
                        drawCircle(color = Color.White, radius = 4.5f * density.density, center = p1)
                        drawCircle(color = extendWallColor, radius = 3.0f * density.density, center = p1)
                        drawCircle(color = Color.White, radius = 4.5f * density.density, center = p2)
                        drawCircle(color = extendWallColor, radius = 3.0f * density.density, center = p2)
                    }
                    if (uiState.showRoomDimensions && seg.lengthMeters >= 0.25f) {
                        val mid = Offset((p1.x + p2.x) / 2f, (p1.y + p2.y) / 2f)
                        val offset = if (seg.isHorizontal) Offset(0f, -15f * density.density) else Offset(18f * density.density, 0f)
                        val lenLabel = DimensionFormatter.formatLengthCompact(seg.lengthMeters, uiState.unitSystem)
                        drawFloatingBadge(
                            center = mid + offset,
                            text = if (useExtendHighlight) "+ $lenLabel" else lenLabel,
                            bgColor = if (useExtendHighlight) extendWallColor else wallColor.copy(alpha = 0.85f),
                            monoTypeface = monoTypeface,
                            densityScale = density.density
                        )
                    }
                }
            }

            // 2.5 Highlighted Wall Segment for Wall Remove Tool
            uiState.selectedWallTarget?.let { target ->
                val fullP1 = if (target.isHorizontal) {
                    worldToScreen(target.fullStartMeters, target.coordMeters)
                } else {
                    worldToScreen(target.coordMeters, target.fullStartMeters)
                }
                val fullP2 = if (target.isHorizontal) {
                    worldToScreen(target.fullEndMeters, target.coordMeters)
                } else {
                    worldToScreen(target.coordMeters, target.fullEndMeters)
                }
                drawLine(
                    color = highlightColor.copy(alpha = 0.45f),
                    start = fullP1,
                    end = fullP2,
                    strokeWidth = wallStrokePx * 1.4f,
                    cap = StrokeCap.Round
                )

                val cutP1 = if (target.isHorizontal) {
                    worldToScreen(target.cutStartMeters, target.coordMeters)
                } else {
                    worldToScreen(target.coordMeters, target.cutStartMeters)
                }
                val cutP2 = if (target.isHorizontal) {
                    worldToScreen(target.cutEndMeters, target.coordMeters)
                } else {
                    worldToScreen(target.coordMeters, target.cutEndMeters)
                }
                val removeColor = if (isBlueprint) Color(0xFFF87171) else Color(0xFFDC2626)
                drawLine(
                    color = removeColor.copy(alpha = 0.30f),
                    start = cutP1,
                    end = cutP2,
                    strokeWidth = wallStrokePx * 3.2f,
                    cap = StrokeCap.Round
                )
                drawLine(
                    color = removeColor,
                    start = cutP1,
                    end = cutP2,
                    strokeWidth = wallStrokePx * 1.65f,
                    cap = StrokeCap.Round
                )
                drawCircle(color = Color.White, radius = 6.5f * density.density, center = cutP1)
                drawCircle(color = removeColor, radius = 4.5f * density.density, center = cutP1)
                drawCircle(color = Color.White, radius = 6.5f * density.density, center = cutP2)
                drawCircle(color = removeColor, radius = 4.5f * density.density, center = cutP2)

                val mid = Offset((cutP1.x + cutP2.x) / 2f, (cutP1.y + cutP2.y) / 2f)
                val badgeOffset = if (target.isHorizontal) Offset(0f, -18f * density.density) else Offset(0f, 0f)
                val lenText = "Cut: ${DimensionFormatter.formatLength(target.cutLengthMeters, uiState.unitSystem)}"
                drawFloatingBadge(
                    center = mid + badgeOffset,
                    text = lenText,
                    bgColor = removeColor,
                    monoTypeface = monoTypeface,
                    densityScale = density.density
                )
            }

            // 2.6 Highlighted Wall & Live Extension Preview for Wall Extend Tool
            uiState.extendWallTarget?.let { target ->
                val baseP1 = if (target.isHorizontal) {
                    worldToScreen(target.wallStartMeters, target.coordMeters)
                } else {
                    worldToScreen(target.coordMeters, target.wallStartMeters)
                }
                val baseP2 = if (target.isHorizontal) {
                    worldToScreen(target.wallEndMeters, target.coordMeters)
                } else {
                    worldToScreen(target.coordMeters, target.wallEndMeters)
                }
                val extendColor = if (isBlueprint) Color(0xFF34D399) else Color(0xFF059669)
                drawLine(
                    color = accentColor.copy(alpha = 0.65f),
                    start = baseP1,
                    end = baseP2,
                    strokeWidth = wallStrokePx * 1.5f,
                    cap = StrokeCap.Round
                )

                val extP1 = if (target.isHorizontal) {
                    worldToScreen(target.previewStartMeters, target.coordMeters)
                } else {
                    worldToScreen(target.coordMeters, target.previewStartMeters)
                }
                val extP2 = if (target.isHorizontal) {
                    worldToScreen(target.previewEndMeters, target.coordMeters)
                } else {
                    worldToScreen(target.coordMeters, target.previewEndMeters)
                }
                drawLine(
                    color = extendColor.copy(alpha = 0.28f),
                    start = extP1,
                    end = extP2,
                    strokeWidth = wallStrokePx * 3.0f,
                    cap = StrokeCap.Round
                )
                drawLine(
                    color = extendColor,
                    start = extP1,
                    end = extP2,
                    strokeWidth = wallStrokePx * 1.35f,
                    cap = StrokeCap.Round,
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 8f))
                )
                val tipPoint = if (target.extendFromEnd) extP2 else extP1
                drawCircle(color = Color.White, radius = 6.5f * density.density, center = tipPoint)
                drawCircle(color = extendColor, radius = 4.5f * density.density, center = tipPoint)

                val mid = Offset((extP1.x + extP2.x) / 2f, (extP1.y + extP2.y) / 2f)
                val badgeOffset = if (target.isHorizontal) Offset(0f, -18f * density.density) else Offset(0f, 0f)
                drawFloatingBadge(
                    center = mid + badgeOffset,
                    text = "+ ${DimensionFormatter.formatLength(target.extensionMeters, uiState.unitSystem)}",
                    bgColor = extendColor,
                    monoTypeface = monoTypeface,
                    densityScale = density.density
                )
            }

            uiState.draftExtendLine?.let { draft ->
                if (draft.lengthMeters > 0.05f) {
                    val p1 = if (draft.isHorizontal) {
                        worldToScreen(draft.startMeters, draft.coordMeters)
                    } else {
                        worldToScreen(draft.coordMeters, draft.startMeters)
                    }
                    val p2 = if (draft.isHorizontal) {
                        worldToScreen(draft.endMeters, draft.coordMeters)
                    } else {
                        worldToScreen(draft.coordMeters, draft.endMeters)
                    }
                    val extendColor = if (isBlueprint) Color(0xFF34D399) else Color(0xFF059669)
                    drawLine(
                        color = extendColor,
                        start = p1,
                        end = p2,
                        strokeWidth = wallStrokePx * 1.35f,
                        cap = StrokeCap.Round
                    )
                    drawFloatingBadge(
                        center = Offset((p1.x + p2.x) / 2f, (p1.y + p2.y) / 2f - 18f * density.density),
                        text = "+ ${DimensionFormatter.formatLength(draft.lengthMeters, uiState.unitSystem)}",
                        bgColor = extendColor,
                        monoTypeface = monoTypeface,
                        densityScale = density.density
                    )
                }
            }

            // 3. Doors & Windows snapped onto Room Walls
            val roomMap = uiState.rooms.associateBy { it.id }
            val selectedOpeningId = (uiState.selection as? Selection.Opening)?.id

            uiState.openings.forEach { opening ->
                val hostRoom = roomMap[opening.roomId] ?: return@forEach
                val geom = PlanGeometry.computeOpeningGeometry(hostRoom, opening)
                val isSelected = opening.id == selectedOpeningId
                drawOpeningSymbol(
                    opening = opening,
                    geom = geom,
                    originX = originX,
                    originY = originY,
                    pxPerMeter = pxPerMeter,
                    wallStrokePx = wallStrokePx,
                    paperColor = paperColor,
                    wallColor = wallColor,
                    accentColor = highlightColor,
                    isSelected = isSelected,
                    isBlueprint = isBlueprint
                )
            }

            // 3.5 Live Door Placement Preview when dragging along walls
            uiState.draftOpeningPreview?.let { draftOp ->
                val hostRoom = roomMap[draftOp.roomId]
                if (hostRoom != null) {
                    val geom = PlanGeometry.computeOpeningGeometry(hostRoom, draftOp)
                    drawOpeningSymbol(
                        opening = draftOp,
                        geom = geom,
                        originX = originX,
                        originY = originY,
                        pxPerMeter = pxPerMeter,
                        wallStrokePx = wallStrokePx,
                        paperColor = paperColor,
                        wallColor = wallColor,
                        accentColor = accentColor,
                        isSelected = true,
                        isBlueprint = isBlueprint
                    )
                    val cScreen = Offset(originX + geom.center.x * pxPerMeter, originY + geom.center.y * pxPerMeter)
                    drawFloatingBadge(
                        center = Offset(cScreen.x, cScreen.y - 22f * density.density),
                        text = "${draftOp.kind.label} (${DimensionFormatter.formatLengthCompact(draftOp.widthMeters, uiState.unitSystem)})",
                        bgColor = accentColor,
                        monoTypeface = monoTypeface,
                        densityScale = density.density
                    )
                }
            }

            // 4. Persistent Dimension Lines
            val selectedDimId = (uiState.selection as? Selection.Dimension)?.id
            uiState.dimensions.forEach { dim ->
                val p1 = worldToScreen(dim.startX, dim.startY)
                val p2 = worldToScreen(dim.endX, dim.endY)
                val label = DimensionFormatter.formatLength(dim.lengthMeters, uiState.unitSystem)
                val fullLabel = if (dim.note.isNotBlank()) "${dim.note}: $label" else label
                drawDimensionCallout(
                    start = p1,
                    end = p2,
                    label = fullLabel,
                    lineColor = if (dim.id == selectedDimId) highlightColor else accentColor,
                    badgeBgColor = if (dim.id == selectedDimId) highlightColor else accentColor,
                    monoTypeface = monoTypeface,
                    densityScale = density.density
                )
            }

            // 5. Selected Room Resize Handles
            uiState.selectedRoom?.let { sel ->
                val corners = listOf(
                    worldToScreen(sel.x, sel.y),
                    worldToScreen(sel.right, sel.y),
                    worldToScreen(sel.x, sel.bottom),
                    worldToScreen(sel.right, sel.bottom)
                )
                val handleRadius = 8f * density.density
                corners.forEach { corner ->
                    drawCircle(color = Color.White, radius = handleRadius + 2f, center = corner)
                    drawCircle(color = accentColor, radius = handleRadius, center = corner)
                    drawCircle(color = Color.White, radius = handleRadius * 0.4f, center = corner)
                }
            }

            // 6. Live Draft Room Preview
            uiState.draftRoom?.let { draft ->
                if (draft.width > 0.05f && draft.height > 0.05f) {
                    val tl = worldToScreen(draft.x, draft.y)
                    val sz = Size(draft.width * pxPerMeter, draft.height * pxPerMeter)
                    drawRect(
                        color = accentColor.copy(alpha = 0.16f),
                        topLeft = tl,
                        size = sz
                    )
                    drawRect(
                        color = accentColor,
                        topLeft = tl,
                        size = sz,
                        style = Stroke(
                            width = 3f * density.density,
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(14f, 10f))
                        )
                    )
                    val wLabel = DimensionFormatter.formatLengthCompact(draft.width, uiState.unitSystem)
                    val hLabel = DimensionFormatter.formatLengthCompact(draft.height, uiState.unitSystem)
                    val areaLabel = DimensionFormatter.formatArea(draft.width * draft.height, uiState.unitSystem)
                    drawFloatingBadge(
                        center = Offset(tl.x + sz.width / 2f, tl.y + sz.height / 2f),
                        text = "$wLabel × $hLabel ($areaLabel)",
                        bgColor = accentColor,
                        monoTypeface = monoTypeface,
                        densityScale = density.density
                    )
                }
            }

            // 7. Live Tape Measure Preview
            uiState.draftMeasure?.let { dm ->
                val p1 = worldToScreen(dm.start.x, dm.start.y)
                val p2 = worldToScreen(dm.end.x, dm.end.y)
                val distMeters = hypot(dm.end.x - dm.start.x, dm.end.y - dm.start.y)
                val label = DimensionFormatter.formatLength(distMeters, uiState.unitSystem)
                drawDimensionCallout(
                    start = p1,
                    end = p2,
                    label = label,
                    lineColor = highlightColor,
                    badgeBgColor = highlightColor,
                    monoTypeface = monoTypeface,
                    densityScale = density.density
                )
            }
        }
    }
}

private fun DrawScope.drawEngineeringGrid(
    uiState: FloorPlanUiState,
    originX: Float,
    originY: Float,
    pxPerMeter: Float,
    minorColor: Color,
    majorColor: Color
) {
    val stepMeters = DimensionFormatter.gridStepMeters(uiState.unitSystem)
    val majorEvery = DimensionFormatter.majorGridMultiple()

    val minWorldX = (-originX) / pxPerMeter
    val maxWorldX = (size.width - originX) / pxPerMeter
    val minWorldY = (-originY) / pxPerMeter
    val maxWorldY = (size.height - originY) / pxPerMeter

    val startIdxX = floor(minWorldX / stepMeters).toInt() - 1
    val endIdxX = ceil(maxWorldX / stepMeters).toInt() + 1
    val startIdxY = floor(minWorldY / stepMeters).toInt() - 1
    val endIdxY = ceil(maxWorldY / stepMeters).toInt() + 1

    val showMinor = stepMeters * pxPerMeter >= 10f

    for (ix in startIdxX..endIdxX) {
        val isMajor = ix % majorEvery == 0
        if (!isMajor && !showMinor) continue
        val sx = originX + ix * stepMeters * pxPerMeter
        drawLine(
            color = if (isMajor) majorColor else minorColor,
            start = Offset(sx, 0f),
            end = Offset(sx, size.height),
            strokeWidth = if (isMajor) 1.5f else 0.9f
        )
    }
    for (iy in startIdxY..endIdxY) {
        val isMajor = iy % majorEvery == 0
        if (!isMajor && !showMinor) continue
        val sy = originY + iy * stepMeters * pxPerMeter
        drawLine(
            color = if (isMajor) majorColor else minorColor,
            start = Offset(0f, sy),
            end = Offset(size.width, sy),
            strokeWidth = if (isMajor) 1.5f else 0.9f
        )
    }
}

private fun DrawScope.drawRoomAnnotations(
    room: RoomItem,
    topLeft: Offset,
    roomSize: Size,
    uiState: FloorPlanUiState,
    isSelected: Boolean,
    isBlueprint: Boolean,
    accentColor: Color,
    headingTypeface: Typeface,
    monoTypeface: Typeface
) {
    if (roomSize.width < 40f || roomSize.height < 36f) return

    val titleColor = if (isBlueprint) Color(0xFFF1F5F9) else Color(0xFF0F172A)
    val subColor = if (isBlueprint) Color(0xFF94A3B8) else Color(0xFF475569)
    val dimColor = if (isSelected) accentColor else subColor

    drawIntoCanvas { canvas ->
        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = titleColor.toArgb()
            textAlign = Paint.Align.CENTER
            typeface = headingTypeface
            textSize = (13.5f * density * uiState.zoom.coerceIn(0.75f, 1.35f)).coerceAtMost(roomSize.width * 0.16f)
        }
        val cx = topLeft.x + roomSize.width / 2f
        val cy = topLeft.y + roomSize.height / 2f

        val showDims = uiState.showRoomDimensions && roomSize.height > 62f
        val titleY = if (showDims) cy - 4f * density else cy + titlePaint.textSize * 0.35f
        canvas.nativeCanvas.drawText(room.name, cx, titleY, titlePaint)

        if (showDims) {
            val wStr = DimensionFormatter.formatLengthCompact(room.width, uiState.unitSystem)
            val hStr = DimensionFormatter.formatLengthCompact(room.height, uiState.unitSystem)
            val areaStr = DimensionFormatter.formatArea(room.areaSqMeters, uiState.unitSystem)
            val dimPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = dimColor.toArgb()
                textAlign = Paint.Align.CENTER
                typeface = monoTypeface
                textSize = (10.5f * density * uiState.zoom.coerceIn(0.75f, 1.25f)).coerceAtMost(roomSize.width * 0.13f)
            }
            canvas.nativeCanvas.drawText("$wStr × $hStr", cx, cy + 12f * density, dimPaint)
            if (roomSize.height > 88f) {
                canvas.nativeCanvas.drawText(areaStr, cx, cy + 25f * density, dimPaint)
            }
        }
    }
}

private fun DrawScope.drawOpeningSymbol(
    opening: OpeningItem,
    geom: com.example.model.OpeningGeometry,
    originX: Float,
    originY: Float,
    pxPerMeter: Float,
    wallStrokePx: Float,
    paperColor: Color,
    wallColor: Color,
    accentColor: Color,
    isSelected: Boolean,
    isBlueprint: Boolean
) {
    val cScreen = Offset(originX + geom.center.x * pxPerMeter, originY + geom.center.y * pxPerMeter)
    val halfPx = geom.halfWidth * pxPerMeter
    val pStart = Offset(cScreen.x - geom.tangent.x * halfPx, cScreen.y - geom.tangent.y * halfPx)
    val pEnd = Offset(cScreen.x + geom.tangent.x * halfPx, cScreen.y + geom.tangent.y * halfPx)

    // Cut wall opening cleanly
    drawLine(
        color = paperColor,
        start = pStart,
        end = pEnd,
        strokeWidth = wallStrokePx + 4f,
        cap = StrokeCap.Butt
    )

    val symbolColor = if (isSelected) accentColor else wallColor
    val swingColor = if (isSelected) {
        accentColor.copy(alpha = 0.78f)
    } else if (isBlueprint) {
        Color(0xFF7DD3FC).copy(alpha = 0.65f)
    } else {
        Color(0xFF1B5299).copy(alpha = 0.55f)
    }

    when (opening.kind) {
        OpeningKind.WINDOW -> {
            val glassColor = if (isSelected) accentColor else if (isBlueprint) Color(0xFF38BDF8) else Color(0xFF0284C7)
            val normal = geom.inwardNormal
            val offset = wallStrokePx * 0.45f
            drawLine(
                color = glassColor,
                start = pStart + normal * offset,
                end = pEnd + normal * offset,
                strokeWidth = 2.2f * density
            )
            drawLine(
                color = glassColor,
                start = pStart - normal * offset,
                end = pEnd - normal * offset,
                strokeWidth = 2.2f * density
            )
            drawLine(
                color = glassColor,
                start = pStart,
                end = pEnd,
                strokeWidth = 1.4f * density
            )
        }

        OpeningKind.DOOR_SLIDING -> {
            val normal = geom.inwardNormal * (wallStrokePx * 0.45f)
            drawLine(
                color = symbolColor.copy(alpha = 0.45f),
                start = pStart,
                end = pEnd,
                strokeWidth = 1.2f * density
            )
            drawLine(
                color = symbolColor,
                start = pStart + normal,
                end = cScreen + normal + geom.tangent * (halfPx * 0.16f),
                strokeWidth = 3.0f * density,
                cap = StrokeCap.Round
            )
            drawLine(
                color = symbolColor,
                start = cScreen - normal - geom.tangent * (halfPx * 0.16f),
                end = pEnd - normal,
                strokeWidth = 3.0f * density,
                cap = StrokeCap.Round
            )
        }

        OpeningKind.DOOR_SINGLE -> {
            val dirNormal = if (opening.swingInward) geom.inwardNormal else geom.inwardNormal * -1f
            val hinge = if (opening.swingFlip) pEnd else pStart
            val latch = if (opening.swingFlip) pStart else pEnd
            val radius = halfPx * 2f
            val leafEnd = Offset(hinge.x + dirNormal.x * radius, hinge.y + dirNormal.y * radius)

            drawDoorArc(hinge, latch, leafEnd, radius, swingColor, density)
            drawLine(
                color = symbolColor,
                start = hinge,
                end = leafEnd,
                strokeWidth = 2.8f * density,
                cap = StrokeCap.Round
            )
        }

        OpeningKind.DOOR_DOUBLE -> {
            val dirNormal = if (opening.swingInward) geom.inwardNormal else geom.inwardNormal * -1f
            val leafRadius = halfPx
            val leftLeafEnd = Offset(pStart.x + dirNormal.x * leafRadius, pStart.y + dirNormal.y * leafRadius)
            val rightLeafEnd = Offset(pEnd.x + dirNormal.x * leafRadius, pEnd.y + dirNormal.y * leafRadius)

            drawDoorArc(pStart, cScreen, leftLeafEnd, leafRadius, swingColor, density)
            drawDoorArc(pEnd, cScreen, rightLeafEnd, leafRadius, swingColor, density)

            drawLine(color = symbolColor, start = pStart, end = leftLeafEnd, strokeWidth = 2.5f * density, cap = StrokeCap.Round)
            drawLine(color = symbolColor, start = pEnd, end = rightLeafEnd, strokeWidth = 2.5f * density, cap = StrokeCap.Round)
        }

        OpeningKind.DOOR_WOODEN -> {
            val woodColor = if (isSelected) accentColor else if (isBlueprint) Color(0xFFF59E0B) else Color(0xFF92400E)
            val woodArcColor = if (isSelected) accentColor.copy(alpha = 0.78f) else woodColor.copy(alpha = 0.6f)
            val dirNormal = if (opening.swingInward) geom.inwardNormal else geom.inwardNormal * -1f
            val hinge = if (opening.swingFlip) pEnd else pStart
            val latch = if (opening.swingFlip) pStart else pEnd
            val radius = halfPx * 2f
            val leafEnd = Offset(hinge.x + dirNormal.x * radius, hinge.y + dirNormal.y * radius)

            // Timber door jamb blocks at wall cut edges
            drawCircle(color = woodColor, radius = 3.6f * density, center = pStart)
            drawCircle(color = woodColor, radius = 3.6f * density, center = pEnd)

            drawDoorArc(hinge, latch, leafEnd, radius, woodArcColor, density)
            // Solid thicker wooden panel leaf
            drawLine(
                color = woodColor,
                start = hinge,
                end = leafEnd,
                strokeWidth = 4.6f * density,
                cap = StrokeCap.Butt
            )
            // Inner timber panel highlight
            drawLine(
                color = Color(0xFFFDE68A).copy(alpha = 0.7f),
                start = hinge,
                end = leafEnd,
                strokeWidth = 1.4f * density,
                cap = StrokeCap.Butt
            )
        }

        OpeningKind.DOOR_GLASS -> {
            val glassColor = if (isSelected) accentColor else if (isBlueprint) Color(0xFF38BDF8) else Color(0xFF0284C7)
            val glassArcColor = if (isSelected) accentColor.copy(alpha = 0.78f) else glassColor.copy(alpha = 0.55f)
            val dirNormal = if (opening.swingInward) geom.inwardNormal else geom.inwardNormal * -1f
            val hinge = if (opening.swingFlip) pEnd else pStart
            val latch = if (opening.swingFlip) pStart else pEnd
            val radius = halfPx * 2f
            val leafEnd = Offset(hinge.x + dirNormal.x * radius, hinge.y + dirNormal.y * radius)
            val leafTangent = Offset(
                (if (opening.swingFlip) -geom.tangent.x else geom.tangent.x) * (1.8f * density),
                (if (opening.swingFlip) -geom.tangent.y else geom.tangent.y) * (1.8f * density)
            )

            drawCircle(color = symbolColor, radius = 2.6f * density, center = pStart)
            drawCircle(color = symbolColor, radius = 2.6f * density, center = pEnd)

            drawDoorArc(hinge, latch, leafEnd, radius, glassArcColor, density)
            // Double glazed glass leaf lines
            drawLine(
                color = glassColor,
                start = hinge + leafTangent,
                end = leafEnd + leafTangent,
                strokeWidth = 1.8f * density,
                cap = StrokeCap.Round
            )
            drawLine(
                color = glassColor,
                start = hinge - leafTangent,
                end = leafEnd - leafTangent,
                strokeWidth = 1.8f * density,
                cap = StrokeCap.Round
            )
        }
    }

    if (isSelected) {
        drawCircle(
            color = accentColor,
            radius = 7f * density,
            center = cScreen,
            style = Stroke(width = 2f * density)
        )
    }
}

private fun DrawScope.drawDoorArc(
    hinge: Offset,
    closedTip: Offset,
    openTip: Offset,
    radius: Float,
    arcColor: Color,
    densityScale: Float
) {
    val startAngleRad = atan2(closedTip.y - hinge.y, closedTip.x - hinge.x)
    val endAngleRad = atan2(openTip.y - hinge.y, openTip.x - hinge.x)
    var sweepDeg = ((endAngleRad - startAngleRad) * 180f / PI.toFloat())
    while (sweepDeg > 180f) sweepDeg -= 360f
    while (sweepDeg < -180f) sweepDeg += 360f
    val startDeg = startAngleRad * 180f / PI.toFloat()

    drawArc(
        color = arcColor,
        startAngle = startDeg,
        sweepAngle = sweepDeg,
        useCenter = false,
        topLeft = Offset(hinge.x - radius, hinge.y - radius),
        size = Size(radius * 2f, radius * 2f),
        style = Stroke(
            width = 1.6f * densityScale,
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 6f))
        )
    )
}

private fun DrawScope.drawDimensionCallout(
    start: Offset,
    end: Offset,
    label: String,
    lineColor: Color,
    badgeBgColor: Color,
    monoTypeface: Typeface,
    densityScale: Float
) {
    val dx = end.x - start.x
    val dy = end.y - start.y
    val len = hypot(dx, dy)
    if (len < 6f) return

    val ux = dx / len
    val uy = dy / len
    val nx = -uy
    val ny = ux
    val tickHalf = 7f * densityScale

    // Extension ticks at endpoints
    drawLine(
        color = lineColor,
        start = Offset(start.x - nx * tickHalf, start.y - ny * tickHalf),
        end = Offset(start.x + nx * tickHalf, start.y + ny * tickHalf),
        strokeWidth = 2f * densityScale
    )
    drawLine(
        color = lineColor,
        start = Offset(end.x - nx * tickHalf, end.y - ny * tickHalf),
        end = Offset(end.x + nx * tickHalf, end.y + ny * tickHalf),
        strokeWidth = 2f * densityScale
    )

    // Main dimension line
    drawLine(
        color = lineColor,
        start = start,
        end = end,
        strokeWidth = 2f * densityScale
    )

    // Endpoint dots
    drawCircle(color = lineColor, radius = 3.5f * densityScale, center = start)
    drawCircle(color = lineColor, radius = 3.5f * densityScale, center = end)

    // Arrowheads
    val arrowLen = 8f * densityScale
    val angle = atan2(dy, dx)
    val a1 = angle + 2.65f
    val a2 = angle - 2.65f
    drawLine(lineColor, end, Offset(end.x + cos(a1) * arrowLen, end.y + sin(a1) * arrowLen), strokeWidth = 2f * densityScale)
    drawLine(lineColor, end, Offset(end.x + cos(a2) * arrowLen, end.y + sin(a2) * arrowLen), strokeWidth = 2f * densityScale)

    val mid = Offset((start.x + end.x) / 2f, (start.y + end.y) / 2f)
    drawFloatingBadge(
        center = mid,
        text = label,
        bgColor = badgeBgColor,
        monoTypeface = monoTypeface,
        densityScale = densityScale
    )
}

private fun DrawScope.drawFloatingBadge(
    center: Offset,
    text: String,
    bgColor: Color,
    monoTypeface: Typeface,
    densityScale: Float
) {
    drawIntoCanvas { canvas ->
        val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.WHITE
            textSize = 11f * densityScale
            typeface = monoTypeface
            textAlign = Paint.Align.CENTER
        }
        val textWidth = textPaint.measureText(text)
        val padH = 7f * densityScale
        val padV = 4f * densityScale
        val fm = textPaint.fontMetrics
        val textHeight = fm.descent - fm.ascent

        val rect = RectF(
            center.x - textWidth / 2f - padH,
            center.y - textHeight / 2f - padV,
            center.x + textWidth / 2f + padH,
            center.y + textHeight / 2f + padV
        )
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = bgColor.toArgb()
            style = Paint.Style.FILL
        }
        canvas.nativeCanvas.drawRoundRect(rect, 6f * densityScale, 6f * densityScale, bgPaint)
        val textY = center.y - (fm.ascent + fm.descent) / 2f
        canvas.nativeCanvas.drawText(text, center.x, textY, textPaint)
    }
}
