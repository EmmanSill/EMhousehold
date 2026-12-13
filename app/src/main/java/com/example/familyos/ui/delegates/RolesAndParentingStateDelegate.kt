package com.example.familyos.ui.delegates

import android.app.Application
import com.example.familyos.data.repository.RolesAndParentingRepository
import com.example.familyos.domain.RolesAndParentingEngine
import com.example.familyos.model.AssignedHouseholdRole
import com.example.familyos.model.ChecklistCategory
import com.example.familyos.model.ChecklistItem
import com.example.familyos.model.ChecklistLinkedSpace
import com.example.familyos.model.ChecklistRecurrence
import com.example.familyos.model.ChecklistSection
import com.example.familyos.model.ChildTrainingMilestone
import com.example.familyos.model.CoupleMilestone
import com.example.familyos.model.DisciplinePlaybookEntry
import com.example.familyos.model.FamilyCoreValue
import com.example.familyos.model.FamilyMember
import com.example.familyos.model.FinanceMilestoneType
import com.example.familyos.model.FinancePriority
import com.example.familyos.model.FinanceScope
import com.example.familyos.model.FinanceWishlistItem
import com.example.familyos.model.GoalDurationType
import com.example.familyos.model.HouseholdChecklist
import com.example.familyos.model.HouseholdResponsibilityItem
import com.example.familyos.model.HouseholdRoleTitle
import com.example.familyos.model.MemberHouseholdRoleCharter
import com.example.familyos.model.PreBirthBudgetItem
import com.example.familyos.model.PreBirthChecklistItem
import com.example.familyos.model.PreBirthPhase
import com.example.familyos.model.RolesAndParentingSnapshot
import com.example.familyos.model.RolesAndParentingSummary
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.UUID

/**
 * State delegate orchestrating Household Roles & Responsibilities and the
 * Husband/Wife/Guardian Child Training & Development Preparedness System:
 * - Offline-first persistence + Firestore household workspace sync
 * - Roster synchronization so every household member has a living Role Charter
 * - Live bridge to Checklists Hub for Pre-Birth Readiness Checklists
 * - Live bridge to Finance & Home Bank for Pre-Birth & Early Child Budgets
 */
