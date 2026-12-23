package com.example.data

import android.content.Context
import com.example.model.DimensionLine
import com.example.model.FacingDirection
import com.example.model.LandSize
import com.example.model.OpeningItem
import com.example.model.OpeningKind
import com.example.model.PlanSnapshot
import com.example.model.RoomItem
import com.example.model.RoomType
import com.example.model.WallExtension
import com.example.model.WallSide
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class SavedPlanMeta(
    val fileName: String,
    val planName: String,
    val roomCount: Int,
    val updatedAtLabel: String,
    val isFavorite: Boolean = false
)

class PlanRepository(context: Context) {
    private val appContext = context.applicationContext
    private val plansDir = File(appContext.filesDir, "saved_plans").apply {
        if (!exists()) mkdirs()
    }

    fun ensureSeededPlans() {
        val prefs = appContext.getSharedPreferences("plancraft_prefs", Context.MODE_PRIVATE)
        if (!prefs.getBoolean("seeded_40x30_32x22_v1", false)) {
            savePlan(PlanTemplates.twoBhk40x30SetbackPlan(), isFavorite = false)
            prefs.edit().putBoolean("seeded_40x30_32x22_v1", true).apply()
        }
    }

    fun listSavedPlans(): List<SavedPlanMeta> {
        val formatter = SimpleDateFormat("MMM d, HH:mm", Locale.getDefault())
        return plansDir.listFiles { file -> file.extension == "json" }
            ?.sortedByDescending { it.lastModified() }
            ?.mapNotNull { file ->
                runCatching {
                    val raw = file.readText()
                    val obj = JSONObject(raw)
                    val snapshot = fromJson(raw)
                    SavedPlanMeta(
                        fileName = file.name,
                        planName = snapshot.planName,
                        roomCount = snapshot.rooms.size,
                        updatedAtLabel = formatter.format(Date(file.lastModified())),
                        isFavorite = obj.optBoolean("isFavorite", false)
                    )
                }.getOrNull()
            }
            ?: emptyList()
    }

    fun savePlan(snapshot: PlanSnapshot, isFavorite: Boolean = false): SavedPlanMeta {
        val sanitized = snapshot.planName
            .lowercase(Locale.ROOT)
            .replace(Regex("[^a-z0-9]+"), "_")
            .trim('_')
            .ifBlank { "floor_plan" }
        val fileName = "${sanitized}.json"
        val file = File(plansDir, fileName)
        val keepFavorite = if (file.exists()) {
            runCatching { JSONObject(file.readText()).optBoolean("isFavorite", isFavorite) }
                .getOrDefault(isFavorite)
        } else {
            isFavorite
        }
        val jsonObj = JSONObject(toJson(snapshot)).apply {
            put("isFavorite", keepFavorite)
        }
        file.writeText(jsonObj.toString(2))
        val formatter = SimpleDateFormat("MMM d, HH:mm", Locale.getDefault())
        return SavedPlanMeta(
            fileName = fileName,
            planName = snapshot.planName,
            roomCount = snapshot.rooms.size,
            updatedAtLabel = formatter.format(Date(file.lastModified())),
            isFavorite = keepFavorite
        )
    }

    fun toggleFavorite(fileName: String) {
        val file = File(plansDir, fileName)
        if (!file.exists()) return
        runCatching {
            val obj = JSONObject(file.readText())
            obj.put("isFavorite", !obj.optBoolean("isFavorite", false))
            file.writeText(obj.toString(2))
        }
    }

    fun loadPlan(fileName: String): PlanSnapshot? {
        val file = File(plansDir, fileName)
        if (!file.exists()) return null
        return runCatching { fromJson(file.readText()) }.getOrNull()
    }

    fun deletePlan(fileName: String) {
        File(plansDir, fileName).delete()
    }

    fun toJson(snapshot: PlanSnapshot): String {
        val root = JSONObject()
        root.put("planName", snapshot.planName)
        root.put("facingDirection", snapshot.facingDirection.name)
        root.put("vastuEnabled", snapshot.vastuEnabled)
        root.put(
            "landSize",
            JSONObject().apply {
                put("widthMeters", snapshot.landSize.widthMeters.toDouble())
                put("heightMeters", snapshot.landSize.heightMeters.toDouble())
                put("showBoundary", snapshot.landSize.showBoundary)
            }
        )

        val roomsArr = JSONArray()
        snapshot.rooms.forEach { room ->
            roomsArr.put(
                JSONObject().apply {
                    put("id", room.id)
                    put("name", room.name)
                    put("type", room.type.name)
                    put("x", room.x.toDouble())
                    put("y", room.y.toDouble())
                    put("width", room.width.toDouble())
                    put("height", room.height.toDouble())
                }
            )
        }
        root.put("rooms", roomsArr)

        val openingsArr = JSONArray()
        snapshot.openings.forEach { opening ->
            openingsArr.put(
                JSONObject().apply {
                    put("id", opening.id)
                    put("roomId", opening.roomId)
                    put("wallSide", opening.wallSide.name)
                    put("offsetRatio", opening.offsetRatio.toDouble())
                    put("widthMeters", opening.widthMeters.toDouble())
                    put("kind", opening.kind.name)
                    put("swingInward", opening.swingInward)
                    put("swingFlip", opening.swingFlip)
                }
            )
        }
        root.put("openings", openingsArr)

        val dimsArr = JSONArray()
        snapshot.dimensions.forEach { dim ->
            dimsArr.put(
                JSONObject().apply {
                    put("id", dim.id)
                    put("startX", dim.startX.toDouble())
                    put("startY", dim.startY.toDouble())
                    put("endX", dim.endX.toDouble())
                    put("endY", dim.endY.toDouble())
                    put("note", dim.note)
                }
            )
        }
        root.put("dimensions", dimsArr)

        val cutsArr = JSONArray()
        snapshot.removedWalls.forEach { cut ->
            cutsArr.put(
                JSONObject().apply {
                    put("id", cut.id)
                    put("isHorizontal", cut.isHorizontal)
                    put("coordMeters", cut.coordMeters.toDouble())
                    put("startMeters", cut.startMeters.toDouble())
                    put("endMeters", cut.endMeters.toDouble())
                }
            )
        }
        root.put("removedWalls", cutsArr)

        val extArr = JSONArray()
        snapshot.extendedWalls.forEach { ext ->
            extArr.put(
                JSONObject().apply {
                    put("id", ext.id)
                    put("isHorizontal", ext.isHorizontal)
                    put("coordMeters", ext.coordMeters.toDouble())
                    put("startMeters", ext.startMeters.toDouble())
                    put("endMeters", ext.endMeters.toDouble())
                }
            )
        }
        root.put("extendedWalls", extArr)

        return root.toString(2)
    }

