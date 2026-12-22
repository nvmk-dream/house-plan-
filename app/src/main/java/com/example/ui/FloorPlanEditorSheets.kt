package com.example.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Architecture
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.DoorFront
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Flip
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Straighten
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.PlanTemplate
import com.example.data.PlanTemplates
import com.example.data.SavedPlanMeta
import com.example.model.DimensionFormatter
import com.example.model.DimensionLine
import com.example.model.OpeningItem
import com.example.model.OpeningKind
import com.example.model.RoomItem
import com.example.model.RoomType
import com.example.model.UnitSystem
import kotlin.math.roundToInt

@Composable
fun SelectedElementBar(
    selectedRoom: RoomItem?,
    selectedOpening: OpeningItem?,
    selectedDimension: DimensionLine?,
    unitSystem: UnitSystem,
    onEditRoomClick: () -> Unit,
    onDuplicateRoomClick: () -> Unit,
    onFlipDoorClick: () -> Unit,
    onChangeOpeningWidth: (Float) -> Unit,
    onCycleDoorKind: () -> Unit,
    onDeleteClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        tonalElevation = 6.dp,
        shadowElevation = 6.dp,
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f)
    ) {
        when {
            selectedRoom != null -> {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(14.dp)
                            .clip(CircleShape)
                            .background(selectedRoom.type.accent)
                    )
                    Spacer(Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = selectedRoom.name,
                            style = MaterialTheme.typography.titleSmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        val wStr = DimensionFormatter.formatLengthCompact(selectedRoom.width, unitSystem)
                        val hStr = DimensionFormatter.formatLengthCompact(selectedRoom.height, unitSystem)
                        val areaStr = DimensionFormatter.formatArea(selectedRoom.areaSqMeters, unitSystem)
                        Text(
                            text = "$wStr × $hStr  •  $areaStr",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(
                        onClick = onEditRoomClick,
                        modifier = Modifier.testTag("edit_room_button")
                    ) {
                        Icon(Icons.Rounded.Edit, contentDescription = "Edit room")
                    }
                    IconButton(
                        onClick = onDuplicateRoomClick,
                        modifier = Modifier.testTag("duplicate_room_button")
                    ) {
                        Icon(Icons.Rounded.ContentCopy, contentDescription = "Duplicate room")
                    }
                    IconButton(
                        onClick = onDeleteClick,
                        modifier = Modifier.testTag("delete_selection_button")
                    ) {
                        Icon(
                            Icons.Rounded.Delete,
                            contentDescription = "Delete room",
                            tint = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }

            selectedOpening != null -> {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DoorFront,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Spacer(Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = selectedOpening.kind.label,
                            style = MaterialTheme.typography.titleSmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "Width: ${DimensionFormatter.formatLength(selectedOpening.widthMeters, unitSystem)}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(
                        onClick = { onChangeOpeningWidth((selectedOpening.widthMeters - 0.15f).coerceAtLeast(0.6f)) },
                        modifier = Modifier.testTag("opening_narrow_button")
                    ) {
                        Icon(Icons.Rounded.Remove, contentDescription = "Decrease opening width")
                    }
                    IconButton(
                        onClick = { onChangeOpeningWidth((selectedOpening.widthMeters + 0.15f).coerceAtMost(3.2f)) },
                        modifier = Modifier.testTag("opening_widen_button")
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = "Increase opening width")
                    }
                    if (selectedOpening.kind == OpeningKind.DOOR_SINGLE || selectedOpening.kind == OpeningKind.DOOR_DOUBLE) {
                        IconButton(
                            onClick = onFlipDoorClick,
                            modifier = Modifier.testTag("flip_door_button")
                        ) {
                            Icon(Icons.Rounded.Flip, contentDescription = "Flip door swing")
                        }
                    }
                    if (selectedOpening.isDoor) {
                        IconButton(
                            onClick = onCycleDoorKind,
                            modifier = Modifier.testTag("cycle_door_kind_button")
                        ) {
                            Icon(Icons.Rounded.Edit, contentDescription = "Change door style")
                        }
                    }
                    IconButton(
                        onClick = onDeleteClick,
                        modifier = Modifier.testTag("delete_opening_button")
                    ) {
                        Icon(
                            Icons.Rounded.Delete,
                            contentDescription = "Delete opening",
                            tint = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }

            selectedDimension != null -> {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Straighten,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.secondary
                    )
                    Spacer(Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Measured Dimension",
                            style = MaterialTheme.typography.titleSmall
                        )
                        Text(
                            text = DimensionFormatter.formatLength(selectedDimension.lengthMeters, unitSystem),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(
                        onClick = onDeleteClick,
                        modifier = Modifier.testTag("delete_dimension_button")
                    ) {
                        Icon(
                            Icons.Rounded.Delete,
                            contentDescription = "Delete measurement",
                            tint = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun RoomEditorBottomSheet(
    room: RoomItem,
    unitSystem: UnitSystem,
    onDismiss: () -> Unit,
    onApply: (name: String, type: RoomType, widthMeters: Float, heightMeters: Float) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var name by remember(room.id) { mutableStateOf(room.name) }
    var selectedType by remember(room.id) { mutableStateOf(room.type) }
    var widthMeters by remember(room.id) { mutableFloatStateOf(room.width) }
    var heightMeters by remember(room.id) { mutableFloatStateOf(room.height) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text("Edit Room Properties", style = MaterialTheme.typography.titleLarge)

            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text("Room Label") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("room_name_input")
            )

            Text("Room Category", style = MaterialTheme.typography.titleSmall)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                RoomType.entries.forEach { type ->
                    FilterChip(
                        selected = selectedType == type,
                        onClick = {
                            if (name == selectedType.displayName || name.isBlank()) {
                                name = type.displayName
                            }
                            selectedType = type
                        },
                        label = { Text(type.displayName) },
                        leadingIcon = {
                            Box(
                                modifier = Modifier
                                    .size(10.dp)
                                    .clip(CircleShape)
                                    .background(type.accent)
                            )
                        }
                    )
                }
            }

            Column {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Width", style = MaterialTheme.typography.titleSmall)
                    Text(
                        DimensionFormatter.formatLength(widthMeters, unitSystem),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                Slider(
                    value = widthMeters,
                    onValueChange = { widthMeters = (it * 4f).roundToInt() / 4f },
                    valueRange = 1.0f..16.0f
                )
            }

            Column {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Length", style = MaterialTheme.typography.titleSmall)
                    Text(
                        DimensionFormatter.formatLength(heightMeters, unitSystem),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                Slider(
                    value = heightMeters,
                    onValueChange = { heightMeters = (it * 4f).roundToInt() / 4f },
                    valueRange = 1.0f..16.0f
                )
            }

            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Calculated Area", style = MaterialTheme.typography.bodyMedium)
                    Text(
                        text = DimensionFormatter.formatArea(widthMeters * heightMeters, unitSystem),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedButton(
                    onClick = onDismiss,
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Cancel")
                }
                Button(
                    onClick = {
                        onApply(name, selectedType, widthMeters, heightMeters)
                        onDismiss()
                    },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("apply_room_edit_button")
                ) {
                    Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Apply")
                }
            }
            Spacer(Modifier.height(10.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlansAndExportSheet(
    planName: String,
    savedPlans: List<SavedPlanMeta>,
    onDismiss: () -> Unit,
    onRenamePlan: (String) -> Unit,
    onSavePlan: () -> Unit,
    onLoadTemplate: (PlanTemplate) -> Unit,
    onLoadSavedPlan: (SavedPlanMeta) -> Unit,
    onDeleteSavedPlan: (SavedPlanMeta) -> Unit,
    onExportPng: () -> Unit,
    onExportJson: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var editableName by remember(planName) { mutableStateOf(planName) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Text("Project & Export", style = MaterialTheme.typography.titleLarge)
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = editableName,
                        onValueChange = {
                            editableName = it
                            onRenamePlan(it)
                        },
                        label = { Text("Plan Title") },
                        singleLine = true,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("plan_title_input")
                    )
                    FilledTonalButton(
                        onClick = onSavePlan,
                        modifier = Modifier
                            .height(54.dp)
                            .testTag("save_plan_button")
                    ) {
                        Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Save")
                    }
                }
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = {
                            onExportPng()
                            onDismiss()
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("export_png_button")
                    ) {
                        Icon(Icons.Rounded.Image, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Export PNG")
                    }
                    OutlinedButton(
                        onClick = {
                            onExportJson()
                            onDismiss()
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("export_json_button")
                    ) {
                        Icon(Icons.Rounded.Code, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Share JSON")
                    }
                }
            }

            item {
                HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                Text("Starter Templates", style = MaterialTheme.typography.titleMedium)
            }

            items(PlanTemplates.allTemplates, key = { it.id }) { tpl ->
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            onLoadTemplate(tpl)
                            onDismiss()
                        },
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)
                    )
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Architecture,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(tpl.title, style = MaterialTheme.typography.titleSmall)
                            Text(
                                tpl.subtitle,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            if (savedPlans.isNotEmpty()) {
                item {
                    HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                    Text("Saved on Device", style = MaterialTheme.typography.titleMedium)
                }
                items(savedPlans, key = { it.fileName }) { saved ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .border(
                                1.dp,
                                MaterialTheme.colorScheme.outline.copy(alpha = 0.5f),
                                RoundedCornerShape(12.dp)
                            )
                            .clickable {
                                onLoadSavedPlan(saved)
                                onDismiss()
                            }
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.FolderOpen,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.secondary
                        )
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(saved.planName, style = MaterialTheme.typography.titleSmall)
                            Text(
                                "${saved.roomCount} rooms • ${saved.updatedAtLabel}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        IconButton(onClick = { onDeleteSavedPlan(saved) }) {
                            Icon(
                                Icons.Rounded.Delete,
                                contentDescription = "Delete saved plan",
                                tint = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                }
            }

            item { Spacer(Modifier.height(16.dp)) }
        }
    }
}
