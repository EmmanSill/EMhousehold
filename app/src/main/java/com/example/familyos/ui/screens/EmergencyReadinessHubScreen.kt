package com.example.familyos.ui.screens

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Backpack
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Checklist
import androidx.compose.material.icons.filled.ChildCare
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MedicalServices
import androidx.compose.material.icons.filled.PhoneInTalk
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.Quiz
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.Thunderstorm
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.familyos.domain.EmergencyReadinessEngine
import com.example.familyos.model.ActiveLiveDrillState
import com.example.familyos.model.DrillScheduleRule
import com.example.familyos.model.EmergencyAiUiState
import com.example.familyos.model.EmergencyCategory
import com.example.familyos.model.EmergencyPosterType
import com.example.familyos.model.EmergencyPosterUiState
import com.example.familyos.model.EmergencyReadinessSnapshot
import com.example.familyos.model.EmergencyRoleAssignment
import com.example.familyos.model.EmergencyScenario
import com.example.familyos.model.EmergencySupplyItem
import com.example.familyos.model.ExternalContact
import com.example.familyos.model.FamilyMember
import com.example.familyos.model.FlashcardRating
import com.example.familyos.model.HomeSafetyProfile
import com.example.familyos.model.HomeSafetySpot
import com.example.familyos.model.HouseholdReadinessSummary
import com.example.familyos.model.CivicRightsScenarioType
import com.example.familyos.model.MemberMedicalCard
import com.example.familyos.model.MemberReadinessSummary
import com.example.familyos.model.NationalEmergencyContact
import com.example.familyos.model.NationalSafetyAiUiState

private enum class SafetyHubTab(val label: String, val icon: ImageVector) {
  DRILLS("Drills", Icons.Default.Shield),
  NATIONAL_HOTLINES("Speed Dial", Icons.Default.PhoneInTalk),
  KNOW_YOUR_RIGHTS("Know Rights", Icons.Default.Gavel),
  PRACTICE("Practice", Icons.Default.Quiz),
  KITS("Kits", Icons.Default.Backpack),
  HOME_ICE("Home & ICE", Icons.Default.Home),
  SCHEDULE("Schedule", Icons.Default.CalendarMonth)
}

