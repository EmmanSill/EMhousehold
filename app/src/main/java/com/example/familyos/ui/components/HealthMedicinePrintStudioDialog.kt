package com.example.familyos.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.familyos.domain.HealthMedicinePrintRenderer
import com.example.familyos.model.FamilyMember
import com.example.familyos.model.HealthMedicinePrintSheetType
import com.example.familyos.model.HealthMedicineSnapshot

/**
 * Wrap-safe Print Studio modal on [SafeAreaDialogHost] with pinned bottom Share PDF & Print buttons.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HealthMedicinePrintStudioDialog(
  householdName: String,
  snapshot: HealthMedicineSnapshot,
  selectedMember: FamilyMember?,
  onStatusBanner: (String) -> Unit,
  onDismiss: () -> Unit
) {
  val context = LocalContext.current
  var selectedSheet by remember { mutableStateOf(HealthMedicinePrintSheetType.MEDICATION_SCHEDULE) }
  var filterToSelectedMember by remember(selectedMember) { mutableStateOf(selectedMember != null) }

  val effectiveMemberId = if (filterToSelectedMember) selectedMember?.id else null
  val effectiveMemberName = if (filterToSelectedMember) selectedMember?.name else null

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
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = "Print Health & Medicine Sheets",
              style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold)
            )
            Text(
              text = "Ready for fridge check-off, doctor visits, or cabinet expiry audits.",
              style = MaterialTheme.typography.labelSmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
            )
          }
          IconButton(onClick = onDismiss) {
            Icon(Icons.Default.Close, contentDescription = "Close print studio")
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
          if (selectedMember != null && selectedSheet != HealthMedicinePrintSheetType.MEDICINE_CABINET_AUDIT) {
            Text(
              text = "Print Scope",
              style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold)
            )
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              FilterChip(
                selected = filterToSelectedMember,
                onClick = { filterToSelectedMember = true },
                label = { Text("${selectedMember.name} Only") }
              )
              FilterChip(
                selected = !filterToSelectedMember,
                onClick = { filterToSelectedMember = false },
                label = { Text("Whole Household") }
              )
            }
          }

          HealthMedicinePrintSheetType.entries.forEach { sheet ->
            val isSelected = selectedSheet == sheet
            Surface(
              modifier = Modifier
                .fillMaxWidth()
                .clickable { selectedSheet = sheet }
                .testTag("health_print_option_${sheet.name.lowercase()}"),
              shape = RoundedCornerShape(14.dp),
              color = if (isSelected) {
                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
              } else {
                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
              },
              border = BorderStroke(
                width = if (isSelected) 1.5.dp else 1.dp,
                color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
              )
            ) {
              Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
              ) {
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.SpaceBetween,
                  verticalAlignment = Alignment.CenterVertically
                ) {
                  Text(
                    text = sheet.title,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                    modifier = Modifier.weight(1f)
                  )
                  Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.secondaryContainer
                  ) {
                    Text(
                      text = sheet.badge,
                      style = MaterialTheme.typography.labelSmall.copy(
                        color = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSecondaryContainer,
                        fontWeight = FontWeight.Bold
                      ),
                      modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                  }
                }
                Text(
                  text = sheet.subtitle,
                  style = MaterialTheme.typography.labelSmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
                )
              }
            }
          }

          // Live preview summary
          Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
          ) {
            Column(
              modifier = Modifier.padding(12.dp),
              verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
              Text(
                text = "INCLUDED IN THIS PRINTOUT",
                style = MaterialTheme.typography.labelSmall.copy(
                  color = MaterialTheme.colorScheme.primary,
                  fontWeight = FontWeight.ExtraBold
                )
              )
              val previewText = when (selectedSheet) {
                HealthMedicinePrintSheetType.MEDICATION_SCHEDULE -> {
                  val count = snapshot.schedules.count { effectiveMemberId.isNullOrBlank() || it.memberId == effectiveMemberId }
                  "$count medication/supplement schedule(s) with dosages, times, instructions, and check-off boxes."
                }
                HealthMedicinePrintSheetType.MEDICAL_COMPLAINTS_LOG -> {
                  val count = snapshot.complaints.count { effectiveMemberId.isNullOrBlank() || it.memberId == effectiveMemberId }
                  "$count tracked complaint(s) with severity, symptoms, remedies tried, and doctor follow-up notes."
                }
                HealthMedicinePrintSheetType.MEDICINE_CABINET_AUDIT ->
                  "${snapshot.cabinetItems.size} family medicine cabinet item(s) with stock counts, locations, and expiry statuses."
              }
              Text(text = previewText, style = MaterialTheme.typography.bodySmall)
            }
          }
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
            onClick = {
              val ok = HealthMedicinePrintRenderer.shareSheetPdf(
                context = context,
                sheetType = selectedSheet,
                householdName = householdName,
                memberFilterId = effectiveMemberId,
                memberFilterName = effectiveMemberName,
                snapshot = snapshot
              )
              if (!ok) onStatusBanner("Could not generate shareable PDF right now.")
            },
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
            modifier = Modifier
              .heightIn(min = 48.dp)
              .testTag("btn_share_health_pdf")
          ) {
            Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text("Share PDF")
          }
          Button(
            onClick = {
              val ok = HealthMedicinePrintRenderer.printSheet(
                context = context,
                sheetType = selectedSheet,
                householdName = householdName,
                memberFilterId = effectiveMemberId,
                memberFilterName = effectiveMemberName,
                snapshot = snapshot
              )
              if (!ok) onStatusBanner("Printing is unavailable on this device.")
            },
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
            modifier = Modifier
              .heightIn(min = 48.dp)
              .testTag("btn_print_health_sheet")
          ) {
            Icon(Icons.Default.Print, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text("Print Sheet")
          }
        }
      }
    }
  }
}
