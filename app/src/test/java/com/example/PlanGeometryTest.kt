package com.example

import androidx.compose.ui.geometry.Offset
import com.example.model.DimensionFormatter
import com.example.model.OpeningItem
import com.example.model.OpeningKind
import com.example.model.PlanGeometry
import com.example.model.RoomItem
import com.example.model.RoomType
import com.example.model.UnitSystem
import com.example.model.WallSide
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class PlanGeometryTest {

    private val livingRoom = RoomItem(
        id = "r1",
        name = "Living",
        type = RoomType.LIVING,
        x = 0f,
        y = 0f,
        width = 5.0f,
        height = 4.0f
    )

    @Test
    fun hitTestRoom_returnsRoomInsideBoundsAndNullOutside() {
        assertNotNull(PlanGeometry.hitTestRoom(Offset(2.5f, 2.0f), listOf(livingRoom)))
        assertNull(PlanGeometry.hitTestRoom(Offset(6.0f, 2.0f), listOf(livingRoom)))
    }

    @Test
    fun findNearestWall_snapsDoorToTopWall() {
        val snap = PlanGeometry.findNearestWall(Offset(2.5f, 0.2f), listOf(livingRoom))
        assertNotNull(snap)
        assertEquals("r1", snap?.roomId)
        assertEquals(WallSide.TOP, snap?.wallSide)
        assertEquals(0.5f, snap?.offsetRatio ?: 0f, 0.05f)
    }

    @Test
    fun computeOpeningGeometry_anchorsOnHostWall() {
        val door = OpeningItem(
            id = "d1",
            roomId = "r1",
            wallSide = WallSide.RIGHT,
            offsetRatio = 0.5f,
            widthMeters = 1.0f,
            kind = OpeningKind.DOOR_SINGLE
        )
        val geom = PlanGeometry.computeOpeningGeometry(livingRoom, door)
        assertEquals(5.0f, geom.center.x, 0.01f)
        assertEquals(2.0f, geom.center.y, 0.01f)
        assertEquals(-1f, geom.inwardNormal.x, 0.01f)
    }

    @Test
    fun dimensionFormatter_formatsMetersAndFeet() {
        assertEquals("3.00 m", DimensionFormatter.formatLength(3.0f, UnitSystem.METERS))
        assertEquals("10'", DimensionFormatter.formatLength(3.048f, UnitSystem.FEET))
        val meters = DimensionFormatter.toMeters(12f, UnitSystem.FEET)
        assertEquals(12f, DimensionFormatter.fromMeters(meters, UnitSystem.FEET), 0.01f)
    }

    @Test
    fun computePlanBounds_includesLandBoundary() {
        val land = com.example.model.LandSize(widthMeters = 9.144f, heightMeters = 12.192f, showBoundary = true)
        val bounds = PlanGeometry.computePlanBounds(emptyList(), emptyList(), land)
        assertEquals(9.144f, bounds.width, 0.01f)
        assertEquals(12.192f, bounds.height, 0.01f)
    }

    @Test
    fun planGenerator_generatesRoomsAndAttachedBathFromRequirements() {
        val req = com.example.model.HouseRequirements(
            plotWidthText = "30",
            plotLengthText = "40",
            bedrooms = 2,
            bedroomsWithAttachedBath = 1,
            kitchens = 1,
            bathrooms = 1,
            halls = 1,
            poojaRooms = 1,
            carParking = true
        )
        val snapshot = com.example.data.PlanGenerator.generateFromRequirements(req, UnitSystem.FEET)
        assertEquals(9.144f, snapshot.landSize.widthMeters, 0.05f)
        assertEquals(12.192f, snapshot.landSize.heightMeters, 0.05f)
        assertEquals(2, snapshot.rooms.count { it.type == RoomType.BEDROOM })
        assertEquals(2, snapshot.rooms.count { it.type == RoomType.BATHROOM }) // 1 attached + 1 common
        assertEquals(1, snapshot.rooms.count { it.type == RoomType.HALL })
        assertEquals(1, snapshot.rooms.count { it.type == RoomType.KITCHEN })
        assertEquals(1, snapshot.rooms.count { it.type == RoomType.POOJA })
        assertEquals(1, snapshot.rooms.count { it.type == RoomType.PARKING })
    }
}
