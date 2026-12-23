package com.example.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Architecture
import androidx.compose.material.icons.rounded.AspectRatio
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.Bathtub
import androidx.compose.material.icons.rounded.Bed
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Kitchen
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Savings
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Shower
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.TempleHindu
import androidx.compose.material.icons.rounded.Weekend
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.ui.window.Dialog
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.PlanTemplate
import com.example.data.PlanTemplates
import com.example.data.SavedPlanMeta
import com.example.model.BudgetUnit
import com.example.model.FacingDirection
import com.example.model.HouseRequirements
import com.example.model.HouseType
import com.example.model.UnitSystem

enum class FrontTab(val label: String, val icon: ImageVector) {
    HOME("Home", Icons.Rounded.Home),
    MY_PLANS("My Plans", Icons.Rounded.History),
    FAVORITES("Favorites", Icons.Rounded.Favorite),
    ABOUT("About", Icons.Rounded.Info)
}

private val HeaderRoyalBlue = Color(0xFF0A3987)
private val HeaderDeepNavy = Color(0xFF0D47A1)
private val AccentGold = Color(0xFFFACC15)
private val ActionGreen = Color(0xFF16A34A)
private val ActionGreenDark = Color(0xFF15803D)
private val CardBlueTint = Color(0xFFF0F6FF)
private val CardBlueBorder = Color(0xFFBFDBFE)
private val CardMintTint = Color(0xFFECFDF3)
private val CardMintBorder = Color(0xFFBBF7D0)
private val CardLavenderTint = Color(0xFFF5F3FF)
private val CardLavenderBorder = Color(0xFFDDD6FE)
private val CardPeachTint = Color(0xFFFFF7ED)
private val CardPeachBorder = Color(0xFFFED7AA)
private val CardRoseHeader = Color(0xFFFDE8EE)
private val CardRoseBorder = Color(0xFFFBCFE8)

