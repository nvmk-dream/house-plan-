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

    @Test
    fun wallRemove_splitsAtPerpendicularJunctionsAndSubtractsPartialCutCleanly() {
        val hall = RoomItem("r_hall", "Hall", RoomType.HALL, 0f, 0f, 4f, 4f)
        val dining = RoomItem("r_din", "Dining", RoomType.DINING, 4f, 0f, 4f, 4f)
        val corridor = RoomItem("r_corr", "Corridor", RoomType.HALLWAY, 0f, 4f, 8f, 2f)
        val rooms = listOf(hall, dining, corridor)

        // Wall at y = 4.0 runs 0..8, split at x = 4.0 by Hall/Dining vertical wall
        val selectable = PlanGeometry.computeSelectableWallSegments(rooms, emptyList())
        val hallBottomSeg = selectable.find { it.isHorizontal && kotlin.math.abs(it.coordMeters - 4f) < 0.05f && it.startMeters < 0.1f }
        assertNotNull(hallBottomSeg)
        assertEquals(0f, hallBottomSeg?.startMeters ?: -1f, 0.01f)
        assertEquals(4f, hallBottomSeg?.endMeters ?: -1f, 0.01f)

        // Partial cut from 1.0m to 3.0m along y = 4.0 leaves [0..1] and [3..4] on Hall bottom and [4..8] on Dining/Corridor intact
        val cut = com.example.model.WallCut("wc1", isHorizontal = true, coordMeters = 4f, startMeters = 1f, endMeters = 3f)
        val rendered = PlanGeometry.computeRenderedWallSegments(rooms, listOf(cut))
        val hallKept = rendered.filter { it.roomId == "r_hall" && it.isHorizontal && kotlin.math.abs(it.coordMeters - 4f) < 0.05f }
        assertEquals(2, hallKept.size)
        assertEquals(0f, hallKept[0].startMeters, 0.01f)
        assertEquals(1f, hallKept[0].endMeters, 0.01f)
        assertEquals(3f, hallKept[1].startMeters, 0.01f)
        assertEquals(4f, hallKept[1].endMeters, 0.01f)

        // Adjacent room walls at y=0, x=0, x=8 remain completely intact
        val hallTop = rendered.filter { it.roomId == "r_hall" && it.isHorizontal && kotlin.math.abs(it.coordMeters - 0f) < 0.05f }
        assertEquals(1, hallTop.size)
        assertEquals(4f, hallTop[0].lengthMeters, 0.01f)
    }

    @Test
    fun allFiveDoorKinds_areSupportedAndAffectedByWallCutCheckWorks() {
        val doorKinds = listOf(
            OpeningKind.DOOR_SINGLE,
            OpeningKind.DOOR_DOUBLE,
            OpeningKind.DOOR_SLIDING,
            OpeningKind.DOOR_WOODEN,
            OpeningKind.DOOR_GLASS
        )
        assertEquals(5, doorKinds.size)

        val door = OpeningItem("d_wood", "r1", WallSide.TOP, 0.5f, 0.9144f, OpeningKind.DOOR_WOODEN)
        val cutHit = com.example.model.WallCut("wc_hit", isHorizontal = true, coordMeters = 0f, startMeters = 2.0f, endMeters = 3.0f)
        val cutMiss = com.example.model.WallCut("wc_miss", isHorizontal = true, coordMeters = 0f, startMeters = 0f, endMeters = 1.5f)
        assertEquals(true, PlanGeometry.isOpeningAffectedByWallCut(livingRoom, door, cutHit))
        assertEquals(false, PlanGeometry.isOpeningAffectedByWallCut(livingRoom, door, cutMiss))
    }

    @Test
    fun requirementsDefaults_hallKitchenCommonBathDefaultToOne() {
        val req = com.example.model.HouseRequirements()
        assertEquals(1, req.halls)
        assertEquals(1, req.kitchens)
        assertEquals(1, req.bathrooms)
        assertEquals(true, req.vastuEnabled)
    }

    @Test
    fun facingDirection_movesHallToSelectedSideAcrossAllFourDirections() {
        val directions = listOf(
            com.example.model.FacingDirection.NORTH,
            com.example.model.FacingDirection.SOUTH,
            com.example.model.FacingDirection.EAST,
            com.example.model.FacingDirection.WEST
        )
        for (vastu in listOf(true, false)) {
            val centers = directions.associateWith { dir ->
                val req = com.example.model.HouseRequirements(
                    facingDirection = dir,
                    vastuEnabled = vastu,
                    bedrooms = 2,
                    kitchens = 1,
                    halls = 1,
                    bathrooms = 1,
                    poojaRooms = 1
                )
                val snap = com.example.data.PlanGenerator.generateFromRequirements(req, UnitSystem.FEET)
                val hall = snap.rooms.first { it.type == RoomType.HALL }
                hall.centerX to hall.centerY
            }
            val northY = centers.getValue(com.example.model.FacingDirection.NORTH).second
            val southY = centers.getValue(com.example.model.FacingDirection.SOUTH).second
            val westX = centers.getValue(com.example.model.FacingDirection.WEST).first
            val eastX = centers.getValue(com.example.model.FacingDirection.EAST).first

            assertEquals(true, northY < southY)
            assertEquals(true, westX < eastX)
        }
    }

    @Test
    fun vastuEnabled_placesPoojaNeKitchenSeAndMasterSw() {
        for (dir in com.example.model.FacingDirection.entries) {
            val req = com.example.model.HouseRequirements(
                facingDirection = dir,
                vastuEnabled = true,
                bedrooms = 2,
                bedroomsWithAttachedBath = 1,
                kitchens = 1,
                halls = 1,
                bathrooms = 1,
                poojaRooms = 1
            )
            val snap = com.example.data.PlanGenerator.generateFromRequirements(req, UnitSystem.FEET)
            val halfW = snap.landSize.widthMeters / 2f
            val halfH = snap.landSize.heightMeters / 2f

            val pooja = snap.rooms.first { it.type == RoomType.POOJA }
            val kitchen = snap.rooms.first { it.type == RoomType.KITCHEN }
            val master = snap.rooms.first { it.name == "Master Bedroom" }

            // NE (Top-Right)
            assertEquals(true, pooja.centerX > halfW)
            assertEquals(true, pooja.centerY < halfH)
            // SE (Bottom-Right)
            assertEquals(true, kitchen.centerX > halfW)
            assertEquals(true, kitchen.centerY > halfH)
            // SW (Bottom-Left)
            assertEquals(true, master.centerX < halfW)
            assertEquals(true, master.centerY > halfH)
        }
    }

    @Test
    fun saved40x30Plan_hasExact32x22BuildingInside40x30Land() {
        val snap = com.example.data.PlanTemplates.twoBhk40x30SetbackPlan()
        assertEquals(40f, DimensionFormatter.fromMeters(snap.landSize.widthMeters, UnitSystem.FEET), 0.05f)
        assertEquals(30f, DimensionFormatter.fromMeters(snap.landSize.heightMeters, UnitSystem.FEET), 0.05f)
        assertEquals(com.example.model.FacingDirection.SOUTH, snap.facingDirection)

        val minX = snap.rooms.minOf { it.x }
        val maxX = snap.rooms.maxOf { it.right }
        val minY = snap.rooms.minOf { it.y }
        val maxY = snap.rooms.maxOf { it.bottom }

        assertEquals(6f, DimensionFormatter.fromMeters(minX, UnitSystem.FEET), 0.05f)
        assertEquals(38f, DimensionFormatter.fromMeters(maxX, UnitSystem.FEET), 0.05f)
        assertEquals(32f, DimensionFormatter.fromMeters(maxX - minX, UnitSystem.FEET), 0.05f)

        assertEquals(3f, DimensionFormatter.fromMeters(minY, UnitSystem.FEET), 0.05f)
        assertEquals(25f, DimensionFormatter.fromMeters(maxY, UnitSystem.FEET), 0.05f)
        assertEquals(22f, DimensionFormatter.fromMeters(maxY - minY, UnitSystem.FEET), 0.05f)

        assertEquals(true, snap.rooms.any { it.name == "Hall" })
        assertEquals(true, snap.rooms.any { it.name == "Kitchen" })
        assertEquals(true, snap.rooms.any { it.name == "Pooja Room" })
        assertEquals(true, snap.rooms.any { it.name == "Master Bedroom" })
        assertEquals(true, snap.rooms.any { it.name == "Utilities" })
        assertEquals(2, snap.rooms.count { it.name == "Attached Bath" })
    }

    @Test
    fun wallExtend_rendersInBoundsAndSupportsSelectionAndCutting() {
        val ext = com.example.model.WallExtension(
            id = "we_test",
            isHorizontal = true,
            coordMeters = 0f,
            startMeters = 5.0f,
            endMeters = 8.0f
        )
        val rendered = PlanGeometry.computeRenderedWallSegments(
            rooms = listOf(livingRoom),
            removedWalls = emptyList(),
            extendedWalls = listOf(ext)
        )
        assertEquals(true, rendered.any { it.roomId == "we_test" && it.lengthMeters == 3.0f })

        val bounds = PlanGeometry.computePlanBounds(
            rooms = listOf(livingRoom),
            dimensions = emptyList(),
            landSize = null,
            extendedWalls = listOf(ext)
        )
        assertEquals(8.0f, bounds.maxX, 0.01f)

        val selectable = PlanGeometry.computeSelectableWallSegments(
            rooms = listOf(livingRoom),
            removedWalls = emptyList(),
            extendedWalls = listOf(ext)
        )
        val hit = PlanGeometry.findNearestSelectableWallSegment(
            worldPoint = Offset(6.5f, 0.1f),
            rooms = listOf(livingRoom),
            removedWalls = emptyList(),
            extendedWalls = listOf(ext)
        )
        assertNotNull(hit)
        assertEquals(true, selectable.any { it.roomId == "we_test" })

        val cut = com.example.model.WallCut("wc_ext", isHorizontal = true, coordMeters = 0f, startMeters = 6.0f, endMeters = 8.0f)
        val afterCut = PlanGeometry.computeRenderedWallSegments(
            rooms = listOf(livingRoom),
            removedWalls = listOf(cut),
            extendedWalls = listOf(ext)
        )
        val keptExt = afterCut.first { it.roomId == "we_test" }
        assertEquals(5.0f, keptExt.startMeters, 0.01f)
        assertEquals(6.0f, keptExt.endMeters, 0.01f)
    }

    @Test
    fun wallExtend_clearsPreviousCutsAndDetectsCollinearContinuation() {
        val cut = com.example.model.WallCut("wc_old", isHorizontal = true, coordMeters = 4f, startMeters = 1f, endMeters = 5f)
        val ext = com.example.model.WallExtension("we_restore", isHorizontal = true, coordMeters = 4f, startMeters = 2f, endMeters = 4f)
        val remainingCuts = PlanGeometry.subtractExtensionFromCuts(listOf(cut), ext)
        assertEquals(2, remainingCuts.size)
        assertEquals(1f, remainingCuts[0].startMeters, 0.01f)
        assertEquals(2f, remainingCuts[0].endMeters, 0.01f)
        assertEquals(4f, remainingCuts[1].startMeters, 0.01f)
        assertEquals(5f, remainingCuts[1].endMeters, 0.01f)

        val hall = RoomItem("r_hall", "Hall", RoomType.HALL, 0f, 0f, 4f, 4f)
        val dining = RoomItem("r_din", "Dining", RoomType.DINING, 4f, 0f, 4f, 4f)
        val rooms = listOf(hall, dining)
        assertEquals(true, PlanGeometry.hasWallContinuationAt(true, 0f, 4f, checkForward = true, rooms = rooms, removedWalls = emptyList()))
        assertEquals(false, PlanGeometry.hasWallContinuationAt(true, 0f, 0f, checkForward = false, rooms = rooms, removedWalls = emptyList()))
        assertEquals(true, PlanGeometry.overlapsExistingWall(true, 0f, 4f, 5f, rooms = rooms, removedWalls = emptyList()))
        assertEquals(false, PlanGeometry.overlapsExistingWall(true, 0f, -2f, 0f, rooms = rooms, removedWalls = emptyList()))
    }
}
