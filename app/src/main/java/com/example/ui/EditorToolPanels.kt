package com.example.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCut
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.DoorFront
import androidx.compose.material.icons.rounded.Flip
import androidx.compose.material.icons.rounded.OpenInFull
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RangeSlider
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.DimensionFormatter
import com.example.model.ExtendWallTarget
import com.example.model.OpeningItem
import com.example.model.OpeningKind
import com.example.model.SelectedWallTarget
import com.example.model.UnitSystem

private val AllDoorKinds = listOf(
    OpeningKind.DOOR_SINGLE,
    OpeningKind.DOOR_DOUBLE,
    OpeningKind.DOOR_SLIDING,
    OpeningKind.DOOR_WOODEN,
    OpeningKind.DOOR_GLASS
)

@Composable
fun DoorSelectionPanel(
    activeKind: OpeningKind,
    activeWidthMeters: Float,
    swingInward: Boolean,
    swingFlip: Boolean,
    editingOpening: OpeningItem?,
    unitSystem: UnitSystem,
    onSelectKind: (OpeningKind) -> Unit,
    onClose: () -> Unit,
    onAddDoor: (kind: OpeningKind, widthMeters: Float, swingInward: Boolean, swingFlip: Boolean) -> Unit,
    onUpdateDoor: (openingId: String, kind: OpeningKind, widthMeters: Float, swingInward: Boolean, swingFlip: Boolean) -> Unit,
    onDeleteOpening: (openingId: String) -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedKind by remember(editingOpening?.id, activeKind) {
        mutableStateOf(editingOpening?.kind ?: activeKind)
    }
    var widthMeters by remember(editingOpening?.id, activeWidthMeters) {
        mutableStateOf(editingOpening?.widthMeters ?: activeWidthMeters)
    }
    var widthText by remember(editingOpening?.id, activeWidthMeters, unitSystem) {
        mutableStateOf(
            DimensionFormatter.formatEditableNumber(
                editingOpening?.widthMeters ?: activeWidthMeters,
                unitSystem
            )
        )
    }
    var localInward by remember(editingOpening?.id, swingInward) {
        mutableStateOf(editingOpening?.swingInward ?: swingInward)
    }
    var localFlip by remember(editingOpening?.id, swingFlip) {
        mutableStateOf(editingOpening?.swingFlip ?: swingFlip)
    }

    val isEditing = editingOpening != null

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("door_selection_panel"),
        shape = RoundedCornerShape(20.dp),
        tonalElevation = 8.dp,
        shadowElevation = 10.dp,
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.98f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Rounded.DoorFront,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = if (isEditing) "Edit Door" else "Door Selection",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f)
                )
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer
                ) {
                    Text(
                        text = "Scale: ${DimensionFormatter.formatLength(widthMeters, unitSystem)}",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
                IconButton(
                    onClick = onClose,
                    modifier = Modifier.testTag("close_door_panel_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Close Door Panel",
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            // 5 Door Types with Architectural Illustrations + 2D CAD Symbols
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(horizontal = 2.dp)
            ) {
                items(AllDoorKinds, key = { it.name }) { kind ->
                    val isSelected = selectedKind == kind
                    DoorTypeCard(
                        kind = kind,
                        isSelected = isSelected,
                        onClick = {
                            selectedKind = kind
                            if (!isEditing) {
                                onSelectKind(kind)
                                val defW = when (kind) {
                                    OpeningKind.DOOR_SINGLE -> 0.9144f
                                    OpeningKind.DOOR_DOUBLE -> 1.524f
                                    OpeningKind.DOOR_SLIDING -> 1.6764f
                                    OpeningKind.DOOR_WOODEN -> 0.9144f
                                    OpeningKind.DOOR_GLASS -> 1.2192f
                                    OpeningKind.WINDOW -> 1.3716f
                                }
                                widthMeters = defW
                                widthText = DimensionFormatter.formatEditableNumber(defW, unitSystem)
                            }
                        }
                    )
                }
            }

            // Width Presets
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                val presets = if (unitSystem == UnitSystem.FEET) {
                    listOf("2.5'" to 2.5f, "3'" to 3f, "3.5'" to 3.5f, "4'" to 4f, "5'" to 5f, "6'" to 6f)
                } else {
                    listOf("0.8m" to 0.8f, "0.9m" to 0.9f, "1.0m" to 1.0f, "1.2m" to 1.2f, "1.5m" to 1.5f, "1.8m" to 1.8f)
                }
                items(presets) { (label, valUnit) ->
                    val mVal = DimensionFormatter.toMeters(valUnit, unitSystem)
                    val active = kotlin.math.abs(widthMeters - mVal) < 0.04f
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = if (active) {
                            MaterialTheme.colorScheme.primaryContainer
                        } else {
                            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f)
                        },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(8.dp))
                            .clickable {
                                widthMeters = mVal.coerceIn(0.45f, 3.6f)
                                widthText = DimensionFormatter.formatEditableNumber(widthMeters, unitSystem)
                            }
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                            color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                }
            }

            // Direct Door Width Edit + Swing Direction + Add / Update Door CTA
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = widthText,
                    onValueChange = { raw ->
                        widthText = raw
                        raw.toFloatOrNull()?.let { parsed ->
                            widthMeters = DimensionFormatter.toMeters(parsed, unitSystem).coerceIn(0.45f, 3.6f)
                        }
                    },
                    label = { Text("Width (${unitSystem.shortLabel})") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier
                        .width(106.dp)
                        .testTag("door_width_input")
                )

                if (selectedKind != OpeningKind.DOOR_SLIDING) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { localInward = !localInward }
                            .testTag("door_inward_toggle")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.SwapVert,
                                contentDescription = "Toggle swing inward or outward",
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = if (localInward) "In" else "Out",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }

                    if (selectedKind != OpeningKind.DOOR_DOUBLE) {
                        IconButton(
                            onClick = { localFlip = !localFlip },
                            modifier = Modifier.testTag("door_hinge_flip_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Flip,
                                contentDescription = "Flip door hinge side"
                            )
                        }
                    }
                } else {
                    Spacer(Modifier.weight(1f))
                }

                if (isEditing && editingOpening != null) {
                    IconButton(
                        onClick = {
                            onDeleteOpening(editingOpening.id)
                        },
                        modifier = Modifier.testTag("door_panel_delete_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Delete,
                            contentDescription = "Delete door",
                            tint = MaterialTheme.colorScheme.error
                        )
                    }
                    Button(
                        onClick = {
                            onUpdateDoor(editingOpening.id, selectedKind, widthMeters, localInward, localFlip)
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("update_door_confirm_button")
                    ) {
                        Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Update", maxLines = 1)
                    }
                } else {
                    Button(
                        onClick = {
                            onAddDoor(selectedKind, widthMeters, localInward, localFlip)
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("add_door_confirm_button")
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Add Door", maxLines = 1)
                    }
                }
            }
        }
    }
}