@Composable
fun HomeRequirementsScreen(
    uiState: FloorPlanUiState,
    onUpdateRequirements: ((HouseRequirements) -> HouseRequirements) -> Unit,
    onToggleUnit: () -> Unit,
    onGeneratePlan: () -> Unit,
    onOpenCurrentEditor: () -> Unit,
    onLoadSavedPlan: (SavedPlanMeta) -> Unit,
    onToggleFavorite: (SavedPlanMeta) -> Unit,
    onDeleteSavedPlan: (SavedPlanMeta) -> Unit,
    onLoadTemplate: (PlanTemplate) -> Unit,
    modifier: Modifier = Modifier
) {
    var activeTab by remember { mutableStateOf(FrontTab.HOME) }
    var showSettingsMenu by remember { mutableStateOf(false) }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = Color(0xFFF3F6FB),
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        bottomBar = {
            NavigationBar(
                containerColor = HeaderRoyalBlue,
                contentColor = Color.White
            ) {
                FrontTab.entries.forEach { tab ->
                    val selected = activeTab == tab
                    NavigationBarItem(
                        selected = selected,
                        onClick = { activeTab = tab },
                        icon = {
                            Icon(
                                imageVector = tab.icon,
                                contentDescription = tab.label
                            )
                        },
                        label = {
                            Text(
                                text = tab.label,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                maxLines = 1
                            )
                        },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = AccentGold,
                            selectedTextColor = Color.White,
                            unselectedIconColor = Color.White.copy(alpha = 0.78f),
                            unselectedTextColor = Color.White.copy(alpha = 0.78f),
                            indicatorColor = Color.White.copy(alpha = 0.16f)
                        ),
                        modifier = Modifier.testTag("front_tab_${tab.name.lowercase()}")
                    )
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            // Top Royal Blue Header
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(HeaderRoyalBlue, HeaderDeepNavy, Color(0xFF1558B0))
                        )
                    )
                    .statusBarsPadding()
                    .padding(horizontal = 12.dp, vertical = 10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = Color.White.copy(alpha = 0.14f),
                        modifier = Modifier.size(44.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.Home,
                                contentDescription = "2D House Plan Logo",
                                tint = AccentGold,
                                modifier = Modifier.size(28.dp)
                            )
                        }
                    }

                    Column(
                        modifier = Modifier.weight(1f),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = buildAnnotatedString {
                                withStyle(SpanStyle(color = AccentGold, fontWeight = FontWeight.ExtraBold)) {
                                    append("2D ")
                                }
                                withStyle(SpanStyle(color = Color.White, fontWeight = FontWeight.Bold)) {
                                    append("House Plan")
                                }
                            },
                            fontSize = 24.sp,
                            lineHeight = 28.sp
                        )
                        Text(
                            text = "Design Your Dream Home...",
                            color = Color.White.copy(alpha = 0.92f),
                            fontSize = 13.sp,
                            fontStyle = FontStyle.Italic
                        )
                    }

                    IconButton(
                        onClick = { showSettingsMenu = true },
                        modifier = Modifier.testTag("home_settings_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Settings,
                            contentDescription = "Settings",
                            tint = Color.White
                        )
                    }
                }
            }

            if (showSettingsMenu) {
                HomeSettingsDialog(
                    req = uiState.requirements,
                    unitSystem = uiState.unitSystem,
                    onUpdateRequirements = onUpdateRequirements,
                    onToggleUnit = onToggleUnit,
                    onOpenEditor = {
                        showSettingsMenu = false
                        onOpenCurrentEditor()
                    },
                    onDismiss = { showSettingsMenu = false }
                )
            }

            when (activeTab) {
                FrontTab.HOME -> HomeRequirementsBody(
                    uiState = uiState,
                    onUpdateRequirements = onUpdateRequirements,
                    onGeneratePlan = onGeneratePlan
                )

                FrontTab.MY_PLANS -> SavedPlansListTab(
                    title = "My Plans & Templates",
                    savedPlans = uiState.savedPlans,
                    templates = PlanTemplates.allTemplates,
                    emptyText = "No saved plans yet. Generate or save a plan to see it here.",
                    onOpenCurrentEditor = onOpenCurrentEditor,
                    onLoadSavedPlan = onLoadSavedPlan,
                    onToggleFavorite = onToggleFavorite,
                    onDeleteSavedPlan = onDeleteSavedPlan,
                    onLoadTemplate = onLoadTemplate
                )

                FrontTab.FAVORITES -> SavedPlansListTab(
                    title = "Favorite House Plans",
                    savedPlans = uiState.savedPlans.filter { it.isFavorite },
                    templates = emptyList(),
                    emptyText = "Tap the heart icon on any saved plan in My Plans to add it to Favorites.",
                    onOpenCurrentEditor = onOpenCurrentEditor,
                    onLoadSavedPlan = onLoadSavedPlan,
                    onToggleFavorite = onToggleFavorite,
                    onDeleteSavedPlan = onDeleteSavedPlan,
                    onLoadTemplate = onLoadTemplate
                )

                FrontTab.ABOUT -> AboutTabBody(onOpenEditor = onOpenCurrentEditor)
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun HomeRequirementsBody(
    uiState: FloorPlanUiState,
    onUpdateRequirements: ((HouseRequirements) -> HouseRequirements) -> Unit,
    onGeneratePlan: () -> Unit
) {
    val req = uiState.requirements
    val unitLabel = if (uiState.unitSystem == UnitSystem.FEET) "Feet" else "Meters"
    var houseTypeExpanded by remember { mutableStateOf(false) }
    var budgetUnitExpanded by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(bottom = 18.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Hero Banner Image + "Tell us your requirements..." callout
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(158.dp)
        ) {
            Image(
                painter = painterResource(id = R.drawable.img_hero_house_1798021596235),
                contentDescription = "Modern two-story house exterior",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(
                                Color.Transparent,
                                Color.White.copy(alpha = 0.25f),
                                Color.White.copy(alpha = 0.72f)
                            )
                        )
                    )
            )
            Column(
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .padding(end = 16.dp, top = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "Tell us your\nrequirements...",
                    color = HeaderRoyalBlue,
                    fontSize = 18.sp,
                    lineHeight = 22.sp,
                    fontWeight = FontWeight.Bold,
                    fontStyle = FontStyle.Italic,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(4.dp))
                Box(
                    modifier = Modifier
                        .width(105.dp)
                        .height(3.dp)
                        .clip(CircleShape)
                        .background(AccentGold)
                )
            }
        }

        // Main Form Sheet
        Column(
            modifier = Modifier
                .widthIn(max = 640.dp)
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Row 1: Plot Size & House Type
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = CardBlueTint,
                border = BorderStroke(1.dp, CardBlueBorder),
                shadowElevation = 2.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // Left: Plot Size
                    Column(
                        modifier = Modifier.weight(1.18f),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AspectRatio,
                                contentDescription = null,
                                tint = HeaderRoyalBlue,
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = "Plot Size ($unitLabel)",
                                fontWeight = FontWeight.Bold,
                                color = HeaderRoyalBlue,
                                fontSize = 13.5.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            LabeledNumberBox(
                                label = "Width",
                                value = req.plotWidthText,
                                onValueChange = { txt ->
                                    onUpdateRequirements { it.copy(plotWidthText = txt) }
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("home_plot_width_input")
                            )
                            Text(
                                text = "×",
                                fontWeight = FontWeight.Bold,
                                color = HeaderRoyalBlue,
                                modifier = Modifier.padding(top = 14.dp)
                            )
                            LabeledNumberBox(
                                label = "Length",
                                value = req.plotLengthText,
                                onValueChange = { txt ->
                                    onUpdateRequirements { it.copy(plotLengthText = txt) }
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("home_plot_length_input")
                            )
                        }
                    }

                    Box(
                        modifier = Modifier
                            .width(1.dp)
                            .height(58.dp)
                            .background(CardBlueBorder)
                    )

                    // Right: House Type
                    Column(
                        modifier = Modifier.weight(0.92f),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Home,
                                contentDescription = null,
                                tint = HeaderRoyalBlue,
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = "House Type",
                                fontWeight = FontWeight.Bold,
                                color = HeaderRoyalBlue,
                                fontSize = 13.5.sp,
                                maxLines = 1
                            )
                        }

                        Box {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = Color.White,
                                border = BorderStroke(1.dp, CardBlueBorder),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .minimumInteractiveComponentSize()
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable { houseTypeExpanded = true }
                                    .testTag("house_type_dropdown")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = req.houseType.label,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFF0F172A),
                                        fontSize = 14.sp
                                    )
                                    Icon(
                                        imageVector = Icons.Rounded.KeyboardArrowDown,
                                        contentDescription = "Select house type",
                                        tint = HeaderRoyalBlue
                                    )
                                }
                            }
                            DropdownMenu(
                                expanded = houseTypeExpanded,
                                onDismissRequest = { houseTypeExpanded = false }
                            ) {
                                HouseType.entries.forEach { type ->
                                    DropdownMenuItem(
                                        text = { Text(type.label) },
                                        onClick = {
                                            onUpdateRequirements {
                                                it.copy(
                                                    houseType = type,
                                                    bedrooms = type.defaultBedrooms,
                                                    bedroomsWithAttachedBath = type.defaultAttached
                                                )
                                            }
                                            houseTypeExpanded = false
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Row 2: Facing Direction
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = CardMintTint,
                border = BorderStroke(1.dp, CardMintBorder),
                shadowElevation = 2.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Explore,
                            contentDescription = null,
                            tint = HeaderRoyalBlue,
                            modifier = Modifier.size(19.dp)
                        )
                        Text(
                            text = "Facing Direction",
                            fontWeight = FontWeight.Bold,
                            color = HeaderRoyalBlue,
                            fontSize = 13.5.sp
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        FacingDirection.entries.forEach { dir ->
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable {
                                        onUpdateRequirements { it.copy(facingDirection = dir) }
                                    }
                                    .padding(end = 6.dp)
                                    .testTag("facing_${dir.name.lowercase()}")
                            ) {
                                RadioButton(
                                    selected = req.facingDirection == dir,
                                    onClick = {
                                        onUpdateRequirements { it.copy(facingDirection = dir) }
                                    },
                                    colors = RadioButtonDefaults.colors(
                                        selectedColor = HeaderRoyalBlue,
                                        unselectedColor = Color(0xFF334155)
                                    )
                                )
                                Text(
                                    text = dir.label,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = Color(0xFF0F172A)
                                )
                            }
                        }
                    }
                }
            }

            // Row 2.5: Vastu Shastra Switch
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = if (req.vastuEnabled) Color(0xFFFFFBEB) else Color.White,
                border = BorderStroke(
                    1.dp,
                    if (req.vastuEnabled) Color(0xFFFCD34D) else Color(0xFFCBD5E1)
                ),
                shadowElevation = 2.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable {
                        onUpdateRequirements { it.copy(vastuEnabled = !it.vastuEnabled) }
                    }
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (req.vastuEnabled) Color(0xFFFEF3C7) else Color(0xFFF1F5F9),
                        modifier = Modifier.size(38.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.TempleHindu,
                                contentDescription = null,
                                tint = if (req.vastuEnabled) Color(0xFFB45309) else Color(0xFF64748B),
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Vastu Shastra House Plan",
                            fontWeight = FontWeight.Bold,
                            color = if (req.vastuEnabled) Color(0xFF78350F) else Color(0xFF1E293B),
                            fontSize = 14.sp
                        )
                        Text(
                            text = if (req.vastuEnabled) {
                                "Pooja: NE • Kitchen: SE • Master: SW • Hall: ${req.facingDirection.label}"
                            } else {
                                "Off — Standard layout with Hall facing ${req.facingDirection.label}"
                            },
                            fontSize = 11.5.sp,
                            color = if (req.vastuEnabled) Color(0xFF92400E) else Color(0xFF64748B),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Switch(
                        checked = req.vastuEnabled,
                        onCheckedChange = { enabled ->
                            onUpdateRequirements { it.copy(vastuEnabled = enabled) }
                        },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Color.White,
                            checkedTrackColor = ActionGreen,
                            uncheckedThumbColor = Color.White,
                            uncheckedTrackColor = Color(0xFF94A3B8)
                        ),
                        modifier = Modifier.testTag("vastu_switch")
                    )
                }
            }

            // Row 3: Number of Floors + Bedrooms
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                StepperCard(
                    title = "Number of Floors",
                    icon = Icons.Rounded.Layers,
                    value = req.floors,
                    min = 1,
                    max = 5,
                    onValueChange = { v -> onUpdateRequirements { it.copy(floors = v) } },
                    containerColor = CardBlueTint,
                    borderColor = CardBlueBorder,
                    testTagPrefix = "floors",
                    modifier = Modifier.weight(1f)
                )
                StepperCard(
                    title = "Bedrooms",
                    icon = Icons.Rounded.Bed,
                    value = req.bedrooms,
                    min = 0,
                    max = 8,
                    onValueChange = { v ->
                        onUpdateRequirements {
                            it.copy(
                                bedrooms = v,
                                bedroomsWithAttachedBath = it.bedroomsWithAttachedBath.coerceAtMost(v)
                            )
                        }
                    },
                    containerColor = CardBlueTint,
                    borderColor = CardBlueBorder,
                    testTagPrefix = "bedrooms",
                    modifier = Modifier.weight(1f)
                )
            }

            // Row 4: Bedrooms with Attached Bathroom
            StepperCard(
                title = "Bedrooms with Attached Bathroom",
                icon = Icons.Rounded.Bathtub,
                value = req.bedroomsWithAttachedBath,
                min = 0,
                max = req.bedrooms.coerceAtLeast(0),
                onValueChange = { v ->
                    onUpdateRequirements { it.copy(bedroomsWithAttachedBath = v) }
                },
                containerColor = CardBlueTint,
                borderColor = CardBlueBorder,
                testTagPrefix = "attached_bath",
                modifier = Modifier.fillMaxWidth()
            )

            // Row 6: Pooja Room + Budget (Approx.)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                StepperCard(
                    title = "Pooja Room",
                    icon = Icons.Rounded.TempleHindu,
                    value = req.poojaRooms,
                    min = 0,
                    max = 2,
                    onValueChange = { v -> onUpdateRequirements { it.copy(poojaRooms = v) } },
                    containerColor = CardLavenderTint,
                    borderColor = CardLavenderBorder,
                    testTagPrefix = "pooja",
                    modifier = Modifier.weight(0.95f)
                )

                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = CardPeachTint,
                    border = BorderStroke(1.dp, CardPeachBorder),
                    shadowElevation = 2.dp,
                    modifier = Modifier.weight(1.15f)
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Savings,
                                contentDescription = null,
                                tint = Color(0xFFB45309),
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "Budget (Approx.)",
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF78350F),
                                fontSize = 13.sp,
                                maxLines = 1
                            )
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = Color.White,
                                border = BorderStroke(1.dp, CardPeachBorder),
                                modifier = Modifier.weight(0.9f)
                            ) {
                                BasicTextField(
                                    value = req.budgetAmount,
                                    onValueChange = { txt ->
                                        onUpdateRequirements { it.copy(budgetAmount = txt) }
                                    },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    textStyle = TextStyle(
                                        color = Color(0xFF0F172A),
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.Bold,
                                        textAlign = TextAlign.Center
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 8.dp, vertical = 12.dp)
                                        .testTag("budget_amount_input")
                                )
                            }

                            Box(modifier = Modifier.weight(1.1f)) {
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = Color.White,
                                    border = BorderStroke(1.dp, CardPeachBorder),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .minimumInteractiveComponentSize()
                                        .clip(RoundedCornerShape(8.dp))
                                        .clickable { budgetUnitExpanded = true }
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 11.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = req.budgetUnit.label,
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = Color(0xFF0F172A),
                                            maxLines = 1
                                        )
                                        Icon(
                                            Icons.Rounded.KeyboardArrowDown,
                                            contentDescription = "Budget unit",
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                                DropdownMenu(
                                    expanded = budgetUnitExpanded,
                                    onDismissRequest = { budgetUnitExpanded = false }
                                ) {
                                    BudgetUnit.entries.forEach { unit ->
                                        DropdownMenuItem(
                                            text = { Text(unit.label) },
                                            onClick = {
                                                onUpdateRequirements { it.copy(budgetUnit = unit) }
                                                budgetUnitExpanded = false
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Row 7: Additional Requirements (Optional)
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = Color.White,
                border = BorderStroke(1.dp, CardRoseBorder),
                shadowElevation = 2.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(CardRoseHeader)
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Star,
                            contentDescription = null,
                            tint = Color(0xFFF59E0B),
                            modifier = Modifier.size(19.dp)
                        )
                        Text(
                            text = "Additional Requirements (Optional)",
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF1E293B),
                            fontSize = 13.5.sp
                        )
                    }

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 6.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            maxItemsInEachRow = 2,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            RequirementCheckItem(
                                label = "Car Parking",
                                checked = req.carParking,
                                onCheckedChange = { c -> onUpdateRequirements { it.copy(carParking = c) } },
                                modifier = Modifier.weight(1f)
                            )
                            RequirementCheckItem(
                                label = "Dining Area",
                                checked = req.diningArea,
                                onCheckedChange = { c -> onUpdateRequirements { it.copy(diningArea = c) } },
                                modifier = Modifier.weight(1f)
                            )
                            RequirementCheckItem(
                                label = "Garden",
                                checked = req.garden,
                                onCheckedChange = { c -> onUpdateRequirements { it.copy(garden = c) } },
                                modifier = Modifier.weight(1f)
                            )
                            RequirementCheckItem(
                                label = "Balcony",
                                checked = req.balcony,
                                onCheckedChange = { c -> onUpdateRequirements { it.copy(balcony = c) } },
                                modifier = Modifier.weight(1f)
                            )
                            RequirementCheckItem(
                                label = "Store Room",
                                checked = req.storeRoom,
                                onCheckedChange = { c -> onUpdateRequirements { it.copy(storeRoom = c) } },
                                modifier = Modifier.weight(1f)
                            )
                            RequirementCheckItem(
                                label = "Open Kitchen",
                                checked = req.openKitchen,
                                onCheckedChange = { c -> onUpdateRequirements { it.copy(openKitchen = c) } },
                                modifier = Modifier.weight(1f)
                            )
                            RequirementCheckItem(
                                label = "Two Side Road",
                                checked = req.twoSideRoad,
                                onCheckedChange = { c -> onUpdateRequirements { it.copy(twoSideRoad = c) } },
                                modifier = Modifier.weight(1f)
                            )
                            RequirementCheckItem(
                                label = "Large Hall",
                                checked = req.largeHall,
                                onCheckedChange = { c -> onUpdateRequirements { it.copy(largeHall = c) } },
                                modifier = Modifier.weight(1f)
                            )
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(end = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RequirementCheckItem(
                                label = "Others",
                                checked = req.othersChecked,
                                onCheckedChange = { c -> onUpdateRequirements { it.copy(othersChecked = c) } }
                            )
                            Spacer(Modifier.width(6.dp))
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = Color(0xFFF8FAFC),
                                border = BorderStroke(1.dp, Color(0xFFCBD5E1)),
                                modifier = Modifier.weight(1f)
                            ) {
                                BasicTextField(
                                    value = req.othersText,
                                    onValueChange = { txt ->
                                        onUpdateRequirements {
                                            it.copy(othersText = txt, othersChecked = txt.isNotBlank() || it.othersChecked)
                                        }
                                    },
                                    singleLine = true,
                                    textStyle = TextStyle(color = Color(0xFF0F172A), fontSize = 13.sp),
                                    decorationBox = { innerTextField ->
                                        Box(modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)) {
                                            if (req.othersText.isEmpty()) {
                                                Text(
                                                    text = "Enter here...",
                                                    color = Color(0xFF94A3B8),
                                                    fontSize = 13.sp
                                                )
                                            }
                                            innerTextField()
                                        }
                                    },
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(4.dp))

            // Primary CTA: Generate 2D Plan ->
            Button(
                onClick = onGeneratePlan,
                shape = RoundedCornerShape(28.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = ActionGreen,
                    contentColor = Color.White
                ),
                elevation = ButtonDefaults.buttonElevation(defaultElevation = 4.dp),
                contentPadding = PaddingValues(horizontal = 24.dp, vertical = 14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .height(54.dp)
                    .testTag("generate_plan_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.AutoFixHigh,
                    contentDescription = null,
                    tint = AccentGold,
                    modifier = Modifier.size(22.dp)
                )
                Spacer(Modifier.width(10.dp))
                Text(
                    text = "Generate 2D Plan",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.width(8.dp))
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                    contentDescription = null,
                    modifier = Modifier.size(22.dp)
                )
            }
        }
    }
}

