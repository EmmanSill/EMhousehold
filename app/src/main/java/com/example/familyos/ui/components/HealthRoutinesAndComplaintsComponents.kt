package com.example.familyos.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.HealthAndSafety
import androidx.compose.material.icons.filled.Medication
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.NotificationsOff
import androidx.compose.material.icons.filled.Spa
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.TipsAndUpdates
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.familyos.model.AppliedTreatmentRecord
import com.example.familyos.model.ComplaintSeverity
import com.example.familyos.model.ComplaintStatus
import com.example.familyos.model.DoseLogStatus
import com.example.familyos.model.FamilyMember
import com.example.familyos.model.MedicationDoseLog
import com.example.familyos.model.MedicationFrequency
import com.example.familyos.model.MedicationItemKind
import com.example.familyos.model.MedicationReminderSchedule
import com.example.familyos.model.MedicineCabinetItem
import com.example.familyos.model.MemberMedicalComplaint
import com.example.familyos.model.RemedyReliefRating

// -----------------------------------------------------------------------------
// 1. Medication & Supplement Routines Section
// -----------------------------------------------------------------------------

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MedicationRoutinesSection(
  schedules: List<MedicationReminderSchedule>,
  todayLogs: List<MedicationDoseLog>,
  cabinetItems: List<MedicineCabinetItem>,
  selectedMember: FamilyMember?,
  canEditMember: (String) -> Boolean,
  canAddForSelection: Boolean,
  hasNotificationPermission: Boolean,
  onRequestNotificationPermission: () -> Unit,
  onAddSchedule: () -> Unit,
  onEditSchedule: (MedicationReminderSchedule) -> Unit,
  onDeleteSchedule: (String) -> Unit,
  onToggleReminder: (String) -> Unit,
  onLogDose: (MedicationReminderSchedule, String, DoseLogStatus) -> Unit,
  onClearDoseLog: (String, String) -> Unit,
  onSyncToRoutinesHub: () -> Unit,
  onOpenRoutinesHub: () -> Unit
) {
  val todayKey = remember { MedicationDoseLog.todayDateKey() }
  val scheduledSlots = remember(schedules) {
    schedules
      .filter { it.active && it.frequency != MedicationFrequency.AS_NEEDED }
      .sumOf { it.reminderTimes.size.coerceAtLeast(1) }
  }
  val takenTodayCount = remember(schedules, todayLogs, todayKey) {
    val activeIds = schedules.filter { it.active && it.frequency != MedicationFrequency.AS_NEEDED }
      .map { it.id }
      .toSet()
    todayLogs.count { it.dateKey == todayKey && it.scheduleId in activeIds && it.status == DoseLogStatus.TAKEN }
  }
  val progress = if (scheduledSlots <= 0) 1f else (takenTodayCount.toFloat() / scheduledSlots.toFloat()).coerceIn(0f, 1f)
  val cabinetById = remember(cabinetItems) { cabinetItems.associateBy { it.id } }

  Column(
    modifier = Modifier.fillMaxWidth(),
    verticalArrangement = Arrangement.spacedBy(12.dp)
  ) {
    // Notification permission prompt on Android 13+ when not yet granted
    if (!hasNotificationPermission) {
      Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.4f))
      ) {
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(14.dp),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
          verticalAlignment = Alignment.CenterVertically
        ) {
          Icon(
            Icons.Default.NotificationsActive,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.secondary
          )
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = "Enable Reminder Notifications",
              style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
            )
            Text(
              text = "Allow alerts so medication & supplement doses ring on time.",
              style = MaterialTheme.typography.bodySmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
            )
          }
          OutlinedButton(
            onClick = onRequestNotificationPermission,
            modifier = Modifier
              .heightIn(min = 48.dp)
              .testTag("btn_request_med_notif_permission")
          ) {
            Text("Enable")
          }
        }
      }
    }

    // Daily Adherence & Routines Hub Bridge Card
    Card(
      modifier = Modifier.fillMaxWidth(),
      shape = RoundedCornerShape(18.dp),
      colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
      border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
      Column(
        modifier = Modifier.padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = selectedMember?.let { "${it.name}'s Daily Dose Tracker" } ?: "Household Daily Dose Tracker",
              style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold)
            )
            Text(
              text = if (scheduledSlots == 0) {
                "No scheduled daily doses yet. Add medications, vitamins, or herbal routines below."
              } else {
                "$takenTodayCount of $scheduledSlots scheduled dose(s) taken today"
              },
              style = MaterialTheme.typography.bodySmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
            )
          }
          Surface(
            shape = RoundedCornerShape(10.dp),
            color = MaterialTheme.colorScheme.primaryContainer
          ) {
            Text(
              text = "${(progress * 100).toInt()}%",
              style = MaterialTheme.typography.labelLarge.copy(
                fontWeight = FontWeight.ExtraBold,
                color = MaterialTheme.colorScheme.onPrimaryContainer
              ),
              modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
            )
          }
        }
        LinearProgressIndicator(
          progress = { progress },
          modifier = Modifier
            .fillMaxWidth()
            .height(8.dp),
          trackColor = MaterialTheme.colorScheme.surfaceVariant
        )
        FlowRow(
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
          if (canAddForSelection) {
            Button(
              onClick = onAddSchedule,
              contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
              modifier = Modifier
                .heightIn(min = 48.dp)
                .testTag("btn_add_med_schedule")
            ) {
              Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
              Spacer(modifier = Modifier.width(6.dp))
              Text("Add Med / Supplement")
            }
          }
          if (selectedMember != null && canEditMember(selectedMember.id)) {
            OutlinedButton(
              onClick = onSyncToRoutinesHub,
              contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
              modifier = Modifier
                .heightIn(min = 48.dp)
                .testTag("btn_sync_meds_to_routines")
            ) {
              Icon(Icons.Default.Sync, contentDescription = null, modifier = Modifier.size(18.dp))
              Spacer(modifier = Modifier.width(6.dp))
              Text("Sync to Routines")
            }
          }
          TextButton(
            onClick = onOpenRoutinesHub,
            modifier = Modifier
              .heightIn(min = 48.dp)
              .testTag("btn_open_routines_from_health")
          ) {
            Text("Open Routines Hub")
          }
        }
      }
    }

    if (schedules.isEmpty()) {
      Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
      ) {
        Column(
          modifier = Modifier.padding(20.dp),
          horizontalAlignment = Alignment.CenterHorizontally,
          verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
          Icon(
            Icons.Default.Medication,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(32.dp)
          )
          Text(
            text = "No Medication or Supplement Routines Yet",
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
          )
          Text(
            text = "Set up daily prescriptions, vitamins, or herbal supplements with reminder notifications and automatic cabinet stock tracking.",
            style = MaterialTheme.typography.bodySmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
          )
        }
      }
    } else {
      schedules.forEach { sched ->
        val editable = canEditMember(sched.memberId)
        val linkedCabinet = cabinetById[sched.linkedCabinetItemId]
        val times = if (sched.frequency == MedicationFrequency.AS_NEEDED) {
          listOf("PRN")
        } else {
          sched.reminderTimes.ifEmpty { listOf("08:00") }
        }

        Card(
          modifier = Modifier
            .fillMaxWidth()
            .testTag("med_schedule_card_${sched.id}"),
          shape = RoundedCornerShape(16.dp),
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
          Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
          ) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.Top
            ) {
              Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp)
              ) {
                FlowRow(
                  horizontalArrangement = Arrangement.spacedBy(6.dp),
                  verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                  Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = MaterialTheme.colorScheme.primaryContainer
                  ) {
                    Text(
                      text = sched.kind.shortLabel,
                      style = MaterialTheme.typography.labelSmall.copy(
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        fontWeight = FontWeight.Bold
                      ),
                      modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                  }
                  Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer
                  ) {
                    Text(
                      text = sched.memberName.ifBlank { "Member" },
                      style = MaterialTheme.typography.labelSmall.copy(
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        fontWeight = FontWeight.SemiBold
                      ),
                      modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                  }
                  Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant
                  ) {
                    Text(
                      text = sched.frequency.shortLabel,
                      style = MaterialTheme.typography.labelSmall,
                      modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                  }
                }
                Text(
                  text = sched.name,
                  style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold)
                )
                val subtitle = buildList {
                  if (sched.dosage.isNotBlank()) add(sched.dosage)
                  if (sched.instructions.isNotBlank()) add(sched.instructions)
                  if (sched.purpose.isNotBlank()) add("For ${sched.purpose}")
                }.joinToString(" • ")
                if (subtitle.isNotBlank()) {
                  Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
                  )
                }
              }

              if (editable) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                  if (sched.frequency != MedicationFrequency.AS_NEEDED) {
                    IconButton(
                      onClick = { onToggleReminder(sched.id) },
                      modifier = Modifier.testTag("btn_toggle_med_alarm_${sched.id}")
                    ) {
                      Icon(
                        imageVector = if (sched.reminderEnabled) Icons.Default.NotificationsActive else Icons.Default.NotificationsOff,
                        contentDescription = if (sched.reminderEnabled) "Pause reminder" else "Enable reminder",
                        tint = if (sched.reminderEnabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                      )
                    }
                  }
                  IconButton(
                    onClick = { onEditSchedule(sched) },
                    modifier = Modifier.testTag("btn_edit_med_sched_${sched.id}")
                  ) {
                    Icon(Icons.Default.Edit, contentDescription = "Edit schedule")
                  }
                  IconButton(
                    onClick = { onDeleteSchedule(sched.id) },
                    modifier = Modifier.testTag("btn_delete_med_sched_${sched.id}")
                  ) {
                    Icon(
                      Icons.Default.Delete,
                      contentDescription = "Delete schedule",
                      tint = MaterialTheme.colorScheme.error
                    )
                  }
                }
              }
            }

            if (linkedCabinet != null) {
              val lowBadgeColor = when {
                linkedCabinet.isOutOfStock -> MaterialTheme.colorScheme.errorContainer
                linkedCabinet.isLowStock -> Color(0xFFFEF3C7)
                else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)
              }
              Surface(
                shape = RoundedCornerShape(8.dp),
                color = lowBadgeColor
              ) {
                Text(
                  text = "Linked Cabinet Stock: ${linkedCabinet.quantityOnHand} ${linkedCabinet.unitLabel} left" +
                    when {
                      linkedCabinet.isOutOfStock -> " (OUT OF STOCK)"
                      linkedCabinet.isLowStock -> " (LOW STOCK)"
                      else -> ""
                    },
                  style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                  modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                )
              }
            }

            // Dose check-off buttons per reminder slot
            FlowRow(
              horizontalArrangement = Arrangement.spacedBy(8.dp),
              verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
              times.forEach { slot ->
                val log = todayLogs.firstOrNull {
                  it.scheduleId == sched.id && it.dateKey == todayKey && it.scheduledTime == slot
                }
                when (log?.status) {
                  DoseLogStatus.TAKEN -> {
                    Surface(
                      onClick = { if (editable) onClearDoseLog(sched.id, slot) },
                      shape = RoundedCornerShape(10.dp),
                      color = Color(0xFFD1FAE5),
                      border = BorderStroke(1.dp, Color(0xFF10B981)),
                      modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("btn_dose_taken_${sched.id}_$slot")
                    ) {
                      Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                      ) {
                        Icon(
                          Icons.Default.CheckCircle,
                          contentDescription = "Dose taken",
                          tint = Color(0xFF047857),
                          modifier = Modifier.size(18.dp)
                        )
                        Text(
                          text = "$slot Taken",
                          style = MaterialTheme.typography.labelMedium.copy(
                            color = Color(0xFF065F46),
                            fontWeight = FontWeight.Bold
                          )
                        )
                      }
                    }
                  }
                  DoseLogStatus.SKIPPED -> {
                    OutlinedButton(
                      onClick = { if (editable) onClearDoseLog(sched.id, slot) },
                      contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                      modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                      Text("$slot Skipped (Undo)")
                    }
                  }
                  null -> {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                      Button(
                        onClick = { onLogDose(sched, slot, DoseLogStatus.TAKEN) },
                        enabled = editable,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                        modifier = Modifier
                          .heightIn(min = 48.dp)
                          .testTag("btn_take_dose_${sched.id}_$slot")
                      ) {
                        Text(if (slot == "PRN") "Log Dose Taken" else "Take $slot")
                      }
                      if (slot != "PRN" && editable) {
                        OutlinedButton(
                          onClick = { onLogDose(sched, slot, DoseLogStatus.SKIPPED) },
                          contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                          modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                          Text("Skip")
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
    }
  }
}

// -----------------------------------------------------------------------------
// 2. Household Member Medical Complaints & Remedies Tracking Section
// -----------------------------------------------------------------------------

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MedicalComplaintsSection(
  complaints: List<MemberMedicalComplaint>,
  canEditMember: (String) -> Boolean,
  canAddForSelection: Boolean,
  onAddComplaint: () -> Unit,
  onEditComplaint: (MemberMedicalComplaint) -> Unit,
  onDeleteComplaint: (String) -> Unit,
  onUpdateStatus: (String, ComplaintStatus) -> Unit,
  onAddTreatment: (MemberMedicalComplaint) -> Unit,
  onDeleteTreatment: (String, String) -> Unit,
  onFindRemediesForComplaint: (MemberMedicalComplaint) -> Unit
) {
  var statusFilter by remember { mutableStateOf<ComplaintStatus?>(null) }
  val filtered = remember(complaints, statusFilter) {
    if (statusFilter == null) complaints else complaints.filter { it.status == statusFilter }
  }

  Column(
    modifier = Modifier.fillMaxWidth(),
    verticalArrangement = Arrangement.spacedBy(12.dp)
  ) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically
    ) {
      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = "Medical Complaints & Treatments",
          style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold)
        )
        Text(
          text = "Track symptoms, doctor notes, medications, and alternative remedies tried.",
          style = MaterialTheme.typography.bodySmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
        )
      }
      if (canAddForSelection) {
        Button(
          onClick = onAddComplaint,
          contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
          modifier = Modifier
            .heightIn(min = 48.dp)
            .testTag("btn_add_medical_complaint")
        ) {
          Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(modifier = Modifier.width(6.dp))
          Text("Log Issue")
        }
      }
    }

    Row(
      modifier = Modifier
        .fillMaxWidth()
        .horizontalScroll(rememberScrollState()),
      horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
      FilterChip(
        selected = statusFilter == null,
        onClick = { statusFilter = null },
        label = { Text("All (${complaints.size})") }
      )
      ComplaintStatus.entries.forEach { st ->
        val count = complaints.count { it.status == st }
        FilterChip(
          selected = statusFilter == st,
          onClick = { statusFilter = if (statusFilter == st) null else st },
          label = { Text("${st.shortLabel} ($count)") }
        )
      }
    }

    if (filtered.isEmpty()) {
      Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
      ) {
        Column(
          modifier = Modifier.padding(20.dp),
          horizontalAlignment = Alignment.CenterHorizontally,
          verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
          Icon(
            Icons.Default.HealthAndSafety,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(32.dp)
          )
          Text(
            text = "No Medical Complaints Logged",
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
          )
          Text(
            text = "Record headaches, colds, allergies, or recurring issues along with what medications or natural remedies helped.",
            style = MaterialTheme.typography.bodySmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
          )
        }
      }
    } else {
      filtered.forEach { complaint ->
        val editable = canEditMember(complaint.memberId)
        val severityColor = when (complaint.severity) {
          ComplaintSeverity.MILD -> Color(0xFFDCFCE7)
          ComplaintSeverity.MODERATE -> Color(0xFFFEF3C7)
          ComplaintSeverity.SEVERE -> MaterialTheme.colorScheme.errorContainer
        }
        val severityTextColor = when (complaint.severity) {
          ComplaintSeverity.MILD -> Color(0xFF166534)
          ComplaintSeverity.MODERATE -> Color(0xFF92400E)
          ComplaintSeverity.SEVERE -> MaterialTheme.colorScheme.onErrorContainer
        }

        Card(
          modifier = Modifier
            .fillMaxWidth()
            .testTag("complaint_card_${complaint.id}"),
          shape = RoundedCornerShape(16.dp),
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
          Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
          ) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.Top
            ) {
              Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
              ) {
                FlowRow(
                  horizontalArrangement = Arrangement.spacedBy(6.dp),
                  verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                  Surface(shape = RoundedCornerShape(6.dp), color = MaterialTheme.colorScheme.secondaryContainer) {
                    Text(
                      text = complaint.memberName.ifBlank { "Member" },
                      style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                      modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                  }
                  Surface(shape = RoundedCornerShape(6.dp), color = severityColor) {
                    Text(
                      text = complaint.severity.shortLabel,
                      style = MaterialTheme.typography.labelSmall.copy(
                        color = severityTextColor,
                        fontWeight = FontWeight.Bold
                      ),
                      modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                  }
                  Surface(shape = RoundedCornerShape(6.dp), color = MaterialTheme.colorScheme.surfaceVariant) {
                    Text(
                      text = complaint.bodyAreaOrCategory,
                      style = MaterialTheme.typography.labelSmall,
                      modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                  }
                }
                Text(
                  text = complaint.title,
                  style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold)
                )
              }

              if (editable) {
                Row {
                  IconButton(
                    onClick = { onEditComplaint(complaint) },
                    modifier = Modifier.testTag("btn_edit_complaint_${complaint.id}")
                  ) {
                    Icon(Icons.Default.Edit, contentDescription = "Edit complaint")
                  }
                  IconButton(
                    onClick = { onDeleteComplaint(complaint.id) },
                    modifier = Modifier.testTag("btn_delete_complaint_${complaint.id}")
                  ) {
                    Icon(Icons.Default.Delete, contentDescription = "Delete complaint", tint = MaterialTheme.colorScheme.error)
                  }
                }
              }
            }

            if (complaint.symptoms.isNotBlank()) {
              Text(
                text = "Symptoms: ${complaint.symptoms}",
                style = MaterialTheme.typography.bodySmall
              )
            }
            if (complaint.onsetDateLabel.isNotBlank() || complaint.triggersOrNotes.isNotBlank()) {
              val detail = buildList {
                if (complaint.onsetDateLabel.isNotBlank()) add("Started: ${complaint.onsetDateLabel}")
                if (complaint.triggersOrNotes.isNotBlank()) add("Notes/Triggers: ${complaint.triggersOrNotes}")
              }.joinToString(" • ")
              Text(
                text = detail,
                style = MaterialTheme.typography.labelSmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
              )
            }
            if (complaint.doctorFollowUpNote.isNotBlank()) {
              Surface(
                shape = RoundedCornerShape(8.dp),
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
              ) {
                Text(
                  text = "Doctor / Follow-up: ${complaint.doctorFollowUpNote}",
                  style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                  modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                )
              }
            }

            // Quick status toggle chips
            if (editable) {
              FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
              ) {
                ComplaintStatus.entries.forEach { st ->
                  FilterChip(
                    selected = complaint.status == st,
                    onClick = { onUpdateStatus(complaint.id, st) },
                    label = { Text(st.shortLabel) }
                  )
                }
              }
            }

            // Treatments & Alternative Remedies Tried
            HorizontalDivider()
            Text(
              text = "Medications & Alternative Remedies Used (${complaint.treatments.size})",
              style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold)
            )
            if (complaint.treatments.isEmpty()) {
              Text(
                text = "None recorded yet — log medications or herbal/home remedies to track what brought relief.",
                style = MaterialTheme.typography.bodySmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
              )
            } else {
              complaint.treatments.forEach { treat ->
                Surface(
                  modifier = Modifier.fillMaxWidth(),
                  shape = RoundedCornerShape(10.dp),
                  color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                ) {
                  Row(
                    modifier = Modifier
                      .fillMaxWidth()
                      .padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                  ) {
                    Icon(
                      imageVector = if (treat.isAlternativeRemedy) Icons.Default.Spa else Icons.Default.Medication,
                      contentDescription = null,
                      tint = if (treat.isAlternativeRemedy) Color(0xFF047857) else MaterialTheme.colorScheme.primary,
                      modifier = Modifier.size(18.dp)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                      Text(
                        text = treat.name + if (treat.dosageOrMethod.isNotBlank()) " — ${treat.dosageOrMethod}" else "",
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold)
                      )
                      Text(
                        text = buildString {
                          append(if (treat.isAlternativeRemedy) "Alternative / Natural Remedy" else "Medication")
                          append(" • ")
                          append(treat.reliefRating.displayName)
                          if (treat.notes.isNotBlank()) append(" • ${treat.notes}")
                        },
                        style = MaterialTheme.typography.labelSmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
                      )
                    }
                    if (editable) {
                      IconButton(onClick = { onDeleteTreatment(complaint.id, treat.id) }) {
                        Icon(
                          Icons.Default.Close,
                          contentDescription = "Remove treatment",
                          modifier = Modifier.size(18.dp)
                        )
                      }
                    }
                  }
                }
              }
            }

            FlowRow(
              horizontalArrangement = Arrangement.spacedBy(8.dp),
              verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
              if (editable) {
                OutlinedButton(
                  onClick = { onAddTreatment(complaint) },
                  contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                  modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("btn_add_treatment_${complaint.id}")
                ) {
                  Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                  Spacer(modifier = Modifier.width(6.dp))
                  Text("Log Med / Remedy")
                }
              }
              OutlinedButton(
                onClick = { onFindRemediesForComplaint(complaint) },
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                modifier = Modifier
                  .heightIn(min = 48.dp)
                  .testTag("btn_find_remedies_${complaint.id}")
              ) {
                Icon(Icons.Default.TipsAndUpdates, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Remedy Suggestions")
              }
            }
          }
        }
      }
    }
  }
}

