package com.example.data

import com.example.model.DimensionFormatter
import com.example.model.FacingDirection
import com.example.model.HouseRequirements
import com.example.model.LandSize
import com.example.model.OpeningItem
import com.example.model.OpeningKind
import com.example.model.PlanSnapshot
import com.example.model.RoomItem
import com.example.model.RoomType
import com.example.model.UnitSystem
import com.example.model.WallSide
import java.util.UUID
import kotlin.math.ceil
import kotlin.math.min

object PlanGenerator {

    private data class Rect(val x: Float, val y: Float, val w: Float, val h: Float)

    fun generateFromRequirements(
        req: HouseRequirements,
        unitSystem: UnitSystem
    ): PlanSnapshot {
        val rawW = req.plotWidthText.toFloatOrNull()?.coerceIn(10f, 300f)
            ?: if (unitSystem == UnitSystem.FEET) 30f else 9f
        val rawL = req.plotLengthText.toFloatOrNull()?.coerceIn(10f, 300f)
            ?: if (unitSystem == UnitSystem.FEET) 40f else 12f

        val landW = DimensionFormatter.toMeters(rawW, unitSystem).coerceIn(4f, 80f)
        val landL = DimensionFormatter.toMeters(rawL, unitSystem).coerceIn(4f, 80f)
        val landSize = LandSize(widthMeters = landW, heightMeters = landL, showBoundary = true)

        val setbackX = (landW * 0.04f).coerceIn(0.25f, 0.75f)
        val setbackY = (landL * 0.04f).coerceIn(0.25f, 0.75f)
        val buildRect = Rect(
            x = setbackX,
            y = setbackY,
            w = (landW - setbackX * 2f).coerceAtLeast(3.5f),
            h = (landL - setbackY * 2f).coerceAtLeast(3.5f)
        )

        val rooms = mutableListOf<RoomItem>()
        val openings = mutableListOf<OpeningItem>()

        fun uid(prefix: String) = "${prefix}_${UUID.randomUUID().toString().take(6)}"

        // 1. Carve Front Strip (Parking / Garden / Balcony) on the selected Facing side
        val coreRect = carveFrontExtrasStrip(
            req = req,
            build = buildRect,
            rooms = rooms,
            openings = openings,
            uid = ::uid
        )

        // 2. Layout interior core either with Vastu Shastra zoning or standard directional layout
        if (req.vastuEnabled) {
            layoutVastuCore(req, coreRect, rooms, openings, ::uid)
        } else {
            layoutStandardDirectionalCore(req, coreRect, rooms, openings, ::uid)
        }

        val unitTag = "${rawW.toInt()}' × ${rawL.toInt()}'"
        val vastuTag = if (req.vastuEnabled) " • Vastu" else ""
        val planTitle = "${req.houseType.label} • ${req.facingDirection.label}$vastuTag ($unitTag)"

        return PlanSnapshot(
            planName = planTitle,
            landSize = landSize,
            rooms = rooms,
            openings = openings,
            dimensions = emptyList(),
            removedWalls = emptyList(),
            facingDirection = req.facingDirection,
            vastuEnabled = req.vastuEnabled
        )
    }

    private fun carveFrontExtrasStrip(
        req: HouseRequirements,
        build: Rect,
        rooms: MutableList<RoomItem>,
        openings: MutableList<OpeningItem>,
        uid: (String) -> String
    ): Rect {
        val extras = mutableListOf<Pair<String, RoomType>>()
        if (req.carParking) extras.add("Car Parking" to RoomType.PARKING)
        if (req.garden) extras.add("Garden" to RoomType.GARDEN)
        if (req.balcony) extras.add("Balcony" to RoomType.BALCONY)
        if (extras.isEmpty()) return build

        val isHorizFront = req.facingDirection == FacingDirection.NORTH || req.facingDirection == FacingDirection.SOUTH
        val stripDepth = if (isHorizFront) {
            (build.h * 0.16f).coerceIn(1.4f, 2.8f)
        } else {
            (build.w * 0.17f).coerceIn(1.4f, 2.8f)
        }

        when (req.facingDirection) {
            FacingDirection.NORTH -> {
                val colW = build.w / extras.size
                extras.forEachIndexed { idx, (label, type) ->
                    val rm = RoomItem(uid("rm"), label, type, build.x + idx * colW, build.y, colW, stripDepth)
                    rooms.add(rm)
                    if (type == RoomType.BALCONY) {
                        openings.add(OpeningItem(uid("op"), rm.id, WallSide.BOTTOM, 0.5f, min(1.4f, colW * 0.5f), OpeningKind.DOOR_SLIDING))
                    }
                }
                return Rect(build.x, build.y + stripDepth, build.w, (build.h - stripDepth).coerceAtLeast(3.0f))
            }

            FacingDirection.SOUTH -> {
                val colW = build.w / extras.size
                val stripY = build.y + build.h - stripDepth
                extras.forEachIndexed { idx, (label, type) ->
                    val rm = RoomItem(uid("rm"), label, type, build.x + idx * colW, stripY, colW, stripDepth)
                    rooms.add(rm)
                    if (type == RoomType.BALCONY) {
                        openings.add(OpeningItem(uid("op"), rm.id, WallSide.TOP, 0.5f, min(1.4f, colW * 0.5f), OpeningKind.DOOR_SLIDING))
                    }
                }
                return Rect(build.x, build.y, build.w, (build.h - stripDepth).coerceAtLeast(3.0f))
            }

            FacingDirection.EAST -> {
                val rowH = build.h / extras.size
                val stripX = build.x + build.w - stripDepth
                extras.forEachIndexed { idx, (label, type) ->
                    val rm = RoomItem(uid("rm"), label, type, stripX, build.y + idx * rowH, stripDepth, rowH)
                    rooms.add(rm)
                    if (type == RoomType.BALCONY) {
                        openings.add(OpeningItem(uid("op"), rm.id, WallSide.LEFT, 0.5f, min(1.4f, rowH * 0.5f), OpeningKind.DOOR_SLIDING))
                    }
                }
                return Rect(build.x, build.y, (build.w - stripDepth).coerceAtLeast(3.0f), build.h)
            }

            FacingDirection.WEST -> {
                val rowH = build.h / extras.size
                extras.forEachIndexed { idx, (label, type) ->
                    val rm = RoomItem(uid("rm"), label, type, build.x, build.y + idx * rowH, stripDepth, rowH)
                    rooms.add(rm)
                    if (type == RoomType.BALCONY) {
                        openings.add(OpeningItem(uid("op"), rm.id, WallSide.RIGHT, 0.5f, min(1.4f, rowH * 0.5f), OpeningKind.DOOR_SLIDING))
                    }
                }
                return Rect(build.x + stripDepth, build.y, (build.w - stripDepth).coerceAtLeast(3.0f), build.h)
            }
        }
    }

