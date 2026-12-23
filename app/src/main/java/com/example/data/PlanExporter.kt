package com.example.data

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.DashPathEffect
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import androidx.compose.ui.graphics.toArgb
import androidx.core.content.FileProvider
import androidx.core.content.res.ResourcesCompat
import com.example.R
import com.example.model.DimensionFormatter
import com.example.model.OpeningKind
import com.example.model.PlanGeometry
import com.example.ui.FloorPlanUiState
import java.io.File
import java.io.FileOutputStream
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.hypot
import kotlin.math.min

object PlanExporter {

    fun sharePlanPng(context: Context, state: FloorPlanUiState) {
        val bitmap = renderPlanBitmap(context, state)
        val exportsDir = File(context.cacheDir, "exports").apply { if (!exists()) mkdirs() }
        val file = File(exportsDir, "plancraft_blueprint.png")
        FileOutputStream(file).use { out ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
        }
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "image/png"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, state.planName)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, "Share Floor Plan PNG"))
    }

    fun sharePlanJson(context: Context, state: FloorPlanUiState, jsonContent: String) {
        val exportsDir = File(context.cacheDir, "exports").apply { if (!exists()) mkdirs() }
        val file = File(exportsDir, "plancraft_plan.json")
        file.writeText(jsonContent)
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "application/json"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, "${state.planName}.json")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, "Share Floor Plan JSON"))
    }

    private fun renderPlanBitmap(context: Context, state: FloorPlanUiState): Bitmap {
        val width = 1600
        val height = 1200
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        val bgColor = if (state.isBlueprintMode) Color.parseColor("#0C1A28") else Color.parseColor("#FAFBF8")
        val gridColor = if (state.isBlueprintMode) Color.parseColor("#183049") else Color.parseColor("#E3E9EF")
        val wallColor = if (state.isBlueprintMode) Color.parseColor("#E6F0FA") else Color.parseColor("#13293D")
        val accentColor = if (state.isBlueprintMode) Color.parseColor("#4DA3FF") else Color.parseColor("#1B5299")

        canvas.drawColor(bgColor)

        val monoType = ResourcesCompat.getFont(context, R.font.jetbrains_mono) ?: Typeface.MONOSPACE
        val headType = ResourcesCompat.getFont(context, R.font.space_grotesk) ?: Typeface.DEFAULT_BOLD

        // Background grid
        val gridPaint = Paint().apply {
            color = gridColor
            strokeWidth = 2f
        }
        for (gx in 0..width step 40) canvas.drawLine(gx.toFloat(), 0f, gx.toFloat(), height.toFloat(), gridPaint)
        for (gy in 0..height step 40) canvas.drawLine(0f, gy.toFloat(), width.toFloat(), gy.toFloat(), gridPaint)

        val bounds = PlanGeometry.computePlanBounds(state.rooms, state.dimensions, state.landSize, state.extendedWalls)
        val pad = 160f
        val scale = min((width - pad * 2f) / bounds.width, (height - pad * 2f - 90f) / bounds.height)
            .coerceIn(30f, 180f)
        val originX = width / 2f - bounds.centerX * scale
        val originY = (height - 70f) / 2f - bounds.centerY * scale

        val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG)
        val wallPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = wallColor
            style = Paint.Style.STROKE
            strokeWidth = 6f
        }
        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = if (state.isBlueprintMode) Color.WHITE else Color.parseColor("#0F172A")
            textAlign = Paint.Align.CENTER
            typeface = headType
            textSize = 26f
        }
        val dimTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = if (state.isBlueprintMode) Color.parseColor("#9EB3C7") else Color.parseColor("#475569")
            textAlign = Paint.Align.CENTER
            typeface = monoType
            textSize = 20f
        }

        if (state.landSize.showBoundary) {
            val plotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = if (state.isBlueprintMode) Color.parseColor("#38BDF8") else Color.parseColor("#0F766E")
                style = Paint.Style.STROKE
                strokeWidth = 4f
                pathEffect = DashPathEffect(floatArrayOf(18f, 10f), 0f)
            }
            val ll = originX
            val lt = originY
            val lr = originX + state.landSize.widthMeters * scale
            val lb = originY + state.landSize.heightMeters * scale
            canvas.drawRect(ll, lt, lr, lb, plotPaint)
        }

        state.rooms.forEach { room ->
            val l = originX + room.x * scale
            val t = originY + room.y * scale
            val r = originX + room.right * scale
            val b = originY + room.bottom * scale
            fillPaint.color = (if (state.isBlueprintMode) room.type.fillDark else room.type.fillLight).toArgb()
            canvas.drawRect(l, t, r, b, fillPaint)

            val cx = (l + r) / 2f
            val cy = (t + b) / 2f
            canvas.drawText(room.name, cx, cy - 8f, titlePaint)
            val wStr = DimensionFormatter.formatLengthCompact(room.width, state.unitSystem)
            val hStr = DimensionFormatter.formatLengthCompact(room.height, state.unitSystem)
            val areaStr = DimensionFormatter.formatArea(room.areaSqMeters, state.unitSystem)
            canvas.drawText("$wStr × $hStr ($areaStr)", cx, cy + 20f, dimTextPaint)
        }

        PlanGeometry.computeRenderedWallSegments(state.rooms, state.removedWalls, state.extendedWalls).forEach { seg ->
            val x1 = originX + (if (seg.isHorizontal) seg.startMeters else seg.coordMeters) * scale
            val y1 = originY + (if (seg.isHorizontal) seg.coordMeters else seg.startMeters) * scale
            val x2 = originX + (if (seg.isHorizontal) seg.endMeters else seg.coordMeters) * scale
            val y2 = originY + (if (seg.isHorizontal) seg.coordMeters else seg.endMeters) * scale
            canvas.drawLine(x1, y1, x2, y2, wallPaint)
        }

        val roomMap = state.rooms.associateBy { it.id }
        val gapPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = bgColor
            strokeWidth = 10f
        }
        val swingPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = accentColor
            style = Paint.Style.STROKE
            strokeWidth = 2.5f
            pathEffect = DashPathEffect(floatArrayOf(10f, 8f), 0f)
        }
        val leafPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = wallColor
            strokeWidth = 4f
            strokeCap = Paint.Cap.ROUND
        }

        state.openings.forEach { op ->
            val host = roomMap[op.roomId] ?: return@forEach
            val g = PlanGeometry.computeOpeningGeometry(host, op)
            val cx = originX + g.center.x * scale
            val cy = originY + g.center.y * scale
            val hw = g.halfWidth * scale
            val sx = cx - g.tangent.x * hw
            val sy = cy - g.tangent.y * hw
            val ex = cx + g.tangent.x * hw
            val ey = cy + g.tangent.y * hw

            canvas.drawLine(sx, sy, ex, ey, gapPaint)

            if (op.kind == OpeningKind.WINDOW) {
                val winPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = accentColor
                    strokeWidth = 3f
                }
                canvas.drawLine(sx, sy, ex, ey, winPaint)
            } else if (op.kind == OpeningKind.DOOR_SINGLE || op.kind == OpeningKind.DOOR_WOODEN || op.kind == OpeningKind.DOOR_GLASS) {
                val dirN = if (op.swingInward) g.inwardNormal else g.inwardNormal * -1f
                val hx = if (op.swingFlip) ex else sx
                val hy = if (op.swingFlip) ey else sy
                val tx = if (op.swingFlip) sx else ex
                val ty = if (op.swingFlip) sy else ey
                val rad = hw * 2f
                val ox = hx + dirN.x * rad
                val oy = hy + dirN.y * rad
                val a1 = atan2(ty - hy, tx - hx)
                val a2 = atan2(oy - hy, ox - hx)
                var sweep = (a2 - a1) * 180f / PI.toFloat()
                while (sweep > 180f) sweep -= 360f
                while (sweep < -180f) sweep += 360f
                canvas.drawArc(
                    RectF(hx - rad, hy - rad, hx + rad, hy + rad),
                    a1 * 180f / PI.toFloat(),
                    sweep,
                    false,
                    swingPaint
                )
                val customLeaf = Paint(leafPaint).apply {
                    if (op.kind == OpeningKind.DOOR_WOODEN) {
                        color = Color.parseColor("#92400E")
                        strokeWidth = 6f
                    } else if (op.kind == OpeningKind.DOOR_GLASS) {
                        color = Color.parseColor("#0284C7")
                        strokeWidth = 3.5f
                    }
                }
                canvas.drawLine(hx, hy, ox, oy, customLeaf)
            } else if (op.kind == OpeningKind.DOOR_DOUBLE) {
                val dirN = if (op.swingInward) g.inwardNormal else g.inwardNormal * -1f
                val lx = sx + dirN.x * hw
                val ly = sy + dirN.y * hw
                val rx = ex + dirN.x * hw
                val ry = ey + dirN.y * hw
                canvas.drawLine(sx, sy, lx, ly, leafPaint)
                canvas.drawLine(ex, ey, rx, ry, leafPaint)
            } else {
                canvas.drawLine(sx, sy, ex, ey, leafPaint)
            }
        }

        // Dimensions
        val dimLinePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = accentColor
            strokeWidth = 3f
        }
        val badgeBg = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = accentColor
        }
        val badgeText = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textAlign = Paint.Align.CENTER
            typeface = monoType
            textSize = 20f
        }

        state.dimensions.forEach { dim ->
            val sx = originX + dim.startX * scale
            val sy = originY + dim.startY * scale
            val ex = originX + dim.endX * scale
            val ey = originY + dim.endY * scale
            if (hypot(ex - sx, ey - sy) > 10f) {
                canvas.drawLine(sx, sy, ex, ey, dimLinePaint)
                val text = DimensionFormatter.formatLength(dim.lengthMeters, state.unitSystem)
                val tw = badgeText.measureText(text)
                val mx = (sx + ex) / 2f
                val my = (sy + ey) / 2f
                canvas.drawRoundRect(RectF(mx - tw / 2f - 14f, my - 18f, mx + tw / 2f + 14f, my + 18f), 8f, 8f, badgeBg)
                canvas.drawText(text, mx, my + 7f, badgeText)
            }
        }

        // Title Block Footer
        val footerPaint = Paint().apply {
            color = if (state.isBlueprintMode) Color.parseColor("#111F2E") else Color.parseColor("#EEF2F6")
        }
        canvas.drawRect(0f, height - 74f, width.toFloat(), height.toFloat(), footerPaint)
        val headerText = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = if (state.isBlueprintMode) Color.WHITE else Color.parseColor("#0F2A44")
            typeface = headType
            textSize = 28f
        }
        val totalArea = DimensionFormatter.formatArea(state.totalAreaSqMeters, state.unitSystem)
        val landW = DimensionFormatter.formatLengthCompact(state.landSize.widthMeters, state.unitSystem)
        val landL = DimensionFormatter.formatLengthCompact(state.landSize.heightMeters, state.unitSystem)
        canvas.drawText("${state.planName}  •  Land: $landW × $landL  •  Built: $totalArea", 40f, height - 28f, headerText)

        return bitmap
    }
}
