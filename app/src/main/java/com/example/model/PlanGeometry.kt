package com.example.model

import androidx.compose.ui.geometry.Offset
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min

data class WallSnapResult(
    val roomId: String,
    val wallSide: WallSide,
    val offsetRatio: Float,
    val distanceMeters: Float
)

data class OpeningGeometry(
    val center: Offset,       // World meters
    val tangent: Offset,      // Unit vector along wall
    val inwardNormal: Offset, // Unit vector pointing into room
    val halfWidth: Float      // World meters
)

object PlanGeometry {

    fun computeOpeningGeometry(room: RoomItem, opening: OpeningItem): OpeningGeometry {
        val wallLen = when (opening.wallSide) {
            WallSide.TOP, WallSide.BOTTOM -> room.width
            WallSide.LEFT, WallSide.RIGHT -> room.height
        }
        val clampedWidth = opening.widthMeters.coerceIn(0.4f, (wallLen - 0.2f).coerceAtLeast(0.4f))
        val halfW = clampedWidth / 2f
        val minOffset = (halfW + 0.1f).coerceAtMost(wallLen / 2f)
        val maxOffset = (wallLen - halfW - 0.1f).coerceAtLeast(wallLen / 2f)
        val posAlong = (opening.offsetRatio * wallLen).coerceIn(minOffset, maxOffset)

        return when (opening.wallSide) {
            WallSide.TOP -> OpeningGeometry(
                center = Offset(room.x + posAlong, room.y),
                tangent = Offset(1f, 0f),
                inwardNormal = Offset(0f, 1f),
                halfWidth = halfW
            )
            WallSide.BOTTOM -> OpeningGeometry(
                center = Offset(room.x + posAlong, room.bottom),
                tangent = Offset(1f, 0f),
                inwardNormal = Offset(0f, -1f),
                halfWidth = halfW
            )
            WallSide.LEFT -> OpeningGeometry(
                center = Offset(room.x, room.y + posAlong),
                tangent = Offset(0f, 1f),
                inwardNormal = Offset(1f, 0f),
                halfWidth = halfW
            )
            WallSide.RIGHT -> OpeningGeometry(
                center = Offset(room.right, room.y + posAlong),
                tangent = Offset(0f, 1f),
                inwardNormal = Offset(-1f, 0f),
                halfWidth = halfW
            )
        }
    }

    fun findNearestWall(
        worldPoint: Offset,
        rooms: List<RoomItem>,
        maxDistanceMeters: Float = 0.85f
    ): WallSnapResult? {
        var best: WallSnapResult? = null
        for (room in rooms) {
            val candidates = listOf(
                Triple(WallSide.TOP, Offset(room.x, room.y), Offset(room.right, room.y)),
                Triple(WallSide.BOTTOM, Offset(room.x, room.bottom), Offset(room.right, room.bottom)),
                Triple(WallSide.LEFT, Offset(room.x, room.y), Offset(room.x, room.bottom)),
                Triple(WallSide.RIGHT, Offset(room.right, room.y), Offset(room.right, room.bottom))
            )
            for ((side, a, b) in candidates) {
                val (dist, t) = pointToSegmentDistanceAndT(worldPoint, a, b)
                if (dist <= maxDistanceMeters && (best == null || dist < best.distanceMeters)) {
                    best = WallSnapResult(
                        roomId = room.id,
                        wallSide = side,
                        offsetRatio = t.coerceIn(0.12f, 0.88f),
                        distanceMeters = dist
                    )
                }
            }
        }
        return best
    }

    fun projectPointToWallRatio(worldPoint: Offset, room: RoomItem, wallSide: WallSide): Float {
        return when (wallSide) {
            WallSide.TOP, WallSide.BOTTOM -> {
                if (room.width <= 0.01f) 0.5f
                else ((worldPoint.x - room.x) / room.width).coerceIn(0.1f, 0.9f)
            }
            WallSide.LEFT, WallSide.RIGHT -> {
                if (room.height <= 0.01f) 0.5f
                else ((worldPoint.y - room.y) / room.height).coerceIn(0.1f, 0.9f)
            }
        }
    }