class RolesAndParentingStateDelegate(
  application: Application,
  private val scope: CoroutineScope,
  private val familyMembersFlow: StateFlow<List<FamilyMember>>,
  private val activeMemberProvider: () -> FamilyMember?,
  private val currentHouseholdIdProvider: () -> String,
  private val coMemberUidsProvider: () -> List<String>,
  private val onSaveChecklist: (HouseholdChecklist) -> Unit,
  private val onSaveFinanceMilestone: (CoupleMilestone) -> Unit,
  private val onSaveFinanceWishlistGoal: (FinanceWishlistItem) -> Unit,
  private val onStatusBanner: (String) -> Unit
) {

  private val repository = RolesAndParentingRepository(application)
  private var cloudObserveJob: Job? = null
  private var observedHouseholdId: String = ""

  private val _snapshot = MutableStateFlow(
    ensureDefaults(repository.loadLocalSnapshot(familyMembersFlow.value))
  )
  val snapshot: StateFlow<RolesAndParentingSnapshot> = _snapshot.asStateFlow()

  val summary: StateFlow<RolesAndParentingSummary> = combine(
    _snapshot,
    familyMembersFlow
  ) { snap, members ->
    RolesAndParentingEngine.computeSummary(snap, members)
  }.stateIn(
    scope = scope,
    started = SharingStarted.WhileSubscribed(5000),
    initialValue = RolesAndParentingEngine.computeSummary(_snapshot.value, familyMembersFlow.value)
  )

  private fun ensureDefaults(snap: RolesAndParentingSnapshot): RolesAndParentingSnapshot {
    return snap.copy(
      parentingJourneyTitle = snap.parentingJourneyTitle.ifBlank { "Child Arrival & Training Preparedness Plan" },
      preBirthChecklist = snap.preBirthChecklist.ifEmpty { RolesAndParentingEngine.starterPreBirthChecklist() },
      preBirthBudget = snap.preBirthBudget.ifEmpty { RolesAndParentingEngine.starterPreBirthBudget() },
      coreValues = snap.coreValues.ifEmpty { RolesAndParentingEngine.starterCoreValues() },
      disciplinePlaybook = snap.disciplinePlaybook.ifEmpty { RolesAndParentingEngine.starterDisciplinePlaybook() },
      trainingMilestones = snap.trainingMilestones.ifEmpty { RolesAndParentingEngine.starterTrainingMilestones() }
    )
  }

  fun syncHouseholdRoster(members: List<FamilyMember>) {
    if (members.isEmpty()) return
    val current = _snapshot.value
    val byMemberId = current.charters.associateBy { it.memberId }
    var changed = false
    val merged = members.map { member ->
      val existing = byMemberId[member.id]
      if (existing == null) {
        changed = true
        RolesAndParentingEngine.defaultCharterForMember(member)
      } else if (existing.memberName != member.name || existing.avatarColorHex != member.avatarColorHex) {
        changed = true
        existing.copy(memberName = member.name, avatarColorHex = member.avatarColorHex)
      } else {
        existing
      }
    }
    // Preserve any historical charters not in active list only if needed; keep active members front and center
    if (changed) {
      mutateSnapshot(pushCloud = false) { snap ->
        snap.copy(charters = merged)
      }
    }
  }

  fun attachCloudSync(householdId: String) {
    if (householdId.isBlank() || householdId == observedHouseholdId) return
    observedHouseholdId = householdId
    cloudObserveJob?.cancel()
    cloudObserveJob = scope.launch {
      repository.observeCloudSnapshot(householdId).collect { remote ->
        if (remote != null && remote.updatedAtMillis > _snapshot.value.updatedAtMillis) {
          val normalized = ensureDefaults(remote)
          _snapshot.value = normalized
          repository.saveLocalSnapshot(normalized)
        }
      }
    }
  }

  fun detachCloudSync() {
    observedHouseholdId = ""
    cloudObserveJob?.cancel()
    cloudObserveJob = null
  }

  fun hasParentingTitleForMember(memberId: String): Boolean {
    if (memberId.isBlank()) return false
    val charter = _snapshot.value.charters.firstOrNull { it.memberId == memberId }
    if (charter != null) return charter.hasParentingTitle
    val member = familyMembersFlow.value.firstOrNull { it.id == memberId } ?: return false
    val roleLower = member.role.trim().lowercase()
    return roleLower.contains("husband") ||
      roleLower.contains("wife") ||
      roleLower.contains("guardian") ||
      roleLower.contains("parent") ||
      roleLower.contains("creator")
  }

  // ---------------------------------------------------------------------------
  // Household Roles & Responsibilities Mutations
  // ---------------------------------------------------------------------------

  fun updateMemberMission(memberId: String, mission: String) {
    val actorName = activeMemberProvider()?.name.orEmpty().ifBlank { "Admin" }
    mutateSnapshot { snap ->
      snap.copy(
        charters = snap.charters.map { charter ->
          if (charter.memberId == memberId) {
            charter.copy(
              householdMission = mission.trim(),
              updatedAtMillis = System.currentTimeMillis(),
              updatedByName = actorName
            )
          } else charter
        }
      )
    }
    onStatusBanner("Updated household mission statement.")
  }

  fun addRoleToMember(
    member: FamilyMember,
    roleTitle: HouseholdRoleTitle,
    customTitle: String = "",
    summary: String = "",
    includeStarterDuties: Boolean = true
  ) {
    val actorName = activeMemberProvider()?.name.orEmpty().ifBlank { "Admin" }
    val base = if (includeStarterDuties && roleTitle != HouseholdRoleTitle.CUSTOM) {
      RolesAndParentingEngine.starterRole(roleTitle)
    } else {
      AssignedHouseholdRole(roleTitle = roleTitle)
    }
    val newRole = base.copy(
      id = "role_${UUID.randomUUID().toString().take(8)}",
      roleTitle = roleTitle,
      customTitle = customTitle.trim(),
      summary = summary.trim().ifBlank { base.summary }
    )
    mutateSnapshot { snap ->
      val hasCharter = snap.charters.any { it.memberId == member.id }
      val baseList = if (hasCharter) snap.charters else snap.charters + RolesAndParentingEngine.defaultCharterForMember(member)
      snap.copy(
        charters = baseList.map { charter ->
          if (charter.memberId == member.id) {
            charter.copy(
              roles = charter.roles + newRole,
              updatedAtMillis = System.currentTimeMillis(),
              updatedByName = actorName
            )
          } else charter
        }
      )
    }
    val unlockNote = if (roleTitle.isParentingTitle) " Parenting Preparedness unlocked." else ""
    onStatusBanner("Added '${newRole.effectiveTitle}' role for ${member.name}.$unlockNote")
  }

  fun updateMemberRole(memberId: String, updatedRole: AssignedHouseholdRole) {
    val actorName = activeMemberProvider()?.name.orEmpty().ifBlank { "Admin" }
    mutateSnapshot { snap ->
      snap.copy(
        charters = snap.charters.map { charter ->
          if (charter.memberId == memberId) {
            charter.copy(
              roles = charter.roles.map { if (it.id == updatedRole.id) updatedRole else it },
              updatedAtMillis = System.currentTimeMillis(),
              updatedByName = actorName
            )
          } else charter
        }
      )
    }
    onStatusBanner("Saved '${updatedRole.effectiveTitle}' role updates.")
  }

  fun deleteRoleFromMember(memberId: String, roleId: String) {
    val actorName = activeMemberProvider()?.name.orEmpty().ifBlank { "Admin" }
    mutateSnapshot { snap ->
      snap.copy(
        charters = snap.charters.map { charter ->
          if (charter.memberId == memberId) {
            charter.copy(
              roles = charter.roles.filterNot { it.id == roleId },
              updatedAtMillis = System.currentTimeMillis(),
              updatedByName = actorName
            )
          } else charter
        }
      )
    }
    onStatusBanner("Removed role from member charter.")
  }

  fun saveResponsibilityForRole(
    memberId: String,
    roleId: String,
    item: HouseholdResponsibilityItem
  ) {
    val actorName = activeMemberProvider()?.name.orEmpty().ifBlank { "Admin" }
    val clean = item.copy(
      id = item.id.ifBlank { "resp_${UUID.randomUUID().toString().take(8)}" },
      title = item.title.trim(),
      description = item.description.trim(),
      accountabilityNote = item.accountabilityNote.trim()
    )
    if (clean.title.isBlank()) return
    mutateSnapshot { snap ->
      snap.copy(
        charters = snap.charters.map { charter ->
          if (charter.memberId == memberId) {
            charter.copy(
              roles = charter.roles.map { role ->
                if (role.id == roleId) {
                  val exists = role.responsibilities.any { it.id == clean.id }
                  val nextList = if (exists) {
                    role.responsibilities.map { if (it.id == clean.id) clean else it }
                  } else {
                    role.responsibilities + clean
                  }
                  role.copy(responsibilities = nextList)
                } else role
              },
              updatedAtMillis = System.currentTimeMillis(),
              updatedByName = actorName
            )
          } else charter
        }
      )
    }
    onStatusBanner("Saved responsibility '${clean.title}'.")
  }

  fun deleteResponsibilityFromRole(memberId: String, roleId: String, responsibilityId: String) {
    val actorName = activeMemberProvider()?.name.orEmpty().ifBlank { "Admin" }
    mutateSnapshot { snap ->
      snap.copy(
        charters = snap.charters.map { charter ->
          if (charter.memberId == memberId) {
            charter.copy(
              roles = charter.roles.map { role ->
                if (role.id == roleId) {
                  role.copy(responsibilities = role.responsibilities.filterNot { it.id == responsibilityId })
                } else role
              },
              updatedAtMillis = System.currentTimeMillis(),
              updatedByName = actorName
            )
          } else charter
        }
      )
    }
    onStatusBanner("Removed responsibility item.")
  }

  // ---------------------------------------------------------------------------
  // Parenting Journey Profile & Pre-Birth Checklist (with Checklists Hub Sync)
  // ---------------------------------------------------------------------------

  fun updateParentingJourneyHeader(title: String, expectedDueDateLabel: String) {
    mutateSnapshot { snap ->
      snap.copy(
        parentingJourneyTitle = title.trim().ifBlank { "Child Arrival & Training Preparedness Plan" },
        expectedDueDateLabel = expectedDueDateLabel.trim()
      )
    }
    onStatusBanner("Updated parenting preparedness details.")
  }

  fun togglePreBirthChecklistItem(itemId: String) {
    val actorName = activeMemberProvider()?.name.orEmpty().ifBlank { "Parent" }
    mutateSnapshot { snap ->
      snap.copy(
        preBirthChecklist = snap.preBirthChecklist.map { item ->
          if (item.id == itemId) {
            val nextDone = !item.completed
            item.copy(
              completed = nextDone,
              completedByName = if (nextDone) actorName else "",
              completedAtMillis = if (nextDone) System.currentTimeMillis() else 0L
            )
          } else item
        }
      )
    }
  }

  fun savePreBirthChecklistItem(item: PreBirthChecklistItem) {
    val clean = item.copy(
      id = item.id.ifBlank { "pb_chk_${UUID.randomUUID().toString().take(8)}" },
      title = item.title.trim(),
      notes = item.notes.trim(),
      assignedToName = item.assignedToName.trim(),
      dueTarget = item.dueTarget.trim()
    )
    if (clean.title.isBlank()) return
    mutateSnapshot { snap ->
      val exists = snap.preBirthChecklist.any { it.id == clean.id }
      val next = if (exists) {
        snap.preBirthChecklist.map { if (it.id == clean.id) clean else it }
      } else {
        snap.preBirthChecklist + clean
      }
      snap.copy(preBirthChecklist = next)
    }
    onStatusBanner("Saved pre-birth item '${clean.title}'.")
  }

  fun deletePreBirthChecklistItem(itemId: String) {
    mutateSnapshot { snap ->
      snap.copy(preBirthChecklist = snap.preBirthChecklist.filterNot { it.id == itemId })
    }
    onStatusBanner("Removed pre-birth checklist item.")
  }

  fun syncPreBirthChecklistToHub() {
    val snap = _snapshot.value
    val checklistId = snap.linkedChecklistId.ifBlank { "chk_parenting_prebirth" }
    val actorName = activeMemberProvider()?.name.orEmpty().ifBlank { "Parent" }
    val sections = PreBirthPhase.entries.map { phase ->
      ChecklistSection(id = "sec_${phase.name.lowercase()}", title = phase.displayName)
    }
    val items = snap.preBirthChecklist.mapIndexed { idx, item ->
      val subtitleParts = buildList {
        if (item.dueTarget.isNotBlank()) add("Target: ${item.dueTarget}")
        if (item.notes.isNotBlank()) add(item.notes)
      }
      ChecklistItem(
        id = item.id,
        sectionId = "sec_${item.phase.name.lowercase()}",
        title = item.title,
        notes = subtitleParts.joinToString(" • "),
        checked = item.completed,
        checkedByMemberName = item.completedByName,
        checkedAtMillis = item.completedAtMillis,
        assignedMemberName = item.assignedToName,
        dueTime = item.dueTarget,
        sortOrder = idx
      )
    }
    val linkedChecklist = HouseholdChecklist(
      id = checklistId,
      title = "Pre-Birth Child Readiness Checklist",
      description = buildString {
        append(snap.parentingJourneyTitle)
        if (snap.expectedDueDateLabel.isNotBlank()) {
          append(" • Target: ${snap.expectedDueDateLabel}")
        }
      },
      category = ChecklistCategory.PERSONAL_GOAL,
      linkedSpace = ChecklistLinkedSpace.GOALS_PROJECTS,
      pinned = true,
      recurrence = ChecklistRecurrence.ONE_TIME,
      createdByName = actorName,
      sections = sections,
      items = items,
      updatedAtMillis = System.currentTimeMillis()
    )
    onSaveChecklist(linkedChecklist)
    mutateSnapshot { cur ->
      cur.copy(
        linkedChecklistId = checklistId,
        lastChecklistSyncMillis = System.currentTimeMillis()
      )
    }
    onStatusBanner("Synced ${items.size} pre-birth items to Checklists Hub.")
  }

  // ---------------------------------------------------------------------------
  // Pre-Birth & Early Child Budget (with Finance Hub Sync)
  // ---------------------------------------------------------------------------

  fun savePreBirthBudgetItem(item: PreBirthBudgetItem) {
    val clean = item.copy(
      id = item.id.ifBlank { "pb_bud_${UUID.randomUUID().toString().take(8)}" },
      title = item.title.trim(),
      estimatedCents = item.estimatedCents.coerceAtLeast(0L),
      savedCents = item.savedCents.coerceAtLeast(0L),
      spentCents = item.spentCents.coerceAtLeast(0L),
      notes = item.notes.trim()
    )
    if (clean.title.isBlank()) return
    mutateSnapshot { snap ->
      val exists = snap.preBirthBudget.any { it.id == clean.id }
      val next = if (exists) {
        snap.preBirthBudget.map { if (it.id == clean.id) clean else it }
      } else {
        snap.preBirthBudget + clean
      }
      snap.copy(preBirthBudget = next)
    }
    onStatusBanner("Saved budget line '${clean.title}'.")
  }

  fun addSavingsToBudgetItem(itemId: String, deltaCents: Long) {
    if (deltaCents == 0L) return
    mutateSnapshot { snap ->
      snap.copy(
        preBirthBudget = snap.preBirthBudget.map { item ->
          if (item.id == itemId) {
            item.copy(savedCents = (item.savedCents + deltaCents).coerceAtLeast(0L))
          } else item
        }
      )
    }
  }

  fun toggleBudgetItemPurchased(itemId: String) {
    mutateSnapshot { snap ->
      snap.copy(
        preBirthBudget = snap.preBirthBudget.map { item ->
          if (item.id == itemId) {
            val nextPurchased = !item.purchased
            item.copy(
              purchased = nextPurchased,
              spentCents = if (nextPurchased && item.spentCents == 0L) item.estimatedCents else item.spentCents
            )
          } else item
        }
      )
    }
  }

  fun deletePreBirthBudgetItem(itemId: String) {
    mutateSnapshot { snap ->
      snap.copy(preBirthBudget = snap.preBirthBudget.filterNot { it.id == itemId })
    }
    onStatusBanner("Removed pre-birth budget item.")
  }

  fun syncPreBirthBudgetToFinance(alsoPushUnpurchasedGoals: Boolean = true) {
    val snap = _snapshot.value
    val totalTarget = snap.preBirthBudget.sumOf { it.estimatedCents }.coerceAtLeast(10_000L)
    val totalSaved = snap.preBirthBudget.sumOf { it.savedCents }
    val milestoneId = snap.linkedFinanceMilestoneId.ifBlank { "ms_child_arrival_prep" }
    val milestone = CoupleMilestone(
      id = milestoneId,
      scope = FinanceScope.FAMILY_SHARED,
      type = FinanceMilestoneType.FUTURE_CHILDREN,
      title = "Child Arrival & Pre-Birth Fund",
      targetAmountCents = totalTarget,
      savedSoFarCents = totalSaved,
      monthlyContributionCents = ((totalTarget - totalSaved).coerceAtLeast(0L) / 6L).coerceAtLeast(5_000L),
      priorityRank = 1,
      notes = buildString {
        append("Synced from Parenting Preparedness Hub (${snap.preBirthBudget.size} budget lines).")
        if (snap.expectedDueDateLabel.isNotBlank()) {
          append(" Target arrival: ${snap.expectedDueDateLabel}.")
        }
      },
      updatedAtMillis = System.currentTimeMillis()
    )
    onSaveFinanceMilestone(milestone)

    if (alsoPushUnpurchasedGoals) {
      snap.preBirthBudget
        .filter { !it.purchased && it.estimatedCents > 0L }
        .take(5)
        .forEachIndexed { idx, line ->
          onSaveFinanceWishlistGoal(
            FinanceWishlistItem(
              id = "fgoal_pb_${line.id}",
              scope = FinanceScope.FAMILY_SHARED,
              title = "Baby Prep: ${line.title}",
              category = line.category.shortLabel,
              priceCents = line.estimatedCents,
              savedForGoalCents = line.savedCents,
              durationType = GoalDurationType.SHORT_TERM_SAVINGS,
              priority = if (line.priorityLabel.equals("Essential", ignoreCase = true)) {
                FinancePriority.HIGH
              } else {
                FinancePriority.MEDIUM
              },
              priorityRank = idx + 1,
              isSavingsGoal = true,
              purchased = line.purchased,
              notes = line.notes
            )
          )
        }
    }

    mutateSnapshot { cur ->
      cur.copy(
        linkedFinanceMilestoneId = milestoneId,
        lastFinanceSyncMillis = System.currentTimeMillis()
      )
    }
    onStatusBanner("Synced Pre-Birth Budget to Finance Hub ('Child Arrival & Pre-Birth Fund').")
  }

  // ---------------------------------------------------------------------------
  // Core Family Values & Character Guide
  // ---------------------------------------------------------------------------

  fun saveCoreValue(value: FamilyCoreValue) {
    val clean = value.copy(
      id = value.id.ifBlank { "val_${UUID.randomUUID().toString().take(8)}" },
      title = value.title.trim(),
      tagline = value.tagline.trim(),
      whyItMatters = value.whyItMatters.trim(),
      howParentsModel = value.howParentsModel.trim(),
      teachingPrompts = value.teachingPrompts.trim(),
      characterFruit = value.characterFruit.trim()
    )
    if (clean.title.isBlank()) return
    mutateSnapshot { snap ->
      val exists = snap.coreValues.any { it.id == clean.id }
      val next = if (exists) {
        snap.coreValues.map { if (it.id == clean.id) clean else it }
      } else {
        snap.coreValues + clean
      }
      snap.copy(coreValues = next)
    }
    onStatusBanner("Saved family value '${clean.title}'.")
  }

  fun deleteCoreValue(valueId: String) {
    mutateSnapshot { snap ->
      snap.copy(coreValues = snap.coreValues.filterNot { it.id == valueId })
    }
    onStatusBanner("Removed core value.")
  }

  // ---------------------------------------------------------------------------
  // Calm Discipline & Correction Playbook
  // ---------------------------------------------------------------------------

  fun saveDisciplineEntry(entry: DisciplinePlaybookEntry) {
    val clean = entry.copy(
      id = entry.id.ifBlank { "disc_${UUID.randomUUID().toString().take(8)}" },
      boundaryTitle = entry.boundaryTitle.trim(),
      calmScript = entry.calmScript.trim(),
      logicalConsequence = entry.logicalConsequence.trim(),
      repairAndRestoreStep = entry.repairAndRestoreStep.trim(),
      notes = entry.notes.trim()
    )
    if (clean.boundaryTitle.isBlank()) return
    mutateSnapshot { snap ->
      val exists = snap.disciplinePlaybook.any { it.id == clean.id }
      val next = if (exists) {
        snap.disciplinePlaybook.map { if (it.id == clean.id) clean else it }
      } else {
        snap.disciplinePlaybook + clean
      }
      snap.copy(disciplinePlaybook = next)
    }
    onStatusBanner("Saved discipline guideline '${clean.boundaryTitle}'.")
  }

  fun toggleDisciplineParentAligned(entryId: String) {
    val actorName = activeMemberProvider()?.name.orEmpty().ifBlank { "Parent" }
    mutateSnapshot { snap ->
      snap.copy(
        disciplinePlaybook = snap.disciplinePlaybook.map { entry ->
          if (entry.id == entryId) {
            val nextAligned = !entry.parentAligned
            val nextNames = if (nextAligned) {
              (entry.alignedByNames + actorName).distinct()
            } else {
              entry.alignedByNames.filterNot { it.equals(actorName, ignoreCase = true) }
            }
            entry.copy(parentAligned = nextAligned, alignedByNames = nextNames)
          } else entry
        }
      )
    }
  }

  fun deleteDisciplineEntry(entryId: String) {
    mutateSnapshot { snap ->
      snap.copy(disciplinePlaybook = snap.disciplinePlaybook.filterNot { it.id == entryId })
    }
    onStatusBanner("Removed discipline playbook entry.")
  }

  // ---------------------------------------------------------------------------
  // Age-by-Age Child Training Milestones
  // ---------------------------------------------------------------------------

  fun toggleMilestoneMastered(milestoneId: String) {
    mutateSnapshot { snap ->
      snap.copy(
        trainingMilestones = snap.trainingMilestones.map { m ->
          if (m.id == milestoneId) m.copy(mastered = !m.mastered) else m
        }
      )
    }
  }

  fun saveTrainingMilestone(milestone: ChildTrainingMilestone) {
    val clean = milestone.copy(
      id = milestone.id.ifBlank { "mile_${UUID.randomUUID().toString().take(8)}" },
      title = milestone.title.trim(),
      coachingTip = milestone.coachingTip.trim(),
      notes = milestone.notes.trim()
    )
    if (clean.title.isBlank()) return
    mutateSnapshot { snap ->
      val exists = snap.trainingMilestones.any { it.id == clean.id }
      val next = if (exists) {
        snap.trainingMilestones.map { if (it.id == clean.id) clean else it }
      } else {
        snap.trainingMilestones + clean
      }
      snap.copy(trainingMilestones = next)
    }
    onStatusBanner("Saved training milestone '${clean.title}'.")
  }

  fun deleteTrainingMilestone(milestoneId: String) {
    mutateSnapshot { snap ->
      snap.copy(trainingMilestones = snap.trainingMilestones.filterNot { it.id == milestoneId })
    }
    onStatusBanner("Removed training milestone.")
  }

  // ---------------------------------------------------------------------------
  // Snapshot Mutation & Persistence
  // ---------------------------------------------------------------------------

  private fun mutateSnapshot(
    pushCloud: Boolean = true,
    transform: (RolesAndParentingSnapshot) -> RolesAndParentingSnapshot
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
    detachCloudSync()
  }
}