    /**
     * Vastu Shastra core layout (Canvas Top=North, Right=East, Bottom=South, Left=West):
     * - Pooja Room -> North-East (Top-Right)
     * - Kitchen -> South-East (Bottom-Right)
     * - Master Bedroom -> South-West (Bottom-Left)
     * - Common Bathroom / Store / Secondary Bedrooms -> North-West / North / West
     * - Hall -> Always positioned on the selected FacingDirection side!
     */
    private fun layoutVastuCore(
        req: HouseRequirements,
        core: Rect,
        rooms: MutableList<RoomItem>,
        openings: MutableList<OpeningItem>,
        uid: (String) -> String
    ) {
        val hallCount = req.halls.coerceAtLeast(0)
        val bedCount = req.bedrooms.coerceAtLeast(0)
        val attachedCount = req.bedroomsWithAttachedBath.coerceIn(0, bedCount)
        val kitchenCount = req.kitchens.coerceAtLeast(0)
        val bathCount = req.bathrooms.coerceAtLeast(0)
        val poojaCount = req.poojaRooms.coerceAtLeast(0)

        when (req.facingDirection) {
            FacingDirection.EAST -> {
                // West Band (SW = Master Bed, NW = Other Beds / Common Bath / Store)
                // East Facing Band (NE = Pooja, East = Hall + Dining, SE = Kitchen)
                val eastShare = if (req.largeHall) 0.50f else 0.44f
                val westW = if (bedCount > 0 || bathCount > 0 || req.storeRoom) core.w * (1f - eastShare) else 0f
                val eastW = core.w - westW

                if (eastW > 0.5f) {
                    val eastRect = Rect(core.x + westW, core.y, eastW, core.h)
                    val poojaH = if (poojaCount > 0) eastRect.h * 0.17f else 0f
                    val kitchenH = if (kitchenCount > 0) eastRect.h * 0.27f else 0f
                    val diningH = if (req.diningArea) eastRect.h * 0.16f else 0f
                    val hallH = (eastRect.h - poojaH - kitchenH - diningH).coerceAtLeast(0f)

                    var cy = eastRect.y
                    if (poojaCount > 0 && poojaH > 0.3f) {
                        addSubRoomsVertical(
                            rect = Rect(eastRect.x, cy, eastRect.w, poojaH),
                            count = poojaCount,
                            baseName = "Pooja Room",
                            type = RoomType.POOJA,
                            doorWall = WallSide.BOTTOM,
                            rooms = rooms,
                            openings = openings,
                            uid = uid
                        )
                        cy += poojaH
                    }
                    if (hallCount > 0 && hallH > 0.4f) {
                        addHallBand(
                            rect = Rect(eastRect.x, cy, eastRect.w, hallH),
                            hallCount = hallCount,
                            horizontalSplit = false,
                            mainDoorWall = WallSide.RIGHT,
                            windowWall = WallSide.RIGHT,
                            rooms = rooms,
                            openings = openings,
                            uid = uid
                        )
                        cy += hallH
                    }
                    if (req.diningArea && diningH > 0.3f) {
                        val dining = RoomItem(uid("rm"), "Dining Area", RoomType.DINING, eastRect.x, cy, eastRect.w, diningH)
                        rooms.add(dining)
                        openings.add(OpeningItem(uid("op"), dining.id, WallSide.LEFT, 0.5f, min(1.0f, diningH * 0.5f), OpeningKind.DOOR_SINGLE))
                        cy += diningH
                    }
                    if (kitchenCount > 0 && kitchenH > 0.3f) {
                        addKitchenBand(
                            rect = Rect(eastRect.x, cy, eastRect.w, (eastRect.y + eastRect.h - cy).coerceAtLeast(kitchenH)),
                            count = kitchenCount,
                            openKitchen = req.openKitchen,
                            doorWall = WallSide.TOP,
                            windowWall = WallSide.RIGHT,
                            rooms = rooms,
                            openings = openings,
                            uid = uid
                        )
                    }
                }

                if (westW > 0.5f) {
                    layoutVastuPrivateWestZone(
                        rect = Rect(core.x, core.y, westW, core.h),
                        bedCount = bedCount,
                        attachedCount = attachedCount,
                        bathCount = bathCount,
                        storeRoom = req.storeRoom,
                        masterAtBottom = true, // SW corner
                        doorSideToHall = WallSide.RIGHT,
                        rooms = rooms,
                        openings = openings,
                        uid = uid
                    )
                }
            }

            FacingDirection.NORTH -> {
                // North Facing Band (NW = Common Bath/Store, North = Hall + Dining, NE = Pooja)
                // South Band (SW = Master Bed + Extra Beds, SE = Kitchen)
                val northShare = if (req.largeHall) 0.46f else 0.40f
                val northH = core.h * northShare
                val southH = core.h - northH

                // North Band
                val nwW = if (bathCount > 0 || req.storeRoom) core.w * 0.24f else 0f
                val neW = if (poojaCount > 0) core.w * 0.20f else 0f
                val hallZoneW = (core.w - nwW - neW).coerceAtLeast(1.0f)

                if (nwW > 0.4f) {
                    addNwUtilityStack(
                        rect = Rect(core.x, core.y, nwW, northH),
                        bathCount = bathCount,
                        storeRoom = req.storeRoom,
                        doorWall = WallSide.RIGHT,
                        rooms = rooms,
                        openings = openings,
                        uid = uid
                    )
                }

                val hallStartX = core.x + nwW
                if (req.diningArea && hallCount > 0) {
                    val hW = hallZoneW * 0.68f
                    val dW = hallZoneW - hW
                    addHallBand(
                        rect = Rect(hallStartX, core.y, hW, northH),
                        hallCount = hallCount,
                        horizontalSplit = true,
                        mainDoorWall = WallSide.TOP,
                        windowWall = WallSide.TOP,
                        rooms = rooms,
                        openings = openings,
                        uid = uid
                    )
                    val dining = RoomItem(uid("rm"), "Dining Area", RoomType.DINING, hallStartX + hW, core.y, dW, northH)
                    rooms.add(dining)
                    openings.add(OpeningItem(uid("op"), dining.id, WallSide.LEFT, 0.5f, min(1.0f, northH * 0.45f), OpeningKind.DOOR_SLIDING))
                } else if (hallCount > 0) {
                    addHallBand(
                        rect = Rect(hallStartX, core.y, hallZoneW, northH),
                        hallCount = hallCount,
                        horizontalSplit = true,
                        mainDoorWall = WallSide.TOP,
                        windowWall = WallSide.TOP,
                        rooms = rooms,
                        openings = openings,
                        uid = uid
                    )
                } else if (req.diningArea) {
                    rooms.add(RoomItem(uid("rm"), "Dining Area", RoomType.DINING, hallStartX, core.y, hallZoneW, northH))
                }

                if (poojaCount > 0 && neW > 0.4f) {
                    addSubRoomsVertical(
                        rect = Rect(core.x + nwW + hallZoneW, core.y, neW, northH),
                        count = poojaCount,
                        baseName = "Pooja Room",
                        type = RoomType.POOJA,
                        doorWall = WallSide.LEFT,
                        rooms = rooms,
                        openings = openings,
                        uid = uid
                    )
                }

                // South Band: Master Bed + Bedrooms (SW) & Kitchen (SE)
                val seKitchenW = if (kitchenCount > 0) {
                    if (bedCount == 0) core.w else core.w * 0.34f
                } else 0f
                val swBedsW = core.w - seKitchenW

                if (bedCount > 0 && swBedsW > 0.5f) {
                    addBedroomGrid(
                        rect = Rect(core.x, core.y + northH, swBedsW, southH),
                        bedCount = bedCount,
                        attachedCount = attachedCount,
                        masterAtBottomLeft = true,
                        doorWall = WallSide.TOP,
                        windowWall = WallSide.BOTTOM,
                        rooms = rooms,
                        openings = openings,
                        uid = uid
                    )
                }
                if (kitchenCount > 0 && seKitchenW > 0.5f) {
                    addKitchenBand(
                        rect = Rect(core.x + swBedsW, core.y + northH, seKitchenW, southH),
                        count = kitchenCount,
                        openKitchen = req.openKitchen,
                        doorWall = WallSide.TOP,
                        windowWall = WallSide.RIGHT,
                        rooms = rooms,
                        openings = openings,
                        uid = uid
                    )
                }
            }

            FacingDirection.WEST -> {
                // West Facing Band (NW/W = Hall, SW = Master Bedroom)
                // East Rear Band (NE = Pooja + Dining, E = Extra Beds/Common Bath/Store, SE = Kitchen)
                val westShare = if (req.largeHall) 0.52f else 0.46f
                val westW = core.w * westShare
                val eastW = core.w - westW

                // West Column: Hall (Top/NW) + Master Bedroom (Bottom/SW)
                val masterInWest = bedCount > 0
                val hallH = if (masterInWest) {
                    if (hallCount > 0) core.h * (if (req.largeHall) 0.54f else 0.48f) else 0f
                } else {
                    core.h
                }
                val masterH = core.h - hallH

                if (hallCount > 0 && hallH > 0.5f) {
                    addHallBand(
                        rect = Rect(core.x, core.y, westW, hallH),
                        hallCount = hallCount,
                        horizontalSplit = false,
                        mainDoorWall = WallSide.LEFT,
                        windowWall = WallSide.LEFT,
                        rooms = rooms,
                        openings = openings,
                        uid = uid
                    )
                }
                if (masterInWest && masterH > 0.5f) {
                    addSingleBedroom(
                        rect = Rect(core.x, core.y + hallH, westW, masterH),
                        name = "Master Bedroom",
                        withAttachedBath = attachedCount >= 1,
                        doorWall = WallSide.TOP,
                        windowWall = WallSide.BOTTOM,
                        rooms = rooms,
                        openings = openings,
                        uid = uid
                    )
                }

                // East Column: NE (Pooja/Dining) -> Middle (Extra Beds/Bath/Store) -> SE (Kitchen)
                val eastRect = Rect(core.x + westW, core.y, eastW, core.h)
                val topNeWeight = if (poojaCount > 0 || req.diningArea) 0.24f else 0f
                val kitchenWeight = if (kitchenCount > 0) 0.30f else 0f
                val remBedCount = (bedCount - 1).coerceAtLeast(0)
                val midWeight = if (remBedCount > 0 || bathCount > 0 || req.storeRoom) {
                    (1f - topNeWeight - kitchenWeight).coerceAtLeast(0.28f)
                } else 0f
                val totalWt = (topNeWeight + midWeight + kitchenWeight).coerceAtLeast(0.01f)

                var cy = eastRect.y
                if (topNeWeight > 0f) {
                    val neH = eastRect.h * (topNeWeight / totalWt)
                    if (poojaCount > 0 && req.diningArea) {
                        val dW = eastRect.w * 0.58f
                        val dining = RoomItem(uid("rm"), "Dining Area", RoomType.DINING, eastRect.x, cy, dW, neH)
                        rooms.add(dining)
                        openings.add(OpeningItem(uid("op"), dining.id, WallSide.LEFT, 0.5f, min(1.0f, neH * 0.5f), OpeningKind.DOOR_SLIDING))
                        addSubRoomsVertical(
                            rect = Rect(eastRect.x + dW, cy, eastRect.w - dW, neH),
                            count = poojaCount,
                            baseName = "Pooja Room",
                            type = RoomType.POOJA,
                            doorWall = WallSide.LEFT,
                            rooms = rooms,
                            openings = openings,
                            uid = uid
                        )
                    } else if (poojaCount > 0) {
                        addSubRoomsVertical(
                            rect = Rect(eastRect.x, cy, eastRect.w, neH),
                            count = poojaCount,
                            baseName = "Pooja Room",
                            type = RoomType.POOJA,
                            doorWall = WallSide.LEFT,
                            rooms = rooms,
                            openings = openings,
                            uid = uid
                        )
                    } else if (req.diningArea) {
                        val dining = RoomItem(uid("rm"), "Dining Area", RoomType.DINING, eastRect.x, cy, eastRect.w, neH)
                        rooms.add(dining)
                        openings.add(OpeningItem(uid("op"), dining.id, WallSide.LEFT, 0.5f, min(1.0f, neH * 0.5f), OpeningKind.DOOR_SINGLE))
                    }
                    cy += neH
                }

                if (midWeight > 0f) {
                    val midH = eastRect.h * (midWeight / totalWt)
                    layoutRemainingRoomsGrid(
                        rect = Rect(eastRect.x, cy, eastRect.w, midH),
                        extraBedroomStartIdx = 2,
                        extraBedrooms = remBedCount,
                        extraAttachedCount = (attachedCount - 1).coerceAtLeast(0),
                        bathCount = bathCount,
                        storeRoom = req.storeRoom,
                        doorWall = WallSide.LEFT,
                        rooms = rooms,
                        openings = openings,
                        uid = uid
                    )
                    cy += midH
                }

                if (kitchenCount > 0) {
                    val kH = (eastRect.y + eastRect.h - cy).coerceAtLeast(1.2f)
                    addKitchenBand(
                        rect = Rect(eastRect.x, cy, eastRect.w, kH),
                        count = kitchenCount,
                        openKitchen = req.openKitchen,
                        doorWall = WallSide.LEFT,
                        windowWall = WallSide.RIGHT,
                        rooms = rooms,
                        openings = openings,
                        uid = uid
                    )
                }
            }

            FacingDirection.SOUTH -> {
                // South Facing Band (SW = Master Bed, South-Center = Hall, SE = Kitchen)
                // North Rear Band (NW = Extra Beds/Common Bath/Store, NE = Pooja + Dining)
                val southShare = if (req.largeHall) 0.52f else 0.46f
                val southH = core.h * southShare
                val northH = core.h - southH

                // North Band
                val neW = if (poojaCount > 0 || req.diningArea) core.w * 0.34f else 0f
                val nwW = core.w - neW
                val remBedCount = (bedCount - 1).coerceAtLeast(0)

                if (nwW > 0.5f && (remBedCount > 0 || bathCount > 0 || req.storeRoom)) {
                    layoutRemainingRoomsGrid(
                        rect = Rect(core.x, core.y, nwW, northH),
                        extraBedroomStartIdx = 2,
                        extraBedrooms = remBedCount,
                        extraAttachedCount = (attachedCount - 1).coerceAtLeast(0),
                        bathCount = bathCount,
                        storeRoom = req.storeRoom,
                        doorWall = WallSide.BOTTOM,
                        rooms = rooms,
                        openings = openings,
                        uid = uid
                    )
                }
                if (neW > 0.4f) {
                    val neRect = Rect(core.x + nwW, core.y, neW, northH)
                    if (poojaCount > 0 && req.diningArea) {
                        val pH = neRect.h * 0.42f
                        addSubRoomsVertical(
                            rect = Rect(neRect.x, neRect.y, neRect.w, pH),
                            count = poojaCount,
                            baseName = "Pooja Room",
                            type = RoomType.POOJA,
                            doorWall = WallSide.BOTTOM,
                            rooms = rooms,
                            openings = openings,
                            uid = uid
                        )
                        val dining = RoomItem(uid("rm"), "Dining Area", RoomType.DINING, neRect.x, neRect.y + pH, neRect.w, neRect.h - pH)
                        rooms.add(dining)
                        openings.add(OpeningItem(uid("op"), dining.id, WallSide.BOTTOM, 0.5f, min(1.0f, neRect.w * 0.5f), OpeningKind.DOOR_SINGLE))
                    } else if (poojaCount > 0) {
                        addSubRoomsVertical(
                            rect = neRect,
                            count = poojaCount,
                            baseName = "Pooja Room",
                            type = RoomType.POOJA,
                            doorWall = WallSide.BOTTOM,
                            rooms = rooms,
                            openings = openings,
                            uid = uid
                        )
                    } else if (req.diningArea) {
                        val dining = RoomItem(uid("rm"), "Dining Area", RoomType.DINING, neRect.x, neRect.y, neRect.w, neRect.h)
                        rooms.add(dining)
                        openings.add(OpeningItem(uid("op"), dining.id, WallSide.BOTTOM, 0.5f, min(1.0f, neRect.w * 0.5f), OpeningKind.DOOR_SINGLE))
                    }
                }

                // South Band: SW (Master Bed) | South-Center (Hall) | SE (Kitchen)
                val southY = core.y + northH
                val swW = if (bedCount > 0) core.w * 0.34f else 0f
                val seW = if (kitchenCount > 0) core.w * 0.28f else 0f
                val hallW = (core.w - swW - seW).coerceAtLeast(1.0f)

                if (bedCount > 0 && swW > 0.5f) {
                    addSingleBedroom(
                        rect = Rect(core.x, southY, swW, southH),
                        name = "Master Bedroom",
                        withAttachedBath = attachedCount >= 1,
                        doorWall = WallSide.RIGHT,
                        windowWall = WallSide.LEFT,
                        rooms = rooms,
                        openings = openings,
                        uid = uid
                    )
                }
                if (hallCount > 0) {
                    addHallBand(
                        rect = Rect(core.x + swW, southY, hallW, southH),
                        hallCount = hallCount,
                        horizontalSplit = true,
                        mainDoorWall = WallSide.BOTTOM,
                        windowWall = WallSide.BOTTOM,
                        rooms = rooms,
                        openings = openings,
                        uid = uid
                    )
                }
                if (kitchenCount > 0 && seW > 0.5f) {
                    addKitchenBand(
                        rect = Rect(core.x + swW + hallW, southY, seW, southH),
                        count = kitchenCount,
                        openKitchen = req.openKitchen,
                        doorWall = WallSide.LEFT,
                        windowWall = WallSide.RIGHT,
                        rooms = rooms,
                        openings = openings,
                        uid = uid
                    )
                }
            }
        }
    }