// -----------------------------------------------------------------------------
// 3. Modals on SafeAreaDialogHost (Schedule, Complaint, Applied Treatment)
// -----------------------------------------------------------------------------

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MedicationScheduleEditorDialog(
  initial: MedicationReminderSchedule?,
  members: List<FamilyMember>,
  defaultMember: FamilyMember?,
  canChangeMember: Boolean,
  cabinetItems: List<MedicineCabinetItem>,
  onSave: (MedicationReminderSchedule) -> Unit,
  onDismiss: () -> Unit
) {
  val startingMember = remember(initial, defaultMember, members) {
    members.firstOrNull { it.id == initial?.memberId } ?: defaultMember ?: members.firstOrNull()
  }
  var selectedMemberId by remember { mutableStateOf(startingMember?.id.orEmpty()) }
  var name by remember { mutableStateOf(initial?.name.orEmpty()) }
  var kind by remember { mutableStateOf(initial?.kind ?: MedicationItemKind.SUPPLEMENT) }
  var dosage by remember { mutableStateOf(initial?.dosage.orEmpty()) }
  var instructions by remember { mutableStateOf(initial?.instructions.orEmpty()) }
  var purpose by remember { mutableStateOf(initial?.purpose.orEmpty()) }
  var frequency by remember { mutableStateOf(initial?.frequency ?: MedicationFrequency.DAILY) }
  var timesText by remember {
    mutableStateOf(
      initial?.reminderTimes?.takeIf { it.isNotEmpty() }?.joinToString(", ") ?: "08:00"
    )
  }
  var reminderEnabled by remember { mutableStateOf(initial?.reminderEnabled ?: true) }
  var linkedCabinetId by remember { mutableStateOf(initial?.linkedCabinetItemId.orEmpty()) }
  var notes by remember { mutableStateOf(initial?.notes.orEmpty()) }

  SafeAreaDialogHost(onDismissRequest = onDismiss) {
    Surface(
      modifier = Modifier
        .fillMaxWidth()
        .widthIn(max = 560.dp)
        .padding(14.dp),
      shape = RoundedCornerShape(24.dp),
      color = MaterialTheme.colorScheme.surface,
      tonalElevation = 6.dp
    ) {
      Column(modifier = Modifier.fillMaxWidth()) {
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 18.dp, vertical = 14.dp),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically
        ) {
          Text(
            text = if (initial == null) "Add Medication / Supplement" else "Edit Medication Routine",
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold)
          )
          IconButton(onClick = onDismiss) {
            Icon(Icons.Default.Close, contentDescription = "Close")
          }
        }
        HorizontalDivider()

        Column(
          modifier = Modifier
            .weight(1f, fill = false)
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
          verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
          if (canChangeMember && members.size > 1) {
            Text(
              text = "Household Member",
              style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold)
            )
            FlowRow(
              horizontalArrangement = Arrangement.spacedBy(6.dp),
              verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
              members.forEach { m ->
                FilterChip(
                  selected = selectedMemberId == m.id,
                  onClick = { selectedMemberId = m.id },
                  label = { Text(m.name) }
                )
              }
            }
          }

          OutlinedTextField(
            value = name,
            onValueChange = { name = it },
            label = { Text("Medication, Vitamin, or Herbal Name *") },
            placeholder = { Text("e.g., Vitamin D3, Prenatal Vitamin, Amoxicillin") },
            singleLine = true,
            modifier = Modifier
              .fillMaxWidth()
              .testTag("input_med_schedule_name")
          )

          Text(
            text = "Category",
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold)
          )
          FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
          ) {
            MedicationItemKind.entries.forEach { k ->
              FilterChip(
                selected = kind == k,
                onClick = { kind = k },
                label = { Text(k.shortLabel) }
              )
            }
          }

          OutlinedTextField(
            value = dosage,
            onValueChange = { dosage = it },
            label = { Text("Dosage") },
            placeholder = { Text("e.g., 1 tablet (1000 IU), 5 ml") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
          )

          OutlinedTextField(
            value = instructions,
            onValueChange = { instructions = it },
            label = { Text("Instructions") },
            placeholder = { Text("e.g., Take after breakfast with water") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
          )

          OutlinedTextField(
            value = purpose,
            onValueChange = { purpose = it },
            label = { Text("Purpose / Wellness Goal") },
            placeholder = { Text("e.g., Immunity, Blood pressure, Seasonal allergy") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
          )

          Text(
            text = "Frequency",
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold)
          )
          FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
          ) {
            MedicationFrequency.entries.forEach { f ->
              FilterChip(
                selected = frequency == f,
                onClick = {
                  frequency = f
                  if (f == MedicationFrequency.TWICE_DAILY && !timesText.contains(",")) {
                    timesText = "08:00, 20:00"
                  }
                },
                label = { Text(f.shortLabel) }
              )
            }
          }

          if (frequency != MedicationFrequency.AS_NEEDED) {
            OutlinedTextField(
              value = timesText,
              onValueChange = { timesText = it },
              label = { Text("Reminder Times (24h HH:mm, comma-separated)") },
              placeholder = { Text("08:00, 20:00") },
              singleLine = true,
              modifier = Modifier
                .fillMaxWidth()
                .testTag("input_med_schedule_times")
            )
            FlowRow(
              horizontalArrangement = Arrangement.spacedBy(6.dp),
              verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
              listOf("07:30", "08:00", "13:00", "20:00", "21:30").forEach { preset ->
                FilterChip(
                  selected = timesText.split(",").map { it.trim() }.contains(preset),
                  onClick = {
                    val cur = timesText.split(",").map { it.trim() }.filter { it.isNotBlank() }.toMutableList()
                    if (cur.contains(preset)) cur.remove(preset) else cur.add(preset)
                    timesText = cur.ifEmpty { listOf(preset) }.sorted().joinToString(", ")
                  },
                  label = { Text(preset) }
                )
              }
            }
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically
            ) {
              Column(modifier = Modifier.weight(1f)) {
                Text("Enable Android Reminder Alerts", style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold))
                Text("Triggers a notification at each scheduled dose time.", style = MaterialTheme.typography.labelSmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant))
              }
              Switch(checked = reminderEnabled, onCheckedChange = { reminderEnabled = it })
            }
          }

          if (cabinetItems.isNotEmpty()) {
            Text(
              text = "Link to Medicine Cabinet (Auto-decrement stock on Take)",
              style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold)
            )
            FlowRow(
              horizontalArrangement = Arrangement.spacedBy(6.dp),
              verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
              FilterChip(
                selected = linkedCabinetId.isBlank(),
                onClick = { linkedCabinetId = "" },
                label = { Text("None") }
              )
              cabinetItems.take(8).forEach { cab ->
                FilterChip(
                  selected = linkedCabinetId == cab.id,
                  onClick = { linkedCabinetId = cab.id },
                  label = { Text(cab.name.take(22)) }
                )
              }
            }
          }

          OutlinedTextField(
            value = notes,
            onValueChange = { notes = it },
            label = { Text("Extra Notes") },
            modifier = Modifier.fillMaxWidth()
          )
        }

        HorizontalDivider()
        FlowRow(
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp),
          horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
          verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
          OutlinedButton(
            onClick = onDismiss,
            modifier = Modifier.heightIn(min = 48.dp)
          ) {
            Text("Cancel")
          }
          Button(
            onClick = {
              val chosenMember = members.firstOrNull { it.id == selectedMemberId } ?: startingMember
              val parsedTimes = timesText.split(",").map { it.trim() }.filter { it.isNotBlank() }
              onSave(
                (initial ?: MedicationReminderSchedule()).copy(
                  memberId = chosenMember?.id.orEmpty(),
                  memberName = chosenMember?.name.orEmpty(),
                  name = name,
                  kind = kind,
                  dosage = dosage,
                  instructions = instructions,
                  purpose = purpose,
                  frequency = frequency,
                  reminderTimes = parsedTimes.ifEmpty { listOf("08:00") },
                  reminderEnabled = reminderEnabled,
                  linkedCabinetItemId = linkedCabinetId,
                  notes = notes
                )
              )
            },
            enabled = name.isNotBlank(),
            modifier = Modifier
              .heightIn(min = 48.dp)
              .testTag("btn_save_med_schedule")
          ) {
            Text("Save Routine")
          }
        }
      }
    }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MedicalComplaintEditorDialog(
  initial: MemberMedicalComplaint?,
  members: List<FamilyMember>,
  defaultMember: FamilyMember?,
  canChangeMember: Boolean,
  onSave: (MemberMedicalComplaint) -> Unit,
  onDismiss: () -> Unit
) {
  val startingMember = remember(initial, defaultMember, members) {
    members.firstOrNull { it.id == initial?.memberId } ?: defaultMember ?: members.firstOrNull()
  }
  var selectedMemberId by remember { mutableStateOf(startingMember?.id.orEmpty()) }
  var title by remember { mutableStateOf(initial?.title.orEmpty()) }
  var bodyArea by remember { mutableStateOf(initial?.bodyAreaOrCategory ?: "General") }
  var symptoms by remember { mutableStateOf(initial?.symptoms.orEmpty()) }
  var severity by remember { mutableStateOf(initial?.severity ?: ComplaintSeverity.MILD) }
  var status by remember { mutableStateOf(initial?.status ?: ComplaintStatus.ACTIVE) }
  var onsetDate by remember { mutableStateOf(initial?.onsetDateLabel.orEmpty()) }
  var triggers by remember { mutableStateOf(initial?.triggersOrNotes.orEmpty()) }
  var doctorNote by remember { mutableStateOf(initial?.doctorFollowUpNote.orEmpty()) }

  SafeAreaDialogHost(onDismissRequest = onDismiss) {
    Surface(
      modifier = Modifier
        .fillMaxWidth()
        .widthIn(max = 560.dp)
        .padding(14.dp),
      shape = RoundedCornerShape(24.dp),
      color = MaterialTheme.colorScheme.surface,
      tonalElevation = 6.dp
    ) {
      Column(modifier = Modifier.fillMaxWidth()) {
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 18.dp, vertical = 14.dp),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically
        ) {
          Text(
            text = if (initial == null) "Log Medical Complaint" else "Edit Medical Complaint",
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold)
          )
          IconButton(onClick = onDismiss) {
            Icon(Icons.Default.Close, contentDescription = "Close")
          }
        }
        HorizontalDivider()

        Column(
          modifier = Modifier
            .weight(1f, fill = false)
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
          verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
          if (canChangeMember && members.size > 1) {
            Text("Member", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold))
            FlowRow(
              horizontalArrangement = Arrangement.spacedBy(6.dp),
              verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
              members.forEach { m ->
                FilterChip(
                  selected = selectedMemberId == m.id,
                  onClick = { selectedMemberId = m.id },
                  label = { Text(m.name) }
                )
              }
            }
          }

          OutlinedTextField(
            value = title,
            onValueChange = { title = it },
            label = { Text("Complaint / Condition *") },
            placeholder = { Text("e.g., Seasonal Sinus Headache, Sore Throat, Mild Eczema") },
            singleLine = true,
            modifier = Modifier
              .fillMaxWidth()
              .testTag("input_complaint_title")
          )

          Text("Area / Category", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold))
          FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
          ) {
            listOf("General", "Head & Pain", "Respiratory", "Digestive", "Skin", "Muscles & Joints", "Allergy", "Sleep").forEach { area ->
              FilterChip(
                selected = bodyArea == area,
                onClick = { bodyArea = area },
                label = { Text(area) }
              )
            }
          }

          Text("Severity", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold))
          FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            ComplaintSeverity.entries.forEach { sev ->
              FilterChip(
                selected = severity == sev,
                onClick = { severity = sev },
                label = { Text(sev.shortLabel) }
              )
            }
          }

          Text("Status", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold))
          FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            ComplaintStatus.entries.forEach { st ->
              FilterChip(
                selected = status == st,
                onClick = { status = st },
                label = { Text(st.shortLabel) }
              )
            }
          }

          OutlinedTextField(
            value = symptoms,
            onValueChange = { symptoms = it },
            label = { Text("Symptoms") },
            placeholder = { Text("Describe how it feels, temperature, or frequency") },
            minLines = 2,
            modifier = Modifier.fillMaxWidth()
          )
          OutlinedTextField(
            value = onsetDate,
            onValueChange = { onsetDate = it },
            label = { Text("When It Started") },
            placeholder = { Text("e.g., Yesterday evening, Oct 12") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
          )
          OutlinedTextField(
            value = triggers,
            onValueChange = { triggers = it },
            label = { Text("Suspected Triggers / Notes") },
            placeholder = { Text("e.g., High pollen, poor sleep, cold wind") },
            modifier = Modifier.fillMaxWidth()
          )
          OutlinedTextField(
            value = doctorNote,
            onValueChange = { doctorNote = it },
            label = { Text("Doctor Advice / Follow-up Reminder") },
            placeholder = { Text("Optional clinician note or next appointment") },
            modifier = Modifier.fillMaxWidth()
          )
        }

        HorizontalDivider()
        FlowRow(
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp),
          horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
          verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
          OutlinedButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) {
            Text("Cancel")
          }
          Button(
            onClick = {
              val chosen = members.firstOrNull { it.id == selectedMemberId } ?: startingMember
              onSave(
                (initial ?: MemberMedicalComplaint()).copy(
                  memberId = chosen?.id.orEmpty(),
                  memberName = chosen?.name.orEmpty(),
                  title = title,
                  bodyAreaOrCategory = bodyArea,
                  symptoms = symptoms,
                  severity = severity,
                  status = status,
                  onsetDateLabel = onsetDate,
                  triggersOrNotes = triggers,
                  doctorFollowUpNote = doctorNote
                )
              )
            },
            enabled = title.isNotBlank(),
            modifier = Modifier
              .heightIn(min = 48.dp)
              .testTag("btn_save_complaint")
          ) {
            Text("Save Complaint")
          }
        }
      }
    }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AppliedTreatmentEditorDialog(
  complaintTitle: String,
  onSave: (AppliedTreatmentRecord) -> Unit,
  onDismiss: () -> Unit
) {
  var name by remember { mutableStateOf("") }
  var isAlternative by remember { mutableStateOf(false) }
  var dosageOrMethod by remember { mutableStateOf("") }
  var relief by remember { mutableStateOf(RemedyReliefRating.UNCERTAIN) }
  var notes by remember { mutableStateOf("") }

  SafeAreaDialogHost(onDismissRequest = onDismiss) {
    Surface(
      modifier = Modifier
        .fillMaxWidth()
        .widthIn(max = 520.dp)
        .padding(14.dp),
      shape = RoundedCornerShape(24.dp),
      color = MaterialTheme.colorScheme.surface,
      tonalElevation = 6.dp
    ) {
      Column(modifier = Modifier.fillMaxWidth()) {
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 18.dp, vertical = 14.dp),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = "Log Medication or Remedy Tried",
              style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold)
            )
            Text(
              text = "For: $complaintTitle",
              style = MaterialTheme.typography.labelSmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
            )
          }
          IconButton(onClick = onDismiss) {
            Icon(Icons.Default.Close, contentDescription = "Close")
          }
        }
        HorizontalDivider()

        Column(
          modifier = Modifier
            .weight(1f, fill = false)
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
          verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
          FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(
              selected = !isAlternative,
              onClick = { isAlternative = false },
              label = { Text("Medication (Rx / OTC)") }
            )
            FilterChip(
              selected = isAlternative,
              onClick = { isAlternative = true },
              label = { Text("Alternative / Natural Remedy") }
            )
          }

          OutlinedTextField(
            value = name,
            onValueChange = { name = it },
            label = { Text(if (isAlternative) "Remedy Name *" else "Medication Name *") },
            placeholder = {
              Text(if (isAlternative) "e.g., Warm Ginger-Honey Tea, Steam Inhalation" else "e.g., Ibuprofen 200mg, Cetirizine")
            },
            singleLine = true,
            modifier = Modifier
              .fillMaxWidth()
              .testTag("input_treatment_name")
          )

          OutlinedTextField(
            value = dosageOrMethod,
            onValueChange = { dosageOrMethod = it },
            label = { Text("Dosage / Method") },
            placeholder = { Text("e.g., 1 tablet with water, 15 min warm compress") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
          )

          Text("How well did it help?", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold))
          FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
          ) {
            RemedyReliefRating.entries.forEach { rating ->
              FilterChip(
                selected = relief == rating,
                onClick = { relief = rating },
                label = { Text(rating.displayName) }
              )
            }
          }

          OutlinedTextField(
            value = notes,
            onValueChange = { notes = it },
            label = { Text("Response / Side-Effect Notes") },
            modifier = Modifier.fillMaxWidth()
          )
        }

        HorizontalDivider()
        FlowRow(
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp),
          horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
          verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
          OutlinedButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) {
            Text("Cancel")
          }
          Button(
            onClick = {
              onSave(
                AppliedTreatmentRecord(
                  name = name,
                  isAlternativeRemedy = isAlternative,
                  dosageOrMethod = dosageOrMethod,
                  reliefRating = relief,
                  notes = notes
                )
              )
            },
            enabled = name.isNotBlank(),
            modifier = Modifier
              .heightIn(min = 48.dp)
              .testTag("btn_save_treatment")
          ) {
            Text("Save Record")
          }
        }
      }
    }
  }
}
