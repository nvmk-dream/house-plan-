package com.example.model

import androidx.compose.ui.graphics.Color
import java.util.Locale
import kotlin.math.hypot
import kotlin.math.roundToInt

enum class UnitSystem(val shortLabel: String) {
    METERS("m"),
    FEET("ft")
}

enum class EditorTool {
    SELECT,
    DRAW_ROOM,
    PLACE_DOOR,
    PLACE_WINDOW,
    WALL_REMOVE,
    WALL_EXTEND,
    MEASURE
}

enum class WallSide {
    TOP,
    RIGHT,
    BOTTOM,
    LEFT
}

enum class OpeningKind(val label: String) {
    DOOR_SINGLE("Single Door"),
    DOOR_DOUBLE("Double Door"),
    DOOR_SLIDING("Sliding Door"),
    DOOR_WOODEN("Wooden Door"),
    DOOR_GLASS("Glass Door"),
    WINDOW("Window")
}

enum class AttachedBathCorner(val label: String) {
    BOTTOM_RIGHT("Bottom-Right"),
    TOP_RIGHT("Top-Right"),
    BOTTOM_LEFT("Bottom-Left"),
    TOP_LEFT("Top-Left")
}

enum class RoomType(
    val displayName: String,
    val fillLight: Color,
    val fillDark: Color,
    val accent: Color
) {
    HALL(
        "Hall",
        Color(0xFFE7F0FA),
        Color(0xFF16324F),
        Color(0xFF1B5299)
    ),
    LIVING(
        "Living Room",
        Color(0xFFE8EEFC),
        Color(0xFF1B2E4B),
        Color(0xFF2563EB)
    ),
    BEDROOM(
        "Bedroom",
        Color(0xFFEAF4EE),
        Color(0xFF15382C),
        Color(0xFF15803D)
    ),
    KITCHEN(
        "Kitchen",
        Color(0xFFFEF4E4),
        Color(0xFF3E2D14),
        Color(0xFFD97706)
    ),
    BATHROOM(
        "Bathroom",
        Color(0xFFE5F6FA),
        Color(0xFF133642),
        Color(0xFF0E7490)
    ),
    DINING(
        "Dining",
        Color(0xFFF4ECFA),
        Color(0xFF2D1E40),
        Color(0xFF7C3AED)
    ),
    STUDY(
        "Study / Office",
        Color(0xFFEDF2F7),
        Color(0xFF1D2C3D),
        Color(0xFF475569)
    ),
    BALCONY(
        "Balcony / Porch",
        Color(0xFFEFF7E9),
        Color(0xFF1F3818),
        Color(0xFF4D7C0F)
    ),
    HALLWAY(
        "Hallway",
        Color(0xFFF3F4F6),
        Color(0xFF1E293B),
        Color(0xFF64748B)
    ),
    POOJA(
        "Pooja Room",
        Color(0xFFFFF7E6),
        Color(0xFF3E2E12),
        Color(0xFFB45309)
    ),
    PARKING(
        "Car Parking",
        Color(0xFFEAECEF),
        Color(0xFF1E242D),
        Color(0xFF475569)
    ),
    GARDEN(
        "Garden",
        Color(0xFFDCFCE7),
        Color(0xFF133320),
        Color(0xFF16A34A)
    ),
    STORE(
        "Store Room",
        Color(0xFFF1ECE7),
        Color(0xFF2B241E),
        Color(0xFF78716C)
    )
}

data class LandSize(
    val widthMeters: Float = 9.144f,   // 30 ft
    val heightMeters: Float = 12.192f, // 40 ft
    val showBoundary: Boolean = true
) {
    val areaSqMeters: Float get() = widthMeters * heightMeters
}

data class RoomItem(
    val id: String,
    val name: String,
    val type: RoomType,
    val x: Float,      // World meters (left)
    val y: Float,      // World meters (top)
    val width: Float,  // World meters
    val height: Float  // World meters
) {
    val areaSqMeters: Float get() = width * height
    val right: Float get() = x + width
    val bottom: Float get() = y + height
    val centerX: Float get() = x + width / 2f
    val centerY: Float get() = y + height / 2f
}

data class OpeningItem(
    val id: String,
    val roomId: String,
    val wallSide: WallSide,
    val offsetRatio: Float,   // 0.1f..0.9f along wall length
    val widthMeters: Float,   // e.g. 0.9m for single door, 1.5m for window
    val kind: OpeningKind,
    val swingInward: Boolean = true,
    val swingFlip: Boolean = false
) {
    val isDoor: Boolean get() = kind != OpeningKind.WINDOW
}

data class DimensionLine(
    val id: String,
    val startX: Float,
    val startY: Float,
    val endX: Float,
    val endY: Float,
    val note: String = ""
) {
    val lengthMeters: Float get() = hypot(endX - startX, endY - startY)
}

data class WallCut(
    val id: String,
    val isHorizontal: Boolean,
    val coordMeters: Float,
    val startMeters: Float,
    val endMeters: Float
)