@Composable
private fun DoorTypeCard(
    kind: OpeningKind,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = if (isSelected) {
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.85f)
        } else {
            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.48f)
        },
        border = BorderStroke(
            width = if (isSelected) 2.dp else 1.dp,
            color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
        ),
        modifier = Modifier
            .width(96.dp)
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .testTag("door_type_${kind.name.lowercase()}")
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(44.dp),
                contentAlignment = Alignment.Center
            ) {
                DoorPreviewCanvas(kind = kind)
            }
            Text(
                text = kind.label,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun DoorPreviewCanvas(kind: OpeningKind) {
    val lineColor = MaterialTheme.colorScheme.onSurface
    val primary = MaterialTheme.colorScheme.primary
    Canvas(modifier = Modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        val padX = 10f
        val doorW = w - padX * 2f
        val frameH = h * 0.86f
        val topY = (h - frameH) / 2f

        when (kind) {
            OpeningKind.DOOR_SINGLE -> {
                // Frame + single swing 2D diagram
                drawRoundRect(
                    color = Color(0xFFF8FAFC),
                    topLeft = Offset(padX + doorW * 0.22f, topY),
                    size = Size(doorW * 0.56f, frameH),
                    cornerRadius = CornerRadius(4f, 4f)
                )
                drawRoundRect(
                    color = lineColor,
                    topLeft = Offset(padX + doorW * 0.22f, topY),
                    size = Size(doorW * 0.56f, frameH),
                    cornerRadius = CornerRadius(4f, 4f),
                    style = Stroke(width = 3f)
                )
                // Handle knob
                drawCircle(
                    color = primary,
                    radius = 3.2f,
                    center = Offset(padX + doorW * 0.68f, topY + frameH * 0.52f)
                )
                // Mini 2D CAD swing symbol on right
                val hinge = Offset(padX + 4f, h - 6f)
                val r = doorW * 0.30f
                drawLine(primary, hinge, Offset(hinge.x, hinge.y - r), strokeWidth = 3f, cap = StrokeCap.Round)
                drawArc(
                    color = primary.copy(alpha = 0.65f),
                    startAngle = -90f,
                    sweepAngle = 90f,
                    useCenter = false,
                    topLeft = Offset(hinge.x - r, hinge.y - r),
                    size = Size(r * 2f, r * 2f),
                    style = Stroke(width = 1.8f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(5f, 4f)))
                )
            }

            OpeningKind.DOOR_DOUBLE -> {
                val frameW = doorW * 0.78f
                val left = (w - frameW) / 2f
                val half = frameW / 2f
                drawRoundRect(
                    color = Color(0xFFF1F5F9),
                    topLeft = Offset(left, topY),
                    size = Size(frameW, frameH),
                    cornerRadius = CornerRadius(4f, 4f)
                )
                drawRoundRect(
                    color = lineColor,
                    topLeft = Offset(left, topY),
                    size = Size(frameW, frameH),
                    cornerRadius = CornerRadius(4f, 4f),
                    style = Stroke(width = 3f)
                )
                drawLine(lineColor, Offset(left + half, topY), Offset(left + half, topY + frameH), strokeWidth = 2.4f)
                drawCircle(primary, 2.8f, Offset(left + half - 5f, topY + frameH * 0.52f))
                drawCircle(primary, 2.8f, Offset(left + half + 5f, topY + frameH * 0.52f))
            }

            OpeningKind.DOOR_SLIDING -> {
                val frameW = doorW * 0.84f
                val left = (w - frameW) / 2f
                drawRoundRect(
                    color = Color(0xFFE0F2FE),
                    topLeft = Offset(left, topY + 2f),
                    size = Size(frameW, frameH - 4f),
                    cornerRadius = CornerRadius(4f, 4f)
                )
                drawRoundRect(
                    color = lineColor,
                    topLeft = Offset(left, topY + 2f),
                    size = Size(frameW, frameH - 4f),
                    cornerRadius = CornerRadius(4f, 4f),
                    style = Stroke(width = 2.6f)
                )
                val midX = w / 2f
                drawLine(lineColor, Offset(midX, topY + 2f), Offset(midX, topY + frameH - 2f), strokeWidth = 2.2f)
                // Sliding track arrows
                val arrowY = topY + frameH * 0.5f
                drawLine(primary, Offset(left + 8f, arrowY), Offset(midX - 6f, arrowY), strokeWidth = 2.5f, cap = StrokeCap.Round)
                drawLine(primary, Offset(midX + 6f, arrowY), Offset(left + frameW - 8f, arrowY), strokeWidth = 2.5f, cap = StrokeCap.Round)
            }

            OpeningKind.DOOR_WOODEN -> {
                val frameW = doorW * 0.58f
                val left = (w - frameW) / 2f
                // Rich warm teak timber fill
                drawRoundRect(
                    color = Color(0xFFB45309),
                    topLeft = Offset(left, topY),
                    size = Size(frameW, frameH),
                    cornerRadius = CornerRadius(4f, 4f)
                )
                drawRoundRect(
                    color = Color(0xFF78350F),
                    topLeft = Offset(left, topY),
                    size = Size(frameW, frameH),
                    cornerRadius = CornerRadius(4f, 4f),
                    style = Stroke(width = 3f)
                )
                // Carved inner wood panels
                drawRect(
                    color = Color(0xFFFDE68A).copy(alpha = 0.45f),
                    topLeft = Offset(left + 6f, topY + 6f),
                    size = Size(frameW - 12f, frameH * 0.36f),
                    style = Stroke(width = 1.6f)
                )
                drawRect(
                    color = Color(0xFFFDE68A).copy(alpha = 0.45f),
                    topLeft = Offset(left + 6f, topY + frameH * 0.52f),
                    size = Size(frameW - 12f, frameH * 0.34f),
                    style = Stroke(width = 1.6f)
                )
                drawCircle(Color(0xFFFEF3C7), 3f, Offset(left + frameW - 7f, topY + frameH * 0.5f))
            }

            OpeningKind.DOOR_GLASS -> {
                val frameW = doorW * 0.62f
                val left = (w - frameW) / 2f
                // Translucent sky-blue glass fill
                drawRoundRect(
                    color = Color(0xFFBAE6FD).copy(alpha = 0.85f),
                    topLeft = Offset(left, topY),
                    size = Size(frameW, frameH),
                    cornerRadius = CornerRadius(4f, 4f)
                )
                drawRoundRect(
                    color = Color(0xFF0284C7),
                    topLeft = Offset(left, topY),
                    size = Size(frameW, frameH),
                    cornerRadius = CornerRadius(4f, 4f),
                    style = Stroke(width = 2.8f)
                )
                // Diagonal glass reflection streaks
                drawLine(
                    color = Color.White.copy(alpha = 0.9f),
                    start = Offset(left + 7f, topY + frameH * 0.45f),
                    end = Offset(left + frameW * 0.55f, topY + 7f),
                    strokeWidth = 2.4f,
                    cap = StrokeCap.Round
                )
                drawLine(
                    color = Color.White.copy(alpha = 0.9f),
                    start = Offset(left + frameW * 0.35f, topY + frameH - 7f),
                    end = Offset(left + frameW - 7f, topY + frameH * 0.45f),
                    strokeWidth = 2.0f,
                    cap = StrokeCap.Round
                )
                // Sleek vertical pull bar
                drawLine(
                    color = Color(0xFF0F172A),
                    start = Offset(left + frameW - 6f, topY + frameH * 0.35f),
                    end = Offset(left + frameW - 6f, topY + frameH * 0.65f),
                    strokeWidth = 2.5f,
                    cap = StrokeCap.Round
                )
            }

            OpeningKind.WINDOW -> Unit
        }
    }
}