    /**
     * Non-Vastu directional core layout:
     * Places the Social Zone (Hall + Kitchen/Dining/Pooja/Store) on the selected FacingDirection side
     * and the Private Zone (Bedrooms + Baths) on the rear side.
     */
    private fun layoutStandardDirectionalCore(
        req: HouseRequirements,
        core: Rect,
        rooms: MutableList<RoomItem>,
        openings: MutableList<OpeningItem>,
        uid: (String) -> String
    ) {
        val hasBeds = req.bedrooms > 0 || req.bathrooms > 0
        val socialShare = when {
            !hasBeds -> 1.0f
            req.largeHall -> 0.46f
            else -> 0.38f
        }

        val hallCount = req.halls.coerceAtLeast(if (req.kitchens == 0 && !hasBeds) 1 else 0)
        val sideSpecs = mutableListOf<Pair<String, RoomType>>()
        if (req.diningArea) sideSpecs.add("Dining Area" to RoomType.DINING)
        repeat(req.kitchens.coerceAtLeast(0)) { i ->
            val label = if (req.kitchens <= 1) {
                if (req.openKitchen) "Open Kitchen" else "Kitchen"
            } else "Kitchen ${i + 1}"
            sideSpecs.add(label to RoomType.KITCHEN)
        }
        repeat(req.poojaRooms.coerceAtLeast(0)) { i ->
            sideSpecs.add((if (req.poojaRooms <= 1) "Pooja Room" else "Pooja ${i + 1}") to RoomType.POOJA)
        }
        if (req.storeRoom) sideSpecs.add("Store Room" to RoomType.STORE)

        val isHorizFront = req.facingDirection == FacingDirection.NORTH || req.facingDirection == FacingDirection.SOUTH

        val socialRect: Rect
        val privateRect: Rect
        if (isHorizFront) {
            val sH = core.h * socialShare
            val pH = core.h - sH
            if (req.facingDirection == FacingDirection.NORTH) {
                socialRect = Rect(core.x, core.y, core.w, sH)
                privateRect = Rect(core.x, core.y + sH, core.w, pH)
            } else {
                privateRect = Rect(core.x, core.y, core.w, pH)
                socialRect = Rect(core.x, core.y + pH, core.w, sH)
            }
        } else {
            val sW = core.w * socialShare
            val pW = core.w - sW
            if (req.facingDirection == FacingDirection.WEST) {
                socialRect = Rect(core.x, core.y, sW, core.h)
                privateRect = Rect(core.x + sW, core.y, pW, core.h)
            } else {
                privateRect = Rect(core.x, core.y, pW, core.h)
                socialRect = Rect(core.x + pW, core.y, sW, core.h)
            }
        }

        val mainDoorWall = when (req.facingDirection) {
            FacingDirection.NORTH -> WallSide.TOP
            FacingDirection.SOUTH -> WallSide.BOTTOM
            FacingDirection.EAST -> WallSide.RIGHT
            FacingDirection.WEST -> WallSide.LEFT
        }

        if (isHorizFront) {
            val hallFrac = when {
                sideSpecs.isEmpty() -> 1f
                hallCount == 0 -> 0f
                req.largeHall -> 0.62f
                else -> 0.54f
            }
            val hallW = socialRect.w * hallFrac
            val sideW = socialRect.w - hallW
            if (hallCount > 0 && hallW > 0.4f) {
                addHallBand(Rect(socialRect.x, socialRect.y, hallW, socialRect.h), hallCount, true, mainDoorWall, mainDoorWall, rooms, openings, uid)
            }
            if (sideSpecs.isNotEmpty() && sideW > 0.4f) {
                val rH = socialRect.h / sideSpecs.size
                sideSpecs.forEachIndexed { idx, (label, type) ->
                    val rm = RoomItem(uid("rm"), label, type, socialRect.x + hallW, socialRect.y + idx * rH, sideW, rH)
                    rooms.add(rm)
                    openings.add(OpeningItem(uid("op"), rm.id, WallSide.LEFT, 0.5f, min(1.0f, rH * 0.5f), OpeningKind.DOOR_SINGLE))
                }
            }
        } else {
            val hallFrac = when {
                sideSpecs.isEmpty() -> 1f
                hallCount == 0 -> 0f
                req.largeHall -> 0.60f
                else -> 0.52f
            }
            val hallH = socialRect.h * hallFrac
            val sideH = socialRect.h - hallH
            if (hallCount > 0 && hallH > 0.4f) {
                addHallBand(Rect(socialRect.x, socialRect.y, socialRect.w, hallH), hallCount, false, mainDoorWall, mainDoorWall, rooms, openings, uid)
            }
            if (sideSpecs.isNotEmpty() && sideH > 0.4f) {
                val cW = socialRect.w / sideSpecs.size
                sideSpecs.forEachIndexed { idx, (label, type) ->
                    val rm = RoomItem(uid("rm"), label, type, socialRect.x + idx * cW, socialRect.y + hallH, cW, sideH)
                    rooms.add(rm)
                    openings.add(OpeningItem(uid("op"), rm.id, WallSide.TOP, 0.5f, min(1.0f, cW * 0.5f), OpeningKind.DOOR_SINGLE))
                }
            }
        }

        if (hasBeds && privateRect.w > 0.5f && privateRect.h > 0.5f) {
            layoutRemainingRoomsGrid(
                rect = privateRect,
                extraBedroomStartIdx = 1,
                extraBedrooms = req.bedrooms,
                extraAttachedCount = req.bedroomsWithAttachedBath.coerceIn(0, req.bedrooms),
                bathCount = req.bathrooms,
                storeRoom = false,
                doorWall = when (req.facingDirection) {
                    FacingDirection.NORTH -> WallSide.TOP
                    FacingDirection.SOUTH -> WallSide.BOTTOM
                    FacingDirection.EAST -> WallSide.RIGHT
                    FacingDirection.WEST -> WallSide.LEFT
                },
                rooms = rooms,
                openings = openings,
                uid = uid
            )
        }
    }