    fun fromJson(raw: String): PlanSnapshot {
        val root = JSONObject(raw)
        val planName = root.optString("planName", "Floor Plan")
        val landObj = root.optJSONObject("landSize")
        val landSize = if (landObj != null) {
            LandSize(
                widthMeters = landObj.optDouble("widthMeters", 9.144).toFloat(),
                heightMeters = landObj.optDouble("heightMeters", 12.192).toFloat(),
                showBoundary = landObj.optBoolean("showBoundary", true)
            )
        } else {
            LandSize()
        }

        val rooms = mutableListOf<RoomItem>()
        val roomsArr = root.optJSONArray("rooms") ?: JSONArray()
        for (i in 0 until roomsArr.length()) {
            val obj = roomsArr.getJSONObject(i)
            val type = runCatching { RoomType.valueOf(obj.getString("type")) }.getOrDefault(RoomType.HALL)
            rooms.add(
                RoomItem(
                    id = obj.getString("id"),
                    name = obj.getString("name"),
                    type = type,
                    x = obj.getDouble("x").toFloat(),
                    y = obj.getDouble("y").toFloat(),
                    width = obj.getDouble("width").toFloat(),
                    height = obj.getDouble("height").toFloat()
                )
            )
        }

        val openings = mutableListOf<OpeningItem>()
        val openingsArr = root.optJSONArray("openings") ?: JSONArray()
        for (i in 0 until openingsArr.length()) {
            val obj = openingsArr.getJSONObject(i)
            val wallSide = runCatching { WallSide.valueOf(obj.getString("wallSide")) }.getOrDefault(WallSide.TOP)
            val kind = runCatching { OpeningKind.valueOf(obj.getString("kind")) }.getOrDefault(OpeningKind.DOOR_SINGLE)
            openings.add(
                OpeningItem(
                    id = obj.getString("id"),
                    roomId = obj.getString("roomId"),
                    wallSide = wallSide,
                    offsetRatio = obj.getDouble("offsetRatio").toFloat(),
                    widthMeters = obj.getDouble("widthMeters").toFloat(),
                    kind = kind,
                    swingInward = obj.optBoolean("swingInward", true),
                    swingFlip = obj.optBoolean("swingFlip", false)
                )
            )
        }

        val dimensions = mutableListOf<DimensionLine>()
        val dimsArr = root.optJSONArray("dimensions") ?: JSONArray()
        for (i in 0 until dimsArr.length()) {
            val obj = dimsArr.getJSONObject(i)
            dimensions.add(
                DimensionLine(
                    id = obj.getString("id"),
                    startX = obj.getDouble("startX").toFloat(),
                    startY = obj.getDouble("startY").toFloat(),
                    endX = obj.getDouble("endX").toFloat(),
                    endY = obj.getDouble("endY").toFloat(),
                    note = obj.optString("note", "")
                )
            )
        }

        val removedWalls = mutableListOf<com.example.model.WallCut>()
        val cutsArr = root.optJSONArray("removedWalls") ?: JSONArray()
        for (i in 0 until cutsArr.length()) {
            val obj = cutsArr.getJSONObject(i)
            removedWalls.add(
                com.example.model.WallCut(
                    id = obj.getString("id"),
                    isHorizontal = obj.optBoolean("isHorizontal", true),
                    coordMeters = obj.optDouble("coordMeters", 0.0).toFloat(),
                    startMeters = obj.optDouble("startMeters", 0.0).toFloat(),
                    endMeters = obj.optDouble("endMeters", 0.0).toFloat()
                )
            )
        }

        val extendedWalls = mutableListOf<WallExtension>()
        val extArr = root.optJSONArray("extendedWalls") ?: JSONArray()
        for (i in 0 until extArr.length()) {
            val obj = extArr.getJSONObject(i)
            extendedWalls.add(
                WallExtension(
                    id = obj.getString("id"),
                    isHorizontal = obj.optBoolean("isHorizontal", true),
                    coordMeters = obj.optDouble("coordMeters", 0.0).toFloat(),
                    startMeters = obj.optDouble("startMeters", 0.0).toFloat(),
                    endMeters = obj.optDouble("endMeters", 0.0).toFloat()
                )
            )
        }

        val facingDirection = runCatching {
            FacingDirection.valueOf(root.optString("facingDirection", FacingDirection.EAST.name))
        }.getOrDefault(FacingDirection.EAST)
        val vastuEnabled = root.optBoolean("vastuEnabled", true)

        return PlanSnapshot(
            planName = planName,
            landSize = landSize,
            rooms = rooms,
            openings = openings,
            dimensions = dimensions,
            removedWalls = removedWalls,
            extendedWalls = extendedWalls,
            facingDirection = facingDirection,
            vastuEnabled = vastuEnabled
        )
    }
}
