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
        landSize: LandSize? = null
    ): PlanBounds {
        if (rooms.isEmpty() && dimensions.isEmpty() && (landSize == null || !landSize.showBoundary)) {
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