    private fun layoutVastuPrivateWestZone(
        rect: Rect,
        bedCount: Int,
        attachedCount: Int,
        bathCount: Int,
        storeRoom: Boolean,
        masterAtBottom: Boolean,
        doorSideToHall: WallSide,
        rooms: MutableList<RoomItem>,
        openings: MutableList<OpeningItem>,
        uid: (String) -> String
    ) {
        val remBeds = (bedCount - 1).coerceAtLeast(0)
        val hasTop = remBeds > 0 || bathCount > 0 || storeRoom
        val masterH = if (bedCount > 0) {
            if (!hasTop) rect.h else rect.h * 0.52f
        } else 0f
        val topH = rect.h - masterH

        if (hasTop && topH > 0.5f) {
            layoutRemainingRoomsGrid(
                rect = Rect(rect.x, rect.y, rect.w, topH),
                extraBedroomStartIdx = 2,
                extraBedrooms = remBeds,
                extraAttachedCount = (attachedCount - 1).coerceAtLeast(0),
                bathCount = bathCount,
                storeRoom = storeRoom,
                doorWall = doorSideToHall,
                rooms = rooms,
                openings = openings,
                uid = uid
            )
        }
        if (bedCount > 0 && masterH > 0.5f) {
            val my = if (masterAtBottom) rect.y + topH else rect.y
            addSingleBedroom(
                rect = Rect(rect.x, my, rect.w, masterH),
                name = "Master Bedroom",
                withAttachedBath = attachedCount >= 1,
                doorWall = doorSideToHall,
                windowWall = WallSide.LEFT,
                rooms = rooms,
                openings = openings,
                uid = uid
            )
        }
    }