    fun snapToRoomCornerOrGrid(
        worldPoint: Offset,
        rooms: List<RoomItem>,
        unit: UnitSystem,
        snapEnabled: Boolean,
        cornerSnapRadius: Float = 0.35f
    ): Offset {
        if (snapEnabled) {
            var nearestCorner: Offset? = null
            var bestDist = cornerSnapRadius
            for (room in rooms) {
                val corners = listOf(
                    Offset(room.x, room.y),
                    Offset(room.right, room.y),
                    Offset(room.x, room.bottom),
                    Offset(room.right, room.bottom),
                    Offset(room.centerX, room.y),
                    Offset(room.centerX, room.bottom),
                    Offset(room.x, room.centerY),
                    Offset(room.right, room.centerY)
                )
                for (corner in corners) {
                    val d = hypot(worldPoint.x - corner.x, worldPoint.y - corner.y)
                    if (d < bestDist) {
                        bestDist = d
                        nearestCorner = corner
                    }
                }
            }
            if (nearestCorner != null) return nearestCorner
        }
        return Offset(
            DimensionFormatter.snapValue(worldPoint.x, unit, snapEnabled),
            DimensionFormatter.snapValue(worldPoint.y, unit, snapEnabled)
        )
    }

    fun pointToSegmentDistance(p: Offset, a: Offset, b: Offset): Float =
        pointToSegmentDistanceAndT(p, a, b).first

    private fun pointToSegmentDistanceAndT(p: Offset, a: Offset, b: Offset): Pair<Float, Float> {
        val dx = b.x - a.x
        val dy = b.y - a.y
        val lenSq = dx * dx + dy * dy
        if (lenSq < 1e-6f) {
            return hypot(p.x - a.x, p.y - a.y) to 0.5f
        }
        val t = (((p.x - a.x) * dx + (p.y - a.y) * dy) / lenSq).coerceIn(0f, 1f)
        val projX = a.x + t * dx
        val projY = a.y + t * dy
        return hypot(p.x - projX, p.y - projY) to t
    }

    fun computePlanBounds(
        rooms: List<RoomItem>,
        dimensions: List<DimensionLine>,
        landSize: LandSize? = null,
        extendedWalls: List<WallExtension> = emptyList()
    ): PlanBounds {
        if (rooms.isEmpty() && dimensions.isEmpty() && extendedWalls.isEmpty() && (landSize == null || !landSize.showBoundary)) {
            return PlanBounds(-2f, -2f, 10f, 8f)
        }
        var minX = Float.MAX_VALUE
        var minY = Float.MAX_VALUE
        var maxX = -Float.MAX_VALUE
        var maxY = -Float.MAX_VALUE
        if (landSize != null && landSize.showBoundary) {
            minX = min(minX, 0f)
            minY = min(minY, 0f)
            maxX = max(maxX, landSize.widthMeters)
            maxY = max(maxY, landSize.heightMeters)
        }
        rooms.forEach {
            minX = min(minX, it.x)
            minY = min(minY, it.y)
            maxX = max(maxX, it.right)
            maxY = max(maxY, it.bottom)
        }
        dimensions.forEach {
            minX = min(minX, min(it.startX, it.endX))
            minY = min(minY, min(it.startY, it.endY))
            maxX = max(maxX, max(it.startX, it.endX))
            maxY = max(maxY, max(it.startY, it.endY))
        }
        extendedWalls.forEach { ext ->
            val s = min(ext.startMeters, ext.endMeters)
            val e = max(ext.startMeters, ext.endMeters)
            if (ext.isHorizontal) {
                minX = min(minX, s)
                maxX = max(maxX, e)
                minY = min(minY, ext.coordMeters)
                maxY = max(maxY, ext.coordMeters)
            } else {
                minX = min(minX, ext.coordMeters)
                maxX = max(maxX, ext.coordMeters)
                minY = min(minY, s)
                maxY = max(maxY, e)
            }
        }
        return PlanBounds(minX, minY, maxX, maxY)
    }

