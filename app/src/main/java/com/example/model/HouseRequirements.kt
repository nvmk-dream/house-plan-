package com.example.model

enum class FacingDirection(val label: String) {
    EAST("East"),
    WEST("West"),
    NORTH("North"),
    SOUTH("South")
}

enum class HouseType(val label: String, val defaultBedrooms: Int, val defaultAttached: Int) {
    BHK_1("1 BHK", 1, 1),
    BHK_2("2 BHK", 2, 1),
    BHK_3("3 BHK", 3, 2),
    BHK_4("4 BHK", 4, 2),
    DUPLEX("Duplex", 3, 2),
    VILLA("Villa", 4, 3)
}

enum class BudgetUnit(val label: String) {
    LAKHS("Lakhs"),
    CRORES("Crores")
}

data class HouseRequirements(
    val plotWidthText: String = "30",
    val plotLengthText: String = "40",
    val houseType: HouseType = HouseType.BHK_2,
    val facingDirection: FacingDirection = FacingDirection.EAST,
    val vastuEnabled: Boolean = true,
    val floors: Int = 1,
    val bedrooms: Int = 2,
    val bedroomsWithAttachedBath: Int = 1,
    val kitchens: Int = 1,
    val bathrooms: Int = 1,
    val halls: Int = 1,
    val poojaRooms: Int = 1,
    val budgetAmount: String = "10",
    val budgetUnit: BudgetUnit = BudgetUnit.LAKHS,
    val carParking: Boolean = false,
    val garden: Boolean = false,
    val storeRoom: Boolean = false,
    val diningArea: Boolean = false,
    val balcony: Boolean = false,
    val openKitchen: Boolean = false,
    val twoSideRoad: Boolean = false,
    val largeHall: Boolean = false,
    val othersChecked: Boolean = false,
    val othersText: String = ""
)