    private fun addHallBand(
        rect: Rect,
        hallCount: Int,
        horizontalSplit: Boolean,
        mainDoorWall: WallSide,
        windowWall: WallSide,
        rooms: MutableList<RoomItem>,
        openings: MutableList<OpeningItem>,
        uid: (String) -> String
    ) {
        if (hallCount <= 0) return
        val wEach = if (horizontalSplit) rect.w / hallCount else rect.w
        val hEach = if (horizontalSplit) rect.h else rect.h / hallCount
        repeat(hallCount) { i ->
            val rx = if (horizontalSplit) rect.x + i * wEach else rect.x
            val ry = if (horizontalSplit) rect.y else rect.y + i * hEach
            val hall = RoomItem(
                id = uid("rm"),
                name = if (hallCount == 1) "Hall" else "Hall ${i + 1}",
                type = RoomType.HALL,
                x = rx,
                y = ry,
                width = wEach,
                height = hEach
            )
            rooms.add(hall)
            if (i == 0) {
                val doorW = min(1.05f, min(wEach, hEach) * 0.48f)
                openings.add(OpeningItem(uid("op"), hall.id, mainDoorWall, 0.35f, doorW, OpeningKind.DOOR_SINGLE, swingInward = true))
                openings.add(OpeningItem(uid("op"), hall.id, windowWall, 0.72f, min(1.5f, min(wEach, hEach) * 0.45f), OpeningKind.WINDOW))
            }
        }
    }

