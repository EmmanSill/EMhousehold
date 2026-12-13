package com.example.familyos.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Checkroom
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.familyos.domain.AiOutfitStylistEngine
import com.example.familyos.model.FamilyMember
import com.example.familyos.model.OutfitCanvasMode
import com.example.familyos.model.OutfitPlan
import com.example.familyos.model.WardrobeCategory
import com.example.familyos.model.WardrobeItem
import com.example.familyos.ui.components.DonutCategoryChart
import com.example.familyos.ui.components.DonutChartSlice
import com.example.familyos.ui.components.GlassCard
import com.example.familyos.ui.components.MemberAvatarDot
import com.example.familyos.ui.components.SemanticStatusPill
import com.example.familyos.ui.components.StatusPillTone
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.temporal.TemporalAdjusters
import java.util.Locale
import java.util.UUID

@Composable
fun OutfitPlannerScreen(
  outfitPlans: List<OutfitPlan>,
  wardrobeItems: List<WardrobeItem>,
  members: List<FamilyMember>,
  onSaveOutfitPlan: (OutfitPlan) -> Unit,
  onMarkOutfitWorn: (OutfitPlan) -> Unit,
  onDeleteOutfitPlan: (String) -> Unit,
  onOpenWardrobe: () -> Unit,
  onOpenCanvasStudio: () -> Unit = onOpenWardrobe,
  onBack: () -> Unit,
  onQuickPrint: (() -> Unit)? = null
) {
  BackHandler(onBack = onBack)

  var weekOffset by remember { mutableIntStateOf(0) }
  var selectedDayFilter by remember { mutableIntStateOf(-1) } // -1 = All Week, 0..6 = Mon..Sun
  var showAddOutfitDialog by remember { mutableStateOf(false) }

  val weekStart = remember(weekOffset) {
    LocalDate.now()
      .with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
      .plusWeeks(weekOffset.toLong())
  }
  val weekEnd = remember(weekStart) { weekStart.plusDays(6) }
  val rangeFmt = remember { DateTimeFormatter.ofPattern("MMM d", Locale.US) }
  val isoFmt = remember { DateTimeFormatter.ISO_LOCAL_DATE }
  val dayLabels = remember { listOf("All Days", "Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun") }

  val itemsById = remember(wardrobeItems) { wardrobeItems.associateBy { it.id } }

  val filteredPlans = remember(outfitPlans, weekStart, selectedDayFilter) {
    val weekDates = (0..6).map { weekStart.plusDays(it.toLong()).format(isoFmt) }
    val targetDates = if (selectedDayFilter == -1) weekDates.toSet() else setOf(weekDates[selectedDayFilter])
    val inWindow = outfitPlans.filter { it.dateString in targetDates }
    if (inWindow.isNotEmpty() || selectedDayFilter != -1) {
      inWindow.sortedBy { it.dateString }
    } else {
      outfitPlans.sortedByDescending { it.dateString }
    }
  }

  val recentOutfits = remember(outfitPlans) {
    outfitPlans.sortedByDescending { it.dateString }.take(6)
  }

  val cleanRecommendations = remember(wardrobeItems) {
    val clean = wardrobeItems.filter { it.isWearableNow }
    val tops = clean.filter { it.category == WardrobeCategory.TOPS || it.category == WardrobeCategory.OUTERWEAR }
    val bottoms = clean.filter { it.category == WardrobeCategory.BOTTOMS }
    val shoes = clean.filter { it.category == WardrobeCategory.SHOES }
    val pairs = mutableListOf<Triple<String, String, List<WardrobeItem>>>()
    if (tops.isNotEmpty() && bottoms.isNotEmpty()) {
      pairs.add(Triple("Sunny Park Day", "Smart Casual", listOfNotNull(tops.firstOrNull(), bottoms.firstOrNull(), shoes.firstOrNull())))
    }
    if (tops.size > 1 && bottoms.isNotEmpty()) {
      pairs.add(Triple("Work & Errands", "Crisp Classic", listOfNotNull(tops.getOrNull(1), bottoms.lastOrNull(), shoes.lastOrNull())))
    }
    if (pairs.isEmpty() && clean.isNotEmpty()) {
      pairs.add(Triple("Fresh Ready Look", "Everyday", clean.take(3)))
    }
    pairs
  }

  val wardrobeSlices = remember(wardrobeItems) {
    val clothing = wardrobeItems.count {
      it.category in setOf(WardrobeCategory.TOPS, WardrobeCategory.BOTTOMS, WardrobeCategory.DRESSES_SUITS, WardrobeCategory.ACTIVEWEAR, WardrobeCategory.LOUNGEWEAR)
    }
    val shoes = wardrobeItems.count { it.category == WardrobeCategory.SHOES }
    val accessories = wardrobeItems.count {
      it.category in setOf(WardrobeCategory.ACCESSORIES, WardrobeCategory.CAPS, WardrobeCategory.SCARFS)
    }
    val outerwear = wardrobeItems.count { it.category == WardrobeCategory.OUTERWEAR }
    listOf(
      DonutChartSlice("Clothing", clothing.toFloat(), Color(0xFF4A66F5)),
      DonutChartSlice("Shoes", shoes.toFloat(), Color(0xFF10B981)),
      DonutChartSlice("Accessories", accessories.toFloat(), Color(0xFFF59E0B)),
      DonutChartSlice("Outerwear", outerwear.toFloat(), Color(0xFF8B5CF6))
    )
  }

  val recentlyWornItems = remember(wardrobeItems) {
    wardrobeItems.sortedByDescending { it.totalWearCount }.take(4)
  }

  LazyColumn(
    modifier = Modifier
      .fillMaxSize()
      .testTag("outfit_planner_screen"),
    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
    verticalArrangement = Arrangement.spacedBy(14.dp)
  ) {
    // Header
    item {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
      ) {
        IconButton(
          onClick = onBack,
          modifier = Modifier.minimumInteractiveComponentSize().testTag("outfit_planner_back_btn")
        ) {
          Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
        }
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = "Outfit Planner",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold
          )
          Text(
            text = "Plan weekly outfits and coordinate family wardrobes",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
          )
        }
        if (onQuickPrint != null) {
          IconButton(
            onClick = onQuickPrint,
            modifier = Modifier
              .minimumInteractiveComponentSize()
              .testTag("outfit_planner_print_button")
          ) {
            Icon(
              imageVector = Icons.Filled.Print,
              contentDescription = "Print weekly outfits and capsule list",
              tint = MaterialTheme.colorScheme.primary
            )
          }
        }
      }
      Spacer(modifier = Modifier.height(10.dp))
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
      ) {
        FilledTonalButton(
          onClick = onOpenWardrobe,
          modifier = Modifier.weight(1f).testTag("outfit_open_wardrobe_btn"),
          contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp)
        ) {
          Icon(Icons.Filled.Checkroom, contentDescription = null, modifier = Modifier.size(16.dp))
          Spacer(modifier = Modifier.width(4.dp))
          Text("Closet", maxLines = 1)
        }
        FilledTonalButton(
          onClick = onOpenCanvasStudio,
          modifier = Modifier.weight(1f).testTag("outfit_open_canvas_studio_btn"),
          contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp)
        ) {
          Text("Canvas Studio", maxLines = 1)
        }
        Button(
          onClick = { showAddOutfitDialog = true },
          modifier = Modifier.weight(1f).testTag("outfit_add_btn"),
          contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp)
        ) {
          Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
          Spacer(modifier = Modifier.width(4.dp))
          Text("Add", maxLines = 1)
        }
      }
    }

    // Week Selector Bar
    item {
      GlassCard(
        modifier = Modifier.fillMaxWidth(),
        cornerRadius = 16.dp,
        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp)
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween
        ) {
          IconButton(onClick = { weekOffset-- }, modifier = Modifier.minimumInteractiveComponentSize()) {
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = "Previous week")
          }
          Text(
            text = "${weekStart.format(rangeFmt)} – ${weekEnd.format(rangeFmt)}, ${weekEnd.year}",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold
          )
          IconButton(onClick = { weekOffset++ }, modifier = Modifier.minimumInteractiveComponentSize()) {
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "Next week")
          }
        }
      }
    }

    // Day Tabs
    item {
      LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        items(dayLabels.indices.toList()) { idx ->
          val filterVal = idx - 1
          FilterChip(
            selected = selectedDayFilter == filterVal,
            onClick = { selectedDayFilter = filterVal },
            label = { Text(dayLabels[idx]) }
          )
        }
      }
    }

    // Daily Outfit Cards (Horizontal swipeable cards matching mockup columns)
    item {
      if (filteredPlans.isEmpty()) {
        GlassCard(modifier = Modifier.fillMaxWidth()) {
          Column(
            modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
          ) {
            Icon(
              Icons.Filled.Checkroom,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.primary,
              modifier = Modifier.size(36.dp)
            )
            Text(
              text = "No outfits planned for this selection yet",
              style = MaterialTheme.typography.titleSmall,
              fontWeight = FontWeight.SemiBold
            )
            Button(onClick = { showAddOutfitDialog = true }) {
              Text("+ Plan an Outfit")
            }
          }
        }
      } else {
        LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
          items(filteredPlans, key = { it.id }) { plan ->
            val planItems = plan.itemIds.mapNotNull { itemsById[it] }
            val matchedMember = members.firstOrNull { it.id == plan.memberId || it.name == plan.memberName }
            val memberColor = matchedMember?.avatarColorHex ?: "#4A66F5"
            val dayName = runCatching {
              LocalDate.parse(plan.dateString).format(DateTimeFormatter.ofPattern("EEEE", Locale.US))
            }.getOrDefault(plan.dateString)

            GlassCard(
              modifier = Modifier.width(260.dp),
              cornerRadius = 20.dp,
              contentPadding = PaddingValues(14.dp)
            ) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
              ) {
                Text(dayName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                SemanticStatusPill(
                  text = plan.weatherTag.ifBlank { "Mild" },
                  tone = StatusPillTone.WARNING,
                  leadingIcon = Icons.Filled.WbSunny
                )
              }
              Spacer(modifier = Modifier.height(6.dp))
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
              ) {
                MemberAvatarDot(
                  name = plan.memberName,
                  colorHex = memberColor,
                  size = 24.dp,
                  photoUri = matchedMember?.avatarPhotoUri
                )
                Text(
                  text = plan.memberName,
                  style = MaterialTheme.typography.labelLarge,
                  fontWeight = FontWeight.SemiBold,
                  modifier = Modifier.weight(1f)
                )
                IconButton(onClick = { onDeleteOutfitPlan(plan.id) }) {
                  Icon(
                    Icons.Filled.DeleteOutline,
                    contentDescription = "Delete outfit",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp)
                  )
                }
              }
              Spacer(modifier = Modifier.height(10.dp))

              // Garment Collage Preview
              Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                modifier = Modifier.fillMaxWidth().height(110.dp)
              ) {
                if (planItems.isEmpty()) {
                  Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                    Text(
                      text = plan.title,
                      style = MaterialTheme.typography.bodyMedium,
                      fontWeight = FontWeight.SemiBold,
                      color = MaterialTheme.colorScheme.primary
                    )
                  }
                } else {
                  Row(
                    modifier = Modifier.fillMaxSize().padding(8.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                  ) {
                    planItems.take(3).forEach { garment ->
                      Box(
                        modifier = Modifier
                          .weight(1f)
                          .fillMaxSize()
                          .clip(RoundedCornerShape(10.dp))
                          .background(MaterialTheme.colorScheme.surface),
                        contentAlignment = Alignment.Center
                      ) {
                        if (garment.effectiveTransparentUri.isNotBlank()) {
                          AsyncImage(
                            model = garment.effectiveTransparentUri,
                            contentDescription = garment.name,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                          )
                        } else {
                          Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.padding(4.dp)
                          ) {
                            Icon(
                              Icons.Filled.Checkroom,
                              contentDescription = null,
                              tint = MaterialTheme.colorScheme.primary,
                              modifier = Modifier.size(22.dp)
                            )
                            Text(
                              text = garment.name,
                              style = MaterialTheme.typography.labelSmall,
                              maxLines = 2,
                              overflow = TextOverflow.Ellipsis
                            )
                          }
                        }
                      }
                    }
                  }
                }
              }

              Spacer(modifier = Modifier.height(10.dp))
              Text(
                text = plan.title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
              )
              Text(
                text = "${plan.occasion} • ${planItems.joinToString(", ") { it.name }.ifBlank { plan.notes.ifBlank { "Ready to wear" } }}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
              )
              Spacer(modifier = Modifier.height(10.dp))
              Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
              ) {
                SemanticStatusPill(
                  text = if (plan.isWornCompleted) "Worn" else plan.occasion,
                  tone = if (plan.isWornCompleted) StatusPillTone.SUCCESS else StatusPillTone.VIOLET
                )
                FilledTonalButton(
                  onClick = { onMarkOutfitWorn(plan) },
                  enabled = !plan.isWornCompleted,
                  contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp)
                ) {
                  Icon(Icons.Filled.CheckCircle, contentDescription = null, modifier = Modifier.size(15.dp))
                  Spacer(modifier = Modifier.width(4.dp))
                  Text(if (plan.isWornCompleted) "Logged" else "Mark Worn", style = MaterialTheme.typography.labelMedium)
                }
              }
            }
          }
        }
      }
    }

    // Smart Outfit Recommendations
    if (cleanRecommendations.isNotEmpty()) {
      item {
        GlassCard(modifier = Modifier.fillMaxWidth()) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
          ) {
            Text(
              text = "Outfit Recommendations",
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.Bold
            )
            SemanticStatusPill(text = "Clean Ready", tone = StatusPillTone.SUCCESS)
          }
          Spacer(modifier = Modifier.height(10.dp))
          Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            cleanRecommendations.forEach { (recTitle, styleTag, garments) ->
              Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                modifier = Modifier
                  .weight(1f)
                  .clip(RoundedCornerShape(14.dp))
                  .clickable {
                    val member = members.firstOrNull()
                    onSaveOutfitPlan(
                      OutfitPlan(
                        id = "outfit_${UUID.randomUUID()}",
                        dateString = LocalDate.now().format(isoFmt),
                        memberId = member?.id ?: "",
                        memberName = member?.name ?: "Household",
                        title = recTitle,
                        occasion = styleTag,
                        weatherTag = "Sunny 74°",
                        itemIds = garments.map { it.id },
                        notes = garments.joinToString(", ") { it.name }
                      )
                    )
                  }
              ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                  Text(recTitle, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                  Text(
                    text = garments.joinToString(" + ") { it.name },
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                  )
                  Spacer(modifier = Modifier.height(4.dp))
                  SemanticStatusPill(text = "+ Use Look", tone = StatusPillTone.INFO)
                }
              }
            }
          }
        }
      }
    }

    // Recent Outfits Strip
    if (recentOutfits.isNotEmpty()) {
      item {
        GlassCard(modifier = Modifier.fillMaxWidth()) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
          ) {
            Text("Recent Outfits", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            TextButton(onClick = onOpenWardrobe) { Text("View Closet") }
          }
          LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            items(recentOutfits, key = { "rec_${it.id}" }) { plan ->
              Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.42f),
                modifier = Modifier.width(150.dp)
              ) {
                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                  Text(plan.title, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                  Text("${plan.memberName} • ${plan.occasion}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                  Text(plan.dateString, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                }
              }
            }
          }
        }
      }
    }

    // Wardrobe Overview Donut Chart + Recently Worn
    item {
      DonutCategoryChart(
        title = "Wardrobe Overview",
        slices = wardrobeSlices,
        centerLabel = "${wardrobeItems.size}",
        centerSublabel = "Items"
      )
    }

    if (recentlyWornItems.isNotEmpty()) {
      item {
        GlassCard(modifier = Modifier.fillMaxWidth()) {
          Text("Recently Worn", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
          Spacer(modifier = Modifier.height(8.dp))
          Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            recentlyWornItems.forEach { item ->
              Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
              ) {
                Text(
                  text = item.name,
                  style = MaterialTheme.typography.bodyMedium,
                  fontWeight = FontWeight.Medium,
                  modifier = Modifier.weight(1f),
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis
                )
                Text(
                  text = "Worn ${item.totalWearCount}x • ${item.status.badgeLabel}",
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant
                )
              }
            }
          }
        }
      }
    }

    item { Spacer(modifier = Modifier.height(72.dp)) }
  }

  if (showAddOutfitDialog) {
    QuickAddOutfitPlanDialog(
      members = members,
      wardrobeItems = wardrobeItems,
      defaultDate = if (selectedDayFilter >= 0) weekStart.plusDays(selectedDayFilter.toLong()).format(isoFmt) else LocalDate.now().format(isoFmt),
      onDismiss = { showAddOutfitDialog = false },
      onSave = { plan ->
        onSaveOutfitPlan(plan)
        showAddOutfitDialog = false
      }
    )
  }
}