    fun hitTestHandle(
        worldPoint: Offset,
        room: RoomItem,
        hitRadiusMeters: Float
    ): ResizeHandle? {
        val handles = listOf(
            ResizeHandle.TOP_LEFT to Offset(room.x, room.y),
            ResizeHandle.TOP_RIGHT to Offset(room.right, room.y),
            ResizeHandle.BOTTOM_LEFT to Offset(room.x, room.bottom),
            ResizeHandle.BOTTOM_RIGHT to Offset(room.right, room.bottom)
        )
        return handles.minByOrNull { hypot(worldPoint.x - it.second.x, worldPoint.y - it.second.y) }
            ?.takeIf { hypot(worldPoint.x - it.second.x, worldPoint.y - it.second.y) <= hitRadiusMeters }
            ?.first
    }

    fun hitTestRoom(worldPoint: Offset, rooms: List<RoomItem>): RoomItem? {
        for (i in rooms.indices.reversed()) {
            val r = rooms[i]
            if (worldPoint.x in r.x..r.right && worldPoint.y in r.y..r.bottom) {
                return r
            }
        }
        return null
    }

    fun hitTestOpening(
        worldPoint: Offset,
        rooms: List<RoomItem>,
        openings: List<OpeningItem>,
        hitRadiusMeters: Float
    ): OpeningItem? {
        val roomMap = rooms.associateBy { it.id }
        var best: OpeningItem? = null
        var bestDist = hitRadiusMeters
        for (op in openings) {
            val room = roomMap[op.roomId] ?: continue
            val geom = computeOpeningGeometry(room, op)
            val d = hypot(worldPoint.x - geom.center.x, worldPoint.y - geom.center.y)
            if (d <= bestDist) {
                bestDist = d
                best = op
            }
        }
        return best
    }

    fun hitTestDimension(
        worldPoint: Offset,
        dimensions: List<DimensionLine>,
        hitRadiusMeters: Float
    ): DimensionLine? {
        var best: DimensionLine? = null
        var bestDist = hitRadiusMeters
        for (dim in dimensions) {
            val d = pointToSegmentDistance(
                worldPoint,
                Offset(dim.startX, dim.startY),
                Offset(dim.endX, dim.endY)
            )
            if (d <= bestDist) {
                bestDist = d
                best = dim
            }
        }
        return best
    }

    fun snapOrthogonalIfClose(start: Offset, current: Offset): Offset {
        val dx = abs(current.x - start.x)
        val dy = abs(current.y - start.y)
        return when {
            dx > 0.4f && dy < 0.18f -> Offset(current.x, start.y)
            dy > 0.4f && dx < 0.18f -> Offset(start.x, current.y)
            else -> current
        }
    }

    fun computeRenderedWallSegments(
        rooms: List<RoomItem>,
        removedWalls: List<WallCut>,
        extendedWalls: List<WallExtension> = emptyList()
    ): List<WallSegment> {
        val result = mutableListOf<WallSegment>()
        val coordEps = 0.08f

        fun appendWithCuts(wall: WallSegment) {
            val matchingCuts = removedWalls.filter { cut ->
                cut.isHorizontal == wall.isHorizontal &&
                    abs(cut.coordMeters - wall.coordMeters) <= coordEps
            }
            if (matchingCuts.isEmpty()) {
                result.add(wall)
            } else {
                val remaining = subtractIntervals(
                    start = wall.startMeters,
                    end = wall.endMeters,
                    cuts = matchingCuts.map { it.startMeters to it.endMeters }
                )
                remaining.forEach { (s, e) ->
                    if (e - s >= 0.04f) {
                        result.add(wall.copy(startMeters = s, endMeters = e))
                    }
                }
            }
        }

        for (room in rooms) {
            val rawWalls = listOf(
                WallSegment(room.id, true, room.y, room.x, room.right),
                WallSegment(room.id, true, room.bottom, room.x, room.right),
                WallSegment(room.id, false, room.x, room.y, room.bottom),
                WallSegment(room.id, false, room.right, room.y, room.bottom)
            )
            rawWalls.forEach { appendWithCuts(it) }
        }

        for (ext in extendedWalls) {
            val s = min(ext.startMeters, ext.endMeters)
            val e = max(ext.startMeters, ext.endMeters)
            if (e - s >= 0.04f) {
                appendWithCuts(
                    WallSegment(
                        roomId = ext.id,
                        isHorizontal = ext.isHorizontal,
                        coordMeters = ext.coordMeters,
                        startMeters = s,
                        endMeters = e
                    )
                )
            }
        }
        return result
    }