    private fun addKitchenBand(
        rect: Rect,
        count: Int,
        openKitchen: Boolean,
        doorWall: WallSide,
        windowWall: WallSide,
        rooms: MutableList<RoomItem>,
        openings: MutableList<OpeningItem>,
        uid: (String) -> String
    ) {
        if (count <= 0) return
        val rowH = rect.h / count
        repeat(count) { i ->
            val label = if (count == 1) {
                if (openKitchen) "Open Kitchen" else "Kitchen"
            } else "Kitchen ${i + 1}"
            val rm = RoomItem(uid("rm"), label, RoomType.KITCHEN, rect.x, rect.y + i * rowH, rect.w, rowH)
            rooms.add(rm)
            val dKind = if (openKitchen) OpeningKind.DOOR_SLIDING else OpeningKind.DOOR_SINGLE
            openings.add(OpeningItem(uid("op"), rm.id, doorWall, 0.5f, min(1.1f, min(rect.w, rowH) * 0.5f), dKind))
            openings.add(OpeningItem(uid("op"), rm.id, windowWall, 0.5f, min(1.2f, min(rect.w, rowH) * 0.48f), OpeningKind.WINDOW))
        }
    }

    private fun addSubRoomsVertical(
        rect: Rect,
        count: Int,
        baseName: String,
        type: RoomType,
        doorWall: WallSide,
        rooms: MutableList<RoomItem>,
        openings: MutableList<OpeningItem>,
        uid: (String) -> String
    ) {
        if (count <= 0) return
        val rowH = rect.h / count
        repeat(count) { i ->
            val name = if (count == 1) baseName else "$baseName ${i + 1}"
            val rm = RoomItem(uid("rm"), name, type, rect.x, rect.y + i * rowH, rect.w, rowH)
            rooms.add(rm)
            val dKind = if (type == RoomType.POOJA) OpeningKind.DOOR_DOUBLE else OpeningKind.DOOR_SINGLE
            openings.add(OpeningItem(uid("op"), rm.id, doorWall, 0.5f, min(0.85f, min(rect.w, rowH) * 0.55f), dKind))
        }
    }

