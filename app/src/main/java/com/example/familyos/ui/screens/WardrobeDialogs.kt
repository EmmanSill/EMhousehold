package com.example.familyos.ui.screens

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.familyos.domain.AiOutfitStylistEngine
import com.example.familyos.domain.GarmentCutoutProcessor
import com.example.familyos.model.CapsuleType
import com.example.familyos.model.FamilyMember
import com.example.familyos.model.GarmentStatus
import com.example.familyos.model.OutfitCanvasMode
import com.example.familyos.model.OutfitCanvasPlacement
import com.example.familyos.model.OutfitPlan
import com.example.familyos.model.WardrobeCapsule
import com.example.familyos.model.WardrobeCategory
import com.example.familyos.model.WardrobeItem
import com.example.familyos.model.WardrobeSeason
import com.example.familyos.ui.components.InteractiveOutfitCanvasBoard
import com.example.familyos.ui.components.TransparentGarmentCutoutImage
import com.example.familyos.ui.components.responsiveDialogSurface
import com.example.ui.theme.adaptiveForestAccent
import com.example.ui.theme.adaptivePlumAccent
import com.example.ui.theme.adaptiveTerracottaAccent
import com.example.ui.theme.moodHeroInk
import com.example.ui.theme.moodHeroSurface
import java.util.UUID
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AddEditWardrobeItemDialog(
  existingItem: WardrobeItem?,
  familyMembers: List<FamilyMember>,
  defaultMember: FamilyMember?,
  defaultMemberName: String,
  onDismiss: () -> Unit,
  onSave: (WardrobeItem) -> Unit,
  onDelete: (String) -> Unit,
  defaultMaxWearsBeforeWash: Int = WardrobeCategory.TOPS.defaultMaxWears,
  defaultIsPrivate: Boolean = false,
  initialCategory: WardrobeCategory? = null,
  initialSeason: WardrobeSeason? = null
) {
  val context = LocalContext.current
  val scope = rememberCoroutineScope()
  val draftId = remember(existingItem) {
    existingItem?.id ?: "w_item_${UUID.randomUUID().toString().take(8)}"
  }

  var name by remember(existingItem) { mutableStateOf(existingItem?.name.orEmpty()) }
  var category by remember(existingItem, initialCategory) {
    mutableStateOf(existingItem?.category ?: initialCategory ?: WardrobeCategory.TOPS)
  }
  var season by remember(existingItem, initialSeason) {
    mutableStateOf(existingItem?.season ?: initialSeason ?: WardrobeSeason.ALL_SEASON)
  }
  var color by remember(existingItem) { mutableStateOf(existingItem?.color ?: "Ivory") }
  var size by remember(existingItem) { mutableStateOf(existingItem?.size.orEmpty()) }
  var brand by remember(existingItem) { mutableStateOf(existingItem?.brand.orEmpty()) }
  var fabricCare by remember(existingItem) { mutableStateOf(existingItem?.fabricCareNotes.orEmpty()) }
  var notes by remember(existingItem) { mutableStateOf(existingItem?.notes.orEmpty()) }
  var status by remember(existingItem) { mutableStateOf(existingItem?.status ?: GarmentStatus.CLEAN) }
  var maxWears by remember(existingItem, defaultMaxWearsBeforeWash) {
    mutableIntStateOf(existingItem?.maxWearsBeforeWash ?: defaultMaxWearsBeforeWash.coerceIn(1, 20))
  }
  var ownerMemberId by remember(existingItem) {
    mutableStateOf(existingItem?.ownerMemberId ?: defaultMember?.id.orEmpty())
  }
  var ownerMemberName by remember(existingItem) {
    mutableStateOf(existingItem?.ownerMemberName ?: defaultMember?.name ?: defaultMemberName.ifBlank { "Household" })
  }
  var isPrivate by remember(existingItem, defaultIsPrivate) {
    mutableStateOf(existingItem?.isPrivate ?: defaultIsPrivate)
  }

  var photoUri by remember(existingItem) { mutableStateOf(existingItem?.photoUri.orEmpty()) }
  var isSavingPhoto by remember { mutableStateOf(false) }
  var photoError by remember { mutableStateOf<String?>(null) }
  var validationError by remember { mutableStateOf<String?>(null) }

  val photoPickerLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.PickVisualMedia()
  ) { pickedUri ->
    if (pickedUri != null) {
      photoError = null
      runCatching {
        context.contentResolver.takePersistableUriPermission(
          pickedUri,
          Intent.FLAG_GRANT_READ_URI_PERMISSION
        )
      }
      val uriStr = pickedUri.toString()
      photoUri = uriStr
      scope.launch {
        isSavingPhoto = true
        val savedLocalUri = withContext(Dispatchers.IO) {
          GarmentCutoutProcessor.saveOriginalGarmentPhotoUri(
            context = context,
            sourceUriString = uriStr,
            garmentId = draftId
          )
        }
        if (!savedLocalUri.isNullOrBlank()) {
          photoUri = savedLocalUri
        } else if (photoUri.isBlank()) {
          photoError = "Could not load the selected photo. Please try another image."
        }
        isSavingPhoto = false
      }
    }
  }

  val previewItem = remember(name, category, color, photoUri) {
    WardrobeItem(
      id = draftId,
      name = name.ifBlank { category.shortLabel },
      category = category,
      season = season,
      color = color,
      photoUri = photoUri,
      cutoutPhotoUri = ""
    )
  }

  com.example.familyos.ui.components.AdaptiveFormDialog(
    onDismissRequest = onDismiss,
    modifier = Modifier.testTag("dialog_add_edit_wardrobe_item"),
    title = if (existingItem == null) "Add Garment to Closet" else "Edit Garment",
    headerTrailing = if (existingItem != null) {
      {
        IconButton(
          onClick = { onDelete(existingItem.id) },
          modifier = Modifier.size(48.dp)
        ) {
          Icon(Icons.Default.Delete, contentDescription = "Delete Garment", tint = adaptiveTerracottaAccent())
        }
      }
    } else null,
    footer = {
      com.example.familyos.ui.components.AdaptiveDialogActionFooter(
        cancelLabel = "Cancel",
        confirmLabel = "Save Item",
        onCancel = onDismiss,
        onConfirm = {
          val trimmed = name.trim()
          if (trimmed.isBlank()) {
            validationError = "Please enter an item name."
            return@AdaptiveDialogActionFooter
          }
          val item = (existingItem ?: WardrobeItem(id = draftId, name = trimmed)).copy(
            name = trimmed,
            category = category,
            season = season,
            color = color.trim().ifBlank { "Ivory" },
            size = size.trim(),
            brand = brand.trim(),
            fabricCareNotes = fabricCare.trim(),
            ownerMemberId = ownerMemberId,
            ownerMemberName = ownerMemberName.ifBlank { "Household" },
            maxWearsBeforeWash = maxWears.coerceAtLeast(1),
            status = status,
            isPrivate = isPrivate,
            notes = notes.trim(),
            photoUri = photoUri,
            cutoutPhotoUri = ""
          )
          onSave(item)
        },
        confirmContainerColor = moodHeroSurface(),
        confirmContentColor = moodHeroInk(),
        confirmTestTag = "btn_save_wardrobe_item"
      )
    }
  ) {

        // Clean Garment Photo Picker & Fallback Silhouette Card (original photo, no background removal)
        Surface(
          shape = RoundedCornerShape(16.dp),
          color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.40f),
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
          Column(
            modifier = Modifier
              .fillMaxWidth()
              .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
          ) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(12.dp),
              verticalAlignment = Alignment.CenterVertically
            ) {
              Box(
                modifier = Modifier
                  .size(96.dp)
                  .clip(RoundedCornerShape(14.dp))
                  .background(MaterialTheme.colorScheme.surface)
                  .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(14.dp)),
                contentAlignment = Alignment.Center
              ) {
                TransparentGarmentCutoutImage(
                  item = previewItem,
                  modifier = if (photoUri.isNotBlank()) {
                    Modifier.fillMaxSize()
                  } else {
                    Modifier
                      .fillMaxSize()
                      .padding(8.dp)
                  },
                  useFramedPhoto = false
                )
                if (isSavingPhoto) {
                  Box(
                    modifier = Modifier
                      .fillMaxSize()
                      .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.55f)),
                    contentAlignment = Alignment.Center
                  ) {
                    CircularProgressIndicator(modifier = Modifier.size(24.dp), strokeWidth = 2.dp)
                  }
                }
              }

              Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(6.dp)
              ) {
                Text(
                  text = "Garment Photo",
                  style = MaterialTheme.typography.labelLarge,
                  fontWeight = FontWeight.Bold
                )
                Text(
                  text = if (photoUri.isNotBlank()) {
                    "Original photo ready for your closet and outfit canvas."
                  } else {
                    "Using color-tinted garment silhouette, or upload an original photo."
                  },
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                FlowRow(
                  horizontalArrangement = Arrangement.spacedBy(6.dp),
                  verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                  OutlinedButton(
                    onClick = {
                      photoPickerLauncher.launch(
                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                      )
                    },
                    modifier = Modifier
                      .heightIn(min = 48.dp)
                      .testTag("btn_pick_garment_photo")
                  ) {
                    Icon(Icons.Default.PhotoLibrary, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(if (photoUri.isBlank()) "Upload Photo" else "Change Photo")
                  }
                  if (photoUri.isNotBlank()) {
                    TextButton(
                      onClick = {
                        photoUri = ""
                        photoError = null
                      },
                      modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("btn_reset_garment_silhouette")
                    ) {
                      Text("Use Silhouette", color = adaptiveTerracottaAccent())
                    }
                  }
                }
              }
            }

            photoError?.let { err ->
              Text(
                text = err,
                style = MaterialTheme.typography.labelSmall,
                color = adaptiveTerracottaAccent()
              )
            }
          }
        }

        OutlinedTextField(
          value = name,
          onValueChange = {
            name = it
            validationError = null
          },
          label = { Text("Item Name") },
          placeholder = { Text("e.g., Linen Button-Down, Cotton Sun Cap, Cashmere Scarf") },
          singleLine = true,
          modifier = Modifier
            .fillMaxWidth()
            .testTag("input_wardrobe_item_name")
        )

        validationError?.let { err ->
          Text(
            text = err,
            style = MaterialTheme.typography.labelMedium.copy(color = adaptiveTerracottaAccent())
          )
        }

        Text(
          "Category (Clothes, Caps, Scarfs, Pants, Dresses, Shoes)",
          style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold)
        )
        FlowRow(
          horizontalArrangement = Arrangement.spacedBy(6.dp),
          verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
          WardrobeCategory.entries.forEach { cat ->
            val selected = category == cat
            Box(
              modifier = Modifier
                .clip(RoundedCornerShape(12.dp))
                .background(if (selected) moodHeroSurface() else MaterialTheme.colorScheme.surfaceVariant)
                .clickable {
                  category = cat
                  if (existingItem == null) {
                    maxWears = if (cat == WardrobeCategory.TOPS || defaultMaxWearsBeforeWash != WardrobeCategory.TOPS.defaultMaxWears) {
                      defaultMaxWearsBeforeWash.coerceIn(1, 20)
                    } else {
                      cat.defaultMaxWears
                    }
                  }
                }
                .padding(horizontal = 10.dp, vertical = 7.dp)
                .testTag("wardrobe_cat_chip_${cat.name.lowercase()}")
            ) {
              Text(
                text = cat.displayName,
                style = MaterialTheme.typography.labelSmall.copy(
                  color = if (selected) moodHeroInk() else MaterialTheme.colorScheme.onSurface,
                  fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                )
              )
            }
          }
        }

        Text("Season Needed", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold))
        FlowRow(
          horizontalArrangement = Arrangement.spacedBy(6.dp),
          verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
          WardrobeSeason.entries.forEach { s ->
            val selected = season == s
            Box(
              modifier = Modifier
                .clip(RoundedCornerShape(12.dp))
                .background(if (selected) moodHeroSurface() else MaterialTheme.colorScheme.surfaceVariant)
                .clickable { season = s }
                .padding(horizontal = 10.dp, vertical = 7.dp)
                .testTag("wardrobe_season_chip_${s.name.lowercase()}")
            ) {
              Text(
                text = s.displayName,
                style = MaterialTheme.typography.labelSmall.copy(
                  color = if (selected) moodHeroInk() else MaterialTheme.colorScheme.onSurface
                )
              )
            }
          }
        }

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
          OutlinedTextField(
            value = color,
            onValueChange = { color = it },
            label = { Text("Color (Tints Silhouette)") },
            placeholder = { Text("Ivory, Indigo, Camel, Sage...") },
            singleLine = true,
            modifier = Modifier.weight(1f)
          )
          OutlinedTextField(
            value = size,
            onValueChange = { size = it },
            label = { Text("Size") },
            singleLine = true,
            modifier = Modifier.weight(1f)
          )
        }

        OutlinedTextField(
          value = brand,
          onValueChange = { brand = it },
          label = { Text("Brand (Optional)") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth()
        )

        Text("Owner", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold))
        FlowRow(
          horizontalArrangement = Arrangement.spacedBy(6.dp),
          verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
          val sharedSelected = ownerMemberId.isBlank() && ownerMemberName == "Household"
          Box(
            modifier = Modifier
              .clip(RoundedCornerShape(12.dp))
              .background(if (sharedSelected) moodHeroSurface() else MaterialTheme.colorScheme.surfaceVariant)
              .clickable {
                ownerMemberId = ""
                ownerMemberName = "Household"
              }
              .padding(horizontal = 10.dp, vertical = 7.dp)
          ) {
            Text(
              "Shared Family",
              style = MaterialTheme.typography.labelSmall.copy(
                color = if (sharedSelected) moodHeroInk() else MaterialTheme.colorScheme.onSurface
              )
            )
          }
          familyMembers.forEach { m ->
            val selected = ownerMemberId == m.id
            Box(
              modifier = Modifier
                .clip(RoundedCornerShape(12.dp))
                .background(if (selected) moodHeroSurface() else MaterialTheme.colorScheme.surfaceVariant)
                .clickable {
                  ownerMemberId = m.id
                  ownerMemberName = m.name
                }
                .padding(horizontal = 10.dp, vertical = 7.dp)
            ) {
              Text(
                m.name,
                style = MaterialTheme.typography.labelSmall.copy(
                  color = if (selected) moodHeroInk() else MaterialTheme.colorScheme.onSurface
                )
              )
            }
          }
        }

        Row(
          modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
            .padding(horizontal = 12.dp, vertical = 8.dp),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Text("Wears before Laundry", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold))
            Text("Auto-moves garment to In Wash after $maxWears wear(s)", style = MaterialTheme.typography.bodySmall)
          }
          Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(
              onClick = { if (maxWears > 1) maxWears-- },
              modifier = Modifier.size(48.dp)
            ) {
              Icon(Icons.Default.Remove, contentDescription = "Decrease wears")
            }
            Text("$maxWears", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
            IconButton(
              onClick = { if (maxWears < 15) maxWears++ },
              modifier = Modifier.size(48.dp)
            ) {
              Icon(Icons.Default.Add, contentDescription = "Increase wears")
            }
          }
        }

        Text("Status", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold))
        FlowRow(
          horizontalArrangement = Arrangement.spacedBy(6.dp),
          verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
          GarmentStatus.entries.forEach { st ->
            val selected = status == st
            Box(
              modifier = Modifier
                .clip(RoundedCornerShape(12.dp))
                .background(if (selected) moodHeroSurface() else MaterialTheme.colorScheme.surfaceVariant)
                .clickable { status = st }
                .padding(horizontal = 10.dp, vertical = 7.dp)
            ) {
              Text(
                text = st.displayName,
                style = MaterialTheme.typography.labelSmall.copy(
                  color = if (selected) moodHeroInk() else MaterialTheme.colorScheme.onSurface
                )
              )
            }
          }
        }

        OutlinedTextField(
          value = fabricCare,
          onValueChange = { fabricCare = it },
          label = { Text("Fabric Care Instructions") },
          placeholder = { Text("Cold wash, hang dry...") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth()
        )

        OutlinedTextField(
          value = notes,
          onValueChange = { notes = it },
          label = { Text("Notes") },
          maxLines = 2,
          modifier = Modifier.fillMaxWidth()
        )

        PrivacyToggleRow(
          isPrivate = isPrivate,
          onToggle = { isPrivate = it },
          testTag = "switch_wardrobe_item_private"
        )

  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AddEditOutfitPlanDialog(
  existingOutfit: OutfitPlan?,
  closetItems: List<WardrobeItem>,
  familyMembers: List<FamilyMember>,
  defaultMember: FamilyMember?,
  defaultMemberName: String,
  todayDate: String,
  onDismiss: () -> Unit,
  onSave: (OutfitPlan) -> Unit,
  onDelete: (String) -> Unit,
  defaultIsPrivate: Boolean = false
) {
  val scope = rememberCoroutineScope()
  val itemsById = remember(closetItems) { closetItems.associateBy { it.id } }

  var title by remember(existingOutfit) { mutableStateOf(existingOutfit?.title.orEmpty()) }
  var dateString by remember(existingOutfit) { mutableStateOf(existingOutfit?.dateString ?: todayDate) }
  var season by remember(existingOutfit) { mutableStateOf(existingOutfit?.season ?: WardrobeSeason.ALL_SEASON) }
  var occasion by remember(existingOutfit) { mutableStateOf(existingOutfit?.occasion ?: "Daily Casual") }
  var weatherTag by remember(existingOutfit) { mutableStateOf(existingOutfit?.weatherTag ?: "Mild & Breezy") }
  var memberId by remember(existingOutfit) { mutableStateOf(existingOutfit?.memberId ?: defaultMember?.id.orEmpty()) }
  var memberName by remember(existingOutfit) {
    mutableStateOf(existingOutfit?.memberName ?: defaultMember?.name ?: defaultMemberName.ifBlank { "Household" })
  }
  var canvasMode by remember(existingOutfit) {
    mutableStateOf(existingOutfit?.canvasMode ?: OutfitCanvasMode.HEAD_TO_TOE_SLOTS)
  }
  var placements by remember(existingOutfit?.id) {
    mutableStateOf(
      existingOutfit?.resolvedPlacements(itemsById)
        ?: emptyList()
    )
  }
  var aiStylistRationale by remember(existingOutfit) {
    mutableStateOf(existingOutfit?.aiStylistRationale.orEmpty())
  }
  var notes by remember(existingOutfit) { mutableStateOf(existingOutfit?.notes.orEmpty()) }
  var isPrivate by remember(existingOutfit, defaultIsPrivate) { mutableStateOf(existingOutfit?.isPrivate ?: defaultIsPrivate) }
  var isAiGenerating by remember { mutableStateOf(false) }
  var validationError by remember { mutableStateOf<String?>(null) }

  com.example.familyos.ui.components.AdaptiveFormDialog(
    onDismissRequest = onDismiss,
    modifier = Modifier.testTag("dialog_add_edit_outfit"),
    title = if (existingOutfit == null) "Build Matching Outfit on Canvas" else "Edit Outfit Canvas",
    headerTrailing = if (existingOutfit != null) {
      {
        IconButton(
          onClick = { onDelete(existingOutfit.id) },
          modifier = Modifier.size(48.dp)
        ) {
          Icon(Icons.Default.Delete, contentDescription = "Delete Outfit", tint = adaptiveTerracottaAccent())
        }
      }
    } else null,
    footer = {
      com.example.familyos.ui.components.AdaptiveDialogActionFooter(
        cancelLabel = "Cancel",
        confirmLabel = "Save Outfit",
        onCancel = onDismiss,
        onConfirm = {
          val trimmed = title.trim()
          if (trimmed.isBlank()) {
            validationError = "Please name this outfit."
            return@AdaptiveDialogActionFooter
          }
          val resolvedItemIds = placements.map { it.itemId }.distinct()
          val placedGarments = resolvedItemIds.mapNotNull { itemsById[it] }
          val (harmonyScore, harmonyBadge) = AiOutfitStylistEngine.scoreColorHarmony(placedGarments)

          val saved = (existingOutfit ?: OutfitPlan(
            id = "w_outfit_${UUID.randomUUID()}",
            dateString = dateString.trim().ifBlank { todayDate },
            title = trimmed
          )).copy(
            title = trimmed,
            dateString = dateString.trim().ifBlank { todayDate },
            occasion = occasion.trim().ifBlank { "Daily Casual" },
            weatherTag = weatherTag.trim().ifBlank { "Mild & Breezy" },
            memberId = memberId,
            memberName = memberName.ifBlank { "Household" },
            itemIds = resolvedItemIds,
            isPrivate = isPrivate,
            notes = notes.trim(),
            season = season,
            canvasMode = canvasMode,
            canvasPlacements = placements,
            colorHarmonyNote = "$harmonyBadge ($harmonyScore% Harmony)",
            aiStylistRationale = aiStylistRationale
          )
          onSave(saved)
        },
        confirmContainerColor = moodHeroSurface(),
        confirmContentColor = moodHeroInk(),
        confirmTestTag = "btn_save_outfit"
      )
    }
  ) {

        OutlinedTextField(
          value = title,
          onValueChange = {
            title = it
            validationError = null
          },
          label = { Text("Outfit Look Name") },
          placeholder = { Text("e.g., Sunny Market Linen & Cap") },
          singleLine = true,
          modifier = Modifier
            .fillMaxWidth()
            .testTag("input_outfit_title")
        )

        validationError?.let { err ->
          Text(err, style = MaterialTheme.typography.labelMedium.copy(color = adaptiveTerracottaAccent()))
        }

        // Season Selector
        Text("Season", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold))
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
          WardrobeSeason.entries.forEach { s ->
            FilterChip(
              selected = season == s,
              onClick = { season = s },
              label = { Text(s.displayName) }
            )
          }
        }

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
          OutlinedTextField(
            value = dateString,
            onValueChange = { dateString = it },
            label = { Text("Date (YYYY-MM-DD)") },
            singleLine = true,
            modifier = Modifier.weight(1f)
          )
          OutlinedTextField(
            value = occasion,
            onValueChange = { occasion = it },
            label = { Text("Occasion") },
            singleLine = true,
            modifier = Modifier.weight(1f)
          )
        }

        OutlinedTextField(
          value = weatherTag,
          onValueChange = { weatherTag = it },
          label = { Text("Weather / Vibe") },
          placeholder = { Text("Warm & Sunny, Cool & Crisp, Cold & Rainy...") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth()
        )

        if (familyMembers.isNotEmpty()) {
          Text("For Member", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold))
          FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            familyMembers.forEach { m ->
              val selected = memberId == m.id
              Box(
                modifier = Modifier
                  .clip(RoundedCornerShape(12.dp))
                  .background(if (selected) moodHeroSurface() else MaterialTheme.colorScheme.surfaceVariant)
                  .clickable {
                    memberId = m.id
                    memberName = m.name
                  }
                  .padding(horizontal = 10.dp, vertical = 7.dp)
              ) {
                Text(
                  m.name,
                  style = MaterialTheme.typography.labelSmall.copy(
                    color = if (selected) moodHeroInk() else MaterialTheme.colorScheme.onSurface
                  )
                )
              }
            }
          }
        }

        // Interactive Drag-and-Drop Vertical Full-Body Outfit Canvas Board
        InteractiveOutfitCanvasBoard(
          closetItems = closetItems,
          canvasMode = canvasMode,
          onCanvasModeChange = { canvasMode = it },
          placements = placements,
          onPlacementsChange = { placements = it },
          activeSeason = season,
          compactStage = true,
          onRequestAiSuggest = {
            if (!isAiGenerating) {
              scope.launch {
                isAiGenerating = true
                val suggestions = AiOutfitStylistEngine.generateAiOutfitSetups(
                  items = closetItems,
                  season = season,
                  weatherTag = weatherTag,
                  occasion = occasion,
                  memberId = memberId,
                  memberName = memberName
                )
                val top = suggestions.firstOrNull()
                if (top != null) {
                  if (title.isBlank()) title = top.title
                  val suggestedItems = top.itemIds.mapNotNull { itemsById[it] }
                  placements = AiOutfitStylistEngine.buildPlacementsForItems(suggestedItems, canvasMode)
                  aiStylistRationale = top.rationale
                  if (notes.isBlank()) notes = top.rationale
                }
                isAiGenerating = false
              }
            }
          }
        )

        if (isAiGenerating) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
          ) {
            CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
            Text(
              text = "AI Stylist is curating a matching outfit setup...",
              style = MaterialTheme.typography.bodySmall,
              color = adaptivePlumAccent()
            )
          }
        }

        if (aiStylistRationale.isNotBlank()) {
          Surface(
            shape = RoundedCornerShape(12.dp),
            color = adaptivePlumAccent().copy(alpha = 0.12f),
            border = BorderStroke(1.dp, adaptivePlumAccent().copy(alpha = 0.35f))
          ) {
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .padding(10.dp),
              horizontalArrangement = Arrangement.spacedBy(8.dp),
              verticalAlignment = Alignment.CenterVertically
            ) {
              Icon(
                Icons.Default.AutoAwesome,
                contentDescription = null,
                tint = adaptivePlumAccent(),
                modifier = Modifier.size(16.dp)
              )
              Text(
                text = aiStylistRationale,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface
              )
            }
          }
        }

        OutlinedTextField(
          value = notes,
          onValueChange = { notes = it },
          label = { Text("Styling Notes") },
          maxLines = 2,
          modifier = Modifier.fillMaxWidth()
        )

        PrivacyToggleRow(
          isPrivate = isPrivate,
          onToggle = { isPrivate = it },
          testTag = "switch_outfit_private"
        )

  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AddEditWardrobeCapsuleDialog(
  existingCapsule: WardrobeCapsule?,
  closetItems: List<WardrobeItem>,
  familyMembers: List<FamilyMember>,
  defaultMember: FamilyMember?,
  defaultMemberName: String,
  todayDate: String,
  onDismiss: () -> Unit,
  onSave: (WardrobeCapsule) -> Unit,
  onDelete: (String) -> Unit,
  defaultIsPrivate: Boolean = false
) {
  var title by remember(existingCapsule) { mutableStateOf(existingCapsule?.title.orEmpty()) }
  var capsuleType by remember(existingCapsule) { mutableStateOf(existingCapsule?.capsuleType ?: CapsuleType.TRIP_PACKING) }
  var startDate by remember(existingCapsule) { mutableStateOf(existingCapsule?.startDate ?: todayDate) }
  var endDate by remember(existingCapsule) { mutableStateOf(existingCapsule?.endDate ?: todayDate) }
  var memberId by remember(existingCapsule) { mutableStateOf(existingCapsule?.memberId ?: defaultMember?.id.orEmpty()) }
  var memberName by remember(existingCapsule) {
    mutableStateOf(existingCapsule?.memberName ?: defaultMember?.name ?: defaultMemberName.ifBlank { "Household" })
  }
  var selectedItemIds by remember(existingCapsule) { mutableStateOf(existingCapsule?.itemIds?.toSet() ?: emptySet()) }
  var checklistText by remember(existingCapsule) {
    mutableStateOf(existingCapsule?.extraChecklist?.joinToString("\n").orEmpty())
  }
  var notes by remember(existingCapsule) { mutableStateOf(existingCapsule?.notes.orEmpty()) }
  var isPrivate by remember(existingCapsule, defaultIsPrivate) { mutableStateOf(existingCapsule?.isPrivate ?: defaultIsPrivate) }
  var validationError by remember { mutableStateOf<String?>(null) }

  com.example.familyos.ui.components.AdaptiveFormDialog(
    onDismissRequest = onDismiss,
    modifier = Modifier.testTag("dialog_add_edit_capsule"),
    title = if (existingCapsule == null) "New Capsule / Packing Edit" else "Edit Capsule",
    headerTrailing = if (existingCapsule != null) {
      {
        IconButton(
          onClick = { onDelete(existingCapsule.id) },
          modifier = Modifier.size(48.dp)
        ) {
          Icon(Icons.Default.Delete, contentDescription = "Delete Capsule", tint = adaptiveTerracottaAccent())
        }
      }
    } else null,
    footer = {
      com.example.familyos.ui.components.AdaptiveDialogActionFooter(
        cancelLabel = "Cancel",
        confirmLabel = "Save Capsule",
        onCancel = onDismiss,
        onConfirm = {
          val trimmed = title.trim()
          if (trimmed.isBlank()) {
            validationError = "Please enter a capsule title."
            return@AdaptiveDialogActionFooter
          }
          val parsedChecklist = checklistText
            .lines()
            .map { it.trim() }
            .filter { it.isNotBlank() }
            .distinct()
          val keptPacked = existingCapsule?.packedItemIds?.filter { it in selectedItemIds } ?: emptyList()
          val keptCompleted = existingCapsule?.completedChecklist?.filter { it in parsedChecklist } ?: emptyList()
          val saved = (existingCapsule ?: WardrobeCapsule(
            id = "w_cap_${UUID.randomUUID()}",
            title = trimmed
          )).copy(
            title = trimmed,
            capsuleType = capsuleType,
            memberId = memberId,
            memberName = memberName.ifBlank { "Household" },
            startDate = startDate.trim(),
            endDate = endDate.trim(),
            itemIds = selectedItemIds.toList(),
            packedItemIds = keptPacked,
            extraChecklist = parsedChecklist,
            completedChecklist = keptCompleted,
            isPrivate = isPrivate,
            notes = notes.trim()
          )
          onSave(saved)
        },
        confirmContainerColor = moodHeroSurface(),
        confirmContentColor = moodHeroInk(),
        confirmTestTag = "btn_save_capsule"
      )
    }
  ) {

        OutlinedTextField(
          value = title,
          onValueChange = {
            title = it
            validationError = null
          },
          label = { Text("Capsule / Trip Name") },
          placeholder = { Text("e.g., Coastal Weekend Bag, Autumn Capsule") },
          singleLine = true,
          modifier = Modifier
            .fillMaxWidth()
            .testTag("input_capsule_title")
        )

        validationError?.let { err ->
          Text(err, style = MaterialTheme.typography.labelMedium.copy(color = adaptiveTerracottaAccent()))
        }

        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
          CapsuleType.entries.forEach { type ->
            val selected = capsuleType == type
            Box(
              modifier = Modifier
                .clip(RoundedCornerShape(12.dp))
                .background(if (selected) moodHeroSurface() else MaterialTheme.colorScheme.surfaceVariant)
                .clickable { capsuleType = type }
                .padding(horizontal = 10.dp, vertical = 7.dp)
            ) {
              Text(
                type.displayName,
                style = MaterialTheme.typography.labelSmall.copy(
                  color = if (selected) moodHeroInk() else MaterialTheme.colorScheme.onSurface
                )
              )
            }
          }
        }

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
          OutlinedTextField(
            value = startDate,
            onValueChange = { startDate = it },
            label = { Text("Start Date") },
            singleLine = true,
            modifier = Modifier.weight(1f)
          )
          OutlinedTextField(
            value = endDate,
            onValueChange = { endDate = it },
            label = { Text("End Date") },
            singleLine = true,
            modifier = Modifier.weight(1f)
          )
        }

        Text(
          "Include Garments (${selectedItemIds.size} picked)",
          style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold)
        )
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
          closetItems.forEach { garment ->
            val picked = garment.id in selectedItemIds
            Box(
              modifier = Modifier
                .clip(RoundedCornerShape(12.dp))
                .background(if (picked) moodHeroSurface() else MaterialTheme.colorScheme.surfaceVariant)
                .clickable {
                  selectedItemIds = if (picked) selectedItemIds - garment.id else selectedItemIds + garment.id
                }
                .padding(horizontal = 10.dp, vertical = 7.dp)
            ) {
              Text(
                garment.name,
                style = MaterialTheme.typography.labelSmall.copy(
                  color = if (picked) moodHeroInk() else MaterialTheme.colorScheme.onSurface
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
              )
            }
          }
        }

        OutlinedTextField(
          value = checklistText,
          onValueChange = { checklistText = it },
          label = { Text("Extra Packing Checklist (one per line)") },
          placeholder = { Text("Passport\nToiletry bag\nChargers") },
          minLines = 2,
          maxLines = 4,
          modifier = Modifier.fillMaxWidth()
        )

        OutlinedTextField(
          value = notes,
          onValueChange = { notes = it },
          label = { Text("Notes") },
          maxLines = 2,
          modifier = Modifier.fillMaxWidth()
        )

        PrivacyToggleRow(
          isPrivate = isPrivate,
          onToggle = { isPrivate = it },
          testTag = "switch_capsule_private"
        )

  }
}