data class SelectedWallTarget(
    val isHorizontal: Boolean,
    val coordMeters: Float,
    val fullStartMeters: Float,
    val fullEndMeters: Float,
    val selectionStartRatio: Float = 0f,
    val selectionEndRatio: Float = 1f
) {
    val fullLengthMeters: Float get() = (fullEndMeters - fullStartMeters).coerceAtLeast(0f)
    val cutStartMeters: Float get() = fullStartMeters + fullLengthMeters * selectionStartRatio
    val cutEndMeters: Float get() = fullStartMeters + fullLengthMeters * selectionEndRatio
    val cutLengthMeters: Float get() = (cutEndMeters - cutStartMeters).coerceAtLeast(0f)
}

data class WallExtension(
    val id: String,
    val isHorizontal: Boolean,
    val coordMeters: Float,
    val startMeters: Float,
    val endMeters: Float
) {
    val lengthMeters: Float get() = kotlin.math.abs(endMeters - startMeters)
}

data class ExtendWallTarget(
    val isHorizontal: Boolean,
    val coordMeters: Float,
    val wallStartMeters: Float,
    val wallEndMeters: Float,
    val extendFromEnd: Boolean = true,
    val extensionMeters: Float = 1.2192f // 4 ft default
) {
    val wallLengthMeters: Float get() = (wallEndMeters - wallStartMeters).coerceAtLeast(0f)
    val previewStartMeters: Float
        get() = if (extendFromEnd) wallEndMeters else wallStartMeters - extensionMeters
    val previewEndMeters: Float
        get() = if (extendFromEnd) wallEndMeters + extensionMeters else wallStartMeters
}

data class PlanSnapshot(
    val planName: String,
    val landSize: LandSize,
    val rooms: List<RoomItem>,
    val openings: List<OpeningItem>,
    val dimensions: List<DimensionLine>,
    val removedWalls: List<WallCut> = emptyList(),
    val extendedWalls: List<WallExtension> = emptyList(),
    val facingDirection: FacingDirection = FacingDirection.EAST,
    val vastuEnabled: Boolean = true
)

sealed interface Selection {
    data object None : Selection
    data class Room(val id: String) : Selection
    data class Opening(val id: String) : Selection
    data class Dimension(val id: String) : Selection
}

enum class ResizeHandle {
    TOP_LEFT,
    TOP_RIGHT,
    BOTTOM_LEFT,
    BOTTOM_RIGHT
}

object DimensionFormatter {
    const val METERS_TO_FEET = 3.28084f
    private const val SQ_METERS_TO_SQ_FEET = 10.7639f

    fun toMeters(valueInUnit: Float, unit: UnitSystem): Float = when (unit) {
        UnitSystem.METERS -> valueInUnit
        UnitSystem.FEET -> valueInUnit / METERS_TO_FEET
    }

    fun fromMeters(meters: Float, unit: UnitSystem): Float = when (unit) {
        UnitSystem.METERS -> meters
        UnitSystem.FEET -> meters * METERS_TO_FEET
    }

    fun formatEditableNumber(meters: Float, unit: UnitSystem): String {
        val value = fromMeters(meters, unit)
        val rounded = (value * 100f).roundToInt() / 100f
        return if (rounded % 1f == 0f) {
            rounded.toInt().toString()
        } else {
            String.format(Locale.US, "%.2f", rounded).trimEnd('0').trimEnd('.')
        }
    }

    fun formatLength(meters: Float, unit: UnitSystem): String {
        return when (unit) {
            UnitSystem.METERS -> String.format(Locale.US, "%.2f m", meters)
            UnitSystem.FEET -> {
                val totalInches = (meters * METERS_TO_FEET * 12f).roundToInt()
                val feet = totalInches / 12
                val inches = totalInches % 12
                if (inches == 0) "${feet}'" else "${feet}' ${inches}\""
            }
        }
    }

    fun formatLengthCompact(meters: Float, unit: UnitSystem): String {
        return when (unit) {
            UnitSystem.METERS -> String.format(Locale.US, "%.1fm", meters)
            UnitSystem.FEET -> {
                val totalInches = (meters * METERS_TO_FEET * 12f).roundToInt()
                val feet = totalInches / 12
                val inches = totalInches % 12
                if (inches == 0) "${feet}'" else "${feet}'${inches}\""
            }
        }
    }

    fun formatArea(sqMeters: Float, unit: UnitSystem): String {
        return when (unit) {
            UnitSystem.METERS -> String.format(Locale.US, "%.1f m²", sqMeters)
            UnitSystem.FEET -> {
                val sqFt = (sqMeters * SQ_METERS_TO_SQ_FEET).roundToInt()
                "$sqFt sq ft"
            }
        }
    }

    fun snapValue(meters: Float, unit: UnitSystem, snapEnabled: Boolean): Float {
        if (!snapEnabled) return meters
        val step = when (unit) {
            UnitSystem.METERS -> 0.25f
            UnitSystem.FEET -> 1f / METERS_TO_FEET // 1 ft grid snap
        }
        return (meters / step).roundToInt() * step
    }

    fun gridStepMeters(unit: UnitSystem): Float = when (unit) {
        UnitSystem.METERS -> 0.25f
        UnitSystem.FEET -> 1f / METERS_TO_FEET
    }

    fun majorGridMultiple(): Int = 4 // Every 1.0m or 4ft
}
