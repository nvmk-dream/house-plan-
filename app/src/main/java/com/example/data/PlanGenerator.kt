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
import kotlin.math.max
import kotlin.math.min

object PlanGenerator {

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

        // Leave clean architectural setback inside plot boundary
        val setbackX = (landW * 0.04f).coerceIn(0.25f, 0.75f)
        val setbackY = (landL * 0.04f).coerceIn(0.25f, 0.75f)
        val buildLeft = setbackX
        val buildTop = setbackY
        val buildW = (landW - setbackX * 2f).coerceAtLeast(3.5f)
        val buildH = (landL - setbackY * 2f).coerceAtLeast(3.5f)

        val rooms = mutableListOf<RoomItem>()
        val openings = mutableListOf<OpeningItem>()

        fun uid(prefix: String) = "${prefix}_${UUID.randomUUID().toString().take(6)}"

        var cursorY = buildTop

        // Front Strip: Garden / Car Parking / Balcony if requested
        val frontExtras = mutableListOf<Pair<String, RoomType>>()
        if (req.carParking) frontExtras.add("Car Parking" to RoomType.PARKING)
        if (req.garden) frontExtras.add("Garden" to RoomType.GARDEN)
        if (req.balcony) frontExtras.add("Balcony" to RoomType.BALCONY)

        if (frontExtras.isNotEmpty()) {
            val frontDepth = (buildH * 0.17f).coerceIn(1.5f, 3.2f)
            val colW = buildW / frontExtras.size
            frontExtras.forEachIndexed { idx, (label, type) ->
                val rm = RoomItem(
                    id = uid("rm"),
                    name = label,
                    type = type,
                    x = buildLeft + idx * colW,
                    y = cursorY,
                    width = colW,
                    height = frontDepth
                )
                rooms.add(rm)
                if (type == RoomType.BALCONY) {
                    openings.add(
                        OpeningItem(uid("op"), rm.id, WallSide.BOTTOM, 0.5f, min(1.4f, colW * 0.5f), OpeningKind.DOOR_SLIDING)
                    )
                }
            }
            cursorY += frontDepth
        }

        val remainingH = (buildTop + buildH - cursorY).coerceAtLeast(3.0f)

        // Social Zone (Hall, Dining, Kitchen, Pooja, Store)
        val hasBedrooms = req.bedrooms > 0
        val socialShare = when {
            !hasBedrooms -> 1.0f
            req.largeHall -> 0.44f
            else -> 0.36f
        }
        val socialH = (remainingH * socialShare).coerceAtLeast(2.4f)

        val hallCount = req.halls.coerceAtLeast(if (req.kitchens == 0 && !hasBedrooms) 1 else 0)
        val rightColumnSpecs = mutableListOf<Pair<String, RoomType>>()
        if (req.diningArea) rightColumnSpecs.add("Dining Area" to RoomType.DINING)
        repeat(req.kitchens.coerceAtLeast(0)) { i ->
            val label = if (req.kitchens <= 1) {
                if (req.openKitchen) "Open Kitchen" else "Kitchen"
            } else {
                "Kitchen ${i + 1}"
            }
            rightColumnSpecs.add(label to RoomType.KITCHEN)
        }
        repeat(req.poojaRooms.coerceAtLeast(0)) { i ->
            rightColumnSpecs.add((if (req.poojaRooms <= 1) "Pooja Room" else "Pooja ${i + 1}") to RoomType.POOJA)
        }
        if (req.storeRoom) rightColumnSpecs.add("Store Room" to RoomType.STORE)

        if (hallCount > 0 || rightColumnSpecs.isNotEmpty()) {
            val hallShare = when {
                rightColumnSpecs.isEmpty() -> 1.0f
                hallCount == 0 -> 0f
                req.largeHall -> 0.62f
                else -> 0.52f
            }
            val hallBlockW = buildW * hallShare
            val sideBlockW = buildW - hallBlockW

            if (hallCount > 0) {
                val singleHallW = hallBlockW / hallCount
                repeat(hallCount) { i ->
                    val hallRoom = RoomItem(
                        id = uid("rm"),
                        name = if (hallCount == 1) "Hall" else "Hall ${i + 1}",
                        type = RoomType.HALL,
                        x = buildLeft + i * singleHallW,
                        y = cursorY,
                        width = singleHallW,
                        height = socialH
                    )
                    rooms.add(hallRoom)
                    if (i == 0) {
                        val mainDoorWall = when (req.facingDirection) {
                            FacingDirection.WEST -> WallSide.LEFT
                            FacingDirection.SOUTH -> WallSide.BOTTOM
                            else -> WallSide.TOP
                        }
                        val doorW = min(1.05f, min(singleHallW, socialH) * 0.45f)
                        openings.add(
                            OpeningItem(uid("op"), hallRoom.id, mainDoorWall, 0.35f, doorW, OpeningKind.DOOR_SINGLE, swingInward = true)
                        )
                        openings.add(
                            OpeningItem(uid("op"), hallRoom.id, WallSide.LEFT, 0.55f, min(1.6f, socialH * 0.48f), OpeningKind.WINDOW)
                        )
                    }
                }
            }

            if (rightColumnSpecs.isNotEmpty()) {
                val rowH = socialH / rightColumnSpecs.size
                rightColumnSpecs.forEachIndexed { idx, (label, type) ->
                    val rm = RoomItem(
                        id = uid("rm"),
                        name = label,
                        type = type,
                        x = buildLeft + hallBlockW,
                        y = cursorY + idx * rowH,
                        width = sideBlockW,
                        height = rowH
                    )
                    rooms.add(rm)
                    if (type == RoomType.KITCHEN) {
                        val doorKind = if (req.openKitchen) OpeningKind.DOOR_SLIDING else OpeningKind.DOOR_SINGLE
                        openings.add(
                            OpeningItem(uid("op"), rm.id, WallSide.LEFT, 0.5f, min(1.2f, rowH * 0.55f), doorKind, swingInward = true)
                        )
                        openings.add(
                            OpeningItem(uid("op"), rm.id, WallSide.RIGHT, 0.5f, min(1.3f, rowH * 0.5f), OpeningKind.WINDOW)
                        )
                    } else if (type == RoomType.POOJA) {
                        openings.add(
                            OpeningItem(uid("op"), rm.id, WallSide.LEFT, 0.5f, min(0.75f, rowH * 0.55f), OpeningKind.DOOR_DOUBLE, swingInward = true)
                        )
                    } else {
                        openings.add(
                            OpeningItem(uid("op"), rm.id, WallSide.LEFT, 0.5f, min(0.85f, rowH * 0.55f), OpeningKind.DOOR_SINGLE, swingInward = true)
                        )
                    }
                }
            }
            cursorY += socialH
        }