@Composable
private fun LabeledNumberBox(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = label,
            fontSize = 11.5.sp,
            fontWeight = FontWeight.SemiBold,
            color = HeaderRoyalBlue
        )
        Spacer(Modifier.height(2.dp))
        Surface(
            shape = RoundedCornerShape(8.dp),
            color = Color.White,
            border = BorderStroke(1.dp, CardBlueBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            BasicTextField(
                value = value,
                onValueChange = onValueChange,
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                textStyle = TextStyle(
                    color = Color(0xFF0F172A),
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp, vertical = 10.dp)
            )
        }
    }
}

@Composable
private fun StepperCard(
    title: String,
    icon: ImageVector,
    value: Int,
    min: Int,
    max: Int,
    onValueChange: (Int) -> Unit,
    containerColor: Color,
    borderColor: Color,
    testTagPrefix: String,
    modifier: Modifier = Modifier,
    compact: Boolean = false
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = containerColor,
        border = BorderStroke(1.dp, borderColor),
        shadowElevation = 2.dp,
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = if (compact) 8.dp else 10.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = HeaderRoyalBlue,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = title,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF0F172A),
                    fontSize = if (compact) 12.5.sp else 13.sp,
                    maxLines = 2,
                    lineHeight = 16.sp,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Surface(
                    shape = CircleShape,
                    color = if (value > min) HeaderRoyalBlue else HeaderRoyalBlue.copy(alpha = 0.35f),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .size(if (compact) 30.dp else 34.dp)
                        .clip(CircleShape)
                        .clickable(enabled = value > min) { onValueChange((value - 1).coerceAtLeast(min)) }
                        .testTag("${testTagPrefix}_minus")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.Remove,
                            contentDescription = "Decrease $title",
                            tint = Color.White,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = Color.White,
                    border = BorderStroke(1.dp, borderColor),
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 4.dp)
                ) {
                    Text(
                        text = value.toString(),
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        color = Color(0xFF0F172A),
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(vertical = 6.dp)
                    )
                }

                Surface(
                    shape = CircleShape,
                    color = if (value < max) HeaderRoyalBlue else HeaderRoyalBlue.copy(alpha = 0.35f),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .size(if (compact) 30.dp else 34.dp)
                        .clip(CircleShape)
                        .clickable(enabled = value < max) { onValueChange((value + 1).coerceAtMost(max)) }
                        .testTag("${testTagPrefix}_plus")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = "Increase $title",
                            tint = Color.White,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun RequirementCheckItem(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(8.dp))
            .clickable { onCheckedChange(!checked) }
            .padding(end = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Checkbox(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = CheckboxDefaults.colors(
                checkedColor = HeaderRoyalBlue,
                uncheckedColor = Color(0xFF64748B)
            )
        )
        Text(
            text = label,
            fontSize = 12.5.sp,
            color = Color(0xFF1E293B),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun SavedPlansListTab(
    title: String,
    savedPlans: List<SavedPlanMeta>,
    templates: List<PlanTemplate>,
    emptyText: String,
    onOpenCurrentEditor: () -> Unit,
    onLoadSavedPlan: (SavedPlanMeta) -> Unit,
    onToggleFavorite: (SavedPlanMeta) -> Unit,
    onDeleteSavedPlan: (SavedPlanMeta) -> Unit,
    onLoadTemplate: (PlanTemplate) -> Unit
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge,
                    color = Color(0xFF0F172A)
                )
                Button(
                    onClick = onOpenCurrentEditor,
                    colors = ButtonDefaults.buttonColors(containerColor = ActionGreenDark)
                ) {
                    Text("Open Editor")
                }
            }
        }

        if (savedPlans.isEmpty()) {
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Architecture,
                            contentDescription = null,
                            tint = HeaderRoyalBlue,
                            modifier = Modifier.size(36.dp)
                        )
                        Text(
                            text = emptyText,
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color(0xFF475569),
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        } else {
            items(savedPlans, key = { it.fileName }) { plan ->
                Card(
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onLoadSavedPlan(plan) }
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = plan.planName,
                                style = MaterialTheme.typography.titleMedium,
                                color = Color(0xFF0F172A)
                            )
                            Text(
                                text = "${plan.roomCount} rooms • ${plan.updatedAtLabel}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color(0xFF64748B)
                            )
                        }
                        IconButton(onClick = { onToggleFavorite(plan) }) {
                            Icon(
                                imageVector = if (plan.isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                                contentDescription = "Toggle favorite",
                                tint = if (plan.isFavorite) Color(0xFFE11D48) else Color(0xFF64748B)
                            )
                        }
                        IconButton(onClick = { onDeleteSavedPlan(plan) }) {
                            Icon(
                                imageVector = Icons.Rounded.Delete,
                                contentDescription = "Delete plan",
                                tint = Color(0xFFDC2626)
                            )
                        }
                    }
                }
            }
        }

        if (templates.isNotEmpty()) {
            item {
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "Ready Templates",
                    style = MaterialTheme.typography.titleMedium,
                    color = HeaderRoyalBlue
                )
            }
            items(templates, key = { it.id }) { tpl ->
                Card(
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onLoadTemplate(tpl) }
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = null,
                            tint = ActionGreen
                        )
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = tpl.title,
                                style = MaterialTheme.typography.titleSmall,
                                color = Color(0xFF0F172A)
                            )
                            Text(
                                text = tpl.subtitle,
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color(0xFF64748B)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AboutTabBody(onOpenEditor: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Card(
            colors = CardDefaults.cardColors(containerColor = Color.White),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "PlanCraft — 2D House Plan",
                    style = MaterialTheme.typography.titleLarge,
                    color = HeaderRoyalBlue
                )
                Text(
                    text = "Enter your plot dimensions, rooms, attached bathrooms, pooja room, and extras on the Home page, then tap Generate 2D Plan to open the interactive architectural editor.",
                    style = MaterialTheme.typography.bodyLarge,
                    color = Color(0xFF334155)
                )
                Text(
                    text = "Inside the 2D Editor you can drag & resize rooms, snap doors and windows onto walls, measure distances with the tape tool, undo/redo edits, and export your blueprint as PNG or JSON.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color(0xFF64748B)
                )
                Spacer(Modifier.height(6.dp))
                Button(
                    onClick = onOpenEditor,
                    colors = ButtonDefaults.buttonColors(containerColor = ActionGreenDark)
                ) {
                    Text("Open 2D Plan Editor")
                }
            }
        }
    }
}