@Composable
fun EmergencyReadinessHubScreen(
  householdName: String,
  snapshot: EmergencyReadinessSnapshot,
  summary: HouseholdReadinessSummary,
  memberSummaries: List<MemberReadinessSummary>,
  familyMembers: List<FamilyMember>,
  externalEmergencyContacts: List<ExternalContact>,
  activeDrill: ActiveLiveDrillState?,
  aiState: EmergencyAiUiState,
  nationalSafetyAiState: NationalSafetyAiUiState = NationalSafetyAiUiState.Idle,
  posterUiState: EmergencyPosterUiState,
  onBack: () -> Unit,
  onStartLiveDrill: (scenarioId: String, participants: Set<String>, isSurprise: Boolean, kidMode: Boolean, voice: Boolean) -> Unit,
  onTriggerSurpriseDrill: () -> Unit,
  onToggleDrillPause: () -> Unit,
  onToggleDrillVoice: () -> Unit,
  onToggleDrillKidMode: () -> Unit,
  onRepeatDrillVoice: () -> Unit,
  onPreviousDrillStep: () -> Unit,
  onCompleteDrillStep: () -> Unit,
  onDismissActiveDrill: () -> Unit,
  onUpdateScenarioRoles: (scenarioId: String, roles: List<EmergencyRoleAssignment>) -> Unit,
  onDeleteCustomScenario: (scenarioId: String) -> Unit,
  onGenerateAiScenario: (String) -> Unit,
  onSavePreviewedAiScenario: (Boolean) -> Unit,
  onClearAiScenarioState: () -> Unit,
  onRateFlashcard: (String, FlashcardRating) -> Unit,
  onRecordQuizAttempt: (String, Int, Int) -> Unit,
  onSaveSupply: (EmergencySupplyItem) -> Unit,
  onDeleteSupply: (String) -> Unit,
  onUpdateSupplyQty: (String, Int) -> Unit,
  onPushSupplyToShopping: (String) -> Unit,
  onPushAllNeededSuppliesToShopping: () -> Unit,
  onToggleAutoPushSupplies: (Boolean) -> Unit,
  onSaveHomeProfile: (HomeSafetyProfile) -> Unit,
  onSaveHomeSpot: (HomeSafetySpot) -> Unit,
  onAttachSpotPhoto: (String, Uri) -> Unit,
  onSaveMedicalCard: (MemberMedicalCard) -> Unit,
  onSaveScheduleRule: (DrillScheduleRule) -> Unit,
  onDeleteScheduleRule: (String) -> Unit,
  onCreateLinkedChecklist: (String) -> Unit,
  onGeneratePosterIllustration: (String) -> Unit,
  onSelectNationalCountry: (String) -> Unit = {},
  onLookupNationalCountryWithAi: (String) -> Unit = {},
  onToggleSpeedDialPin: (String) -> Unit = {},
  onSaveNationalContact: (NationalEmergencyContact) -> Unit = {},
  onRestoreNationalContactDefault: (String) -> Unit = {},
  onResetCountryContactsToDefaults: () -> Unit = {},
  onDeleteNationalContact: (String) -> Unit = {},
  onSaveExternalContact: (ExternalContact) -> Unit = {},
  onTailorRightsWithAi: (CivicRightsScenarioType) -> Unit = {},
  onSavePersonalLegalContact: (String, String) -> Unit = { _, _ -> },
  onSaveRightsPersonalNote: (CivicRightsScenarioType, String) -> Unit = { _, _ -> },
  onClearNationalSafetyAiState: () -> Unit = {},
  onSpeakCalmRightsScript: (String) -> Unit = {},
  onOpenChecklistsHub: () -> Unit,
  onOpenShoppingList: () -> Unit,
  onOpenPrintCenter: () -> Unit,
  onStatusBanner: (String) -> Unit
) {
  BackHandler(onBack = onBack)

  var activeTabIdx by rememberSaveable { mutableIntStateOf(0) }
  var selectedCategory by remember { mutableStateOf<EmergencyCategory?>(null) }
  var inspectingScenarioId by remember { mutableStateOf<String?>(null) }
  var showAiBuilder by remember { mutableStateOf(false) }
  var posterStudioRequest by remember { mutableStateOf<Pair<EmergencyPosterType, String?>?>(null) }

  val activeTab = SafetyHubTab.entries[activeTabIdx.coerceIn(0, SafetyHubTab.entries.lastIndex)]
  val inspectingScenario = snapshot.scenarios.firstOrNull { it.id == inspectingScenarioId }
  val focusMember = familyMembers.firstOrNull() ?: FamilyMember(id = "household_default", name = "Household", role = "Parent")

  Column(
    modifier = Modifier
      .fillMaxSize()
      .background(MaterialTheme.colorScheme.background)
  ) {
    // Top Header Bar
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 12.dp, vertical = 10.dp),
      verticalAlignment = Alignment.CenterVertically
    ) {
      IconButton(
        onClick = onBack,
        modifier = Modifier
          .minimumInteractiveComponentSize()
          .testTag("safety_hub_back_button")
      ) {
        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
      }
      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = "Safety & Readiness Hub",
          style = MaterialTheme.typography.titleLarge,
          fontWeight = FontWeight.ExtraBold,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis
        )
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
          Icon(Icons.Default.CloudDone, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(14.dp))
          Text(
            text = "Offline-ready • Emergency #${snapshot.homeProfile.emergencyNumber.ifBlank { "911" }}",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
          )
        }
      }
      IconButton(
        onClick = { showAiBuilder = true },
        modifier = Modifier
          .minimumInteractiveComponentSize()
          .testTag("safety_hub_open_ai_button")
      ) {
        Icon(Icons.Default.AutoAwesome, contentDescription = "Generate custom AI scenario", tint = MaterialTheme.colorScheme.primary)
      }
      IconButton(
        onClick = {
          posterStudioRequest = EmergencyPosterType.SCENARIO_ACTION_POSTER to snapshot.scenarios.firstOrNull()?.id
        },
        modifier = Modifier
          .minimumInteractiveComponentSize()
          .testTag("safety_hub_open_posters_button")
      ) {
        Icon(Icons.Default.Print, contentDescription = "Printable safety posters")
      }
    }

    LazyColumn(
      modifier = Modifier.fillMaxSize(),
      contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
      // Always-accessible Pinned National Speed-Dial Bar
      item {
        EmergencySpeedDialStrip(
          countryName = snapshot.selectedCountryName.ifBlank { "United States" },
          contacts = snapshot.nationalEmergencyContacts,
          onManageHotlines = { activeTabIdx = SafetyHubTab.NATIONAL_HOTLINES.ordinal },
          onPrintSpeedDial = { posterStudioRequest = EmergencyPosterType.NATIONAL_SPEED_DIAL_POSTER to null },
          onStatusBanner = onStatusBanner
        )
      }

      // Hero Readiness Score Card
      item {
        ReadinessScoreHeroCard(
          summary = summary,
          onTriggerSurprise = onTriggerSurpriseDrill,
          onOpenAiBuilder = { showAiBuilder = true },
          onOpenChecklists = onOpenChecklistsHub,
          onOpenKits = { activeTabIdx = SafetyHubTab.KITS.ordinal }
        )
      }

      // Segmented Scrollable Tab Bar
      item {
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
          horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
          SafetyHubTab.entries.forEachIndexed { idx, tab ->
            FilterChip(
              selected = activeTabIdx == idx,
              onClick = { activeTabIdx = idx },
              leadingIcon = { Icon(tab.icon, contentDescription = null, modifier = Modifier.size(17.dp)) },
              label = { Text(tab.label, fontWeight = FontWeight.SemiBold) },
              modifier = Modifier.testTag("safety_tab_${tab.name.lowercase()}")
            )
          }
        }
      }

      when (activeTab) {
        SafetyHubTab.DRILLS -> {
          // Category filter bar
          item {
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
              horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
              FilterChip(
                selected = selectedCategory == null,
                onClick = { selectedCategory = null },
                label = { Text("All (${snapshot.scenarios.size})") }
              )
              EmergencyCategory.entries.forEach { cat ->
                val count = snapshot.scenarios.count { it.category == cat }
                FilterChip(
                  selected = selectedCategory == cat,
                  onClick = { selectedCategory = cat },
                  label = { Text("${cat.shortLabel} ($count)") }
                )
              }
            }
          }

          // Adaptive Scenario Cards Grid / List
          item {
            val filtered = if (selectedCategory == null) snapshot.scenarios
            else snapshot.scenarios.filter { it.category == selectedCategory }

            if (filtered.isEmpty()) {
              Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier.fillMaxWidth()
              ) {
                Column(
                  modifier = Modifier.padding(20.dp),
                  verticalArrangement = Arrangement.spacedBy(10.dp),
                  horizontalAlignment = Alignment.CenterHorizontally
                ) {
                  Text("No custom scenarios here yet.", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                  Button(onClick = { showAiBuilder = true }, shape = RoundedCornerShape(14.dp)) {
                    Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Create Custom Scenario with AI")
                  }
                }
              }
            } else {
              BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                val columns = if (maxWidth >= 680.dp) 2 else 1
                val rows = filtered.chunked(columns)
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                  rows.forEach { chunk ->
                    Row(
                      modifier = Modifier.fillMaxWidth(),
                      horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                      chunk.forEach { sc ->
                        val mastery = EmergencyReadinessEngine.computeMemberScenarioMastery(focusMember, sc, snapshot)
                        ScenarioPlaybookCard(
                          scenario = sc,
                          masteryScore = mastery.computedScore,
                          masteryLabel = mastery.tier.label,
                          needsRefresh = mastery.needsRefresh,
                          modifier = Modifier.weight(1f),
                          onOpenDetails = { inspectingScenarioId = sc.id },
                          onQuickDrill = {
                            onStartLiveDrill(sc.id, emptySet(), false, false, true)
                          }
                        )
                      }
                      if (chunk.size < columns) {
                        Spacer(Modifier.weight(1f))
                      }
                    }
                  }
                }
              }
            }
          }
        }

        SafetyHubTab.NATIONAL_HOTLINES -> {
          item {
            EmergencyNationalHotlinesTab(
              snapshot = snapshot,
              nationalAiState = nationalSafetyAiState,
              onSelectCountry = onSelectNationalCountry,
              onLookupCountryWithAi = onLookupNationalCountryWithAi,
              onToggleSpeedDialPin = onToggleSpeedDialPin,
              onSaveCustomContact = onSaveNationalContact,
              onRestoreContactDefault = onRestoreNationalContactDefault,
              onResetCountryDefaults = onResetCountryContactsToDefaults,
              onDeleteContact = onDeleteNationalContact,
              onSavePersonalLegalContact = onSavePersonalLegalContact,
              onClearAiState = onClearNationalSafetyAiState,
              onOpenPosterStudio = { pt, scId -> posterStudioRequest = pt to scId },
              onStatusBanner = onStatusBanner
            )
          }
        }

        SafetyHubTab.KNOW_YOUR_RIGHTS -> {
          item {
            EmergencyKnowYourRightsTab(
              snapshot = snapshot,
              nationalAiState = nationalSafetyAiState,
              onTailorGuideWithAi = onTailorRightsWithAi,
              onSavePersonalNote = onSaveRightsPersonalNote,
              onSpeakScript = onSpeakCalmRightsScript,
              onClearAiState = onClearNationalSafetyAiState,
              onOpenPosterStudio = { pt, scId -> posterStudioRequest = pt to scId },
              onStatusBanner = onStatusBanner
            )
          }
        }

        SafetyHubTab.PRACTICE -> {
          item {
            EmergencyPracticeAndMasteryTab(
              snapshot = snapshot,
              familyMembers = familyMembers,
              memberSummaries = memberSummaries,
              onRateFlashcard = onRateFlashcard,
              onRecordQuizAttempt = onRecordQuizAttempt,
              onStartScenarioDrill = { scId ->
                onStartLiveDrill(scId, emptySet(), false, false, true)
              }
            )
          }
        }

        SafetyHubTab.KITS -> {
          item {
            EmergencyKitsAndSuppliesTab(
              snapshot = snapshot,
              onSaveSupply = onSaveSupply,
              onDeleteSupply = onDeleteSupply,
              onUpdateQty = onUpdateSupplyQty,
              onPushOneToShopping = onPushSupplyToShopping,
              onPushAllNeededToShopping = onPushAllNeededSuppliesToShopping,
              onToggleAutoPush = onToggleAutoPushSupplies,
              onOpenShoppingList = onOpenShoppingList
            )
          }
        }

        SafetyHubTab.HOME_ICE -> {
          item {
            EmergencyHomeAndMedicalTab(
              snapshot = snapshot,
              externalEmergencyContacts = externalEmergencyContacts,
              onSaveHomeProfile = onSaveHomeProfile,
              onSaveHomeSpot = onSaveHomeSpot,
              onAttachSpotPhoto = onAttachSpotPhoto,
              onSaveMedicalCard = onSaveMedicalCard,
              onSaveExternalContact = onSaveExternalContact
            )
          }
        }

        SafetyHubTab.SCHEDULE -> {
          item {
            EmergencyScheduleAndPostersTab(
              snapshot = snapshot,
              onSaveRule = onSaveScheduleRule,
              onDeleteRule = onDeleteScheduleRule,
              onTriggerSurpriseDrill = onTriggerSurpriseDrill,
              onOpenPosterStudio = { pt, scId -> posterStudioRequest = pt to scId },
              onOpenPrintCenter = onOpenPrintCenter
            )
          }
        }
      }

      item { Spacer(Modifier.height(28.dp)) }
    }
  }

  // Scenario Detail & Role Assignment Dialog
  if (inspectingScenario != null) {
    EmergencyScenarioDetailDialog(
      scenario = inspectingScenario,
      emergencyNumber = snapshot.homeProfile.emergencyNumber,
      familyMembers = familyMembers,
      onDismiss = { inspectingScenarioId = null },
      onStartLiveDrill = { participants, kidMode, voice ->
        val targetId = inspectingScenario.id
        inspectingScenarioId = null
        onStartLiveDrill(targetId, participants, false, kidMode, voice)
      },
      onSaveRoles = { roles -> onUpdateScenarioRoles(inspectingScenario.id, roles) },
      onSyncChecklist = { onCreateLinkedChecklist(inspectingScenario.id) },
      onOpenPosterStudio = {
        val targetId = inspectingScenario.id
        inspectingScenarioId = null
        posterStudioRequest = EmergencyPosterType.SCENARIO_ACTION_POSTER to targetId
      },
      onDeleteCustom = if (inspectingScenario.isCustomAi) {
        { onDeleteCustomScenario(inspectingScenario.id) }
      } else null
    )
  }

  // Full-screen Live Timed Drill Runner
  if (activeDrill != null) {
    EmergencyLiveDrillRunnerDialog(
      drillState = activeDrill,
      emergencyNumber = snapshot.homeProfile.emergencyNumber,
      onTogglePause = onToggleDrillPause,
      onToggleVoice = onToggleDrillVoice,
      onToggleKidMode = onToggleDrillKidMode,
      onRepeatVoice = onRepeatDrillVoice,
      onPreviousStep = onPreviousDrillStep,
      onCompleteStep = onCompleteDrillStep,
      onDismiss = onDismissActiveDrill
    )
  }

  // AI Custom Scenario Builder Dialog
  if (showAiBuilder) {
    AiCustomScenarioBuilderDialog(
      aiState = aiState,
      onGenerate = onGenerateAiScenario,
      onSavePreview = onSavePreviewedAiScenario,
      onClearState = onClearAiScenarioState,
      onDismiss = { showAiBuilder = false }
    )
  }

  // Printable Illustrated Wall Poster Studio
  posterStudioRequest?.let { (posterType, scenarioId) ->
    EmergencyWallPosterStudioDialog(
      initialType = posterType,
      initialScenarioId = scenarioId,
      householdName = householdName,
      snapshot = snapshot,
      externalEmergencyContacts = externalEmergencyContacts,
      posterUiState = posterUiState,
      onGenerateAiIllustration = onGeneratePosterIllustration,
      onStatusBanner = onStatusBanner,
      onDismiss = { posterStudioRequest = null }
    )
  }
}

