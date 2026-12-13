package com.example.familyos.ui.screens

import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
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
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.familyos.ui.components.SafeAreaDialogHost
import com.example.familyos.domain.EmergencyPosterRenderer
import com.example.familyos.model.DrillCadence
import com.example.familyos.model.DrillScheduleRule
import com.example.familyos.domain.NationalSafetyAndRightsCatalog
import com.example.familyos.model.CivicRightsScenarioType
import com.example.familyos.model.EmergencyAiUiState
import com.example.familyos.model.EmergencyPosterType
import com.example.familyos.model.EmergencyPosterUiState
import com.example.familyos.model.EmergencyReadinessSnapshot
import com.example.familyos.model.EmergencyScenario
import com.example.familyos.model.ExternalContact
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

// =============================================================================
// TAB 5: Scheduled & Surprise Drills + Printable Posters Hub
// =============================================================================

@Composable
fun EmergencyScheduleAndPostersTab(
  snapshot: EmergencyReadinessSnapshot,
  onSaveRule: (DrillScheduleRule) -> Unit,
  onDeleteRule: (String) -> Unit,
  onTriggerSurpriseDrill: () -> Unit,
  onOpenPosterStudio: (EmergencyPosterType, String?) -> Unit,
  onOpenPrintCenter: () -> Unit
) {
  var editingRule by remember { mutableStateOf<DrillScheduleRule?>(null) }
  val dateFmt = remember { SimpleDateFormat("EEE, MMM d • h:mm a", Locale.getDefault()) }

  Column(
    modifier = Modifier.fillMaxWidth(),
    verticalArrangement = Arrangement.spacedBy(14.dp)
  ) {
    // Surprise Practice Drill Card
    Card(
      colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.72f)),
      shape = RoundedCornerShape(20.dp),
      modifier = Modifier.fillMaxWidth()
    ) {
      Column(
        modifier = Modifier.padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
      ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          Icon(Icons.Default.Shuffle, contentDescription = null, tint = MaterialTheme.colorScheme.onTertiaryContainer)
          Text(
            text = "Surprise Practice Drill",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onTertiaryContainer
          )
        }
        Text(
          text = "Real muscle memory shines when drills happen unexpectedly. Launch a calm, clearly labeled random practice drill right now!",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onTertiaryContainer
        )
        Button(
          onClick = onTriggerSurpriseDrill,
          modifier = Modifier
            .fillMaxWidth()
            .testTag("schedule_surprise_drill_button"),
          shape = RoundedCornerShape(14.dp)
        ) {
          Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(Modifier.width(6.dp))
          Text("Launch Random Surprise Drill Now")
        }
      }
    }

    // Printable Wall Posters & Fridge Sheets Section
    Text("Printable Wall Posters & Fridge Sheets", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
    EmergencyPosterType.entries.forEach { posterType ->
      Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier.fillMaxWidth()
      ) {
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(14.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
          Icon(Icons.Default.Print, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
          Column(modifier = Modifier.weight(1f)) {
            Text(posterType.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            Text(posterType.subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
          }
          FilledTonalButton(
            onClick = { onOpenPosterStudio(posterType, snapshot.scenarios.firstOrNull()?.id) },
            shape = RoundedCornerShape(12.dp)
          ) {
            Text("Studio")
          }
        }
      }
    }
    OutlinedButton(
      onClick = onOpenPrintCenter,
      modifier = Modifier
        .fillMaxWidth()
        .testTag("safety_open_print_center"),
      shape = RoundedCornerShape(14.dp)
    ) {
      Icon(Icons.Default.Print, contentDescription = null, modifier = Modifier.size(18.dp))
      Spacer(Modifier.width(6.dp))
      Text("Open Full FamilyOS Print Center")
    }

    // Recurring Drill Schedule Rules
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically
    ) {
      Text("Recurring Drill Cadence", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
      FilledTonalButton(
        onClick = {
          val sc = snapshot.scenarios.firstOrNull()
          editingRule = DrillScheduleRule(
            id = UUID.randomUUID().toString(),
            scenarioId = sc?.id.orEmpty(),
            scenarioTitle = sc?.title ?: "Family Drill"
          )
        },
        modifier = Modifier.testTag("add_drill_schedule_button"),
        shape = RoundedCornerShape(12.dp)
      ) {
        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
        Text("Schedule")
      }
    }

    snapshot.scheduleRules.forEach { rule ->
      Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier.fillMaxWidth()
      ) {
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(14.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
          Icon(
            imageVector = if (rule.surpriseEnabled) Icons.Default.NotificationsActive else Icons.Default.Alarm,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary
          )
          Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(rule.scenarioTitle, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            Text(
              text = "${rule.cadence.displayName}" + if (rule.surpriseEnabled) " • Surprise Alert ON" else "",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.primary
            )
            if (rule.nextScheduledAtMillis > 0L) {
              Text(
                text = "Next: ${dateFmt.format(Date(rule.nextScheduledAtMillis))}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
              )
            }
          }
          TextButton(onClick = { editingRule = rule }) { Text("Edit") }
          IconButton(
            onClick = { onDeleteRule(rule.id) },
            modifier = Modifier.minimumInteractiveComponentSize()
          ) {
            Icon(Icons.Default.Delete, contentDescription = "Delete schedule", tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(19.dp))
          }
        }
      }
    }

    // Recent Practice Log
    if (snapshot.drillLogs.isNotEmpty()) {
      Text("Recent Drill History", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
      snapshot.drillLogs.take(6).forEach { log ->
        Card(
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
          shape = RoundedCornerShape(14.dp),
          modifier = Modifier.fillMaxWidth()
        ) {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
          ) {
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = log.scenarioTitle + if (log.wasSurpriseDrill) " (Surprise)" else "",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold
              )
              Text(
                text = "${dateFmt.format(Date(log.completedAtMillis))} • ${log.elapsedSeconds}s / ${log.targetSeconds}s",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
              )
            }
            Surface(color = MaterialTheme.colorScheme.primaryContainer, shape = RoundedCornerShape(10.dp)) {
              Text(
                text = "+${log.pointsAwarded} pts",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
              )
            }
          }
        }
      }
    }
  }

  editingRule?.let { rule ->
    DrillScheduleEditorDialog(
      initial = rule,
      scenarios = snapshot.scenarios,
      onDismiss = { editingRule = null },
      onSave = {
        onSaveRule(it)
        editingRule = null
      }
    )
  }
}

