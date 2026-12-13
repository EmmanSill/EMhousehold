package com.example.familyos.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.familyos.ui.components.AdaptiveDialogActionFooter
import com.example.familyos.ui.components.AdaptiveFormDialog
import com.example.familyos.domain.CareOutreachHelper
import com.example.familyos.domain.GiftBudgetPlan
import com.example.familyos.domain.RelationshipEngine
import com.example.familyos.model.CareChannel
import com.example.familyos.model.CheckInFrequency
import com.example.familyos.model.ExternalContact
import com.example.familyos.model.GiftStatus
import com.example.familyos.model.InteractionChannel
import com.example.familyos.model.LoveLanguage
import com.example.familyos.model.MilestoneType
import com.example.familyos.model.RelationshipCategory
import com.example.familyos.model.RelationshipInteractionLog
import com.example.familyos.model.RelationshipLink
import com.example.familyos.model.RelationshipLinkType
import com.example.familyos.model.RelationshipMilestone
import com.example.familyos.model.RelationshipPerson
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private fun todayIsoDateCompat(): String =
  SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

sealed interface RelationshipDialogRequest {
  data class EditPerson(val existing: RelationshipPerson? = null) : RelationshipDialogRequest
  data class EditLink(val preselectedSourceId: String? = null) : RelationshipDialogRequest
  data class LogInteraction(
    val preselectedPersonId: String? = null,
    val preselectedContactId: String? = null
  ) : RelationshipDialogRequest
  data class EditMilestone(val existing: RelationshipMilestone? = null) : RelationshipDialogRequest
  data class EditExternalContact(val existing: ExternalContact? = null) : RelationshipDialogRequest
  data class OpenCareComposer(
    val targetId: String,
    val displayName: String,
    val isExternalContact: Boolean = false,
    val occasionTitle: String = "",
    val milestoneType: MilestoneType? = null,
    val yearsCount: Int? = null,
    val initialChannel: CareChannel = CareChannel.WHATSAPP,
    val phone: String = "",
    val whatsappNumber: String = "",
    val email: String = "",
    val instagramHandle: String = "",
    val preferencesNotes: String = "",
    val giftIdeas: String = "",
    val daysUntil: Int = 0
  ) : RelationshipDialogRequest
  data class OpenGiftSheet(
    val targetId: String,
    val displayName: String,
    val isExternalContact: Boolean = false,
    val milestoneId: String? = null,
    val occasionTitle: String = ""
  ) : RelationshipDialogRequest
  data object OpenGiftPlanner : RelationshipDialogRequest
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RelationshipPersonEditorDialog(
  existing: RelationshipPerson?,
  onDismiss: () -> Unit,
  onSave: (RelationshipPerson) -> Unit
) {
  var fullName by remember(existing) { mutableStateOf(existing?.fullName.orEmpty()) }
  var nickname by remember(existing) { mutableStateOf(existing?.nickname.orEmpty()) }
  var roleOrTitle by remember(existing) { mutableStateOf(existing?.roleOrTitle.orEmpty()) }
  var category by remember(existing) { mutableStateOf(existing?.category ?: RelationshipCategory.IMMEDIATE_FAMILY) }
  var generationOffset by remember(existing) { mutableIntStateOf(existing?.generationOffset ?: 0) }
  var birthDate by remember(existing) { mutableStateOf(existing?.birthDateString.orEmpty()) }
  var anniversaryDate by remember(existing) { mutableStateOf(existing?.anniversaryDateString.orEmpty()) }
  var loveLanguage by remember(existing) { mutableStateOf(existing?.loveLanguage ?: LoveLanguage.QUALITY_TIME) }
  var checkInFrequency by remember(existing) { mutableStateOf(existing?.checkInFrequency ?: CheckInFrequency.WEEKLY) }
  var healthScore by remember(existing) { mutableIntStateOf(existing?.healthScore ?: 5) }
  var phone by remember(existing) { mutableStateOf(existing?.phone.orEmpty()) }
  var whatsappNumber by remember(existing) { mutableStateOf(existing?.whatsappNumber.orEmpty()) }
  var email by remember(existing) { mutableStateOf(existing?.email.orEmpty()) }
  var instagramHandle by remember(existing) { mutableStateOf(existing?.instagramHandle.orEmpty()) }
  var preferredCareChannel by remember(existing) { mutableStateOf(existing?.preferredCareChannel ?: CareChannel.WHATSAPP) }
  var address by remember(existing) { mutableStateOf(existing?.address.orEmpty()) }
  var tagsText by remember(existing) { mutableStateOf(existing?.tags?.joinToString(", ").orEmpty()) }
  var preferencesNotes by remember(existing) { mutableStateOf(existing?.preferencesNotes.orEmpty()) }
  var sharedNotes by remember(existing) { mutableStateOf(existing?.sharedNotes.orEmpty()) }
  var privateNotes by remember(existing) { mutableStateOf(existing?.privateNotes.orEmpty()) }
  var giftEligible by remember(existing) { mutableStateOf(existing?.giftEligible ?: true) }
  var giftAllocationPercentText by remember(existing) {
    mutableStateOf(
      existing?.giftAllocationPercent?.let {
        if (it % 1.0 == 0.0) it.toInt().toString() else String.format(Locale.US, "%.1f", it)
      }.orEmpty()
    )
  }
  var giftsPerYearOverrideText by remember(existing) {
    mutableStateOf(existing?.giftsPerYearOverride?.takeIf { it > 0 }?.toString().orEmpty())
  }
  var giftIdeas by remember(existing) { mutableStateOf(existing?.giftIdeas.orEmpty()) }
  var giftStatus by remember(existing) { mutableStateOf(existing?.giftStatus ?: GiftStatus.NONE) }
  var isPrivate by remember(existing) { mutableStateOf(existing?.isPrivate ?: false) }

  val normalizedBirthDate = remember(birthDate) {
    if (birthDate.isBlank()) "" else RelationshipEngine.normalizeAndValidateIsoDate(birthDate)
  }
  val normalizedAnniversaryDate = remember(anniversaryDate) {
    if (anniversaryDate.isBlank()) "" else RelationshipEngine.normalizeAndValidateIsoDate(anniversaryDate)
  }
  val isBirthDateError = birthDate.isNotBlank() && normalizedBirthDate == null
  val isAnniversaryDateError = anniversaryDate.isNotBlank() && normalizedAnniversaryDate == null

  AdaptiveFormDialog(
    onDismissRequest = onDismiss,
    title = if (existing == null) "Add Family or Bond" else "Edit ${existing.displayName}",
    footer = {
      AdaptiveDialogActionFooter(
        onCancel = onDismiss,
        onConfirm = {
          val cleanName = fullName.trim()
          if (cleanName.isBlank() || isBirthDateError || isAnniversaryDateError) return@AdaptiveDialogActionFooter
          val parsedTags = tagsText.split(",").map { it.trim() }.filter { it.isNotBlank() }.distinct()
          val palette = listOf("#4F46E5", "#10B981", "#8B5CF6", "#F59E0B", "#EC4899", "#0EA5E9")
          val colorHex = existing?.avatarColorHex ?: palette[kotlin.math.abs(cleanName.hashCode()) % palette.size]
          val parsedPct = kotlin.math.round((giftAllocationPercentText.toDoubleOrNull() ?: 0.0).coerceIn(0.0, 100.0) * 10.0) / 10.0
          val parsedGiftsOverride = (giftsPerYearOverrideText.toIntOrNull() ?: 0).coerceIn(0, 50)
          val saved = (existing ?: RelationshipPerson(fullName = cleanName)).copy(
            fullName = cleanName,
            nickname = nickname.trim(),
            roleOrTitle = roleOrTitle.trim(),
            category = category,
            generationOffset = generationOffset,
            birthDateString = normalizedBirthDate.orEmpty(),
            anniversaryDateString = normalizedAnniversaryDate.orEmpty(),
            loveLanguage = loveLanguage,
            checkInFrequency = checkInFrequency,
            healthScore = healthScore,
            phone = phone.trim(),
            whatsappNumber = whatsappNumber.trim(),
            email = email.trim(),
            instagramHandle = instagramHandle.trim().removePrefix("@"),
            preferredCareChannel = preferredCareChannel,
            address = address.trim(),
            tags = parsedTags,
            preferencesNotes = preferencesNotes.trim(),
            sharedNotes = sharedNotes.trim(),
            privateNotes = privateNotes.trim(),
            giftEligible = giftEligible,
            giftAllocationPercent = if (giftEligible) parsedPct else 0.0,
            giftsPerYearOverride = parsedGiftsOverride,
            giftIdeas = giftIdeas.trim(),
            giftStatus = if (giftEligible) giftStatus else GiftStatus.NONE,
            isPrivate = isPrivate,
            avatarColorHex = colorHex
          )
          onSave(saved)
        },
        confirmLabel = "Save",
        confirmEnabled = fullName.isNotBlank() && !isBirthDateError && !isAnniversaryDateError,
        confirmTestTag = "rel_person_save_button"
      )
    }
  ) {
    Column(
      modifier = Modifier.fillMaxWidth(),
      verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        OutlinedTextField(
          value = fullName,
          onValueChange = { fullName = it },
          label = { Text("Full Name *") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("rel_person_fullname_input")
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          OutlinedTextField(
            value = nickname,
            onValueChange = { nickname = it },
            label = { Text("Nickname") },
            singleLine = true,
            modifier = Modifier.weight(1f)
          )
          OutlinedTextField(
            value = roleOrTitle,
            onValueChange = { roleOrTitle = it },
            label = { Text("Role / Title") },
            placeholder = { Text("e.g., Partner, Aunt") },
            singleLine = true,
            modifier = Modifier.weight(1f)
          )
        }

        Text("Relationship Pillar", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
          listOf(
            RelationshipCategory.IMMEDIATE_FAMILY,
            RelationshipCategory.EXTENDED_FAMILY,
            RelationshipCategory.FRIEND
          ).forEach { cat ->
            FilterChip(
              selected = category == cat,
              onClick = { category = cat },
              label = { Text(cat.shortLabel) }
            )
          }
        }

        Text("Heritage Generation Tier", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
          listOf(
            -2 to "Ancestors",
            -1 to "Elders / Parents",
            0 to "Core / Peers",
            1 to "Children / Youth",
            2 to "Grandchildren"
          ).forEach { (offset, label) ->
            FilterChip(
              selected = generationOffset == offset,
              onClick = { generationOffset = offset },
              label = { Text(label) }
            )
          }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          OutlinedTextField(
            value = birthDate,
            onValueChange = { birthDate = it },
            label = { Text("Birthday") },
            placeholder = { Text("YYYY-MM-DD") },
            isError = isBirthDateError,
            supportingText = if (isBirthDateError) {
              { Text("Use YYYY-MM-DD") }
            } else null,
            singleLine = true,
            modifier = Modifier.weight(1f)
          )
          OutlinedTextField(
            value = anniversaryDate,
            onValueChange = { anniversaryDate = it },
            label = { Text("Anniversary") },
            placeholder = { Text("YYYY-MM-DD") },
            isError = isAnniversaryDateError,
            supportingText = if (isAnniversaryDateError) {
              { Text("Use YYYY-MM-DD") }
            } else null,
            singleLine = true,
            modifier = Modifier.weight(1f)
          )
        }

        Text("Love Language", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
          LoveLanguage.entries.forEach { lang ->
            FilterChip(
              selected = loveLanguage == lang,
              onClick = { loveLanguage = lang },
              label = { Text(lang.displayName) }
            )
          }
        }

        Text("Check-In Cadence", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
          CheckInFrequency.entries.forEach { freq ->
            FilterChip(
              selected = checkInFrequency == freq,
              onClick = { checkInFrequency = freq },
              label = { Text(freq.displayName) }
            )
          }
        }

        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween
        ) {
          Text("Bond Health", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
          Row {
            (1..5).forEach { score ->
              IconButton(
                onClick = { healthScore = score },
                modifier = Modifier.minimumInteractiveComponentSize()
              ) {
                Icon(
                  imageVector = if (score <= healthScore) Icons.Filled.Star else Icons.Outlined.StarOutline,
                  contentDescription = "Health $score of 5",
                  tint = if (score <= healthScore) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
                )
              }
            }
          }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          OutlinedTextField(
            value = phone,
            onValueChange = { phone = it },
            label = { Text("Phone") },
            singleLine = true,
            modifier = Modifier.weight(1f)
          )
          OutlinedTextField(
            value = whatsappNumber,
            onValueChange = { whatsappNumber = it },
            label = { Text("WhatsApp #") },
            placeholder = { Text("If diff. from phone") },
            singleLine = true,
            modifier = Modifier.weight(1f)
          )
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          OutlinedTextField(
            value = email,
            onValueChange = { email = it },
            label = { Text("Email") },
            singleLine = true,
            modifier = Modifier.weight(1f)
          )
          OutlinedTextField(
            value = instagramHandle,
            onValueChange = { instagramHandle = it },
            label = { Text("Instagram @") },
            placeholder = { Text("@handle") },
            singleLine = true,
            modifier = Modifier.weight(1f)
          )
        }

        Text("Preferred Outreach Channel", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
          listOf(CareChannel.WHATSAPP, CareChannel.EMAIL, CareChannel.INSTAGRAM, CareChannel.CALL, CareChannel.GIFT_AND_MESSAGE)
            .forEach { channel ->
              FilterChip(
                selected = preferredCareChannel == channel,
                onClick = { preferredCareChannel = channel },
                label = { Text(channel.shortLabel) }
              )
            }
        }

        OutlinedTextField(
          value = address,
          onValueChange = { address = it },
          label = { Text("Address / City") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth()
        )

        OutlinedTextField(
          value = tagsText,
          onValueChange = { tagsText = it },
          label = { Text("Tags (comma separated)") },
          placeholder = { Text("Core Family, Heritage, Sunday Call") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth()
        )

        OutlinedTextField(
          value = preferencesNotes,
          onValueChange = { preferencesNotes = it },
          label = { Text("Preferences & Favorites") },
          maxLines = 3,
          modifier = Modifier.fillMaxWidth()
        )

        HorizontalDivider()
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween
        ) {
          Text("Include in Annual Gift Budget", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
          Switch(checked = giftEligible, onCheckedChange = { giftEligible = it })
        }

        if (giftEligible) {
          Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
              value = giftAllocationPercentText,
              onValueChange = { giftAllocationPercentText = it },
              label = { Text("Gift Share (%)") },
              placeholder = { Text("e.g. 20") },
              keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
              singleLine = true,
              modifier = Modifier.weight(1f)
            )
            OutlinedTextField(
              value = giftsPerYearOverrideText,
              onValueChange = { giftsPerYearOverrideText = it.filter { ch -> ch.isDigit() } },
              label = { Text("Gifts/Yr Override") },
              placeholder = { Text("Auto from dates") },
              keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
              singleLine = true,
              modifier = Modifier.weight(1f)
            )
          }
          OutlinedTextField(
            value = giftIdeas,
            onValueChange = { giftIdeas = it },
            label = { Text("Gift Ideas") },
            placeholder = { Text("Silk scarf, Espresso beans...") },
            maxLines = 2,
            modifier = Modifier.fillMaxWidth()
          )
          FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            GiftStatus.entries.forEach { st ->
              FilterChip(
                selected = giftStatus == st,
                onClick = { giftStatus = st },
                label = { Text(st.displayName) }
              )
            }
          }
        }

        OutlinedTextField(
          value = sharedNotes,
          onValueChange = { sharedNotes = it },
          label = { Text("Shared Family Notes") },
          maxLines = 3,
          modifier = Modifier.fillMaxWidth()
        )

        OutlinedTextField(
          value = privateNotes,
          onValueChange = { privateNotes = it },
          label = { Text("Private Notes (e.g., surprise plans)") },
          maxLines = 3,
          modifier = Modifier.fillMaxWidth()
        )

        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween
        ) {
          Text("Keep record private", style = MaterialTheme.typography.bodyMedium)
          Switch(checked = isPrivate, onCheckedChange = { isPrivate = it })
        }
      }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RelationshipLinkEditorDialog(
  people: List<RelationshipPerson>,
  preselectedSourceId: String?,
  onDismiss: () -> Unit,
  onSave: (RelationshipLink) -> Unit
) {
  var sourceId by remember(preselectedSourceId, people) {
    mutableStateOf(preselectedSourceId?.takeIf { id -> people.any { it.id == id } } ?: people.firstOrNull()?.id.orEmpty())
  }
  var targetId by remember(sourceId, people) {
    mutableStateOf(people.firstOrNull { it.id != sourceId }?.id.orEmpty())
  }
  var relationType by remember { mutableStateOf(RelationshipLinkType.PARENT) }
  var customLabel by remember { mutableStateOf("") }
  var notes by remember { mutableStateOf("") }

  AdaptiveFormDialog(
    onDismissRequest = onDismiss,
    title = "Link Family Members",
    footer = {
      AdaptiveDialogActionFooter(
        onCancel = onDismiss,
        onConfirm = {
          if (sourceId.isNotBlank() && targetId.isNotBlank() && sourceId != targetId) {
            onSave(
              RelationshipLink(
                sourceId = sourceId,
                targetId = targetId,
                relationType = relationType,
                customLabel = customLabel.trim(),
                notes = notes.trim()
              )
            )
          }
        },
        confirmLabel = "Connect",
        confirmEnabled = people.size >= 2 && sourceId.isNotBlank() && targetId.isNotBlank() && sourceId != targetId,
        confirmTestTag = "rel_link_save_button"
      )
    }
  ) {
    Column(
      modifier = Modifier.fillMaxWidth(),
      verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        if (people.size < 2) {
          Text(
            text = "Add at least two people first to build your family tree links.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
          )
        } else {
          Text("First Person (Source)", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
          FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            people.forEach { person ->
              FilterChip(
                selected = sourceId == person.id,
                onClick = {
                  sourceId = person.id
                  if (targetId == person.id) {
                    targetId = people.firstOrNull { it.id != person.id }?.id.orEmpty()
                  }
                },
                label = { Text(person.displayName) }
              )
            }
          }

          Text("Is the...", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
          FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            RelationshipLinkType.entries.forEach { type ->
              FilterChip(
                selected = relationType == type,
                onClick = { relationType = type },
                label = { Text(type.displayName) }
              )
            }
          }

          Text("Of Second Person (Target)", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
          FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            people.filter { it.id != sourceId }.forEach { person ->
              FilterChip(
                selected = targetId == person.id,
                onClick = { targetId = person.id },
                label = { Text(person.displayName) }
              )
            }
          }

          OutlinedTextField(
            value = customLabel,
            onValueChange = { customLabel = it },
            label = { Text("Custom Label (optional)") },
            placeholder = { Text("e.g., Mother, Older Sister, Married 2016") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
          )
          OutlinedTextField(
            value = notes,
            onValueChange = { notes = it },
            label = { Text("Heritage Notes") },
            maxLines = 2,
            modifier = Modifier.fillMaxWidth()
          )
        }
      }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RelationshipInteractionDialog(
  people: List<RelationshipPerson>,
  externalContacts: List<ExternalContact>,
  preselectedPersonId: String?,
  preselectedContactId: String?,
  onDismiss: () -> Unit,
  onSave: (RelationshipInteractionLog) -> Unit
) {
  var isExternalTarget by remember(preselectedContactId) {
    mutableStateOf(!preselectedContactId.isNullOrBlank())
  }
  var selectedPersonId by remember(preselectedPersonId, people) {
    mutableStateOf(preselectedPersonId?.takeIf { it.isNotBlank() } ?: people.firstOrNull()?.id.orEmpty())
  }
  var selectedContactId by remember(preselectedContactId, externalContacts) {
    mutableStateOf(preselectedContactId?.takeIf { it.isNotBlank() } ?: externalContacts.firstOrNull()?.id.orEmpty())
  }
  var channel by remember { mutableStateOf(InteractionChannel.PHONE_CALL) }
  var summary by remember { mutableStateOf("") }
  var notes by remember { mutableStateOf("") }
  var moodRating by remember { mutableIntStateOf(5) }
  var followUpDate by remember { mutableStateOf("") }
  val normalizedFollowUpDate = remember(followUpDate) {
    if (followUpDate.isBlank()) "" else RelationshipEngine.normalizeAndValidateIsoDate(followUpDate)
  }
  val isFollowUpDateError = followUpDate.isNotBlank() && normalizedFollowUpDate == null

  AdaptiveFormDialog(
    onDismissRequest = onDismiss,
    title = "Log Check-In / Interaction",
    footer = {
      AdaptiveDialogActionFooter(
        onCancel = onDismiss,
        onConfirm = {
          val resolvedName = if (isExternalTarget) {
            externalContacts.firstOrNull { it.id == selectedContactId }?.fullName.orEmpty()
          } else {
            people.firstOrNull { it.id == selectedPersonId }?.displayName.orEmpty()
          }
          if (summary.isBlank() || resolvedName.isBlank() || isFollowUpDateError) return@AdaptiveDialogActionFooter
          onSave(
            RelationshipInteractionLog(
              personId = if (isExternalTarget) "" else selectedPersonId,
              externalContactId = if (isExternalTarget) selectedContactId else "",
              personName = resolvedName,
              channel = channel,
              summary = summary.trim(),
              notes = notes.trim(),
              moodRating = moodRating,
              interactionTimestamp = System.currentTimeMillis(),
              followUpDateString = normalizedFollowUpDate.orEmpty()
            )
          )
        },
        confirmLabel = "Log Check-In",
        confirmEnabled = summary.isNotBlank() &&
          !isFollowUpDateError &&
          ((!isExternalTarget && selectedPersonId.isNotBlank()) || (isExternalTarget && selectedContactId.isNotBlank())),
        confirmTestTag = "rel_interaction_save_button"
      )
    }
  ) {
    Column(
      modifier = Modifier.fillMaxWidth(),
      verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          FilterChip(
            selected = !isExternalTarget,
            onClick = { isExternalTarget = false },
            label = { Text("Family & Bonds") }
          )
          FilterChip(
            selected = isExternalTarget,
            onClick = { isExternalTarget = true },
            label = { Text("External Contact") }
          )
        }

        if (!isExternalTarget) {
          if (people.isEmpty()) {
            Text(
              text = "Add a family member or bond first before logging a family check-in.",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant
            )
          } else {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
              people.forEach { person ->
                FilterChip(
                  selected = selectedPersonId == person.id,
                  onClick = { selectedPersonId = person.id },
                  label = { Text(person.displayName) }
                )
              }
            }
          }
        } else {
          if (externalContacts.isEmpty()) {
            Text(
              text = "Add an external contact first before logging an external network check-in.",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant
            )
          } else {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
              externalContacts.forEach { contact ->
                FilterChip(
                  selected = selectedContactId == contact.id,
                  onClick = { selectedContactId = contact.id },
                  label = { Text(contact.fullName) }
                )
              }
            }
          }
        }

        Text("How did you connect?", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
          InteractionChannel.entries.forEach { ch ->
            FilterChip(
              selected = channel == ch,
              onClick = { channel = ch },
              label = { Text(ch.displayName) }
            )
          }
        }

        OutlinedTextField(
          value = summary,
          onValueChange = { summary = it },
          label = { Text("Summary *") },
          placeholder = { Text("e.g., Sunday video call with kids") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("rel_interaction_summary_input")
        )

        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween
        ) {
          Text("Connection Quality", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
          Row {
            (1..5).forEach { score ->
              IconButton(
                onClick = { moodRating = score },
                modifier = Modifier.minimumInteractiveComponentSize()
              ) {
                Icon(
                  imageVector = if (score <= moodRating) Icons.Filled.Star else Icons.Outlined.StarOutline,
                  contentDescription = "Mood $score of 5",
                  tint = if (score <= moodRating) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
                )
              }
            }
          }
        }

        OutlinedTextField(
          value = followUpDate,
          onValueChange = { followUpDate = it },
          label = { Text("Next Follow-Up Date (optional)") },
          placeholder = { Text("YYYY-MM-DD") },
          isError = isFollowUpDateError,
          supportingText = if (isFollowUpDateError) {
            { Text("Use YYYY-MM-DD (e.g., 2026-12-15)") }
          } else null,
          singleLine = true,
          modifier = Modifier.fillMaxWidth()
        )

        OutlinedTextField(
          value = notes,
          onValueChange = { notes = it },
          label = { Text("Conversation Notes & Takeaways") },
          maxLines = 3,
          modifier = Modifier.fillMaxWidth()
        )
      }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RelationshipMilestoneDialog(
  people: List<RelationshipPerson>,
  existing: RelationshipMilestone?,
  onDismiss: () -> Unit,
  onSave: (RelationshipMilestone) -> Unit
) {
  var title by remember(existing) { mutableStateOf(existing?.title.orEmpty()) }
  var milestoneType by remember(existing) { mutableStateOf(existing?.milestoneType ?: MilestoneType.ANNIVERSARY) }
  var selectedPersonId by remember(existing, people) {
    mutableStateOf(existing?.personId ?: people.firstOrNull()?.id.orEmpty())
  }
  var dateString by remember(existing) {
    mutableStateOf(existing?.dateString?.ifBlank { todayIsoDateCompat() } ?: todayIsoDateCompat())
  }
  var isRecurringYearly by remember(existing) { mutableStateOf(existing?.isRecurringYearly ?: true) }
  var reminderDaysText by remember(existing) { mutableStateOf((existing?.reminderDaysBefore ?: 7).toString()) }
  var includeGift by remember(existing) { mutableStateOf(existing?.includeGift ?: true) }
  var careActionType by remember(existing) { mutableStateOf(existing?.careActionType ?: CareChannel.WHATSAPP) }
  var giftStatus by remember(existing) { mutableStateOf(existing?.giftStatus ?: GiftStatus.NONE) }
  var notes by remember(existing) { mutableStateOf(existing?.notes.orEmpty()) }
  val normalizedMilestoneDate = remember(dateString) {
    RelationshipEngine.normalizeAndValidateIsoDate(dateString)
  }
  val isMilestoneDateError = dateString.isNotBlank() && normalizedMilestoneDate == null

  AdaptiveFormDialog(
    onDismissRequest = onDismiss,
    title = if (existing == null) "Add Family Milestone" else "Edit Milestone",
    footer = {
      AdaptiveDialogActionFooter(
        onCancel = onDismiss,
        onConfirm = {
          val validDate = normalizedMilestoneDate ?: return@AdaptiveDialogActionFooter
          if (title.isBlank()) return@AdaptiveDialogActionFooter
          val personName = people.firstOrNull { it.id == selectedPersonId }?.displayName.orEmpty()
          val saved = (existing ?: RelationshipMilestone(title = title.trim(), dateString = validDate)).copy(
            personId = selectedPersonId,
            personName = personName,
            title = title.trim(),
            milestoneType = milestoneType,
            dateString = validDate,
            isRecurringYearly = isRecurringYearly,
            reminderDaysBefore = reminderDaysText.toIntOrNull()?.coerceIn(0, 90) ?: 7,
            includeGift = includeGift,
            careActionType = careActionType,
            giftStatus = if (includeGift) giftStatus else GiftStatus.NONE,
            notes = notes.trim()
          )
          onSave(saved)
        },
        confirmLabel = "Save Milestone",
        confirmEnabled = title.isNotBlank() && normalizedMilestoneDate != null,
        confirmTestTag = "rel_milestone_save_button"
      )
    }
  ) {
    Column(
      modifier = Modifier.fillMaxWidth(),
      verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        OutlinedTextField(
          value = title,
          onValueChange = { title = it },
          label = { Text("Milestone Title *") },
          placeholder = { Text("e.g., Wedding Anniversary, Graduation") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("rel_milestone_title_input")
        )

        Text("Milestone Type", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
          MilestoneType.entries.forEach { type ->
            FilterChip(
              selected = milestoneType == type,
              onClick = { milestoneType = type },
              label = { Text(type.displayName) }
            )
          }
        }

        if (people.isNotEmpty()) {
          Text("Person", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
          FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            people.forEach { person ->
              FilterChip(
                selected = selectedPersonId == person.id,
                onClick = { selectedPersonId = person.id },
                label = { Text(person.displayName) }
              )
            }
          }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          OutlinedTextField(
            value = dateString,
            onValueChange = { dateString = it },
            label = { Text("Date (YYYY-MM-DD) *") },
            isError = isMilestoneDateError,
            supportingText = if (isMilestoneDateError) {
              { Text("Use YYYY-MM-DD") }
            } else null,
            singleLine = true,
            modifier = Modifier.weight(1.3f)
          )
          OutlinedTextField(
            value = reminderDaysText,
            onValueChange = { reminderDaysText = it.filter { ch -> ch.isDigit() } },
            label = { Text("Remind (days)") },
            singleLine = true,
            modifier = Modifier.weight(0.7f)
          )
        }

        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween
        ) {
          Text("Repeat every year", style = MaterialTheme.typography.bodyMedium)
          Switch(checked = isRecurringYearly, onCheckedChange = { isRecurringYearly = it })
        }

        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween
        ) {
          Text("Include gift in yearly gift count", style = MaterialTheme.typography.bodyMedium)
          Switch(checked = includeGift, onCheckedChange = { includeGift = it })
        }

        Text("Preferred Care Action", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
          listOf(CareChannel.WHATSAPP, CareChannel.EMAIL, CareChannel.INSTAGRAM, CareChannel.CALL, CareChannel.GIFT_AND_MESSAGE)
            .forEach { ch ->
              FilterChip(
                selected = careActionType == ch,
                onClick = { careActionType = ch },
                label = { Text(ch.shortLabel) }
              )
            }
        }

        if (includeGift) {
          Text("Gift Status", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
          FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            GiftStatus.entries.forEach { st ->
              FilterChip(
                selected = giftStatus == st,
                onClick = { giftStatus = st },
                label = { Text(st.displayName) }
              )
            }
          }
        }

        OutlinedTextField(
          value = notes,
          onValueChange = { notes = it },
          label = { Text("Plans & Celebration Notes") },
          maxLines = 3,
          modifier = Modifier.fillMaxWidth()
        )
      }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ExternalContactEditorDialog(
  existing: ExternalContact?,
  onDismiss: () -> Unit,
  onSave: (ExternalContact) -> Unit
) {
  var fullName by remember(existing) { mutableStateOf(existing?.fullName.orEmpty()) }
  var organization by remember(existing) { mutableStateOf(existing?.organization.orEmpty()) }
  var roleOrSpecialty by remember(existing) { mutableStateOf(existing?.roleOrSpecialty.orEmpty()) }
  var category by remember(existing) { mutableStateOf(existing?.category ?: RelationshipCategory.COMMUNITY) }
  var isEmergency by remember(existing) { mutableStateOf(existing?.isEmergencyContact ?: false) }
  var phone by remember(existing) { mutableStateOf(existing?.phone.orEmpty()) }
  var whatsappNumber by remember(existing) { mutableStateOf(existing?.whatsappNumber.orEmpty()) }
  var email by remember(existing) { mutableStateOf(existing?.email.orEmpty()) }
  var instagramHandle by remember(existing) { mutableStateOf(existing?.instagramHandle.orEmpty()) }
  var preferredCareChannel by remember(existing) { mutableStateOf(existing?.preferredCareChannel ?: CareChannel.WHATSAPP) }
  var address by remember(existing) { mutableStateOf(existing?.address.orEmpty()) }
  var checkInFrequency by remember(existing) { mutableStateOf(existing?.checkInFrequency ?: CheckInFrequency.MONTHLY) }
  var nextFollowUpDate by remember(existing) { mutableStateOf(existing?.nextFollowUpDateString.orEmpty()) }
  var tagsText by remember(existing) { mutableStateOf(existing?.tags?.joinToString(", ").orEmpty()) }
  var notes by remember(existing) { mutableStateOf(existing?.notes.orEmpty()) }
  var giftEligible by remember(existing) { mutableStateOf(existing?.giftEligible ?: false) }
  var giftAllocationPercentText by remember(existing) {
    mutableStateOf(
      existing?.giftAllocationPercent?.takeIf { it > 0.0 }?.let {
        if (it % 1.0 == 0.0) it.toInt().toString() else String.format(Locale.US, "%.1f", it)
      }.orEmpty()
    )
  }
  var giftsPerYearOverrideText by remember(existing) {
    mutableStateOf(existing?.giftsPerYearOverride?.takeIf { it > 0 }?.toString().orEmpty())
  }
  var giftIdeas by remember(existing) { mutableStateOf(existing?.giftIdeas.orEmpty()) }
  var giftStatus by remember(existing) { mutableStateOf(existing?.giftStatus ?: GiftStatus.NONE) }
  val normalizedContactFollowUp = remember(nextFollowUpDate) {
    if (nextFollowUpDate.isBlank()) "" else RelationshipEngine.normalizeAndValidateIsoDate(nextFollowUpDate)
  }
  val isContactFollowUpError = nextFollowUpDate.isNotBlank() && normalizedContactFollowUp == null

  AdaptiveFormDialog(
    onDismissRequest = onDismiss,
    title = if (existing == null) "Add External Contact" else "Edit ${existing.fullName}",
    footer = {
      AdaptiveDialogActionFooter(
        onCancel = onDismiss,
        onConfirm = {
          val cleanName = fullName.trim()
          if (cleanName.isBlank() || isContactFollowUpError) return@AdaptiveDialogActionFooter
          val parsedTags = tagsText.split(",").map { it.trim() }.filter { it.isNotBlank() }.distinct()
          val parsedPct = kotlin.math.round((giftAllocationPercentText.toDoubleOrNull() ?: 0.0).coerceIn(0.0, 100.0) * 10.0) / 10.0
          val parsedGifts = (giftsPerYearOverrideText.toIntOrNull() ?: 0).coerceIn(0, 50)
          val saved = (existing ?: ExternalContact(fullName = cleanName)).copy(
            fullName = cleanName,
            organization = organization.trim(),
            roleOrSpecialty = roleOrSpecialty.trim(),
            category = category,
            isEmergencyContact = isEmergency,
            phone = phone.trim(),
            whatsappNumber = whatsappNumber.trim(),
            email = email.trim(),
            instagramHandle = instagramHandle.trim().removePrefix("@"),
            preferredCareChannel = preferredCareChannel,
            address = address.trim(),
            checkInFrequency = checkInFrequency,
            nextFollowUpDateString = normalizedContactFollowUp.orEmpty(),
            tags = parsedTags,
            giftEligible = giftEligible,
            giftAllocationPercent = if (giftEligible) parsedPct else 0.0,
            giftsPerYearOverride = parsedGifts,
            giftIdeas = giftIdeas.trim(),
            giftStatus = if (giftEligible) giftStatus else GiftStatus.NONE,
            notes = notes.trim()
          )
          onSave(saved)
        },
        confirmLabel = "Save Contact",
        confirmEnabled = fullName.isNotBlank() && !isContactFollowUpError,
        confirmTestTag = "rel_contact_save_button"
      )
    }
  ) {
    Column(
      modifier = Modifier.fillMaxWidth(),
      verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        OutlinedTextField(
          value = fullName,
          onValueChange = { fullName = it },
          label = { Text("Full Name *") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("rel_contact_name_input")
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          OutlinedTextField(
            value = organization,
            onValueChange = { organization = it },
            label = { Text("Organization") },
            placeholder = { Text("Clinic, School") },
            singleLine = true,
            modifier = Modifier.weight(1f)
          )
          OutlinedTextField(
            value = roleOrSpecialty,
            onValueChange = { roleOrSpecialty = it },
            label = { Text("Role / Specialty") },
            placeholder = { Text("Pediatrician, Sitter") },
            singleLine = true,
            modifier = Modifier.weight(1f)
          )
        }

        Text("Network Category", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          listOf(
            RelationshipCategory.FRIEND,
            RelationshipCategory.COMMUNITY,
            RelationshipCategory.PROFESSIONAL
          ).forEach { cat ->
            FilterChip(
              selected = category == cat,
              onClick = { category = cat },
              label = { Text(cat.shortLabel) }
            )
          }
        }

        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween
        ) {
          Text("Emergency / Trusted Contact", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
          Switch(checked = isEmergency, onCheckedChange = { isEmergency = it })
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          OutlinedTextField(
            value = phone,
            onValueChange = { phone = it },
            label = { Text("Phone") },
            singleLine = true,
            modifier = Modifier.weight(1f)
          )
          OutlinedTextField(
            value = whatsappNumber,
            onValueChange = { whatsappNumber = it },
            label = { Text("WhatsApp #") },
            singleLine = true,
            modifier = Modifier.weight(1f)
          )
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          OutlinedTextField(
            value = email,
            onValueChange = { email = it },
            label = { Text("Email") },
            singleLine = true,
            modifier = Modifier.weight(1f)
          )
          OutlinedTextField(
            value = instagramHandle,
            onValueChange = { instagramHandle = it },
            label = { Text("Instagram @") },
            placeholder = { Text("@handle") },
            singleLine = true,
            modifier = Modifier.weight(1f)
          )
        }

        Text("Preferred Outreach Channel", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
          listOf(CareChannel.WHATSAPP, CareChannel.EMAIL, CareChannel.INSTAGRAM, CareChannel.CALL)
            .forEach { ch ->
              FilterChip(
                selected = preferredCareChannel == ch,
                onClick = { preferredCareChannel = ch },
                label = { Text(ch.shortLabel) }
              )
            }
        }

        OutlinedTextField(
          value = address,
          onValueChange = { address = it },
          label = { Text("Address / Office") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth()
        )

        Text("Follow-Up Cadence", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
          CheckInFrequency.entries.forEach { freq ->
            FilterChip(
              selected = checkInFrequency == freq,
              onClick = { checkInFrequency = freq },
              label = { Text(freq.displayName) }
            )
          }
        }

        OutlinedTextField(
          value = nextFollowUpDate,
          onValueChange = { nextFollowUpDate = it },
          label = { Text("Next Follow-Up Date (YYYY-MM-DD)") },
          placeholder = { Text("YYYY-MM-DD") },
          isError = isContactFollowUpError,
          supportingText = if (isContactFollowUpError) {
            { Text("Use YYYY-MM-DD (e.g., 2026-12-15)") }
          } else null,
          singleLine = true,
          modifier = Modifier.fillMaxWidth()
        )

        OutlinedTextField(
          value = tagsText,
          onValueChange = { tagsText = it },
          label = { Text("Tags (comma separated)") },
          placeholder = { Text("Doctor, Emergency, Babysitter, Neighbor") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth()
        )

        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween
        ) {
          Text("Include in Annual Gift Budget", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
          Switch(checked = giftEligible, onCheckedChange = { giftEligible = it })
        }

        if (giftEligible) {
          Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
              value = giftAllocationPercentText,
              onValueChange = { giftAllocationPercentText = it },
              label = { Text("Gift Share (%)") },
              keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
              singleLine = true,
              modifier = Modifier.weight(1f)
            )
            OutlinedTextField(
              value = giftsPerYearOverrideText,
              onValueChange = { giftsPerYearOverrideText = it.filter { ch -> ch.isDigit() } },
              label = { Text("Gifts/Yr") },
              keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
              singleLine = true,
              modifier = Modifier.weight(1f)
            )
          }
          OutlinedTextField(
            value = giftIdeas,
            onValueChange = { giftIdeas = it },
            label = { Text("Gift Ideas") },
            maxLines = 2,
            modifier = Modifier.fillMaxWidth()
          )
        }

        OutlinedTextField(
          value = notes,
          onValueChange = { notes = it },
          label = { Text("Notes & Hours") },
          maxLines = 3,
          modifier = Modifier.fillMaxWidth()
        )
      }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CareMessageComposerDialog(
  request: RelationshipDialogRequest.OpenCareComposer,
  onDismiss: () -> Unit,
  onLaunchAndMaybeLog: (channel: CareChannel, recipient: String, subject: String, message: String, autoLog: Boolean) -> Unit
) {
  var selectedChannel by remember(request) {
    mutableStateOf(
      if (request.initialChannel in listOf(CareChannel.WHATSAPP, CareChannel.EMAIL, CareChannel.INSTAGRAM, CareChannel.CALL)) {
        request.initialChannel
      } else CareChannel.WHATSAPP
    )
  }
  val initialDraft = remember(request, selectedChannel) {
    CareOutreachHelper.buildCareMessage(
      personName = request.displayName,
      occasionTitle = request.occasionTitle,
      milestoneType = request.milestoneType,
      yearsCount = request.yearsCount,
      channel = selectedChannel,
      preferencesNotes = request.preferencesNotes,
      giftIdeas = request.giftIdeas,
      daysUntil = request.daysUntil
    )
  }
  var recipientValue by remember(request, selectedChannel) {
    mutableStateOf(
      when (selectedChannel) {
        CareChannel.WHATSAPP -> request.whatsappNumber.ifBlank { request.phone }
        CareChannel.EMAIL -> request.email
        CareChannel.INSTAGRAM -> request.instagramHandle
        CareChannel.CALL -> request.phone.ifBlank { request.whatsappNumber }
        else -> ""
      }
    )
  }
  var subjectText by remember(request, selectedChannel) { mutableStateOf(initialDraft.subject) }
  var messageText by remember(request, selectedChannel) { mutableStateOf(initialDraft.body) }
  var autoLogCheckIn by remember { mutableStateOf(true) }

  AdaptiveFormDialog(
    onDismissRequest = onDismiss,
    title = "Care Outreach • ${request.displayName}",
    footer = {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically
      ) {
        OutlinedButton(
          onClick = onDismiss,
          modifier = Modifier
            .weight(1f)
            .heightIn(min = 48.dp)
            .testTag("dialog_cancel_button"),
          shape = RoundedCornerShape(14.dp)
        ) {
          Text("Cancel", maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
        }
        Button(
          onClick = {
            onLaunchAndMaybeLog(
              selectedChannel,
              recipientValue.trim(),
              subjectText.trim(),
              messageText.trim(),
              autoLogCheckIn
            )
          },
          modifier = Modifier
            .weight(1.25f)
            .heightIn(min = 48.dp)
            .testTag("care_composer_launch_button"),
          shape = RoundedCornerShape(14.dp)
        ) {
          Icon(
            imageVector = when (selectedChannel) {
              CareChannel.EMAIL -> Icons.Filled.Email
              CareChannel.CALL -> Icons.Filled.Call
              CareChannel.INSTAGRAM -> Icons.Filled.Share
              else -> Icons.Filled.Forum
            },
            contentDescription = null,
            modifier = Modifier.size(16.dp)
          )
          Spacer(modifier = Modifier.width(6.dp))
          Text(
            "Open ${selectedChannel.shortLabel}",
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis
          )
        }
      }
    }
  ) {
    Column(
      modifier = Modifier.fillMaxWidth(),
      verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        if (request.occasionTitle.isNotBlank()) {
          Surface(
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
            modifier = Modifier.fillMaxWidth()
          ) {
            Text(
              text = request.occasionTitle + if (request.daysUntil == 0) " • Today" else if (request.daysUntil > 0) " • In ${request.daysUntil}d" else "",
              style = MaterialTheme.typography.labelLarge,
              fontWeight = FontWeight.SemiBold,
              modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
            )
          }
        }

        Text("Channel", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
          listOf(CareChannel.WHATSAPP, CareChannel.EMAIL, CareChannel.INSTAGRAM, CareChannel.CALL).forEach { ch ->
            FilterChip(
              selected = selectedChannel == ch,
              onClick = { selectedChannel = ch },
              label = { Text(ch.shortLabel) },
              modifier = Modifier.testTag("care_channel_chip_${ch.name.lowercase()}")
            )
          }
        }

        OutlinedTextField(
          value = recipientValue,
          onValueChange = { recipientValue = it },
          label = {
            Text(
              when (selectedChannel) {
                CareChannel.WHATSAPP -> "WhatsApp Number"
                CareChannel.EMAIL -> "Email Address"
                CareChannel.INSTAGRAM -> "Instagram @handle"
                CareChannel.CALL -> "Phone Number"
                else -> "Recipient"
              }
            )
          },
          placeholder = {
            Text(
              when (selectedChannel) {
                CareChannel.WHATSAPP, CareChannel.CALL -> "+1 555 019 2834"
                CareChannel.EMAIL -> "name@example.com"
                CareChannel.INSTAGRAM -> "@username"
                else -> ""
              }
            )
          },
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("care_composer_recipient_input")
        )

        if (selectedChannel == CareChannel.EMAIL) {
          OutlinedTextField(
            value = subjectText,
            onValueChange = { subjectText = it },
            label = { Text("Email Subject") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth().testTag("care_composer_subject_input")
          )
        }

        OutlinedTextField(
          value = messageText,
          onValueChange = { messageText = it },
          label = {
            Text(
              if (selectedChannel == CareChannel.CALL) "Call Talking Points (optional)"
              else if (selectedChannel == CareChannel.INSTAGRAM) "Care Message (copied to clipboard on open)"
              else "Care Message"
            )
          },
          minLines = 3,
          maxLines = 6,
          modifier = Modifier.fillMaxWidth().testTag("care_composer_message_input")
        )

        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Text("Log this outreach as check-in", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
            Text("Updates last contacted & history", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
          }
          Switch(
            checked = autoLogCheckIn,
            onCheckedChange = { autoLogCheckIn = it },
            modifier = Modifier.testTag("care_composer_autolog_switch")
          )
        }
      }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun GiftCareSheetDialog(
  request: RelationshipDialogRequest.OpenGiftSheet,
  giftPlan: GiftBudgetPlan,
  currencySymbol: String,
  initialGiftIdeas: String,
  initialGiftStatus: GiftStatus,
  initialIncludeGift: Boolean,
  onSaveGiftDetails: (giftIdeas: String, giftStatus: GiftStatus, includeGift: Boolean) -> Unit,
  onOpenBudgetPlanner: () -> Unit,
  onDismiss: () -> Unit
) {
  val allocation = giftPlan.allocations.firstOrNull {
    it.targetId == request.targetId && it.isExternalContact == request.isExternalContact
  }
  var giftIdeas by remember(request, initialGiftIdeas) { mutableStateOf(initialGiftIdeas) }
  var giftStatus by remember(request, initialGiftStatus) { mutableStateOf(initialGiftStatus) }
  var includeGift by remember(request, initialIncludeGift) { mutableStateOf(initialIncludeGift) }

  AdaptiveFormDialog(
    onDismissRequest = onDismiss,
    title = "Gift Plan • ${request.displayName}",
    footer = {
      AdaptiveDialogActionFooter(
        onCancel = onDismiss,
        onConfirm = {
          onSaveGiftDetails(giftIdeas.trim(), giftStatus, includeGift)
          onDismiss()
        },
        cancelLabel = "Close",
        confirmLabel = "Save Gift Plan",
        confirmTestTag = "gift_sheet_save_button"
      )
    }
  ) {
    Column(
      modifier = Modifier.fillMaxWidth(),
      verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        if (request.occasionTitle.isNotBlank()) {
          Text(
            text = request.occasionTitle,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.primary,
            fontWeight = FontWeight.SemiBold
          )
        }

        Surface(
          shape = RoundedCornerShape(14.dp),
          color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f),
          modifier = Modifier.fillMaxWidth()
        ) {
          Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
          ) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween
            ) {
              Text("Share of Yearly Budget", style = MaterialTheme.typography.bodySmall)
              Text(
                text = CareOutreachHelper.formatPercentLabel(allocation?.sharePercent ?: 0.0),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold
              )
            }
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween
            ) {
              Text("Annual Allowance", style = MaterialTheme.typography.bodySmall)
              Text(
                text = CareOutreachHelper.formatGiftAmount(allocation?.annualGiftAllowanceCents ?: 0, currencySymbol),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold
              )
            }
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween
            ) {
              Text("Gifts This Year", style = MaterialTheme.typography.bodySmall)
              Text(
                text = "${allocation?.yearlyGiftsCount ?: 0} gift(s)",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold
              )
            }
            HorizontalDivider()
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically
            ) {
              Text("Recommended Per Gift", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
              Text(
                text = CareOutreachHelper.formatGiftAmount(allocation?.perGiftAmountCents ?: 0, currencySymbol),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.ExtraBold,
                color = MaterialTheme.colorScheme.primary
              )
            }
          }
        }

        if (request.milestoneId != null) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
          ) {
            Text("Include gift for this milestone", style = MaterialTheme.typography.bodyMedium)
            Switch(checked = includeGift, onCheckedChange = { includeGift = it })
          }
        }

        OutlinedTextField(
          value = giftIdeas,
          onValueChange = { giftIdeas = it },
          label = { Text("Gift Ideas & Wishlist Notes") },
          placeholder = { Text("Book, favorite tea, dinner voucher...") },
          minLines = 2,
          maxLines = 4,
          modifier = Modifier.fillMaxWidth().testTag("gift_sheet_ideas_input")
        )

        Text("Gift Status", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
          GiftStatus.entries.forEach { st ->
            FilterChip(
              selected = giftStatus == st,
              onClick = { giftStatus = st },
              label = { Text(st.displayName) },
              modifier = Modifier.testTag("gift_status_chip_${st.name.lowercase()}")
            )
          }
        }

        OutlinedButton(
          onClick = {
            onDismiss()
            onOpenBudgetPlanner()
          },
          modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize().testTag("gift_sheet_open_planner_button")
        ) {
          Text("Adjust % in Annual Gift Planner")
        }
      }
  }
}

@Composable
fun GiftBudgetPlannerDialog(
  giftPlan: GiftBudgetPlan,
  currencySymbol: String,
  onUpdateAnnualBudgetCents: (Int) -> Unit,
  onUpdatePersonGiftShare: (personId: String, sharePercent: Double, giftsPerYearOverride: Int?, giftEligible: Boolean?) -> Unit,
  onUpdateContactGiftShare: (contactId: String, sharePercent: Double, giftsPerYearOverride: Int?, giftEligible: Boolean?) -> Unit,
  onAutoBalance: () -> Unit,
  onSplitEqually: () -> Unit,
  onDismiss: () -> Unit
) {
  var annualBudgetText by remember(giftPlan.annualBudgetCents) {
    mutableStateOf((giftPlan.annualBudgetCents / 100).toString())
  }
  val progress = (giftPlan.totalAllocatedPercent / 100.0).toFloat().coerceIn(0f, 1f)
  val statusColor = when {
    giftPlan.isBalancedExact -> Color(0xFF10B981)
    giftPlan.isOverAllocated -> Color(0xFFEF4444)
    else -> Color(0xFFF59E0B)
  }

  AdaptiveFormDialog(
    onDismissRequest = onDismiss,
    title = "Annual Gift Budget Planner",
    footer = {
      Button(
        onClick = onDismiss,
        modifier = Modifier
          .fillMaxWidth()
          .heightIn(min = 48.dp)
          .testTag("gift_planner_done_button"),
        shape = RoundedCornerShape(14.dp)
      ) {
        Text("Done", maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
      }
    }
  ) {
    Column(
      modifier = Modifier.fillMaxWidth(),
      verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalAlignment = Alignment.CenterVertically
        ) {
          OutlinedTextField(
            value = annualBudgetText,
            onValueChange = { annualBudgetText = it.filter { ch -> ch.isDigit() } },
            label = { Text("Annual Gift Budget ($currencySymbol)") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            singleLine = true,
            modifier = Modifier.weight(1f).testTag("gift_planner_budget_input")
          )
          Button(
            onClick = {
              val dollars = annualBudgetText.toIntOrNull() ?: 0
              onUpdateAnnualBudgetCents(dollars * 100)
            },
            modifier = Modifier.minimumInteractiveComponentSize().testTag("gift_planner_save_budget_button")
          ) {
            Text("Set")
          }
        }

        Surface(
          shape = RoundedCornerShape(12.dp),
          color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
          modifier = Modifier.fillMaxWidth()
        ) {
          Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically
            ) {
              Text(
                text = "Allocated: ${CareOutreachHelper.formatPercentLabel(giftPlan.totalAllocatedPercent)} / 100%",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = statusColor
              )
              Text(
                text = "${giftPlan.totalGiftsThisYear} gifts/yr",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
              )
            }
            LinearProgressIndicator(
              progress = { progress },
              color = statusColor,
              modifier = Modifier.fillMaxWidth()
            )
            Text(
              text = when {
                giftPlan.isBalancedExact ->
                  "Balanced to 100% (${CareOutreachHelper.formatGiftAmount(giftPlan.totalAllocatedCents, currencySymbol)})."
                giftPlan.isOverAllocated ->
                  "Over by ${CareOutreachHelper.formatPercentLabel(-giftPlan.unallocatedPercent)} — tap Auto-Balance 100%."
                else ->
                  "${CareOutreachHelper.formatPercentLabel(giftPlan.unallocatedPercent)} (${CareOutreachHelper.formatGiftAmount(giftPlan.unallocatedCents, currencySymbol)}) unallocated."
              },
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
              FilledTonalButtonCompat(
                onClick = onAutoBalance,
                label = "Auto-Balance 100%",
                modifier = Modifier.weight(1f).testTag("gift_planner_autobalance_button")
              )
              OutlinedButton(
                onClick = onSplitEqually,
                modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("gift_planner_split_button")
              ) {
                Text("Equal Split", maxLines = 1)
              }
            }
          }
        }

        if (giftPlan.allocations.isEmpty()) {
          Text(
            text = "Mark family members or contacts as gift-eligible to plan their yearly gift amounts.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
          )
        } else {
          giftPlan.allocations.forEach { item ->
            var shareText by remember(item.targetId, item.sharePercent) {
              mutableStateOf(
                if (item.sharePercent % 1.0 == 0.0) item.sharePercent.toInt().toString()
                else String.format(Locale.US, "%.1f", item.sharePercent)
              )
            }
            var giftsText by remember(item.targetId, item.yearlyGiftsCount) {
              mutableStateOf(item.yearlyGiftsCount.toString())
            }
            Surface(
              shape = RoundedCornerShape(12.dp),
              color = MaterialTheme.colorScheme.surface,
              tonalElevation = 1.dp,
              modifier = Modifier.fillMaxWidth()
            ) {
              Column(
                modifier = Modifier.padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
              ) {
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.SpaceBetween,
                  verticalAlignment = Alignment.CenterVertically
                ) {
                  Column(modifier = Modifier.weight(1f)) {
                    Text(item.displayName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Text(
                      text = "${CareOutreachHelper.formatGiftAmount(item.annualGiftAllowanceCents, currencySymbol)}/yr • " +
                        "${CareOutreachHelper.formatGiftAmount(item.perGiftAmountCents, currencySymbol)} per gift",
                      style = MaterialTheme.typography.labelSmall,
                      color = MaterialTheme.colorScheme.primary,
                      fontWeight = FontWeight.SemiBold
                    )
                  }
                  Switch(
                    checked = item.giftEligible,
                    onCheckedChange = { nextEligible ->
                      if (item.isExternalContact) {
                        onUpdateContactGiftShare(item.targetId, item.sharePercent, null, nextEligible)
                      } else {
                        onUpdatePersonGiftShare(item.targetId, item.sharePercent, null, nextEligible)
                      }
                    }
                  )
                }
                if (item.giftEligible) {
                  Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                  ) {
                    OutlinedTextField(
                      value = shareText,
                      onValueChange = { shareText = it },
                      label = { Text("Share %") },
                      keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                      singleLine = true,
                      modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                      value = giftsText,
                      onValueChange = { giftsText = it.filter { ch -> ch.isDigit() } },
                      label = { Text("Gifts/yr") },
                      keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                      singleLine = true,
                      modifier = Modifier.weight(0.8f)
                    )
                    OutlinedButton(
                      onClick = {
                        val pct = shareText.toDoubleOrNull() ?: item.sharePercent
                        val gCount = giftsText.toIntOrNull()?.coerceIn(1, 50)
                        if (item.isExternalContact) {
                          onUpdateContactGiftShare(item.targetId, pct, gCount, true)
                        } else {
                          onUpdatePersonGiftShare(item.targetId, pct, gCount, true)
                        }
                      },
                      modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                      Text("Apply")
                    }
                  }
                }
              }
            }
          }
        }
      }
  }
}

@Composable
private fun FilledTonalButtonCompat(
  onClick: () -> Unit,
  label: String,
  modifier: Modifier = Modifier
) {
  Button(
    onClick = onClick,
    modifier = modifier.minimumInteractiveComponentSize()
  ) {
    Icon(Icons.Filled.AutoFixHigh, contentDescription = null, modifier = Modifier.size(16.dp))
    Spacer(modifier = Modifier.width(4.dp))
    Text(label, maxLines = 1)
  }
}