    private fun addNwUtilityStack(
        rect: Rect,
        bathCount: Int,
        storeRoom: Boolean,
        doorWall: WallSide,
        rooms: MutableList<RoomItem>,
        openings: MutableList<OpeningItem>,
        uid: (String) -> String
    ) {
        val items = mutableListOf<Pair<String, RoomType>>()
        repeat(bathCount) { i ->
            items.add((if (bathCount == 1) "Common Bath" else "Bath ${i + 1}") to RoomType.BATHROOM)
        }
        if (storeRoom) items.add("Store Room" to RoomType.STORE)
        if (items.isEmpty()) return
        val rowH = rect.h / items.size
        items.forEachIndexed { idx, (label, type) ->
            val rm = RoomItem(uid("rm"), label, type, rect.x, rect.y + idx * rowH, rect.w, rowH)
            rooms.add(rm)
            openings.add(OpeningItem(uid("op"), rm.id, doorWall, 0.5f, min(0.76f, min(rect.w, rowH) * 0.55f), OpeningKind.DOOR_SINGLE))
        }
    }

    private fun addSingleBedroom(
        rect: Rect,
        name: String,
        withAttachedBath: Boolean,
        doorWall: WallSide,
        windowWall: WallSide,
        rooms: MutableList<RoomItem>,
        openings: MutableList<OpeningItem>,
        uid: (String) -> String
    ) {
        val bed = RoomItem(uid("rm"), name, RoomType.BEDROOM, rect.x, rect.y, rect.w, rect.h)
        rooms.add(bed)
        openings.add(OpeningItem(uid("op"), bed.id, doorWall, 0.35f, min(0.91f, min(rect.w, rect.h) * 0.38f), OpeningKind.DOOR_SINGLE))
        openings.add(OpeningItem(uid("op"), bed.id, windowWall, 0.5f, min(1.4f, min(rect.w, rect.h) * 0.42f), OpeningKind.WINDOW))

        if (withAttachedBath && rect.w >= 2.0f && rect.h >= 2.0f) {
            val abW = (rect.w * 0.40f).coerceIn(1.2f, 2.0f)
            val abH = (rect.h * 0.40f).coerceIn(1.2f, 1.9f)
            val bath = RoomItem(uid("rm"), "Attached Bath", RoomType.BATHROOM, bed.right - abW, bed.y, abW, abH)
            rooms.add(bath)
            openings.add(OpeningItem(uid("op"), bath.id, WallSide.LEFT, 0.5f, min(0.75f, abH * 0.55f), OpeningKind.DOOR_SINGLE))
        }
    }

