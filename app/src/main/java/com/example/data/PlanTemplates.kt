package com.example.data

import com.example.model.DimensionLine
import com.example.model.FacingDirection
import com.example.model.LandSize
import com.example.model.OpeningItem
import com.example.model.OpeningKind
import com.example.model.PlanSnapshot
import com.example.model.RoomItem
import com.example.model.RoomType
import com.example.model.WallCut
import com.example.model.WallSide

data class PlanTemplate(
    val id: String,
    val title: String,
    val subtitle: String,
    val snapshot: PlanSnapshot
)

object PlanTemplates {

    private fun ft(feet: Float): Float = feet * 0.3048f

    /**
     * Exact 40' x 30' plot with a 32' x 22' building footprint (surrounded by empty space:
     * 6' left, 2' right, 3' rear, 5' front).
     */
    fun twoBhk40x30SetbackPlan(): PlanSnapshot {
        val land = LandSize(
            widthMeters = ft(40f),
            heightMeters = ft(30f),
            showBoundary = true
        )
        // Building spans x: 6'..38' (32 ft) and y: 3'..25' (22 ft)
        val rooms = listOf(
            RoomItem("p40_bed", "Bedroom", RoomType.BEDROOM, ft(6f), ft(3f), ft(9.5f), ft(10f)),
            RoomItem("p40_bath1", "Attached Bath", RoomType.BATHROOM, ft(15.5f), ft(3f), ft(4f), ft(8f)),
            RoomItem("p40_open", "Open Space", RoomType.HALLWAY, ft(15.5f), ft(11f), ft(4f), ft(2f)),
            RoomItem("p40_master", "Master Bedroom", RoomType.BEDROOM, ft(19.5f), ft(3f), ft(10.5f), ft(10f)),
            RoomItem("p40_bath2", "Attached Bath", RoomType.BATHROOM, ft(30f), ft(3f), ft(4f), ft(8f)),
            RoomItem("p40_passage", "Passage", RoomType.HALLWAY, ft(30f), ft(11f), ft(4f), ft(2f)),
            RoomItem("p40_util_pass", "Utility Entry", RoomType.HALLWAY, ft(34f), ft(3f), ft(4f), ft(5f)),
            RoomItem("p40_util", "Utilities", RoomType.STORE, ft(34f), ft(8f), ft(4f), ft(5f)),
            RoomItem("p40_hall", "Hall", RoomType.HALL, ft(6f), ft(13f), ft(19f), ft(12f)),
            RoomItem("p40_kitchen", "Kitchen", RoomType.KITCHEN, ft(25f), ft(13f), ft(13f), ft(12f)),
            RoomItem("p40_pooja", "Pooja Room", RoomType.POOJA, ft(25f), ft(21f), ft(4f), ft(4f))
        )
        val openings = listOf(
            // Hall South Entrance & Window
            OpeningItem("p40_o_main", "p40_hall", WallSide.BOTTOM, 0.24f, 1.65f, OpeningKind.DOOR_DOUBLE, swingInward = true, swingFlip = false),
            OpeningItem("p40_o_hall_win", "p40_hall", WallSide.BOTTOM, 0.72f, 1.50f, OpeningKind.WINDOW),
            // Bedroom
            OpeningItem("p40_o_bed_win", "p40_bed", WallSide.TOP, 0.52f, 1.50f, OpeningKind.WINDOW),
            OpeningItem("p40_o_bed_door", "p40_bed", WallSide.BOTTOM, 0.80f, 0.90f, OpeningKind.DOOR_SINGLE, swingInward = true, swingFlip = true),
            // Attached Bath 1
            OpeningItem("p40_o_b1_win", "p40_bath1", WallSide.TOP, 0.55f, 0.75f, OpeningKind.WINDOW),
            OpeningItem("p40_o_b1_door", "p40_bath1", WallSide.BOTTOM, 0.50f, 0.75f, OpeningKind.DOOR_SINGLE, swingInward = true, swingFlip = false),
            // Master Bedroom
            OpeningItem("p40_o_m_win", "p40_master", WallSide.TOP, 0.55f, 1.50f, OpeningKind.WINDOW),
            OpeningItem("p40_o_m_door", "p40_master", WallSide.BOTTOM, 0.16f, 0.90f, OpeningKind.DOOR_SINGLE, swingInward = true, swingFlip = false),
            OpeningItem("p40_o_m_bath_pass", "p40_master", WallSide.RIGHT, 0.88f, 0.75f, OpeningKind.DOOR_SINGLE, swingInward = false, swingFlip = false),
            // Attached Bath 2
            OpeningItem("p40_o_b2_win", "p40_bath2", WallSide.TOP, 0.55f, 0.75f, OpeningKind.WINDOW),
            OpeningItem("p40_o_b2_door", "p40_bath2", WallSide.BOTTOM, 0.50f, 0.75f, OpeningKind.DOOR_SINGLE, swingInward = true, swingFlip = false),
            // Utility & Utility Entry
            OpeningItem("p40_o_u_win", "p40_util_pass", WallSide.RIGHT, 0.55f, 0.90f, OpeningKind.WINDOW),
            OpeningItem("p40_o_u_door", "p40_util", WallSide.TOP, 0.50f, 0.75f, OpeningKind.DOOR_SINGLE, swingInward = false, swingFlip = false),
            // Kitchen
            OpeningItem("p40_o_k_door", "p40_kitchen", WallSide.LEFT, 0.18f, 0.90f, OpeningKind.DOOR_SINGLE, swingInward = true, swingFlip = false),
            OpeningItem("p40_o_k_win_s", "p40_kitchen", WallSide.BOTTOM, 0.70f, 1.25f, OpeningKind.WINDOW),
            OpeningItem("p40_o_k_win_e", "p40_kitchen", WallSide.RIGHT, 0.55f, 1.20f, OpeningKind.WINDOW)
        )
        val removedWalls = listOf(
            // Open archways between Hall <-> Open Space and Kitchen <-> Pooja Room
            WallCut("p40_wc_open", isHorizontal = true, coordMeters = ft(13f), startMeters = ft(15.5f), endMeters = ft(19.5f)),
            WallCut("p40_wc_pooja", isHorizontal = true, coordMeters = ft(21f), startMeters = ft(25.6f), endMeters = ft(28.4f))
        )
        val dimensions = listOf(
            DimensionLine("p40_d_rear", ft(20f), ft(0f), ft(20f), ft(3f), "Rear Space"),
            DimensionLine("p40_d_front", ft(20f), ft(25f), ft(20f), ft(30f), "Front Space"),
            DimensionLine("p40_d_left", ft(0f), ft(14f), ft(6f), ft(14f), "Left Space"),
            DimensionLine("p40_d_right", ft(38f), ft(14f), ft(40f), ft(14f), "Right Space")
        )
        return PlanSnapshot(
            planName = "40x30 2BHK House Plan (32x22)",
            landSize = land,
            rooms = rooms,
            openings = openings,
            dimensions = dimensions,
            removedWalls = removedWalls,
            facingDirection = FacingDirection.SOUTH,
            vastuEnabled = false
        )
    }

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
            id = "tpl_40x30_32x22",
            title = "40' × 30' 2BHK Plan (32' × 22' Building)",
            subtitle = "32' × 22' House with Setbacks • Hall, Kitchen, Pooja, 2 Bed + 2 Bath, Utilities",
            snapshot = twoBhk40x30SetbackPlan()
        ),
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