@Composable
fun WallRemovePanel(
    selectedTarget: SelectedWallTarget?,
    unitSystem: UnitSystem,
    onRangeChange: (startRatio: Float, endRatio: Float) -> Unit,
    onRemoveClick: () -> Unit,
    onCancelClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("wall_remove_panel"),
        shape = RoundedCornerShape(20.dp),
        tonalElevation = 8.dp,
        shadowElevation = 10.dp,
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.98f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.45f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Rounded.ContentCut,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.error,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = "Wall Remove",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f)
                )
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = if (selectedTarget != null) {
                        MaterialTheme.colorScheme.errorContainer
                    } else {
                        MaterialTheme.colorScheme.surfaceVariant
                    }
                ) {
                    val badgeText = if (selectedTarget != null) {
                        "Cut: ${DimensionFormatter.formatLength(selectedTarget.cutLengthMeters, unitSystem)}"
                    } else {
                        "Tap a wall"
                    }
                    Text(
                        text = badgeText,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = if (selectedTarget != null) {
                            MaterialTheme.colorScheme.onErrorContainer
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            if (selectedTarget == null) {
                Text(
                    text = "Tap any wall or drag along a wall in the 2D Floor Plan to highlight the length to remove.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Select Wall Length (${if (selectedTarget.isHorizontal) "Horizontal" else "Vertical"})",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "${DimensionFormatter.formatLengthCompact(selectedTarget.cutLengthMeters, unitSystem)} / ${DimensionFormatter.formatLengthCompact(selectedTarget.fullLengthMeters, unitSystem)}",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.error
                        )
                    }

                    RangeSlider(
                        value = selectedTarget.selectionStartRatio..selectedTarget.selectionEndRatio,
                        onValueChange = { range ->
                            onRangeChange(range.start, range.endInclusive)
                        },
                        valueRange = 0f..1f,
                        colors = SliderDefaults.colors(
                            thumbColor = MaterialTheme.colorScheme.error,
                            activeTrackColor = MaterialTheme.colorScheme.error
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("wall_remove_range_slider")
                    )

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        val portions = listOf(
                            "Full" to (0f to 1f),
                            "Center" to (0.25f to 0.75f),
                            "First Half" to (0f to 0.5f),
                            "Second Half" to (0.5f to 1f)
                        )
                        portions.forEach { (label, pair) ->
                            val isMatch = kotlin.math.abs(selectedTarget.selectionStartRatio - pair.first) < 0.03f &&
                                kotlin.math.abs(selectedTarget.selectionEndRatio - pair.second) < 0.03f
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = if (isMatch) {
                                    MaterialTheme.colorScheme.errorContainer
                                } else {
                                    MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.75f)
                                },
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable { onRangeChange(pair.first, pair.second) }
                            ) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = if (isMatch) FontWeight.Bold else FontWeight.Medium,
                                    color = if (isMatch) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                                )
                            }
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onCancelClick,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("wall_remove_cancel_button")
                ) {
                    Text("Cancel")
                }
                Button(
                    onClick = onRemoveClick,
                    enabled = selectedTarget != null && selectedTarget.cutLengthMeters >= 0.15f,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("wall_remove_confirm_button")
                ) {
                    Icon(Icons.Rounded.ContentCut, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Remove")
                }
            }
        }
    }
}