@Composable
private fun ReadinessScoreHeroCard(
  summary: HouseholdReadinessSummary,
  onTriggerSurprise: () -> Unit,
  onOpenAiBuilder: () -> Unit,
  onOpenChecklists: () -> Unit,
  onOpenKits: () -> Unit
) {
  Card(
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
    shape = RoundedCornerShape(24.dp),
    modifier = Modifier.fillMaxWidth()
  ) {
    Column(
      modifier = Modifier.padding(18.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp)
      ) {
        // Readiness Score Ring
        Box(modifier = Modifier.size(84.dp), contentAlignment = Alignment.Center) {
          val primaryColor = MaterialTheme.colorScheme.primary
          val trackColor = MaterialTheme.colorScheme.surfaceVariant
          Canvas(modifier = Modifier.fillMaxSize()) {
            val stroke = 9.dp.toPx()
            drawArc(
              color = trackColor,
              startAngle = -90f,
              sweepAngle = 360f,
              useCenter = false,
              style = Stroke(width = stroke, cap = StrokeCap.Round)
            )
            drawArc(
              color = primaryColor,
              startAngle = -90f,
              sweepAngle = 360f * (summary.overallScore / 100f),
              useCenter = false,
              style = Stroke(width = stroke, cap = StrokeCap.Round)
            )
          }
          Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
              text = "${summary.overallScore}%",
              fontSize = 20.sp,
              fontWeight = FontWeight.ExtraBold,
              color = MaterialTheme.colorScheme.onSurface
            )
            Text(
              text = "READY",
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.primary,
              fontWeight = FontWeight.Bold
            )
          }
        }

        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
          Text(
            text = "Household Readiness • ${summary.readinessTier.label}",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold
          )
          PillarBar("Muscle Memory", summary.drillMuscleScore)
          PillarBar("Go-Bag & Kits", summary.supplyKitScore)
          PillarBar("Home Map & ICE", summary.homePlanScore)
        }
      }

      // Actionable Alert Banner
      Surface(
        color = if (summary.missingOrExpiredSuppliesCount > 0 || summary.overdueDrillsCount > 0) {
          MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.7f)
        } else {
          MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
        },
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier
          .fillMaxWidth()
          .clickable {
            if (summary.missingOrExpiredSuppliesCount > 0) onOpenKits()
          }
      ) {
        Text(
          text = summary.urgentAlertText,
          style = MaterialTheme.typography.labelMedium,
          fontWeight = FontWeight.SemiBold,
          modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)
        )
      }

      // Quick Action Row
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
      ) {
        Button(
          onClick = onTriggerSurprise,
          shape = RoundedCornerShape(14.dp),
          modifier = Modifier.testTag("hero_surprise_drill_button")
        ) {
          Icon(Icons.Default.Shuffle, contentDescription = null, modifier = Modifier.size(17.dp))
          Spacer(Modifier.width(6.dp))
          Text("Surprise Drill")
        }
        FilledTonalButton(
          onClick = onOpenAiBuilder,
          shape = RoundedCornerShape(14.dp),
          modifier = Modifier.testTag("hero_ai_scenario_button")
        ) {
          Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(17.dp))
          Spacer(Modifier.width(6.dp))
          Text("AI Scenario")
        }
        OutlinedButton(
          onClick = onOpenChecklists,
          shape = RoundedCornerShape(14.dp),
          modifier = Modifier.testTag("hero_open_checklists_button")
        ) {
          Icon(Icons.Default.Checklist, contentDescription = null, modifier = Modifier.size(17.dp))
          Spacer(Modifier.width(6.dp))
          Text("Checklists")
        }
      }
    }
  }
}