    private fun addBedroomGrid(
        rect: Rect,
        bedCount: Int,
        attachedCount: Int,
        masterAtBottomLeft: Boolean,
        doorWall: WallSide,
        windowWall: WallSide,
        rooms: MutableList<RoomItem>,
        openings: MutableList<OpeningItem>,
        uid: (String) -> String
    ) {
        val cols = if (bedCount <= 1) 1 else 2
        val rows = ceil(bedCount / cols.toFloat()).toInt().coerceAtLeast(1)
        val cW = rect.w / cols
        val cH = rect.h / rows

        for (i in 0 until bedCount) {
            val r = if (masterAtBottomLeft) (rows - 1 - i / cols) else (i / cols)
            val c = i % cols
            val name = if (i == 0) "Master Bedroom" else "Bedroom ${i + 1}"
            addSingleBedroom(
                rect = Rect(rect.x + c * cW, rect.y + r * cH, cW, cH),
                name = name,
                withAttachedBath = i < attachedCount,
                doorWall = doorWall,
                windowWall = windowWall,
                rooms = rooms,
                openings = openings,
                uid = uid
            )
        }
    }

    private fun layoutRemainingRoomsGrid(
        rect: Rect,
        extraBedroomStartIdx: Int,
        extraBedrooms: Int,
        extraAttachedCount: Int,
        bathCount: Int,
        storeRoom: Boolean,
        doorWall: WallSide,
        rooms: MutableList<RoomItem>,
        openings: MutableList<OpeningItem>,
        uid: (String) -> String
    ) {
        val hasUtilityCell = bathCount > 0 || storeRoom
        val totalCells = extraBedrooms + (if (hasUtilityCell) 1 else 0)
        if (totalCells <= 0) return

        val cols = if (totalCells <= 1) 1 else if (rect.w >= rect.h * 1.15f) totalCells.coerceAtMost(3) else 2
        val rows = ceil(totalCells / cols.toFloat()).toInt().coerceAtLeast(1)
        val cW = rect.w / cols
        val cH = rect.h / rows

        for (i in 0 until extraBedrooms) {
            val r = i / cols
            val c = i % cols
            val num = extraBedroomStartIdx + i
            val name = if (num == 1) "Master Bedroom" else "Bedroom $num"
            addSingleBedroom(
                rect = Rect(rect.x + c * cW, rect.y + r * cH, cW, cH),
                name = name,
                withAttachedBath = i < extraAttachedCount,
                doorWall = doorWall,
                windowWall = WallSide.BOTTOM,
                rooms = rooms,
                openings = openings,
                uid = uid
            )
        }

        if (hasUtilityCell) {
            val r = extraBedrooms / cols
            val c = extraBedrooms % cols
            addNwUtilityStack(
                rect = Rect(rect.x + c * cW, rect.y + r * cH, cW, cH),
                bathCount = bathCount,
                storeRoom = storeRoom,
                doorWall = doorWall,
                rooms = rooms,
                openings = openings,
                uid = uid
            )
        }
    }
}