@Composable
private fun DrillScheduleEditorDialog(
  initial: DrillScheduleRule,
  scenarios: List<EmergencyScenario>,
  onDismiss: () -> Unit,
  onSave: (DrillScheduleRule) -> Unit
) {
  var scenarioId by remember { mutableStateOf(initial.scenarioId.ifBlank { scenarios.firstOrNull()?.id.orEmpty() }) }
  var cadence by remember { mutableStateOf(initial.cadence) }
  var dayOfWeek by remember { mutableIntStateOf(initial.preferredDayOfWeek.coerceIn(1, 7)) }
  var hour by remember { mutableIntStateOf(initial.preferredHour.coerceIn(7, 21)) }
  var surpriseEnabled by remember { mutableStateOf(initial.surpriseEnabled) }
  var notificationsEnabled by remember { mutableStateOf(initial.notificationsEnabled) }

  val dayLabels = listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun")

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text("Schedule Practice Drill") },
    text = {
      Column(
        modifier = Modifier.verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(10.dp)
      ) {
        Text("Scenario", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
        Row(
          modifier = Modifier.horizontalScroll(rememberScrollState()),
          horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
          scenarios.forEach { sc ->
            FilterChip(
              selected = scenarioId == sc.id,
              onClick = { scenarioId = sc.id },
              label = { Text(sc.title.take(22)) }
            )
          }
        }

        Text("Cadence", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
        Row(
          modifier = Modifier.horizontalScroll(rememberScrollState()),
          horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
          DrillCadence.entries.forEach { c ->
            FilterChip(selected = cadence == c, onClick = { cadence = c }, label = { Text(c.displayName) })
          }
        }

        Text("Preferred Day", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
        Row(
          modifier = Modifier.horizontalScroll(rememberScrollState()),
          horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
          dayLabels.forEachIndexed { idx, lbl ->
            FilterChip(selected = dayOfWeek == idx + 1, onClick = { dayOfWeek = idx + 1 }, label = { Text(lbl) })
          }
        }

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically
        ) {
          Text("Preferred Hour: ${if (hour > 12) "${hour - 12}:00 PM" else "$hour:00 AM"}")
          Row {
            TextButton(onClick = { hour = (hour - 1).coerceAtLeast(7) }) { Text("-1h") }
            TextButton(onClick = { hour = (hour + 1).coerceAtMost(21) }) { Text("+1h") }
          }
        }

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Text("Surprise Practice Mode", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
            Text("Marks alert as a surprise rehearsal", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
          }
          Switch(checked = surpriseEnabled, onCheckedChange = { surpriseEnabled = it })
        }

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically
        ) {
          Text("Reminder Notification", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
          Switch(checked = notificationsEnabled, onCheckedChange = { notificationsEnabled = it })
        }
      }
    },
    confirmButton = {
      Button(onClick = {
        val sc = scenarios.firstOrNull { it.id == scenarioId }
        onSave(
          initial.copy(
            scenarioId = sc?.id ?: scenarioId,
            scenarioTitle = sc?.title ?: initial.scenarioTitle,
            cadence = cadence,
            preferredDayOfWeek = dayOfWeek,
            preferredHour = hour,
            surpriseEnabled = surpriseEnabled,
            notificationsEnabled = notificationsEnabled
          )
        )
      }) { Text("Save Schedule") }
    },
    dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
  )
}