    fun computeSelectableWallSegments(
        rooms: List<RoomItem>,
        removedWalls: List<WallCut>,
        extendedWalls: List<WallExtension> = emptyList()
    ): List<WallSegment> {
        val rendered = computeRenderedWallSegments(rooms, removedWalls, extendedWalls)
        if (rendered.isEmpty()) return emptyList()

        val horizontals = rendered.filter { it.isHorizontal }
        val verticals = rendered.filter { !it.isHorizontal }
        val junctionEps = 0.14f
        val endMargin = 0.08f

        val splitSegments = mutableListOf<WallSegment>()
        for (seg in rendered) {
            val orthoList = if (seg.isHorizontal) verticals else horizontals
            val splitPoints = mutableListOf(seg.startMeters, seg.endMeters)
            for (ortho in orthoList) {
                val c = ortho.coordMeters
                if (c > seg.startMeters + endMargin && c < seg.endMeters - endMargin) {
                    val touchesCoord = seg.coordMeters >= ortho.startMeters - junctionEps &&
                        seg.coordMeters <= ortho.endMeters + junctionEps
                    if (touchesCoord) {
                        splitPoints.add(c)
                    }
                }
            }
            splitPoints.sort()
            var i = 0
            while (i < splitPoints.size - 1) {
                val a = splitPoints[i]
                val b = splitPoints[i + 1]
                if (b - a >= 0.20f) {
                    splitSegments.add(seg.copy(startMeters = a, endMeters = b))
                }
                i++
            }
        }

        // Merge/deduplicate shared collinear segments from adjacent rooms
        val deduped = mutableListOf<WallSegment>()
        for (seg in splitSegments) {
            val duplicate = deduped.any { existing ->
                existing.isHorizontal == seg.isHorizontal &&
                    abs(existing.coordMeters - seg.coordMeters) <= 0.08f &&
                    abs(existing.startMeters - seg.startMeters) <= 0.12f &&
                    abs(existing.endMeters - seg.endMeters) <= 0.12f
            }
            if (!duplicate) {
                deduped.add(seg)
            }
        }
        return deduped
    }

    fun findNearestSelectableWallSegment(
        worldPoint: Offset,
        rooms: List<RoomItem>,
        removedWalls: List<WallCut>,
        maxDistanceMeters: Float = 0.75f,
        extendedWalls: List<WallExtension> = emptyList()
    ): WallSegment? {
        val candidates = computeSelectableWallSegments(rooms, removedWalls, extendedWalls)
        var best: WallSegment? = null
        var bestDist = maxDistanceMeters
        for (seg in candidates) {
            val (a, b) = if (seg.isHorizontal) {
                Offset(seg.startMeters, seg.coordMeters) to Offset(seg.endMeters, seg.coordMeters)
            } else {
                Offset(seg.coordMeters, seg.startMeters) to Offset(seg.coordMeters, seg.endMeters)
            }
            val dist = pointToSegmentDistance(worldPoint, a, b)
            if (dist <= bestDist) {
                bestDist = dist
                best = seg
            }
        }
        return best
    }

    fun projectPointAlongWallSegment(worldPoint: Offset, segment: WallSegment): Float {
        val len = (segment.endMeters - segment.startMeters).coerceAtLeast(0.01f)
        val coord = if (segment.isHorizontal) worldPoint.x else worldPoint.y
        return ((coord - segment.startMeters) / len).coerceIn(0f, 1f)
    }

    fun isOpeningAffectedByWallCut(room: RoomItem, opening: OpeningItem, cut: WallCut): Boolean {
        val geom = computeOpeningGeometry(room, opening)
        val isHoriz = opening.wallSide == WallSide.TOP || opening.wallSide == WallSide.BOTTOM
        if (isHoriz != cut.isHorizontal) return false
        val wallCoord = if (isHoriz) geom.center.y else geom.center.x
        val alongCoord = if (isHoriz) geom.center.x else geom.center.y
        return abs(wallCoord - cut.coordMeters) <= 0.08f &&
            alongCoord >= cut.startMeters - 0.05f &&
            alongCoord <= cut.endMeters + 0.05f
    }

