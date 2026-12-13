package com.example.familyos.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.captionBar
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.HealthAndSafety
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MedicalServices
import androidx.compose.material.icons.filled.Medication
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.Spa
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.R
import com.example.familyos.model.ActorGovernanceContext
import com.example.familyos.model.AppliedTreatmentRecord
import com.example.familyos.model.ComplaintStatus
import com.example.familyos.model.DoseLogStatus
import com.example.familyos.model.FamilyMember
import com.example.familyos.model.HealthAiUiState
import com.example.familyos.model.HealthMedicineSnapshot
import com.example.familyos.model.HealthMedicineSummary
import com.example.familyos.model.MedicationReminderSchedule
import com.example.familyos.model.MedicineCabinetItem
import com.example.familyos.model.MemberMedicalCard
import com.example.familyos.model.MemberMedicalComplaint
import com.example.familyos.ui.components.AdaptiveSplitPaneLayout
import com.example.familyos.ui.components.AppliedTreatmentEditorDialog
import com.example.familyos.ui.components.CommonAilmentsAdvisorSection
import com.example.familyos.ui.components.HealthMedicinePrintStudioDialog
import com.example.familyos.ui.components.MedicalComplaintEditorDialog
import com.example.familyos.ui.components.MedicalComplaintsSection
import com.example.familyos.ui.components.MedicationRoutinesSection
import com.example.familyos.ui.components.MedicationScheduleEditorDialog
import com.example.familyos.ui.components.MedicineCabinetEditorDialog
import com.example.familyos.ui.components.MedicineCabinetSection
import com.example.familyos.ui.components.desktopHoverSurface