@Composable
internal fun PrivacyToggleRow(
  isPrivate: Boolean,
  onToggle: (Boolean) -> Unit,
  testTag: String
) {
  Row(
    modifier = Modifier
      .fillMaxWidth()
      .clip(RoundedCornerShape(14.dp))
      .background(
        if (isPrivate) adaptivePlumAccent().copy(alpha = 0.12f)
        else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
      )
      .border(
        1.dp,
        if (isPrivate) adaptivePlumAccent().copy(alpha = 0.4f) else MaterialTheme.colorScheme.outlineVariant,
        RoundedCornerShape(14.dp)
      )
      .padding(horizontal = 12.dp, vertical = 10.dp),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.CenterVertically
  ) {
    Row(
      verticalAlignment = Alignment.CenterVertically,
      modifier = Modifier.weight(1f)
    ) {
      Icon(
        imageVector = if (isPrivate) Icons.Default.Lock else Icons.Default.Public,
        contentDescription = null,
        tint = if (isPrivate) adaptivePlumAccent() else adaptiveForestAccent(),
        modifier = Modifier.size(18.dp)
      )
      Spacer(modifier = Modifier.width(10.dp))
      Column {
        Text(
          text = if (isPrivate) "Private to You" else "Shared with Household",
          style = MaterialTheme.typography.labelLarge.copy(
            fontWeight = FontWeight.Bold
          )
        )
        Text(
          text = if (isPrivate) {
            "Synced only to your signed-in devices; hidden from family."
          } else {
            "Visible & synced live across all household members."
          },
          style = MaterialTheme.typography.bodySmall.copy(
            color = MaterialTheme.colorScheme.onSurfaceVariant
          )
        )
      }
    }
    Spacer(modifier = Modifier.width(8.dp))
    Switch(
      checked = isPrivate,
      onCheckedChange = onToggle,
      modifier = Modifier.testTag(testTag)
    )
  }
}
