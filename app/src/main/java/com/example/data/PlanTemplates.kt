package com.example.data

import com.example.model.DimensionLine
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
        val rooms = listOf(
            RoomItem("r_living", "Living Room", RoomType.LIVING, 0f, 0f, 5.0f, 4.0f),
            RoomItem("r_dining", "Dining", RoomType.DINING, 5.0f, 0f, 3.5f, 4.0f),
            RoomItem("r_kitchen", "Kitchen", RoomType.KITCHEN, 8.5f, 0f, 3.0f, 4.0f),
            RoomItem("r_hall", "Hallway", RoomType.HALLWAY, 0f, 4.0f, 8.5f, 1.5f),
            RoomItem("r_master", "Master Bed", RoomType.BEDROOM, 0f, 5.5f, 4.5f, 4.0f),
            RoomItem("r_bed2", "Bedroom 2", RoomType.BEDROOM, 4.5f, 5.5f, 4.0f, 4.0f),
            RoomItem("r_bath", "Bath", RoomType.BATHROOM, 8.5f, 4.0f, 3.0f, 2.75f),
            RoomItem("r_balcony", "Balcony", RoomType.BALCONY, 8.5f, 6.75f, 3.0f, 2.75f)
        )
        val openings = listOf(
            OpeningItem("o_main", "r_living", WallSide.TOP, 0.25f, 1.0f, OpeningKind.DOOR_SINGLE, swingInward = true, swingFlip = false),
            OpeningItem("o_win1", "r_living", WallSide.LEFT, 0.5f, 1.8f, OpeningKind.WINDOW),
            OpeningItem("o_win2", "r_dining", WallSide.TOP, 0.5f, 1.6f, OpeningKind.WINDOW),
            OpeningItem("o_k_door", "r_kitchen", WallSide.LEFT, 0.55f, 0.9f, OpeningKind.DOOR_SINGLE, swingInward = true, swingFlip = true),
            OpeningItem("o_k_win", "r_kitchen", WallSide.RIGHT, 0.5f, 1.4f, OpeningKind.WINDOW),
            OpeningItem("o_h_living", "r_living", WallSide.BOTTOM, 0.5f, 1.2f, OpeningKind.DOOR_SLIDING),
            OpeningItem("o_m_door", "r_master", WallSide.TOP, 0.78f, 0.9f, OpeningKind.DOOR_SINGLE, swingInward = true, swingFlip = false),
            OpeningItem("o_m_win", "r_master", WallSide.BOTTOM, 0.45f, 1.8f, OpeningKind.WINDOW),
            OpeningItem("o_b2_door", "r_bed2", WallSide.TOP, 0.25f, 0.9f, OpeningKind.DOOR_SINGLE, swingInward = true, swingFlip = true),
            OpeningItem("o_b2_win", "r_bed2", WallSide.BOTTOM, 0.55f, 1.6f, OpeningKind.WINDOW),
            OpeningItem("o_bath_door", "r_bath", WallSide.LEFT, 0.5f, 0.75f, OpeningKind.DOOR_SINGLE, swingInward = true, swingFlip = false),
            OpeningItem("o_bal_door", "r_balcony", WallSide.LEFT, 0.5f, 1.4f, OpeningKind.DOOR_DOUBLE, swingInward = false, swingFlip = false)
        )
        val dimensions = listOf(
            DimensionLine("d_top", 0f, -0.75f, 11.5f, -0.75f, "Frontage"),
            DimensionLine("d_left", -0.75f, 0f, -0.75f, 9.5f, "Depth")
        )
        return PlanSnapshot(
            planName = "2BHK Modern Residence",
            rooms = rooms,
            openings = openings,
            dimensions = dimensions
        )
    }

    fun studioLoft(): PlanSnapshot {
        val rooms = listOf(
            RoomItem("s_studio", "Studio Living", RoomType.LIVING, 0f, 0f, 5.5f, 5.0f),
            RoomItem("s_kitchen", "Kitchenette", RoomType.KITCHEN, 5.5f, 0f, 3.0f, 2.75f),
            RoomItem("s_bath", "Bathroom", RoomType.BATHROOM, 5.5f, 2.75f, 3.0f, 2.25f),
            RoomItem("s_bal", "Terrace", RoomType.BALCONY, 0f, 5.0f, 5.5f, 1.75f)
        )
        val openings = listOf(
            OpeningItem("so_entry", "s_studio", WallSide.TOP, 0.22f, 0.95f, OpeningKind.DOOR_SINGLE, swingInward = true),
            OpeningItem("so_w1", "s_studio", WallSide.LEFT, 0.5f, 2.0f, OpeningKind.WINDOW),
            OpeningItem("so_terrace", "s_studio", WallSide.BOTTOM, 0.5f, 1.8f, OpeningKind.DOOR_SLIDING),
            OpeningItem("so_bath", "s_bath", WallSide.LEFT, 0.5f, 0.8f, OpeningKind.DOOR_SINGLE, swingInward = true),
            OpeningItem("so_kw", "s_kitchen", WallSide.RIGHT, 0.5f, 1.2f, OpeningKind.WINDOW)
        )
        val dimensions = listOf(
            DimensionLine("sd_w", 0f, -0.6f, 8.5f, -0.6f, "Width"),
            DimensionLine("sd_h", -0.6f, 0f, -0.6f, 5.0f, "Depth")
        )
        return PlanSnapshot(
            planName = "Cozy Studio Loft",
            rooms = rooms,
            openings = openings,
            dimensions = dimensions
        )
    }

    fun blankCanvas(): PlanSnapshot = PlanSnapshot(
        planName = "Untitled Floor Plan",
        rooms = emptyList(),
        openings = emptyList(),
        dimensions = emptyList()
    )

    val allTemplates: List<PlanTemplate> = listOf(
        PlanTemplate(
            id = "tpl_2bhk",
            title = "2BHK Modern Residence",
            subtitle = "8 rooms • 12 openings • ~109 m²",
            snapshot = twoBhkResidence()
        ),
        PlanTemplate(
            id = "tpl_studio",
            title = "Cozy Studio Loft",
            subtitle = "4 rooms • 5 openings • ~52 m²",
            snapshot = studioLoft()
        ),
        PlanTemplate(
            id = "tpl_blank",
            title = "Blank Drafting Sheet",
            subtitle = "Start from scratch on an empty grid",
            snapshot = blankCanvas()
        )
    )
}
