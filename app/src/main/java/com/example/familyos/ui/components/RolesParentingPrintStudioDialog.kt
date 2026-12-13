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
import com.example.familyos.domain.RolesAndParentingPrintRenderer
import com.example.familyos.model.MemberHouseholdRoleCharter
import com.example.familyos.model.RolesAndParentingSnapshot
import com.example.familyos.model.RolesParentingPrintSheetType

/**
 * Wrap-safe Print Studio modal on [SafeAreaDialogHost] with a pinned bottom action bar
 * so Print & Share PDF buttons are always completely visible on every screen size.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RolesParentingPrintStudioDialog(
  householdName: String,
  snapshot: RolesAndParentingSnapshot,
  visibleCharters: List<MemberHouseholdRoleCharter>,
  canPrintRoles: Boolean,
  canPrintParenting: Boolean,
  initialSheet: RolesParentingPrintSheetType? = null,
  onStatusBanner: (String) -> Unit,
  onDismiss: () -> Unit
) {
  val context = LocalContext.current
  val availableSheets = remember(canPrintRoles, canPrintParenting) {
    buildList {
      if (canPrintRoles) add(RolesParentingPrintSheetType.HOUSEHOLD_ROLE_CHARTER)
      if (canPrintParenting) {
        add(RolesParentingPrintSheetType.PRE_BIRTH_CHECKLIST_BUDGET)
        add(RolesParentingPrintSheetType.FAMILY_VALUES_POSTER)
        add(RolesParentingPrintSheetType.CALM_DISCIPLINE_GUIDE)
        add(RolesParentingPrintSheetType.TRAINING_MILESTONES_ROADMAP)
      }
    }
  }
  var selectedSheet by remember(availableSheets, initialSheet) {
    mutableStateOf(
      initialSheet?.takeIf { it in availableSheets }
        ?: availableSheets.firstOrNull()
        ?: RolesParentingPrintSheetType.HOUSEHOLD_ROLE_CHARTER
    )
  }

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
              text = "Print Role Charter & Parenting Sheets",
              style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold)
            )
            Text(
              text = "Crisp A4/Letter sheets formatted for your binder, fridge, or nursery wall.",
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
          availableSheets.forEach { sheet ->
            val isSelected = selectedSheet == sheet
            Surface(
              modifier = Modifier
                .fillMaxWidth()
                .clickable { selectedSheet = sheet }
                .testTag("print_sheet_option_${sheet.name.lowercase()}"),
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

          // Live content summary preview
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
              val summaryText = when (selectedSheet) {
                RolesParentingPrintSheetType.HOUSEHOLD_ROLE_CHARTER ->
                  "${visibleCharters.size} visible member charter(s) with assigned roles, missions, and stated responsibilities."
                RolesParentingPrintSheetType.PRE_BIRTH_CHECKLIST_BUDGET ->
                  "${snapshot.preBirthChecklist.size} pre-birth checklist steps + ${snapshot.preBirthBudget.size} baby budget lines (Target: ${RolesAndParentingPrintRenderer.formatMoney(snapshot.preBirthBudget.sumOf { it.estimatedCents })})."
                RolesParentingPrintSheetType.FAMILY_VALUES_POSTER ->
                  "${snapshot.coreValues.size} core family values with parent modeling commitments and daily teaching prompts."
                RolesParentingPrintSheetType.CALM_DISCIPLINE_GUIDE ->
                  "${snapshot.disciplinePlaybook.size} calm discipline boundaries, coaching scripts, logical consequences, and repair steps."
                RolesParentingPrintSheetType.TRAINING_MILESTONES_ROADMAP ->
                  "${snapshot.trainingMilestones.size} developmental milestones spanning Infant (0–1 yr) through Teen & Launch (13–18 yrs)."
              }
              Text(
                text = summaryText,
                style = MaterialTheme.typography.bodySmall
              )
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
              val ok = RolesAndParentingPrintRenderer.shareSheetPdf(
                context = context,
                sheetType = selectedSheet,
                householdName = householdName,
                snapshot = snapshot,
                visibleCharters = visibleCharters
              )
              if (!ok) onStatusBanner("Could not create shareable PDF right now.")
            },
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
            modifier = Modifier
              .heightIn(min = 48.dp)
              .testTag("btn_share_roles_parenting_pdf")
          ) {
            Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text("Share PDF")
          }
          Button(
            onClick = {
              val ok = RolesAndParentingPrintRenderer.printSheet(
                context = context,
                sheetType = selectedSheet,
                householdName = householdName,
                snapshot = snapshot,
                visibleCharters = visibleCharters
              )
              if (!ok) onStatusBanner("Printing is unavailable on this device.")
            },
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
            modifier = Modifier
              .heightIn(min = 48.dp)
              .testTag("btn_print_roles_parenting_sheet")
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