@Composable
fun WallExtendPanel(
    target: ExtendWallTarget?,
    overlapsExisting: Boolean,
    unitSystem: UnitSystem,
    onDirectionChange: (extendFromEnd: Boolean) -> Unit,
    onLengthChange: (meters: Float) -> Unit,
    onExtendClick: () -> Unit,
    onCancelClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val emerald = Color(0xFF059669)
    val emeraldBg = Color(0xFFD1FAE5)
    var lengthText by remember(target?.coordMeters, target?.wallStartMeters, target?.wallEndMeters, unitSystem) {
        mutableStateOf(
            DimensionFormatter.formatEditableNumber(
                target?.extensionMeters ?: if (unitSystem == UnitSystem.FEET) 1.2192f else 1.0f,
                unitSystem
            )
        )
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("wall_extend_panel"),
        shape = RoundedCornerShape(20.dp),
        tonalElevation = 8.dp,
        shadowElevation = 10.dp,
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.98f),
        border = BorderStroke(1.dp, emerald.copy(alpha = 0.45f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Rounded.OpenInFull,
                    contentDescription = null,
                    tint = emerald,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = "Wall Extension",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f)
                )
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = if (target != null) emeraldBg else MaterialTheme.colorScheme.surfaceVariant
                ) {
                    val badgeText = if (target != null) {
                        "+ ${DimensionFormatter.formatLength(target.extensionMeters, unitSystem)}"
                    } else {
                        "Tap wall or drag"
                    }
                    Text(
                        text = badgeText,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = if (target != null) Color(0xFF065F46) else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            if (target == null) {
                Text(
                    text = "Tap any wall in the 2D Floor Plan to extend its end, or drag from any corner to draw a straight wall extension.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                // Direction (Left/Right or Top/Bottom)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Extend Side:",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    val startLabel = if (target.isHorizontal) "← Left" else "↑ Top"
                    val endLabel = if (target.isHorizontal) "Right →" else "Bottom ↓"
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = if (!target.extendFromEnd) emeraldBg else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.75f),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { onDirectionChange(false) }
                            .testTag("wall_extend_start_chip")
                    ) {
                        Text(
                            text = startLabel,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = if (!target.extendFromEnd) FontWeight.Bold else FontWeight.Medium,
                            color = if (!target.extendFromEnd) Color(0xFF065F46) else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = if (target.extendFromEnd) emeraldBg else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.75f),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { onDirectionChange(true) }
                            .testTag("wall_extend_end_chip")
                    ) {
                        Text(
                            text = endLabel,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = if (target.extendFromEnd) FontWeight.Bold else FontWeight.Medium,
                            color = if (target.extendFromEnd) Color(0xFF065F46) else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                        )
                    }
                }

                if (overlapsExisting) {
                    Text(
                        text = "Overlaps an existing wall on this side — switch side if you want to extend outward.",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color(0xFFB45309)
                    )
                }

                // Length Presets + Direct Input
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    val presets = if (unitSystem == UnitSystem.FEET) {
                        listOf("1'" to 1f, "2'" to 2f, "3'" to 3f, "4'" to 4f, "5'" to 5f, "6'" to 6f, "8'" to 8f, "10'" to 10f)
                    } else {
                        listOf("0.5m" to 0.5f, "1m" to 1f, "1.5m" to 1.5f, "2m" to 2f, "3m" to 3f, "4m" to 4f)
                    }
                    items(presets) { (label, valUnit) ->
                        val mVal = DimensionFormatter.toMeters(valUnit, unitSystem)
                        val active = kotlin.math.abs(target.extensionMeters - mVal) < 0.04f
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = if (active) emeraldBg else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.75f),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(8.dp))
                                .clickable {
                                    onLengthChange(mVal)
                                    lengthText = DimensionFormatter.formatEditableNumber(mVal, unitSystem)
                                }
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                color = if (active) Color(0xFF065F46) else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedTextField(
                        value = lengthText,
                        onValueChange = { raw ->
                            lengthText = raw
                            raw.toFloatOrNull()?.let { parsed ->
                                val m = DimensionFormatter.toMeters(parsed, unitSystem).coerceIn(0.15f, 30f)
                                onLengthChange(m)
                            }
                        },
                        label = { Text("Extend (${unitSystem.shortLabel})") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier
                            .width(120.dp)
                            .testTag("wall_extend_length_input")
                    )

                    Slider(
                        value = target.extensionMeters.coerceIn(0.3f, 6.0f),
                        onValueChange = { newM ->
                            val snapped = DimensionFormatter.snapValue(newM, unitSystem, true).coerceIn(0.3f, 6.0f)
                            onLengthChange(snapped)
                            lengthText = DimensionFormatter.formatEditableNumber(snapped, unitSystem)
                        },
                        valueRange = 0.3f..6.0f,
                        colors = SliderDefaults.colors(
                            thumbColor = emerald,
                            activeTrackColor = emerald
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("wall_extend_slider")
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onCancelClick,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("wall_extend_cancel_button")
                ) {
                    Text("Cancel")
                }
                Button(
                    onClick = onExtendClick,
                    enabled = target != null && target.extensionMeters >= 0.15f,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = emerald,
                        contentColor = Color.White
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("wall_extend_confirm_button")
                ) {
                    Icon(Icons.Rounded.OpenInFull, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Extend")
                }
            }
        }
    }
}