        // Private Zone: Bedrooms (with Attached Baths) + Common Bathrooms
        val privateH = (buildTop + buildH - cursorY).coerceAtLeast(2.2f)
        val totalBathCount = req.bathrooms.coerceAtLeast(0)
        val attachedCount = req.bedroomsWithAttachedBath.coerceIn(0, req.bedrooms)

        val bedAndBathCells = req.bedrooms + (if (totalBathCount > 0) 1 else 0)
        if (bedAndBathCells > 0) {
            val cols = when {
                bedAndBathCells <= 1 -> 1
                bedAndBathCells <= 3 -> bedAndBathCells
                else -> 2
            }
            val rows = ceil(bedAndBathCells / cols.toFloat()).toInt().coerceAtLeast(1)
            val cellW = buildW / cols
            val cellH = privateH / rows

            for (bIdx in 0 until req.bedrooms) {
                val r = bIdx / cols
                val c = bIdx % cols
                val bx = buildLeft + c * cellW
                val by = cursorY + r * cellH
                val bedName = if (bIdx == 0) "Master Bedroom" else "Bedroom ${bIdx + 1}"
                val bedRoom = RoomItem(
                    id = uid("rm"),
                    name = bedName,
                    type = RoomType.BEDROOM,
                    x = bx,
                    y = by,
                    width = cellW,
                    height = cellH
                )
                rooms.add(bedRoom)

                openings.add(
                    OpeningItem(uid("op"), bedRoom.id, WallSide.TOP, 0.28f, min(0.9f, cellW * 0.35f), OpeningKind.DOOR_SINGLE, swingInward = true)
                )
                openings.add(
                    OpeningItem(uid("op"), bedRoom.id, WallSide.BOTTOM, 0.45f, min(1.5f, cellW * 0.42f), OpeningKind.WINDOW)
                )

                if (bIdx < attachedCount && cellW >= 2.2f && cellH >= 2.2f) {
                    val abW = (cellW * 0.42f).coerceIn(1.35f, 2.2f)
                    val abH = (cellH * 0.42f).coerceIn(1.35f, 2.1f)
                    val attachedBath = RoomItem(
                        id = uid("rm"),
                        name = "Attached Bath",
                        type = RoomType.BATHROOM,
                        x = bedRoom.right - abW,
                        y = bedRoom.bottom - abH,
                        width = abW,
                        height = abH
                    )
                    rooms.add(attachedBath)
                    openings.add(
                        OpeningItem(uid("op"), attachedBath.id, WallSide.LEFT, 0.5f, min(0.75f, abH * 0.55f), OpeningKind.DOOR_SINGLE, swingInward = true)
                    )
                }
            }

            if (totalBathCount > 0) {
                val cellIndex = req.bedrooms
                val r = cellIndex / cols
                val c = cellIndex % cols
                val cx = buildLeft + c * cellW
                val cy = cursorY + r * cellH
                val subH = cellH / totalBathCount
                repeat(totalBathCount) { i ->
                    val bath = RoomItem(
                        id = uid("rm"),
                        name = if (totalBathCount == 1) "Common Bath" else "Bath ${i + 1}",
                        type = RoomType.BATHROOM,
                        x = cx,
                        y = cy + i * subH,
                        width = cellW,
                        height = subH
                    )
                    rooms.add(bath)
                    openings.add(
                        OpeningItem(uid("op"), bath.id, WallSide.LEFT, 0.5f, min(0.75f, subH * 0.55f), OpeningKind.DOOR_SINGLE, swingInward = true)
                    )
                }
            }
        }

        val unitTag = "${rawW.toInt()}' × ${rawL.toInt()}'"
        val planTitle = "${req.houseType.label} • ${req.facingDirection.label} ($unitTag)"

        return PlanSnapshot(
            planName = planTitle,
            landSize = landSize,
            rooms = rooms,
            openings = openings,
            dimensions = emptyList()
        )
    }
}