@Composable
private fun PillarBar(label: String, percent: Int) {
  Row(
    modifier = Modifier.fillMaxWidth(),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(8.dp)
  ) {
    Text(
      text = label,
      style = MaterialTheme.typography.labelSmall,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
      modifier = Modifier.width(94.dp)
    )
    LinearProgressIndicator(
      progress = { (percent / 100f).coerceIn(0f, 1f) },
      modifier = Modifier
        .weight(1f)
        .height(6.dp)
        .clip(RoundedCornerShape(4.dp))
    )
    Text(
      text = "$percent%",
      style = MaterialTheme.typography.labelSmall,
      fontWeight = FontWeight.Bold,
      modifier = Modifier.width(34.dp)
    )
  }
}

@Composable
private fun ScenarioPlaybookCard(
  scenario: EmergencyScenario,
  masteryScore: Int,
  masteryLabel: String,
  needsRefresh: Boolean,
  modifier: Modifier = Modifier,
  onOpenDetails: () -> Unit,
  onQuickDrill: () -> Unit
) {
  val icon = when (scenario.category) {
    EmergencyCategory.MEDICAL_FIRST_AID -> Icons.Default.MedicalServices
    EmergencyCategory.FIRE_EVACUATION -> Icons.Default.LocalFireDepartment
    EmergencyCategory.WEATHER_OUTAGE -> Icons.Default.Thunderstorm
    EmergencyCategory.INTRUSION_LOCKDOWN -> Icons.Default.Lock
    EmergencyCategory.TRAVEL_LOST -> Icons.Default.DirectionsCar
    EmergencyCategory.CUSTOM_AI -> Icons.Default.AutoAwesome
  }

  Card(
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
    shape = RoundedCornerShape(20.dp),
    modifier = modifier
      .clickable(onClick = onOpenDetails)
      .testTag("scenario_card_${scenario.id}")
  ) {
    Column(
      modifier = Modifier.padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
      ) {
        Surface(
          color = MaterialTheme.colorScheme.primaryContainer,
          shape = RoundedCornerShape(12.dp),
          modifier = Modifier.size(42.dp)
        ) {
          Box(contentAlignment = Alignment.Center) {
            Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimaryContainer)
          }
        }
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = scenario.category.shortLabel.uppercase(),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.primary,
            fontWeight = FontWeight.Bold
          )
          Text(
            text = scenario.title,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
          )
        }
      }

      Text(
        text = scenario.subtitle,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis
      )

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
      ) {
        Surface(
          color = if (needsRefresh) MaterialTheme.colorScheme.tertiaryContainer else MaterialTheme.colorScheme.primaryContainer,
          shape = RoundedCornerShape(8.dp)
        ) {
          Text(
            text = "$masteryLabel • $masteryScore%",
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
          )
        }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
          Icon(Icons.Default.Timer, contentDescription = null, modifier = Modifier.size(14.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
          Text("${scenario.targetDurationSeconds}s", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        if (scenario.roleAssignments.any { it.isKidRole }) {
          Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
            Icon(Icons.Default.ChildCare, contentDescription = null, modifier = Modifier.size(14.dp), tint = MaterialTheme.colorScheme.tertiary)
            Text("Kid Role", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.tertiary)
          }
        }
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
      ) {
        OutlinedButton(
          onClick = onOpenDetails,
          modifier = Modifier.weight(1f),
          shape = RoundedCornerShape(12.dp)
        ) {
          Text("Roles & Plan")
        }
        Button(
          onClick = onQuickDrill,
          modifier = Modifier
            .weight(1f)
            .testTag("quick_drill_${scenario.id}"),
          shape = RoundedCornerShape(12.dp)
        ) {
          Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(17.dp))
          Spacer(Modifier.width(4.dp))
          Text("Drill Now")
        }
      }
    }
  }
}
