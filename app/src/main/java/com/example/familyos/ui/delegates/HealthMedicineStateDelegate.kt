package com.example.familyos.ui.delegates

import android.app.Application
import com.example.familyos.data.repository.HealthMedicineRepository
import com.example.familyos.domain.FamilyNotificationHelper
import com.example.familyos.domain.HealthMedicineCatalogAndEngine
import com.example.familyos.domain.HealthWellnessAiAdvisor
import com.example.familyos.model.AppliedTreatmentRecord
import com.example.familyos.model.ComplaintStatus
import com.example.familyos.model.DoseLogStatus
import com.example.familyos.model.FamilyMember
import com.example.familyos.model.GroceryItem
import com.example.familyos.model.GroceryRestockReason
import com.example.familyos.model.HealthAiUiState
import com.example.familyos.model.HealthMedicineSnapshot
import com.example.familyos.model.HealthMedicineSummary
import com.example.familyos.model.HouseholdRoutine
import com.example.familyos.model.InventoryCategory
import com.example.familyos.model.MedicationDoseLog
import com.example.familyos.model.MedicationFrequency
import com.example.familyos.model.MedicationReminderSchedule
import com.example.familyos.model.MedicineCabinetItem
import com.example.familyos.model.MemberMedicalComplaint
import com.example.familyos.model.RoutineRecurrence
import com.example.familyos.model.RoutineStep
import com.example.familyos.model.RoutineTargetSpace
import com.example.familyos.model.RoutineTimeBlock
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.UUID

/**
 * State delegate for the Family Health, Medications & Remedies Hub:
 * - Offline-first JSON storage + Firestore household workspace sync
 * - Per-member medication & supplement reminder schedules with Android AlarmManager notifications
 * - Daily dose adherence tracker + automatic linked cabinet stock decrement
 * - One-tap Routines Hub synchronization
 * - Per-member medical complaints log with medications & alternative remedies tried
 * - Shared Family Medicine Cabinet inventory with low-stock / expiry alerts & Shopping List push
 * - Firebase AI Logic wellness suggestions with allergy & cabinet cross-checking
 */