private enum class HealthHubTab(val label: String) {
  ROUTINES("Med Routines"),
  COMPLAINTS("Complaints"),
  CABINET("Cabinet"),
  REMEDIES("Remedies & AI")
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun HealthMedicineHubScreen(
  householdName: String,
  snapshot: HealthMedicineSnapshot,
  summary: HealthMedicineSummary,
  aiState: HealthAiUiState,
  familyMembers: List<FamilyMember>,
  activeMember: FamilyMember?,
  governance: ActorGovernanceContext,
  medicalCards: List<MemberMedicalCard>,
  onBack: () -> Unit,
  onSaveSchedule: (MedicationReminderSchedule) -> Unit,
  onToggleScheduleReminder: (String) -> Unit,
  onDeleteSchedule: (String) -> Unit,
  onLogDose: (MedicationReminderSchedule, String, DoseLogStatus) -> Unit,
  onClearDoseLog: (String, String) -> Unit,
  onSyncMemberToRoutinesHub: (FamilyMember) -> Unit,
  onSaveComplaint: (MemberMedicalComplaint) -> Unit,
  onUpdateComplaintStatus: (String, ComplaintStatus) -> Unit,
  onDeleteComplaint: (String) -> Unit,
  onSaveTreatment: (String, AppliedTreatmentRecord) -> Unit,
  onDeleteTreatment: (String, String) -> Unit,
  onSaveCabinetItem: (MedicineCabinetItem) -> Unit,
  onAdjustCabinetQty: (String, Int) -> Unit,
  onDeleteCabinetItem: (String) -> Unit,
  onPushCabinetRefillToShopping: (MedicineCabinetItem) -> Unit,
  onPushRemedyToShopping: (String) -> Unit,
  onAskAiWellness: (String, FamilyMember?, List<String>) -> Unit,
  onResetAiWellness: () -> Unit,
  onOpenRoutinesHub: () -> Unit,
  onOpenShoppingList: () -> Unit,
  onStatusBanner: (String) -> Unit
) {
  BackHandler { onBack() }

  val context = LocalContext.current
  val currentMemberId = activeMember?.id ?: governance.actorMemberId
  val isAdmin = governance.isAdmin

  var activeTab by rememberSaveable { mutableStateOf(HealthHubTab.ROUTINES) }
  // Blank string means "All Household"
  var selectedMemberId by rememberSaveable(currentMemberId) {
    mutableStateOf(currentMemberId.ifBlank { familyMembers.firstOrNull()?.id.orEmpty() })
  }
  val selectedMember = remember(familyMembers, selectedMemberId) {
    if (selectedMemberId.isBlank()) null else familyMembers.firstOrNull { it.id == selectedMemberId }
  }

  // Permission rule requested by user: Admins edit all; members edit their own.
  val canEditMember: (String) -> Boolean = remember(isAdmin, currentMemberId) {
    { targetMemberId ->
      isAdmin || targetMemberId.isBlank() || targetMemberId == currentMemberId
    }
  }
  val canAddForSelection = selectedMember == null || canEditMember(selectedMember.id)

  // Notification permission check on Android 13+
  var hasNotifPermission by remember {
    mutableStateOf(
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
          PackageManager.PERMISSION_GRANTED
      } else {
        true
      }
    )
  }
  val notifPermissionLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.RequestPermission()
  ) { granted ->
    hasNotifPermission = granted
    onStatusBanner(
      if (granted) "Medication reminder notifications enabled."
      else "Notifications denied — you can still track doses manually inside FamilyOS."
    )
  }

  // Allergies pulled from Safety & Readiness medical cards
  val recordedAllergies = remember(medicalCards, selectedMember) {
    val relevantCards = if (selectedMember != null) {
      medicalCards.filter {
        it.memberId == selectedMember.id || it.memberName.equals(selectedMember.name, ignoreCase = true)
      }
    } else {
      medicalCards
    }
    relevantCards
      .flatMap { it.allergies.split(",", ";", "\n") }
      .map { it.trim() }
      .filter { it.isNotBlank() && !it.equals("none", ignoreCase = true) && !it.equals("n/a", ignoreCase = true) }
      .distinct()
  }

  // Filtered member views
  val visibleSchedules = remember(snapshot.schedules, selectedMemberId) {
    if (selectedMemberId.isBlank()) snapshot.schedules
    else snapshot.schedules.filter { it.memberId == selectedMemberId }
  }
  val visibleComplaints = remember(snapshot.complaints, selectedMemberId) {
    if (selectedMemberId.isBlank()) snapshot.complaints
    else snapshot.complaints.filter { it.memberId == selectedMemberId }
  }

  // Advisor prompt state (can be pre-filled from any logged complaint)
  var advisorQuery by rememberSaveable { mutableStateOf("") }

  // Modals
  var showPrintStudio by remember { mutableStateOf(false) }
  var showScheduleEditor by remember { mutableStateOf(false) }
  var editingSchedule by remember { mutableStateOf<MedicationReminderSchedule?>(null) }
  var showComplaintEditor by remember { mutableStateOf(false) }
  var editingComplaint by remember { mutableStateOf<MemberMedicalComplaint?>(null) }
  var treatmentTargetComplaint by remember { mutableStateOf<MemberMedicalComplaint?>(null) }
  var showCabinetEditor by remember { mutableStateOf(false) }
  var editingCabinetItem by remember { mutableStateOf<MedicineCabinetItem?>(null) }

  Scaffold(
    topBar = {
      TopAppBar(
        windowInsets = WindowInsets.statusBars.union(WindowInsets.captionBar),
        title = {
          Column {
            Text(
              text = "Health & Medicine",
              style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold)
            )
            Text(
              text = householdName.ifBlank { "FamilyOS Home" },
              style = MaterialTheme.typography.labelSmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
            )
          }
        },
        navigationIcon = {
          IconButton(
            onClick = onBack,
            modifier = Modifier.testTag("btn_health_medicine_back")
          ) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
          }
        },
        actions = {
          IconButton(
            onClick = { showPrintStudio = true },
            modifier = Modifier.testTag("btn_open_health_print_studio")
          ) {
            Icon(Icons.Default.Print, contentDescription = "Print health sheets")
          }
        },
        colors = TopAppBarDefaults.topAppBarColors(
          containerColor = MaterialTheme.colorScheme.surface
        )
      )
    }
  ) { innerPadding ->
    val activeModuleBody: @Composable () -> Unit = {
      when (activeTab) {
        HealthHubTab.ROUTINES -> {
          MedicationRoutinesSection(
            schedules = visibleSchedules,
            todayLogs = snapshot.doseLogs,
            cabinetItems = snapshot.cabinetItems,
            selectedMember = selectedMember,
            canEditMember = canEditMember,
            canAddForSelection = canAddForSelection,
            hasNotificationPermission = hasNotifPermission,
            onRequestNotificationPermission = {
              if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
              }
            },
            onAddSchedule = {
              editingSchedule = null
              showScheduleEditor = true
            },
            onEditSchedule = { sched ->
              editingSchedule = sched
              showScheduleEditor = true
            },
            onDeleteSchedule = onDeleteSchedule,
            onToggleReminder = { schedId ->
              if (!hasNotifPermission && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
              }
              onToggleScheduleReminder(schedId)
            },
            onLogDose = onLogDose,
            onClearDoseLog = onClearDoseLog,
            onSyncToRoutinesHub = {
              val target = selectedMember ?: activeMember ?: familyMembers.firstOrNull()
              if (target != null) onSyncMemberToRoutinesHub(target)
            },
            onOpenRoutinesHub = onOpenRoutinesHub
          )
        }

        HealthHubTab.COMPLAINTS -> {
          MedicalComplaintsSection(
            complaints = visibleComplaints,
            canEditMember = canEditMember,
            canAddForSelection = canAddForSelection,
            onAddComplaint = {
              editingComplaint = null
              showComplaintEditor = true
            },
            onEditComplaint = { comp ->
              editingComplaint = comp
              showComplaintEditor = true
            },
            onDeleteComplaint = onDeleteComplaint,
            onUpdateStatus = onUpdateComplaintStatus,
            onAddTreatment = { comp -> treatmentTargetComplaint = comp },
            onDeleteTreatment = onDeleteTreatment,
            onFindRemediesForComplaint = { comp ->
              advisorQuery = buildString {
                append(comp.title)
                if (comp.symptoms.isNotBlank()) append(": ${comp.symptoms}")
              }
              activeTab = HealthHubTab.REMEDIES
            }
          )
        }

        HealthHubTab.CABINET -> {
          MedicineCabinetSection(
            items = snapshot.cabinetItems,
            recordedAllergies = recordedAllergies,
            onAddItem = {
              editingCabinetItem = null
              showCabinetEditor = true
            },
            onEditItem = { item ->
              editingCabinetItem = item
              showCabinetEditor = true
            },
            onDeleteItem = onDeleteCabinetItem,
            onAdjustQty = onAdjustCabinetQty,
            onPushRefillToShopping = onPushCabinetRefillToShopping,
            onOpenShoppingList = onOpenShoppingList
          )
        }

        HealthHubTab.REMEDIES -> {
          CommonAilmentsAdvisorSection(
            symptomQuery = advisorQuery,
            onSymptomQueryChange = { advisorQuery = it },
            selectedMember = selectedMember ?: activeMember,
            recordedAllergies = recordedAllergies,
            cabinetItems = snapshot.cabinetItems,
            aiState = aiState,
            onAskAi = {
              onAskAiWellness(advisorQuery, selectedMember ?: activeMember, recordedAllergies)
            },
            onResetAi = onResetAiWellness,
            onPushRemedyToShopping = onPushRemedyToShopping
          )
        }
      }
    }

    val heroBannerBlock: @Composable () -> Unit = {
      Box(
        modifier = Modifier
          .fillMaxWidth()
          .height(176.dp)
          .clip(RoundedCornerShape(22.dp))
      ) {
        Image(
          painter = painterResource(id = R.drawable.img_health_medicine_hero_1796993705233),
          contentDescription = "Family Health and Medicine Hub banner",
          contentScale = ContentScale.Crop,
          modifier = Modifier.fillMaxSize()
        )
        Box(
          modifier = Modifier
            .fillMaxSize()
            .background(
              Brush.verticalGradient(
                colors = listOf(
                  Color(0x55182235),
                  Color(0xCC1B263B)
                )
              )
            )
        )
        Column(
          modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
          verticalArrangement = Arrangement.SpaceBetween
        ) {
          Surface(
            shape = RoundedCornerShape(8.dp),
            color = Color(0x33FFFFFF)
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
              Icon(
                Icons.Default.MedicalServices,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(14.dp)
              )
              Text(
                text = "FAMILY WELLNESS & MEDICINE HUB",
                style = MaterialTheme.typography.labelSmall.copy(
                  color = Color.White,
                  fontWeight = FontWeight.ExtraBold
                )
              )
            }
          }

          Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
              text = "Medications, Health Logs & Remedies",
              style = MaterialTheme.typography.titleLarge.copy(
                color = Color.White,
                fontWeight = FontWeight.ExtraBold
              )
            )
            FlowRow(
              horizontalArrangement = Arrangement.spacedBy(8.dp),
              verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
              HeroKpiPill("Doses Today: ${summary.completedDosesToday}/${summary.totalSchedulesToday}")
              HeroKpiPill("Active Issues: ${summary.activeComplaintsCount}")
              HeroKpiPill("Cabinet: ${summary.cabinetTotalCount} items")
              if (summary.lowOrOutOfStockCount > 0 || summary.expiredOrSoonCount > 0) {
                HeroKpiPill("Alerts: ${summary.lowOrOutOfStockCount + summary.expiredOrSoonCount}")
              }
            }
          }
        }
      }
    }

    val memberSwitcherBlock: @Composable () -> Unit = {
      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        FlowRow(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
          FilterChip(
            selected = selectedMemberId.isBlank(),
            onClick = { selectedMemberId = "" },
            label = { Text("All Household") },
            modifier = Modifier.testTag("chip_health_member_all")
          )
          familyMembers.forEach { member ->
            FilterChip(
              selected = selectedMemberId == member.id,
              onClick = { selectedMemberId = member.id },
              label = { Text(member.name) },
              modifier = Modifier.testTag("chip_health_member_${member.id}")
            )
          }
        }

        if (selectedMember != null && !canEditMember(selectedMember.id)) {
          Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
              Icon(Icons.Default.Lock, contentDescription = null, modifier = Modifier.size(16.dp))
              Text(
                text = "View-only for ${selectedMember.name}. Admins can edit all members; members can edit their own records.",
                style = MaterialTheme.typography.labelSmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
              )
            }
          }
        }
      }
    }

    AdaptiveSplitPaneLayout(
      masterWeight = 0.36f,
      detailWeight = 0.64f,
      modifier = Modifier
        .fillMaxSize()
        .padding(innerPadding),
      masterPane = {
        LazyColumn(
          modifier = Modifier.fillMaxSize(),
          contentPadding = PaddingValues(bottom = 24.dp),
          verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
          item(key = "desktop_health_hero") { heroBannerBlock() }
          item(key = "desktop_health_members") { memberSwitcherBlock() }
          item(key = "desktop_health_modules") {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
              Text(
                text = "HEALTH WORKSPACES",
                style = MaterialTheme.typography.labelSmall.copy(
                  color = MaterialTheme.colorScheme.primary,
                  fontWeight = FontWeight.ExtraBold
                )
              )
              HealthHubTab.entries.forEach { tab ->
                val selected = activeTab == tab
                val icon = when (tab) {
                  HealthHubTab.ROUTINES -> Icons.Default.Medication
                  HealthHubTab.COMPLAINTS -> Icons.Default.HealthAndSafety
                  HealthHubTab.CABINET -> Icons.Default.Inventory2
                  HealthHubTab.REMEDIES -> Icons.Default.Spa
                }
                Surface(
                  modifier = Modifier
                    .fillMaxWidth()
                    .desktopHoverSurface(
                      shape = RoundedCornerShape(12.dp),
                      onClick = { activeTab = tab }
                    )
                    .testTag("desktop_tab_health_${tab.name.lowercase()}"),
                  shape = RoundedCornerShape(12.dp),
                  color = if (selected) MaterialTheme.colorScheme.primaryContainer
                  else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.42f),
                  border = BorderStroke(
                    1.dp,
                    if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                  )
                ) {
                  Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                  ) {
                    Icon(
                      imageVector = icon,
                      contentDescription = null,
                      tint = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                      modifier = Modifier.size(18.dp)
                    )
                    Text(
                      text = tab.label,
                      style = MaterialTheme.typography.bodyMedium.copy(
                        fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.SemiBold,
                        color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface
                      )
                    )
                  }
                }
              }
            }
          }
        }
      },
      detailPane = {
        LazyColumn(
          modifier = Modifier.fillMaxSize(),
          contentPadding = PaddingValues(bottom = 28.dp),
          verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
          item(key = "desktop_active_tab_${activeTab.name}") {
            activeModuleBody()
          }
        }
      },
      singlePaneContent = {
        Box(
          modifier = Modifier.fillMaxSize(),
          contentAlignment = Alignment.TopCenter
        ) {
          LazyColumn(
            modifier = Modifier
              .fillMaxSize()
              .widthIn(max = 840.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
          ) {
            item(key = "health_hero") { heroBannerBlock() }
            item(key = "member_switcher") { memberSwitcherBlock() }
            item(key = "module_tabs") {
              Row(
                modifier = Modifier
                  .fillMaxWidth()
                  .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
              ) {
                HealthHubTab.entries.forEach { tab ->
                  val icon = when (tab) {
                    HealthHubTab.ROUTINES -> Icons.Default.Medication
                    HealthHubTab.COMPLAINTS -> Icons.Default.HealthAndSafety
                    HealthHubTab.CABINET -> Icons.Default.Inventory2
                    HealthHubTab.REMEDIES -> Icons.Default.Spa
                  }
                  FilterChip(
                    selected = activeTab == tab,
                    onClick = { activeTab = tab },
                    leadingIcon = {
                      Icon(icon, contentDescription = null, modifier = Modifier.size(18.dp))
                    },
                    label = { Text(tab.label) },
                    modifier = Modifier.testTag("tab_health_${tab.name.lowercase()}")
                  )
                }
              }
            }
            item(key = "active_tab_${activeTab.name}") {
              activeModuleBody()
            }
            item(key = "bottom_spacer") {
              Spacer(modifier = Modifier.height(28.dp))
            }
          }
        }
      }
    )
  }

  // Modals
  if (showScheduleEditor) {
    val defaultTarget = if (isAdmin) {
      selectedMember ?: activeMember ?: familyMembers.firstOrNull()
    } else {
      activeMember ?: familyMembers.firstOrNull { it.id == currentMemberId }
    }
    MedicationScheduleEditorDialog(
      initial = editingSchedule,
      members = familyMembers,
      defaultMember = defaultTarget,
      canChangeMember = isAdmin,
      cabinetItems = snapshot.cabinetItems,
      onSave = { sched ->
        if (sched.reminderEnabled && !hasNotifPermission && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
          notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
        onSaveSchedule(sched)
        showScheduleEditor = false
        editingSchedule = null
      },
      onDismiss = {
        showScheduleEditor = false
        editingSchedule = null
      }
    )
  }

  if (showComplaintEditor) {
    val defaultTarget = if (isAdmin) {
      selectedMember ?: activeMember ?: familyMembers.firstOrNull()
    } else {
      activeMember ?: familyMembers.firstOrNull { it.id == currentMemberId }
    }
    MedicalComplaintEditorDialog(
      initial = editingComplaint,
      members = familyMembers,
      defaultMember = defaultTarget,
      canChangeMember = isAdmin,
      onSave = { complaint ->
        onSaveComplaint(complaint)
        showComplaintEditor = false
        editingComplaint = null
      },
      onDismiss = {
        showComplaintEditor = false
        editingComplaint = null
      }
    )
  }

  treatmentTargetComplaint?.let { targetComp ->
    AppliedTreatmentEditorDialog(
      complaintTitle = targetComp.title,
      onSave = { treatment ->
        onSaveTreatment(targetComp.id, treatment)
        treatmentTargetComplaint = null
      },
      onDismiss = { treatmentTargetComplaint = null }
    )
  }

  if (showCabinetEditor) {
    MedicineCabinetEditorDialog(
      initial = editingCabinetItem,
      members = familyMembers,
      onSave = { item ->
        onSaveCabinetItem(item)
        showCabinetEditor = false
        editingCabinetItem = null
      },
      onDismiss = {
        showCabinetEditor = false
        editingCabinetItem = null
      }
    )
  }

  if (showPrintStudio) {
    HealthMedicinePrintStudioDialog(
      householdName = householdName.ifBlank { "FamilyOS Home" },
      snapshot = snapshot,
      selectedMember = selectedMember,
      onStatusBanner = onStatusBanner,
      onDismiss = { showPrintStudio = false }
    )
  }
}

@Composable
private fun HeroKpiPill(label: String) {
  Surface(
    shape = RoundedCornerShape(10.dp),
    color = Color(0x40FFFFFF)
  ) {
    Text(
      text = label,
      style = MaterialTheme.typography.labelSmall.copy(
        color = Color.White,
        fontWeight = FontWeight.Bold
      ),
      modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
    )
  }
}
