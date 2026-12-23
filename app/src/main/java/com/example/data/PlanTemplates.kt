package com.example.data

import com.example.model.DimensionLine
import com.example.model.LandSize
import com.example.model.OpeningItem
import com.example.model.OpeningKind
import com.example.model.PlanSnapshot
import com.example.model.RoomItem
import com.example.model.RoomType
import com.example.model.WallSide

data class PlanTemplate(
    val id: String,
    val title: String,
    val subtitle: String,
    val snapshot: PlanSnapshot
)

object PlanTemplates {

    fun twoBhkResidence(): PlanSnapshot {
        // 40 ft x 34 ft land plot (~12.2m x 10.4m)
        val land = LandSize(widthMeters = 12.192f, heightMeters = 10.363f, showBoundary = true)
        val rooms = listOf(
            RoomItem("r_hall", "Hall", RoomType.HALL, 0.3f, 0.3f, 4.877f, 3.962f),          // 16' x 13'
            RoomItem("r_dining", "Dining", RoomType.DINING, 5.177f, 0.3f, 3.353f, 3.962f),   // 11' x 13'
            RoomItem("r_kitchen", "Kitchen", RoomType.KITCHEN, 8.53f, 0.3f, 3.048f, 3.962f), // 10' x 13'
            RoomItem("r_corridor", "Corridor", RoomType.HALLWAY, 0.3f, 4.262f, 8.23f, 1.219f),
            RoomItem("r_master", "Master Bedroom", RoomType.BEDROOM, 0.3f, 5.481f, 4.572f, 4.267f), // 15' x 14'
            RoomItem("r_attached_bath", "Attached Bath", RoomType.BATHROOM, 3.048f, 7.615f, 1.829f, 2.134f), // 6' x 7'
            RoomItem("r_bed2", "Bedroom 2", RoomType.BEDROOM, 4.872f, 5.481f, 3.658f, 4.267f), // 12' x 14'
            RoomItem("r_bath", "Common Bath", RoomType.BATHROOM, 8.53f, 4.262f, 3.048f, 2.438f),
            RoomItem("r_balcony", "Balcony", RoomType.BALCONY, 8.53f, 6.7f, 3.048f, 3.048f)
        )
        val openings = listOf(
            OpeningItem("o_main", "r_hall", WallSide.TOP, 0.25f, 1.05f, OpeningKind.DOOR_SINGLE, swingInward = true, swingFlip = false),
            OpeningItem("o_win1", "r_hall", WallSide.LEFT, 0.5f, 1.8f, OpeningKind.WINDOW),
            OpeningItem("o_win2", "r_dining", WallSide.TOP, 0.5f, 1.6f, OpeningKind.WINDOW),
            OpeningItem("o_k_door", "r_kitchen", WallSide.LEFT, 0.55f, 0.9f, OpeningKind.DOOR_SINGLE, swingInward = true, swingFlip = true),
            OpeningItem("o_k_win", "r_kitchen", WallSide.RIGHT, 0.5f, 1.4f, OpeningKind.WINDOW),
            OpeningItem("o_h_living", "r_hall", WallSide.BOTTOM, 0.5f, 1.2f, OpeningKind.DOOR_SLIDING),
            OpeningItem("o_m_door", "r_master", WallSide.TOP, 0.78f, 0.9f, OpeningKind.DOOR_SINGLE, swingInward = true, swingFlip = false),
            OpeningItem("o_att_bath", "r_attached_bath", WallSide.LEFT, 0.5f, 0.75f, OpeningKind.DOOR_SINGLE, swingInward = true, swingFlip = false),
            OpeningItem("o_m_win", "r_master", WallSide.BOTTOM, 0.3f, 1.5f, OpeningKind.WINDOW),
            OpeningItem("o_b2_door", "r_bed2", WallSide.TOP, 0.25f, 0.9f, OpeningKind.DOOR_SINGLE, swingInward = true, swingFlip = true),
            OpeningItem("o_b2_win", "r_bed2", WallSide.BOTTOM, 0.55f, 1.6f, OpeningKind.WINDOW),
            OpeningItem("o_bath_door", "r_bath", WallSide.LEFT, 0.5f, 0.75f, OpeningKind.DOOR_SINGLE, swingInward = true, swingFlip = false),
            OpeningItem("o_bal_door", "r_balcony", WallSide.LEFT, 0.5f, 1.4f, OpeningKind.DOOR_DOUBLE, swingInward = false, swingFlip = false)
        )
        return PlanSnapshot(
            planName = "2BHK Modern Residence",
            landSize = land,
            rooms = rooms,
            openings = openings,
            dimensions = emptyList()
        )
    }

    fun studioLoft(): PlanSnapshot {
        val land = LandSize(widthMeters = 9.144f, heightMeters = 9.144f, showBoundary = true) // 30' x 30'
        val rooms = listOf(
            RoomItem("s_hall", "Hall", RoomType.HALL, 0.3f, 0.3f, 5.486f, 4.877f),
            RoomItem("s_kitchen", "Kitchen", RoomType.KITCHEN, 5.786f, 0.3f, 3.048f, 2.743f),
            RoomItem("s_bath", "Bathroom", RoomType.BATHROOM, 5.786f, 3.043f, 3.048f, 2.134f),
            RoomItem("s_bal", "Porch", RoomType.BALCONY, 0.3f, 5.177f, 5.486f, 1.829f)
        )
        val openings = listOf(
            OpeningItem("so_entry", "s_hall", WallSide.TOP, 0.22f, 0.95f, OpeningKind.DOOR_SINGLE, swingInward = true),
            OpeningItem("so_w1", "s_hall", WallSide.LEFT, 0.5f, 2.0f, OpeningKind.WINDOW),
            OpeningItem("so_terrace", "s_hall", WallSide.BOTTOM, 0.5f, 1.8f, OpeningKind.DOOR_SLIDING),
            OpeningItem("so_bath", "s_bath", WallSide.LEFT, 0.5f, 0.8f, OpeningKind.DOOR_SINGLE, swingInward = true),
            OpeningItem("so_kw", "s_kitchen", WallSide.RIGHT, 0.5f, 1.2f, OpeningKind.WINDOW)
        )
        return PlanSnapshot(
            planName = "Cozy 1BHK / Studio",
            landSize = land,
            rooms = rooms,
            openings = openings,
            dimensions = emptyList()
        )
    }

    fun blankCanvas(): PlanSnapshot = PlanSnapshot(
        planName = "Untitled Floor Plan",
        landSize = LandSize(widthMeters = 9.144f, heightMeters = 12.192f, showBoundary = true), // 30' x 40'
        rooms = emptyList(),
        openings = emptyList(),
        dimensions = emptyList()
    )

    val allTemplates: List<PlanTemplate> = listOf(
        PlanTemplate(
            id = "tpl_2bhk",
            title = "2BHK Modern Residence",
            subtitle = "40' × 34' Land • Hall, Kitchen, Master + Attached Bath",
            snapshot = twoBhkResidence()
        ),
        PlanTemplate(
            id = "tpl_studio",
            title = "Cozy 1BHK / Studio",
            subtitle = "30' × 30' Land • Hall, Kitchen, Bathroom, Porch",
            snapshot = studioLoft()
        ),
        PlanTemplate(
            id = "tpl_blank",
            title = "Blank 30' × 40' Plot",
            subtitle = "Start from scratch inside your land boundary",
            snapshot = blankCanvas()
        )
    )
}