class HealthMedicineStateDelegate(
  private val application: Application,
  private val scope: CoroutineScope,
  private val activeMemberProvider: () -> FamilyMember?,
  private val currentHouseholdIdProvider: () -> String,
  private val coMemberUidsProvider: () -> List<String>,
  private val onSaveRoutine: (HouseholdRoutine) -> Unit,
  private val onSaveGroceryItem: (GroceryItem) -> Unit,
  private val onStatusBanner: (String) -> Unit
) {

  private val repository = HealthMedicineRepository(application)
  private var cloudObserveJob: Job? = null
  private var aiJob: Job? = null
  private var observedHouseholdId: String = ""

  private val _snapshot = MutableStateFlow(repository.loadLocalSnapshot())
  val snapshot: StateFlow<HealthMedicineSnapshot> = _snapshot.asStateFlow()

  val summary: StateFlow<HealthMedicineSummary> = _snapshot
    .map { snap -> HealthMedicineCatalogAndEngine.computeSummary(snap) }
    .stateIn(
      scope = scope,
      started = SharingStarted.WhileSubscribed(5000),
      initialValue = HealthMedicineCatalogAndEngine.computeSummary(_snapshot.value)
    )

  private val _aiState = MutableStateFlow<HealthAiUiState>(HealthAiUiState.Idle)
  val aiState: StateFlow<HealthAiUiState> = _aiState.asStateFlow()

  init {
    rearmAllMedicationAlarms(_snapshot.value.schedules)
  }

  fun attachCloudSync(householdId: String) {
    if (householdId.isBlank() || householdId == observedHouseholdId) return
    observedHouseholdId = householdId
    cloudObserveJob?.cancel()
    cloudObserveJob = scope.launch {
      repository.observeCloudSnapshot(householdId).collect { remote ->
        if (remote != null && remote.updatedAtMillis > _snapshot.value.updatedAtMillis) {
          _snapshot.value = remote
          repository.saveLocalSnapshot(remote)
          rearmAllMedicationAlarms(remote.schedules)
        }
      }
    }
  }

  fun detachCloudSync() {
    observedHouseholdId = ""
    cloudObserveJob?.cancel()
    cloudObserveJob = null
  }

  // ---------------------------------------------------------------------------
  // 1. Medication & Supplement Reminder Schedules + Daily Dose Logging
  // ---------------------------------------------------------------------------

  fun saveSchedule(schedule: MedicationReminderSchedule) {
    val cleanName = schedule.name.trim()
    if (cleanName.isBlank()) return
    val normalizedTimes = schedule.reminderTimes
      .map { it.trim() }
      .filter { it.matches(Regex("^\\d{1,2}:\\d{2}$")) }
      .map { raw ->
        val parts = raw.split(":")
        val h = (parts[0].toIntOrNull() ?: 8).coerceIn(0, 23)
        val m = (parts[1].toIntOrNull() ?: 0).coerceIn(0, 59)
        "%02d:%02d".format(h, m)
      }
      .distinct()
      .sorted()
      .ifEmpty { listOf("08:00") }

    val clean = schedule.copy(
      id = schedule.id.ifBlank { "med_sched_${UUID.randomUUID().toString().take(8)}" },
      name = cleanName,
      dosage = schedule.dosage.trim(),
      instructions = schedule.instructions.trim(),
      purpose = schedule.purpose.trim(),
      notes = schedule.notes.trim(),
      reminderTimes = if (schedule.frequency == MedicationFrequency.AS_NEEDED) emptyList() else normalizedTimes,
      updatedAtMillis = System.currentTimeMillis()
    )

    val previous = _snapshot.value.schedules.firstOrNull { it.id == clean.id }
    previous?.reminderTimes?.forEach { oldTime ->
      FamilyNotificationHelper.cancelMedicationReminderAlarm(application, previous.id, oldTime)
    }

    mutateSnapshot { snap ->
      val exists = snap.schedules.any { it.id == clean.id }
      val nextList = if (exists) {
        snap.schedules.map { if (it.id == clean.id) clean else it }
      } else {
        snap.schedules + clean
      }
      snap.copy(schedules = nextList)
    }

    armAlarmsForSchedule(clean)
    val notifNote = if (clean.active && clean.reminderEnabled && clean.reminderTimes.isNotEmpty()) {
      " Reminders armed for ${clean.reminderTimes.joinToString(", ")}."
    } else ""
    onStatusBanner("Saved '${clean.name}' for ${clean.memberName.ifBlank { "member" }}.$notifNote")
  }

  fun toggleScheduleReminder(scheduleId: String) {
    val existing = _snapshot.value.schedules.firstOrNull { it.id == scheduleId } ?: return
    val updated = existing.copy(
      reminderEnabled = !existing.reminderEnabled,
      updatedAtMillis = System.currentTimeMillis()
    )
    mutateSnapshot { snap ->
      snap.copy(schedules = snap.schedules.map { if (it.id == scheduleId) updated else it })
    }
    armAlarmsForSchedule(updated)
    onStatusBanner(
      if (updated.reminderEnabled) "Reminders enabled for ${updated.name}."
      else "Reminders paused for ${updated.name}."
    )
  }

  fun deleteSchedule(scheduleId: String) {
    val existing = _snapshot.value.schedules.firstOrNull { it.id == scheduleId }
    existing?.reminderTimes?.forEach { time ->
      FamilyNotificationHelper.cancelMedicationReminderAlarm(application, existing.id, time)
    }
    mutateSnapshot { snap ->
      snap.copy(
        schedules = snap.schedules.filterNot { it.id == scheduleId },
        doseLogs = snap.doseLogs.filterNot { it.scheduleId == scheduleId }
      )
    }
    onStatusBanner("Removed medication schedule.")
  }

  fun logDose(
    schedule: MedicationReminderSchedule,
    scheduledTime: String,
    status: DoseLogStatus,
    decrementLinkedCabinet: Boolean = true
  ) {
    val todayKey = MedicationDoseLog.todayDateKey()
    val slotTime = scheduledTime.ifBlank { schedule.primaryTimeLabel }
    val existing = _snapshot.value.doseLogs.firstOrNull {
      it.scheduleId == schedule.id && it.dateKey == todayKey && it.scheduledTime == slotTime
    }
    val wasAlreadyTaken = existing?.status == DoseLogStatus.TAKEN

    val entry = MedicationDoseLog(
      id = existing?.id ?: "dose_${UUID.randomUUID().toString().take(8)}",
      scheduleId = schedule.id,
      memberId = schedule.memberId,
      memberName = schedule.memberName,
      medicationName = schedule.name,
      dateKey = todayKey,
      scheduledTime = slotTime,
      status = status,
      loggedAtMillis = System.currentTimeMillis()
    )

    var lowStockAlertName: String? = null

    mutateSnapshot { snap ->
      val nextLogs = if (existing != null) {
        snap.doseLogs.map { if (it.id == existing.id) entry else it }
      } else {
        (snap.doseLogs + entry).takeLast(400)
      }

      val nextCabinet = if (
        status == DoseLogStatus.TAKEN &&
        !wasAlreadyTaken &&
        decrementLinkedCabinet &&
        schedule.linkedCabinetItemId.isNotBlank()
      ) {
        snap.cabinetItems.map { item ->
          if (item.id == schedule.linkedCabinetItemId) {
            val nextQty = (item.quantityOnHand - 1).coerceAtLeast(0)
            if (nextQty <= item.lowStockThreshold) {
              lowStockAlertName = item.name
            }
            item.copy(quantityOnHand = nextQty, updatedAtMillis = System.currentTimeMillis())
          } else item
        }
      } else {
        snap.cabinetItems
      }

      snap.copy(doseLogs = nextLogs, cabinetItems = nextCabinet)
    }

    val lowMsg = lowStockAlertName?.let { " • Low stock alert: $it" }.orEmpty()
    onStatusBanner("${schedule.name} ($slotTime) marked ${status.displayName}.$lowMsg")
  }

  fun clearDoseLog(scheduleId: String, scheduledTime: String) {
    val todayKey = MedicationDoseLog.todayDateKey()
    mutateSnapshot { snap ->
      snap.copy(
        doseLogs = snap.doseLogs.filterNot {
          it.scheduleId == scheduleId && it.dateKey == todayKey && it.scheduledTime == scheduledTime
        }
      )
    }
  }

  fun syncMemberSchedulesToRoutinesHub(member: FamilyMember) {
    val snap = _snapshot.value
    val memberSchedules = snap.schedules.filter {
      it.memberId == member.id && it.active && it.frequency != MedicationFrequency.AS_NEEDED
    }
    if (memberSchedules.isEmpty()) {
      onStatusBanner("Add at least one scheduled medication or supplement for ${member.name} first.")
      return
    }

    val routineId = snap.linkedRoutineIdsByMember[member.id].orEmpty()
      .ifBlank { "rtn_meds_${member.id}" }

    val earliestTime = memberSchedules
      .flatMap { it.reminderTimes }
      .minOrNull()
      ?: "08:00"
    val earliestHour = earliestTime.split(":").firstOrNull()?.toIntOrNull() ?: 8
    val timeBlock = RoutineTimeBlock.forHourOfDay(earliestHour)

    val steps = mutableListOf<RoutineStep>()
    var sortIdx = 0
    memberSchedules.forEach { sched ->
      val times = sched.reminderTimes.ifEmpty { listOf("08:00") }
      times.forEach { time ->
        val dosePart = sched.dosage.ifBlank { sched.kind.shortLabel }
        val noteParts = buildList {
          add("Scheduled $time")
          if (sched.instructions.isNotBlank()) add(sched.instructions)
          if (sched.purpose.isNotBlank()) add("For: ${sched.purpose}")
        }
        steps += RoutineStep(
          id = "rstep_med_${sched.id}_${time.replace(":", "")}",
          title = "${sched.name} ($dosePart)",
          notes = noteParts.joinToString(" • "),
          estimatedSeconds = 120,
          targetSpace = RoutineTargetSpace.BODY_CARE_RITUAL,
          targetEntityId = sched.id,
          targetLabelSnapshot = sched.name,
          sortOrder = sortIdx++
        )
      }
    }

    val actorName = activeMemberProvider()?.name.orEmpty().ifBlank { member.name }
    val routine = HouseholdRoutine(
      id = routineId,
      title = "${member.name}'s Medications & Supplements",
      description = "Synced daily wellness & supplement checklist from Health & Medicine Hub.",
      timeBlock = timeBlock,
      scheduledTime = earliestTime,
      recurrence = RoutineRecurrence.DAILY,
      assignedMemberIds = listOf(member.id),
      assignedMemberNames = listOf(member.name),
      steps = steps,
      pinned = true,
      ownerMemberId = member.id,
      ownerMemberName = member.name,
      createdByName = actorName,
      updatedAtMillis = System.currentTimeMillis()
    )
    onSaveRoutine(routine)

    mutateSnapshot { cur ->
      cur.copy(
        linkedRoutineIdsByMember = cur.linkedRoutineIdsByMember + (member.id to routineId),
        lastRoutineSyncMillis = System.currentTimeMillis()
      )
    }
    onStatusBanner("Synced ${steps.size} daily dose step(s) for ${member.name} to Routines Hub.")
  }

  private fun armAlarmsForSchedule(schedule: MedicationReminderSchedule) {
    val shouldArm = schedule.active &&
      schedule.reminderEnabled &&
      schedule.frequency != MedicationFrequency.AS_NEEDED
    schedule.reminderTimes.forEach { time ->
      FamilyNotificationHelper.scheduleMedicationReminderAlarm(
        context = application,
        scheduleId = schedule.id,
        memberName = schedule.memberName,
        medicationName = schedule.name,
        dosage = schedule.dosage,
        timeHHmm = time,
        enabled = shouldArm
      )
    }
  }

  private fun rearmAllMedicationAlarms(schedules: List<MedicationReminderSchedule>) {
    schedules.forEach { armAlarmsForSchedule(it) }
  }

  // ---------------------------------------------------------------------------
  // 2. Household Member Medical Complaints & Treatments (Meds / Alt Remedies)
  // ---------------------------------------------------------------------------

  fun saveComplaint(complaint: MemberMedicalComplaint) {
    val cleanTitle = complaint.title.trim()
    if (cleanTitle.isBlank()) return
    val clean = complaint.copy(
      id = complaint.id.ifBlank { "comp_${UUID.randomUUID().toString().take(8)}" },
      title = cleanTitle,
      bodyAreaOrCategory = complaint.bodyAreaOrCategory.trim().ifBlank { "General" },
      symptoms = complaint.symptoms.trim(),
      triggersOrNotes = complaint.triggersOrNotes.trim(),
      onsetDateLabel = complaint.onsetDateLabel.trim(),
      doctorFollowUpNote = complaint.doctorFollowUpNote.trim(),
      updatedAtMillis = System.currentTimeMillis()
    )
    mutateSnapshot { snap ->
      val exists = snap.complaints.any { it.id == clean.id }
      val next = if (exists) {
        snap.complaints.map { if (it.id == clean.id) clean else it }
      } else {
        listOf(clean) + snap.complaints
      }
      snap.copy(complaints = next)
    }
    onStatusBanner("Saved medical complaint '${clean.title}'.")
  }

  fun updateComplaintStatus(complaintId: String, status: ComplaintStatus) {
    mutateSnapshot { snap ->
      snap.copy(
        complaints = snap.complaints.map { c ->
          if (c.id == complaintId) {
            c.copy(status = status, updatedAtMillis = System.currentTimeMillis())
          } else c
        }
      )
    }
    onStatusBanner("Updated complaint status to ${status.displayName}.")
  }

  fun deleteComplaint(complaintId: String) {
    mutateSnapshot { snap ->
      snap.copy(complaints = snap.complaints.filterNot { it.id == complaintId })
    }
    onStatusBanner("Removed medical complaint entry.")
  }

  fun saveTreatmentForComplaint(complaintId: String, treatment: AppliedTreatmentRecord) {
    val cleanName = treatment.name.trim()
    if (cleanName.isBlank()) return
    val clean = treatment.copy(
      id = treatment.id.ifBlank { "treat_${UUID.randomUUID().toString().take(8)}" },
      name = cleanName,
      dosageOrMethod = treatment.dosageOrMethod.trim(),
      notes = treatment.notes.trim(),
      recordedAtMillis = System.currentTimeMillis()
    )
    mutateSnapshot { snap ->
      snap.copy(
        complaints = snap.complaints.map { c ->
          if (c.id == complaintId) {
            val exists = c.treatments.any { it.id == clean.id }
            val nextTreatments = if (exists) {
              c.treatments.map { if (it.id == clean.id) clean else it }
            } else {
              c.treatments + clean
            }
            c.copy(treatments = nextTreatments, updatedAtMillis = System.currentTimeMillis())
          } else c
        }
      )
    }
    val typeLabel = if (clean.isAlternativeRemedy) "alternative remedy" else "medication"
    onStatusBanner("Logged $typeLabel '${clean.name}'.")
  }

  fun deleteTreatmentFromComplaint(complaintId: String, treatmentId: String) {
    mutateSnapshot { snap ->
      snap.copy(
        complaints = snap.complaints.map { c ->
          if (c.id == complaintId) {
            c.copy(
              treatments = c.treatments.filterNot { it.id == treatmentId },
              updatedAtMillis = System.currentTimeMillis()
            )
          } else c
        }
      )
    }
    onStatusBanner("Removed treatment record.")
  }

  // ---------------------------------------------------------------------------
  // 3. Family Medicine Cabinet & Remedy Inventory
  // ---------------------------------------------------------------------------

  fun saveCabinetItem(item: MedicineCabinetItem) {
    val cleanName = item.name.trim()
    if (cleanName.isBlank()) return
    val clean = item.copy(
      id = item.id.ifBlank { "cab_${UUID.randomUUID().toString().take(8)}" },
      name = cleanName,
      activeIngredientOrHerb = item.activeIngredientOrHerb.trim(),
      quantityOnHand = item.quantityOnHand.coerceAtLeast(0),
      unitLabel = item.unitLabel.trim().ifBlank { "units" },
      lowStockThreshold = item.lowStockThreshold.coerceAtLeast(0),
      expiryDateIso = item.expiryDateIso.trim(),
      storageLocation = item.storageLocation.trim().ifBlank { "Medicine Cabinet" },
      ageAndSafetyNotes = item.ageAndSafetyNotes.trim(),
      assignedMemberName = item.assignedMemberName.trim(),
      updatedAtMillis = System.currentTimeMillis()
    )
    mutateSnapshot { snap ->
      val exists = snap.cabinetItems.any { it.id == clean.id }
      val next = if (exists) {
        snap.cabinetItems.map { if (it.id == clean.id) clean else it }
      } else {
        listOf(clean) + snap.cabinetItems
      }
      snap.copy(cabinetItems = next)
    }
    onStatusBanner("Saved '${clean.name}' to Medicine Cabinet.")
  }

  fun adjustCabinetQuantity(itemId: String, delta: Int) {
    if (delta == 0) return
    mutateSnapshot { snap ->
      snap.copy(
        cabinetItems = snap.cabinetItems.map { item ->
          if (item.id == itemId) {
            item.copy(
              quantityOnHand = (item.quantityOnHand + delta).coerceAtLeast(0),
              updatedAtMillis = System.currentTimeMillis()
            )
          } else item
        }
      )
    }
  }

  fun deleteCabinetItem(itemId: String) {
    mutateSnapshot { snap ->
      snap.copy(cabinetItems = snap.cabinetItems.filterNot { it.id == itemId })
    }
    onStatusBanner("Removed item from Medicine Cabinet.")
  }

  fun pushCabinetItemToShoppingList(item: MedicineCabinetItem) {
    val actorName = activeMemberProvider()?.name.orEmpty().ifBlank { "Household Member" }
    val refillQty = ((item.lowStockThreshold.coerceAtLeast(1) * 2) - item.quantityOnHand)
      .coerceAtLeast(1)
      .toDouble()
    val grocery = GroceryItem(
      id = "groc_med_${item.id}",
      name = "Health Refill: ${item.name}",
      category = InventoryCategory.OTHER,
      quantity = refillQty,
      unit = item.unitLabel.ifBlank { "pack" },
      isManual = true,
      addedByMemberName = actorName,
      restockReason = if (item.isOutOfStock) GroceryRestockReason.OUT_OF_STOCK else GroceryRestockReason.LOW_STOCK,
      currentStockSnapshot = item.quantityOnHand.toDouble(),
      minStockSnapshot = item.lowStockThreshold.toDouble(),
      storageLocationName = item.storageLocation
    )
    onSaveGroceryItem(grocery)
    onStatusBanner("Added '${item.name}' refill to Shopping List.")
  }

  fun pushSuggestedRemedyToShoppingList(itemTitle: String) {
    val clean = itemTitle.trim()
    if (clean.isBlank()) return
    val actorName = activeMemberProvider()?.name.orEmpty().ifBlank { "Household Member" }
    val grocery = GroceryItem(
      id = "groc_med_sug_${UUID.randomUUID().toString().take(8)}",
      name = "Pharmacy / Remedy: $clean",
      category = InventoryCategory.OTHER,
      quantity = 1.0,
      unit = "pack",
      isManual = true,
      addedByMemberName = actorName,
      restockReason = GroceryRestockReason.MANUAL,
      storageLocationName = "Medicine Cabinet"
    )
    onSaveGroceryItem(grocery)
    onStatusBanner("Added '$clean' to Shopping List.")
  }

  // ---------------------------------------------------------------------------
  // 4. AI Wellness & Remedy Suggestions (Firebase AI Logic)
  // ---------------------------------------------------------------------------

  fun askAiWellnessAdvisor(
    symptomQuery: String,
    member: FamilyMember?,
    recordedAllergies: List<String>
  ) {
    val query = symptomQuery.trim()
    if (query.isBlank()) {
      _aiState.value = HealthAiUiState.Error("Please describe the everyday health issue or symptom first.")
      return
    }
    val memberName = member?.name ?: "Household Member"
    val memberRole = member?.role ?: "Member"
    val currentMeds = _snapshot.value.schedules
      .filter { it.active && (member == null || it.memberId == member.id) }
      .map { "${it.name}${if (it.dosage.isNotBlank()) " (${it.dosage})" else ""}" }

    aiJob?.cancel()
    _aiState.value = HealthAiUiState.Loading
    aiJob = scope.launch {
      val result = HealthWellnessAiAdvisor.generateSuggestions(
        symptomQuery = query,
        memberName = memberName,
        memberRole = memberRole,
        knownAllergies = recordedAllergies,
        currentMedications = currentMeds,
        cabinetItems = _snapshot.value.cabinetItems
      )
      result.fold(
        onSuccess = { advice -> _aiState.value = HealthAiUiState.Success(advice) },
        onFailure = { err ->
          _aiState.value = HealthAiUiState.Error(
            err.message ?: "Unable to fetch wellness suggestions right now."
          )
        }
      )
    }
  }

  fun resetAiAdvisor() {
    aiJob?.cancel()
    _aiState.value = HealthAiUiState.Idle
  }

  // ---------------------------------------------------------------------------
  // Persistence & Cloud Sync Helper
  // ---------------------------------------------------------------------------

  private fun mutateSnapshot(
    pushCloud: Boolean = true,
    transform: (HealthMedicineSnapshot) -> HealthMedicineSnapshot
  ) {
    val next = transform(_snapshot.value).copy(updatedAtMillis = System.currentTimeMillis())
    _snapshot.value = next
    scope.launch {
      repository.saveLocalSnapshot(next)
      if (pushCloud) {
        val hid = currentHouseholdIdProvider()
        if (hid.isNotBlank()) {
          repository.pushCloudSnapshot(hid, coMemberUidsProvider(), next)
        }
      }
    }
  }

  fun onCleared() {
    aiJob?.cancel()
    detachCloudSync()
  }
}