@Composable
private fun QuickAddOutfitPlanDialog(
  members: List<FamilyMember>,
  wardrobeItems: List<WardrobeItem>,
  defaultDate: String,
  onDismiss: () -> Unit,
  onSave: (OutfitPlan) -> Unit
) {
  var title by remember { mutableStateOf("") }
  var occasion by remember { mutableStateOf("Casual") }
  var weather by remember { mutableStateOf("Sunny 74°") }
  var dateString by remember { mutableStateOf(defaultDate) }
  var selectedMember by remember { mutableStateOf(members.firstOrNull()) }
  var selectedItemIds by remember { mutableStateOf(setOf<String>()) }

  com.example.familyos.ui.components.AdaptiveFormDialog(
    onDismissRequest = onDismiss,
    title = "Plan Weekly Outfit",
    subtitle = "Pair garments with occasion, weather & date",
    footer = {
      com.example.familyos.ui.components.AdaptiveDialogActionFooter(
        cancelLabel = "Cancel",
        confirmLabel = "Save Outfit",
        onCancel = onDismiss,
        onConfirm = {
          if (title.isNotBlank()) {
            val selectedItems = wardrobeItems.filter { it.id in selectedItemIds }
            val placements = AiOutfitStylistEngine.buildPlacementsForItems(
              items = selectedItems,
              mode = OutfitCanvasMode.HEAD_TO_TOE_SLOTS
            )
            onSave(
              OutfitPlan(
                id = "outfit_${UUID.randomUUID()}",
                dateString = dateString.trim().ifBlank { defaultDate },
                memberId = selectedMember?.id ?: "",
                memberName = selectedMember?.name ?: "Household",
                title = title.trim(),
                occasion = occasion.trim().ifBlank { "Daily" },
                weatherTag = weather.trim().ifBlank { "Mild" },
                itemIds = selectedItemIds.toList(),
                canvasMode = OutfitCanvasMode.HEAD_TO_TOE_SLOTS,
                canvasPlacements = placements
              )
            )
          }
        },
        confirmEnabled = title.isNotBlank(),
        confirmTestTag = "outfit_dialog_save"
      )
    }
  ) {
    OutlinedTextField(
      value = title,
      onValueChange = { title = it },
      label = { Text("Outfit Name") },
      placeholder = { Text("e.g., School Drop-Off Layers") },
      singleLine = true,
      modifier = Modifier.fillMaxWidth().testTag("outfit_dialog_title")
    )
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
      OutlinedTextField(
        value = occasion,
        onValueChange = { occasion = it },
        label = { Text("Occasion") },
        singleLine = true,
        modifier = Modifier.weight(1f)
      )
      OutlinedTextField(
        value = weather,
        onValueChange = { weather = it },
        label = { Text("Weather") },
        singleLine = true,
        modifier = Modifier.weight(1f)
      )
    }
    OutlinedTextField(
      value = dateString,
      onValueChange = { dateString = it },
      label = { Text("Date (YYYY-MM-DD)") },
      singleLine = true,
      modifier = Modifier.fillMaxWidth()
    )
    if (members.isNotEmpty()) {
      LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        items(members) { m ->
          FilterChip(
            selected = selectedMember?.id == m.id,
            onClick = { selectedMember = m },
            label = { Text(m.name) }
          )
        }
      }
    }
    if (wardrobeItems.isNotEmpty()) {
      Text("Pick Garments (${selectedItemIds.size})", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
      LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        items(wardrobeItems.take(14), key = { it.id }) { item ->
          val isSelected = item.id in selectedItemIds
          FilterChip(
            selected = isSelected,
            onClick = {
              selectedItemIds = if (isSelected) selectedItemIds - item.id else selectedItemIds + item.id
            },
            label = { Text(item.name, maxLines = 1) }
          )
        }
      }
    }
  }
}