// =============================================================================
// AI Custom Emergency Scenario Builder Dialog (Firebase AI Logic)
// =============================================================================

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AiCustomScenarioBuilderDialog(
  aiState: EmergencyAiUiState,
  onGenerate: (String) -> Unit,
  onSavePreview: (includeSupplies: Boolean) -> Unit,
  onClearState: () -> Unit,
  onDismiss: () -> Unit
) {
  var prompt by remember { mutableStateOf("") }
  var includeSupplies by remember { mutableStateOf(true) }

  val quickIdeas = listOf(
    "Severe peanut allergy reaction & EpiPen response",
    "Backyard pool water safety & rescue call",
    "Wildfire smoke & 10-minute car evacuation with pets",
    "Winter blizzard & multi-day heating outage"
  )

  AlertDialog(
    onDismissRequest = {
      onClearState()
      onDismiss()
    },
    title = {
      Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
        Text("AI Custom Scenario Builder")
      }
    },
    text = {
      Column(
        modifier = Modifier.verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp)
      ) {
        when (aiState) {
          is EmergencyAiUiState.Loading -> {
            Column(
              modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 20.dp),
              horizontalAlignment = Alignment.CenterHorizontally,
              verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
              CircularProgressIndicator()
              Text(
                text = "Crafting timed steps, kid cues, flashcards & quiz for \"${aiState.prompt}\"...",
                style = MaterialTheme.typography.bodyMedium
              )
            }
          }

          is EmergencyAiUiState.Preview -> {
            Text(
              text = aiState.scenario.title,
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.Bold,
              color = MaterialTheme.colorScheme.primary
            )
            Text(aiState.scenario.summary, style = MaterialTheme.typography.bodySmall)
            Text(
              text = "${aiState.scenario.steps.size} timed steps • ${aiState.flashcards.size} flashcards • ${aiState.quizQuestions.size} quiz questions",
              style = MaterialTheme.typography.labelMedium,
              fontWeight = FontWeight.SemiBold
            )
            aiState.scenario.steps.forEachIndexed { idx, s ->
              Text(
                text = "${idx + 1}. ${s.title} (${s.targetSeconds}s) — ${s.kidCue}",
                style = MaterialTheme.typography.bodySmall
              )
            }
            if (aiState.suggestedSupplies.isNotEmpty()) {
              Row(verticalAlignment = Alignment.CenterVertically) {
                Checkbox(checked = includeSupplies, onCheckedChange = { includeSupplies = it })
                Text(
                  text = "Also add ${aiState.suggestedSupplies.size} recommended supplies to Kits",
                  style = MaterialTheme.typography.bodySmall
                )
              }
            }
          }

          is EmergencyAiUiState.Error -> {
            Card(
              colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
              shape = RoundedCornerShape(12.dp)
            ) {
              Text(
                text = aiState.message,
                color = MaterialTheme.colorScheme.onErrorContainer,
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.padding(12.dp)
              )
            }
            OutlinedTextField(
              value = prompt.ifBlank { aiState.lastPrompt },
              onValueChange = { prompt = it },
              label = { Text("Describe your family scenario") },
              modifier = Modifier.fillMaxWidth(),
              minLines = 2
            )
          }

          EmergencyAiUiState.Idle -> {
            Text(
              text = "Describe any situation unique to your home, kids, pets, medical needs, or region. AI will build timed drill steps, kid-friendly roles, spoken prompts, flashcards, and a quiz.",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            OutlinedTextField(
              value = prompt,
              onValueChange = { prompt = it },
              label = { Text("Scenario to train for") },
              placeholder = { Text("e.g. Severe asthma flare-up at home") },
              modifier = Modifier
                .fillMaxWidth()
                .testTag("ai_scenario_prompt_input"),
              minLines = 2
            )
            Text("Quick Ideas", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
            FlowRow(
              horizontalArrangement = Arrangement.spacedBy(6.dp),
              verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
              quickIdeas.forEach { idea ->
                FilterChip(
                  selected = prompt == idea,
                  onClick = { prompt = idea },
                  label = { Text(idea, maxLines = 1) }
                )
              }
            }
          }
        }
      }
    },
    confirmButton = {
      when (aiState) {
        is EmergencyAiUiState.Preview -> {
          Button(
            onClick = {
              onSavePreview(includeSupplies)
              onDismiss()
            },
            modifier = Modifier.testTag("ai_scenario_save_button")
          ) { Text("Save to Safety Hub") }
        }
        is EmergencyAiUiState.Loading -> {}
        else -> {
          Button(
            enabled = prompt.isNotBlank() || (aiState is EmergencyAiUiState.Error && aiState.lastPrompt.isNotBlank()),
            onClick = {
              val targetPrompt = prompt.ifBlank { (aiState as? EmergencyAiUiState.Error)?.lastPrompt.orEmpty() }
              onGenerate(targetPrompt)
            },
            modifier = Modifier.testTag("ai_scenario_generate_button")
          ) { Text("Generate Playbook") }
        }
      }
    },
    dismissButton = {
      TextButton(onClick = {
        onClearState()
        onDismiss()
      }) { Text("Close") }
    }
  )
}