@Composable
private fun HomeSettingsDialog(
    req: HouseRequirements,
    unitSystem: UnitSystem,
    onUpdateRequirements: ((HouseRequirements) -> HouseRequirements) -> Unit,
    onToggleUnit: () -> Unit,
    onOpenEditor: () -> Unit,
    onDismiss: () -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = Color.White,
            tonalElevation = 8.dp,
            shadowElevation = 10.dp,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("home_settings_dialog")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Settings,
                            contentDescription = null,
                            tint = HeaderRoyalBlue
                        )
                        Text(
                            text = "Settings",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = HeaderRoyalBlue
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = CardBlueTint,
                        border = BorderStroke(1.dp, CardBlueBorder),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(10.dp))
                            .clickable(onClick = onToggleUnit)
                            .testTag("settings_unit_toggle")
                    ) {
                        Text(
                            text = if (unitSystem == UnitSystem.FEET) "Unit: Feet" else "Unit: Meters",
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = HeaderRoyalBlue,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                        )
                    }
                }

                HorizontalDivider(color = Color(0xFFE2E8F0))

                Text(
                    text = "Core Rooms (Default: 1)",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF1E293B)
                )

                StepperCard(
                    title = "Hall",
                    icon = Icons.Rounded.Weekend,
                    value = req.halls,
                    min = 0,
                    max = 4,
                    onValueChange = { v -> onUpdateRequirements { it.copy(halls = v) } },
                    containerColor = CardBlueTint,
                    borderColor = CardBlueBorder,
                    testTagPrefix = "settings_hall",
                    modifier = Modifier.fillMaxWidth()
                )

                StepperCard(
                    title = "Kitchen",
                    icon = Icons.Rounded.Kitchen,
                    value = req.kitchens,
                    min = 0,
                    max = 4,
                    onValueChange = { v -> onUpdateRequirements { it.copy(kitchens = v) } },
                    containerColor = CardBlueTint,
                    borderColor = CardBlueBorder,
                    testTagPrefix = "settings_kitchen",
                    modifier = Modifier.fillMaxWidth()
                )

                StepperCard(
                    title = "Common Bathroom",
                    icon = Icons.Rounded.Shower,
                    value = req.bathrooms,
                    min = 0,
                    max = 6,
                    onValueChange = { v -> onUpdateRequirements { it.copy(bathrooms = v) } },
                    containerColor = CardBlueTint,
                    borderColor = CardBlueBorder,
                    testTagPrefix = "settings_common_bathroom",
                    modifier = Modifier.fillMaxWidth()
                )

                HorizontalDivider(color = Color(0xFFE2E8F0))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onOpenEditor,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Open Editor", maxLines = 1)
                    }
                    Button(
                        onClick = onDismiss,
                        colors = ButtonDefaults.buttonColors(containerColor = HeaderRoyalBlue),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("settings_done_button")
                    ) {
                        Text("Done")
                    }
                }
            }
        }
    }
}