    fun hasWallContinuationAt(
        isHorizontal: Boolean,
        coordMeters: Float,
        endpointMeters: Float,
        checkForward: Boolean,
        rooms: List<RoomItem>,
        removedWalls: List<WallCut>,
        extendedWalls: List<WallExtension> = emptyList()
    ): Boolean {
        val probe = if (checkForward) endpointMeters + 0.22f else endpointMeters - 0.22f
        val rendered = computeRenderedWallSegments(rooms, removedWalls, extendedWalls)
        return rendered.any { seg ->
            seg.isHorizontal == isHorizontal &&
                abs(seg.coordMeters - coordMeters) <= 0.08f &&
                probe >= seg.startMeters + 0.04f &&
                probe <= seg.endMeters - 0.04f
        }
    }

    fun overlapsExistingWall(
        isHorizontal: Boolean,
        coordMeters: Float,
        startMeters: Float,
        endMeters: Float,
        rooms: List<RoomItem>,
        removedWalls: List<WallCut>,
        extendedWalls: List<WallExtension> = emptyList()
    ): Boolean {
        val s = min(startMeters, endMeters)
        val e = max(startMeters, endMeters)
        if (e - s < 0.05f) return false
        val rendered = computeRenderedWallSegments(rooms, removedWalls, extendedWalls)
        return rendered.any { seg ->
            seg.isHorizontal == isHorizontal &&
                abs(seg.coordMeters - coordMeters) <= 0.08f &&
                min(e, seg.endMeters) - max(s, seg.startMeters) >= 0.12f
        }
    }

    fun subtractExtensionFromCuts(cuts: List<WallCut>, ext: WallExtension): List<WallCut> {
        val s = min(ext.startMeters, ext.endMeters)
        val e = max(ext.startMeters, ext.endMeters)
        val result = mutableListOf<WallCut>()
        for (cut in cuts) {
            if (cut.isHorizontal != ext.isHorizontal || abs(cut.coordMeters - ext.coordMeters) > 0.08f) {
                result.add(cut)
                continue
            }
            val cs = min(cut.startMeters, cut.endMeters)
            val ce = max(cut.startMeters, cut.endMeters)
            if (e <= cs + 0.02f || s >= ce - 0.02f) {
                result.add(cut)
            } else {
                if (s - cs >= 0.05f) {
                    result.add(cut.copy(id = "${cut.id}_l", startMeters = cs, endMeters = s))
                }
                if (ce - e >= 0.05f) {
                    result.add(cut.copy(id = "${cut.id}_r", startMeters = e, endMeters = ce))
                }
            }
        }
        return result
    }

    private fun subtractIntervals(
        start: Float,
        end: Float,
        cuts: List<Pair<Float, Float>>
    ): List<Pair<Float, Float>> {
        var spans = listOf(start to end)
        for ((cutS, cutE) in cuts) {
            val s = min(cutS, cutE)
            val e = max(cutS, cutE)
            val next = mutableListOf<Pair<Float, Float>>()
            for ((a, b) in spans) {
                if (e <= a + 0.01f || s >= b - 0.01f) {
                    next.add(a to b)
                } else {
                    if (s > a + 0.02f) next.add(a to s)
                    if (e < b - 0.02f) next.add(e to b)
                }
            }
            spans = next
        }
        return spans
    }
}

data class WallSegment(
    val roomId: String,
    val isHorizontal: Boolean,
    val coordMeters: Float,
    val startMeters: Float,
    val endMeters: Float
) {
    val lengthMeters: Float get() = (endMeters - startMeters).coerceAtLeast(0f)
}

data class PlanBounds(
    val minX: Float,
    val minY: Float,
    val maxX: Float,
    val maxY: Float
) {
    val width: Float get() = (maxX - minX).coerceAtLeast(1f)
    val height: Float get() = (maxY - minY).coerceAtLeast(1f)
    val centerX: Float get() = (minX + maxX) / 2f
    val centerY: Float get() = (minY + maxY) / 2f
}