// =============================================================================
// Printable Illustrated Wall Poster & Fridge Sheet Studio Dialog
// =============================================================================

@Composable
fun EmergencyWallPosterStudioDialog(
  initialType: EmergencyPosterType,
  initialScenarioId: String?,
  householdName: String,
  snapshot: EmergencyReadinessSnapshot,
  externalEmergencyContacts: List<ExternalContact>,
  posterUiState: EmergencyPosterUiState,
  onGenerateAiIllustration: (scenarioId: String) -> Unit,
  onStatusBanner: (String) -> Unit,
  onDismiss: () -> Unit
) {
  val context = LocalContext.current
  var selectedType by remember(initialType) { mutableStateOf(initialType) }
  var selectedScenarioId by remember(initialScenarioId, snapshot.scenarios) {
    mutableStateOf(initialScenarioId ?: snapshot.scenarios.firstOrNull()?.id.orEmpty())
  }
  var selectedRightsType by remember(initialScenarioId) {
    mutableStateOf(
      runCatching { CivicRightsScenarioType.valueOf(initialScenarioId.orEmpty()) }
        .getOrDefault(CivicRightsScenarioType.TRAFFIC_STOP)
    )
  }
  var inkSaver by remember { mutableStateOf(false) }

  val selectedScenario = snapshot.scenarios.firstOrNull { it.id == selectedScenarioId }
    ?: snapshot.scenarios.firstOrNull()
  val effectiveNationalContacts = remember(snapshot.nationalEmergencyContacts, snapshot.selectedCountryCode) {
    snapshot.nationalEmergencyContacts.ifEmpty {
      NationalSafetyAndRightsCatalog.contactsForCountry(snapshot.selectedCountryCode)
    }
  }
  val effectiveRightsGuides = remember(snapshot.civicRightsGuides, snapshot.selectedCountryCode, snapshot.selectedCountryName) {
    snapshot.civicRightsGuides.ifEmpty {
      NationalSafetyAndRightsCatalog.rightsGuidesForCountry(snapshot.selectedCountryCode, snapshot.selectedCountryName)
    }
  }
  val selectedRightsGuide = effectiveRightsGuides.firstOrNull { it.scenarioType == selectedRightsType }
    ?: effectiveRightsGuides.firstOrNull()

  val previewBitmap: Bitmap = remember(
    selectedType,
    selectedScenario,
    selectedRightsGuide,
    effectiveNationalContacts,
    snapshot.selectedCountryName,
    snapshot.personalLegalContactName,
    snapshot.personalLegalContactPhone,
    snapshot.homeProfile,
    snapshot.medicalCards,
    externalEmergencyContacts,
    inkSaver,
    householdName
  ) {
    EmergencyPosterRenderer.renderPosterBitmap(
      posterType = selectedType,
      householdName = householdName,
      scenario = selectedScenario,
      homeProfile = snapshot.homeProfile,
      medicalCards = snapshot.medicalCards,
      externalEmergencyContacts = externalEmergencyContacts,
      selectedCountryName = snapshot.selectedCountryName.ifBlank { "United States" },
      nationalContacts = effectiveNationalContacts,
      selectedRightsGuide = selectedRightsGuide,
      personalLegalContactName = snapshot.personalLegalContactName,
      personalLegalContactPhone = snapshot.personalLegalContactPhone,
      inkSaver = inkSaver,
      widthPx = 930,
      heightPx = 1315
    )
  }

  SafeAreaDialogHost(
    onDismissRequest = onDismiss,
    dismissOnClickOutside = false,
    backdropColor = MaterialTheme.colorScheme.background
  ) {
    Surface(
      modifier = Modifier.fillMaxSize(),
      color = MaterialTheme.colorScheme.background
    ) {
      Column(modifier = Modifier.fillMaxSize()) {
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 10.dp),
          verticalAlignment = Alignment.CenterVertically
        ) {
          IconButton(onClick = onDismiss, modifier = Modifier.minimumInteractiveComponentSize()) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Close Poster Studio")
          }
          Column(modifier = Modifier.weight(1f)) {
            Text("Wall Poster & Fridge Sheet Studio", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Text("Print or export high-contrast family safety sheets", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
          }
        }
        HorizontalDivider()

        LazyColumn(
          modifier = Modifier
            .weight(1f)
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
          verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
          item { Spacer(Modifier.height(4.dp)) }

          item {
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
              horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
              EmergencyPosterType.entries.forEach { pt ->
                FilterChip(
                  selected = selectedType == pt,
                  onClick = { selectedType = pt },
                  label = {
                    Text(
                      when (pt) {
                        EmergencyPosterType.SCENARIO_ACTION_POSTER -> "Action Poster"
                        EmergencyPosterType.HOME_SHUTOFFS_AND_EXITS -> "Home Map"
                        EmergencyPosterType.MEDICAL_AND_ICE_FRIDGE_SHEET -> "Medical & ICE"
                        EmergencyPosterType.NATIONAL_SPEED_DIAL_POSTER -> "Speed Dial"
                        EmergencyPosterType.RIGHTS_WALLET_POCKET_CARD -> "Rights Wallet"
                        EmergencyPosterType.RIGHTS_SCENARIO_SHEET -> "Rights Sheet"
                      }
                    )
                  }
                )
              }
            }
          }

          if (selectedType == EmergencyPosterType.RIGHTS_SCENARIO_SHEET || selectedType == EmergencyPosterType.RIGHTS_WALLET_POCKET_CARD) {
            item {
              Row(
                modifier = Modifier
                  .fillMaxWidth()
                  .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
              ) {
                CivicRightsScenarioType.entries.forEach { rt ->
                  FilterChip(
                    selected = selectedRightsType == rt,
                    onClick = { selectedRightsType = rt },
                    label = { Text(rt.shortTitle) }
                  )
                }
              }
            }
          }

          if (selectedType == EmergencyPosterType.SCENARIO_ACTION_POSTER) {
            item {
              Row(
                modifier = Modifier
                  .fillMaxWidth()
                  .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
              ) {
                snapshot.scenarios.forEach { sc ->
                  FilterChip(
                    selected = selectedScenario?.id == sc.id,
                    onClick = { selectedScenarioId = sc.id },
                    label = { Text(sc.title.take(24)) }
                  )
                }
              }
            }

            if (selectedScenario != null) {
              item {
                val isGenerating = posterUiState is EmergencyPosterUiState.GeneratingArt &&
                  posterUiState.scenarioId == selectedScenario.id
                FilledTonalButton(
                  enabled = !isGenerating,
                  onClick = { onGenerateAiIllustration(selectedScenario.id) },
                  modifier = Modifier
                    .fillMaxWidth()
                    .testTag("poster_generate_ai_illustration"),
                  shape = RoundedCornerShape(14.dp)
                ) {
                  if (isGenerating) {
                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                    Spacer(Modifier.width(8.dp))
                    Text("Generating Editorial Safety Artwork...")
                  } else {
                    Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(
                      if (selectedScenario.posterImagePath.isBlank()) "Generate AI Safety Illustration"
                      else "Regenerate AI Safety Illustration"
                    )
                  }
                }
                if (posterUiState is EmergencyPosterUiState.Error && posterUiState.scenarioId == selectedScenario.id) {
                  Spacer(Modifier.height(4.dp))
                  Text(posterUiState.message, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }
              }
            }
          }

          item {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically
            ) {
              Text("Black & White Ink-Saver Mode", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
              Switch(checked = inkSaver, onCheckedChange = { inkSaver = it })
            }
          }

          // Live Rendered Preview
          item {
            Card(
              shape = RoundedCornerShape(18.dp),
              elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
              modifier = Modifier.fillMaxWidth()
            ) {
              Image(
                bitmap = previewBitmap.asImageBitmap(),
                contentDescription = "Printable emergency poster preview",
                contentScale = ContentScale.Fit,
                modifier = Modifier
                  .fillMaxWidth()
                  .aspectRatio(930f / 1315f)
                  .clip(RoundedCornerShape(18.dp))
              )
            }
          }

          item { Spacer(Modifier.height(16.dp)) }
        }

        HorizontalDivider()
        Surface(
          tonalElevation = 4.dp,
          shadowElevation = 6.dp,
          color = MaterialTheme.colorScheme.surface
        ) {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
          ) {
            OutlinedButton(
              onClick = {
                val hiRes = EmergencyPosterRenderer.renderPosterBitmap(
                  posterType = selectedType,
                  householdName = householdName,
                  scenario = selectedScenario,
                  homeProfile = snapshot.homeProfile,
                  medicalCards = snapshot.medicalCards,
                  externalEmergencyContacts = externalEmergencyContacts,
                  selectedCountryName = snapshot.selectedCountryName.ifBlank { "United States" },
                  nationalContacts = effectiveNationalContacts,
                  selectedRightsGuide = selectedRightsGuide,
                  personalLegalContactName = snapshot.personalLegalContactName,
                  personalLegalContactPhone = snapshot.personalLegalContactPhone,
                  inkSaver = inkSaver
                )
                EmergencyPosterRenderer.exportPosterPdfAndShare(
                  context = context,
                  bitmap = hiRes,
                  fileStem = "FamilyOS_${selectedType.name.lowercase()}"
                ).onFailure { onStatusBanner(it.message ?: "Could not share PDF.") }
              },
              modifier = Modifier
                .weight(1f)
                .heightIn(min = 48.dp)
                .testTag("poster_share_pdf_button"),
              shape = RoundedCornerShape(14.dp),
              contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp)
            ) {
              Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(18.dp))
              Spacer(Modifier.width(6.dp))
              Text(
                text = "Export PDF",
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
              )
            }
            Button(
              onClick = {
                val hiRes = EmergencyPosterRenderer.renderPosterBitmap(
                  posterType = selectedType,
                  householdName = householdName,
                  scenario = selectedScenario,
                  homeProfile = snapshot.homeProfile,
                  medicalCards = snapshot.medicalCards,
                  externalEmergencyContacts = externalEmergencyContacts,
                  selectedCountryName = snapshot.selectedCountryName.ifBlank { "United States" },
                  nationalContacts = effectiveNationalContacts,
                  selectedRightsGuide = selectedRightsGuide,
                  personalLegalContactName = snapshot.personalLegalContactName,
                  personalLegalContactPhone = snapshot.personalLegalContactPhone,
                  inkSaver = inkSaver
                )
                EmergencyPosterRenderer.printPosterWithAndroidPrintManager(
                  context = context,
                  bitmap = hiRes,
                  jobName = selectedType.title
                ).onFailure { onStatusBanner(it.message ?: "Could not open Print service.") }
              },
              modifier = Modifier
                .weight(1f)
                .heightIn(min = 48.dp)
                .testTag("poster_print_button"),
              shape = RoundedCornerShape(14.dp),
              contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp)
            ) {
              Icon(Icons.Default.Print, contentDescription = null, modifier = Modifier.size(18.dp))
              Spacer(Modifier.width(6.dp))
              Text(
                text = "Print Sheet",
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
              )
            }
          }
        }
      }
    }
  }
}
