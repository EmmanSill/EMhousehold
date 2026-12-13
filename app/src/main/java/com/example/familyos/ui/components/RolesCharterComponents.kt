package com.example.familyos.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FamilyRestroom
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.familyos.model.AssignedHouseholdRole
import com.example.familyos.model.FamilyMember
import com.example.familyos.model.HouseholdPermissionsPolicy
import com.example.familyos.model.HouseholdResponsibilityItem
import com.example.familyos.model.HouseholdRoleTitle
import com.example.familyos.model.MemberHouseholdRoleCharter
import com.example.familyos.model.MemberPermissionProfile
import com.example.familyos.model.ResponsibilityCadence
import com.example.familyos.model.RolesVisibilityMode

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MemberRoleCharterCard(
  charter: MemberHouseholdRoleCharter,
  member: FamilyMember?,
  isAdmin: Boolean,
  isCurrentMember: Boolean,
  visibilityBadgeLabel: String?,
  onEditMission: () -> Unit,
  onAddRole: () -> Unit,
  onDeleteRole: (AssignedHouseholdRole) -> Unit,
  onAddResponsibility: (AssignedHouseholdRole) -> Unit,
  onEditResponsibility: (AssignedHouseholdRole, HouseholdResponsibilityItem) -> Unit,
  onDeleteResponsibility: (AssignedHouseholdRole, HouseholdResponsibilityItem) -> Unit
) {
  val avatarColor = remember(charter.avatarColorHex) {
    runCatching { Color(android.graphics.Color.parseColor(charter.avatarColorHex)) }
      .getOrElse { Color(0xFF1E1B4B) }
  }

  Card(
    modifier = Modifier
      .fillMaxWidth()
      .testTag("member_role_charter_card_${charter.memberId}"),
    shape = RoundedCornerShape(20.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border = BorderStroke(
      width = if (isCurrentMember) 1.5.dp else 1.dp,
      color = if (isCurrentMember) MaterialTheme.colorScheme.primary.copy(alpha = 0.55f) else MaterialTheme.colorScheme.outlineVariant
    ),
    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
  ) {
    Column(
      modifier = Modifier.padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
      // Header row: Avatar, Name, Badges, Add Role
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
      ) {
        Box(
          modifier = Modifier
            .size(44.dp)
            .clip(CircleShape)
            .background(avatarColor),
          contentAlignment = Alignment.Center
        ) {
          Text(
            text = charter.memberName.trim().take(1).uppercase().ifBlank { "?" },
            style = MaterialTheme.typography.titleMedium.copy(color = Color.White, fontWeight = FontWeight.ExtraBold)
          )
        }

        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
          ) {
            Text(
              text = charter.memberName.ifBlank { member?.name ?: "Household Member" },
              style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold)
            )
            if (isCurrentMember) {
              Surface(
                shape = RoundedCornerShape(8.dp),
                color = MaterialTheme.colorScheme.primaryContainer
              ) {
                Text(
                  text = "You",
                  style = MaterialTheme.typography.labelSmall.copy(
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    fontWeight = FontWeight.Bold
                  ),
                  modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                )
              }
            }
          }

          FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
          ) {
            if (charter.hasParentingTitle) {
              Surface(
                shape = RoundedCornerShape(8.dp),
                color = MaterialTheme.colorScheme.tertiaryContainer
              ) {
                Row(
                  modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                  Icon(
                    imageVector = Icons.Default.FamilyRestroom,
                    contentDescription = null,
                    modifier = Modifier.size(12.dp),
                    tint = MaterialTheme.colorScheme.onTertiaryContainer
                  )
                  Text(
                    text = "Parenting Role",
                    style = MaterialTheme.typography.labelSmall.copy(
                      color = MaterialTheme.colorScheme.onTertiaryContainer,
                      fontWeight = FontWeight.Bold
                    )
                  )
                }
              }
            }
            if (!visibilityBadgeLabel.isNullOrBlank()) {
              Surface(
                shape = RoundedCornerShape(8.dp),
                color = MaterialTheme.colorScheme.surfaceVariant
              ) {
                Text(
                  text = "Sees: $visibilityBadgeLabel",
                  style = MaterialTheme.typography.labelSmall.copy(
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontWeight = FontWeight.SemiBold
                  ),
                  modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                )
              }
            }
          }
        }

        if (isAdmin) {
          OutlinedButton(
            onClick = onAddRole,
            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
            modifier = Modifier
              .heightIn(min = 40.dp)
              .testTag("btn_add_role_${charter.memberId}")
          ) {
            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(4.dp))
            Text("Role", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold))
          }
        }
      }

      // Household Mission Statement
      Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
      ) {
        Row(
          modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = "HOUSEHOLD MISSION",
              style = MaterialTheme.typography.labelSmall.copy(
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.ExtraBold
              )
            )
            Text(
              text = charter.householdMission.ifBlank { "No mission statement yet." },
              style = MaterialTheme.typography.bodySmall.copy(color = MaterialTheme.colorScheme.onSurface)
            )
          }
          if (isAdmin) {
            IconButton(
              onClick = onEditMission,
              modifier = Modifier.testTag("btn_edit_mission_${charter.memberId}")
            ) {
              Icon(
                imageVector = Icons.Default.Edit,
                contentDescription = "Edit mission",
                modifier = Modifier.size(18.dp),
                tint = MaterialTheme.colorScheme.primary
              )
            }
          }
        }
      }

      // Assigned Roles + Stated Responsibilities
      if (charter.roles.isEmpty()) {
        Text(
          text = "No household roles assigned yet. Admins can assign Husband, Wife, Guardian, or custom roles.",
          style = MaterialTheme.typography.bodySmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
        )
      } else {
        charter.roles.forEach { role ->
          Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.8f))
          ) {
            Column(
              modifier = Modifier.padding(12.dp),
              verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
              ) {
                Row(
                  modifier = Modifier.weight(1f),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                  Icon(
                    imageVector = if (role.isParentingRole) Icons.Default.FamilyRestroom else Icons.Default.Badge,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                    tint = if (role.isParentingRole) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.primary
                  )
                  Text(
                    text = role.effectiveTitle,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold)
                  )
                }
                if (isAdmin) {
                  Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                    IconButton(
                      onClick = { onAddResponsibility(role) },
                      modifier = Modifier.testTag("btn_add_resp_${role.id}")
                    ) {
                      Icon(
                        imageVector = Icons.Default.Add,
                        contentDescription = "Add responsibility",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                      )
                    }
                    IconButton(
                      onClick = { onDeleteRole(role) },
                      modifier = Modifier.testTag("btn_delete_role_${role.id}")
                    ) {
                      Icon(
                        imageVector = Icons.Default.Delete,
                        contentDescription = "Remove role",
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(18.dp)
                      )
                    }
                  }
                }
              }

              if (role.summary.isNotBlank()) {
                Text(
                  text = role.summary,
                  style = MaterialTheme.typography.bodySmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
                )
              }

              if (role.responsibilities.isEmpty()) {
                Text(
                  text = "No specific responsibilities listed under this role yet.",
                  style = MaterialTheme.typography.labelSmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
                )
              } else {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                role.responsibilities.forEach { duty ->
                  Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                  ) {
                    Icon(
                      imageVector = Icons.Default.CheckCircle,
                      contentDescription = null,
                      modifier = Modifier
                        .padding(top = 2.dp)
                        .size(15.dp),
                      tint = MaterialTheme.colorScheme.primary
                    )
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                      Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                      ) {
                        Text(
                          text = duty.title,
                          style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                          modifier = Modifier.weight(1f, fill = false)
                        )
                        Surface(
                          shape = RoundedCornerShape(6.dp),
                          color = MaterialTheme.colorScheme.secondaryContainer
                        ) {
                          Text(
                            text = duty.cadence.shortLabel,
                            style = MaterialTheme.typography.labelSmall.copy(
                              color = MaterialTheme.colorScheme.onSecondaryContainer,
                              fontWeight = FontWeight.SemiBold
                            ),
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                          )
                        }
                      }
                      if (duty.description.isNotBlank()) {
                        Text(
                          text = duty.description,
                          style = MaterialTheme.typography.labelSmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
                        )
                      }
                      if (duty.accountabilityNote.isNotBlank()) {
                        Text(
                          text = "Accountability: ${duty.accountabilityNote}",
                          style = MaterialTheme.typography.labelSmall.copy(
                            color = MaterialTheme.colorScheme.tertiary,
                            fontWeight = FontWeight.Medium
                          )
                        )
                      }
                    }
                    if (isAdmin) {
                      Row {
                        IconButton(
                          onClick = { onEditResponsibility(role, duty) },
                          modifier = Modifier.size(36.dp)
                        ) {
                          Icon(Icons.Default.Edit, contentDescription = "Edit responsibility", modifier = Modifier.size(16.dp))
                        }
                        IconButton(
                          onClick = { onDeleteResponsibility(role, duty) },
                          modifier = Modifier.size(36.dp)
                        ) {
                          Icon(
                            Icons.Default.Delete,
                            contentDescription = "Delete responsibility",
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(16.dp)
                          )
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AssignHouseholdRoleDialog(
  member: FamilyMember,
  onDismiss: () -> Unit,
  onConfirm: (HouseholdRoleTitle, String, String, Boolean) -> Unit
) {
  var selectedTitle by remember { mutableStateOf(HouseholdRoleTitle.HUSBAND) }
  var customTitle by remember { mutableStateOf("") }
  var summary by remember { mutableStateOf(HouseholdRoleTitle.HUSBAND.defaultSummary) }
  var includeStarterDuties by remember { mutableStateOf(true) }

  SafeAreaDialogHost(onDismissRequest = onDismiss) {
    Surface(
      modifier = Modifier
        .fillMaxWidth()
        .widthIn(max = 540.dp)
        .padding(16.dp),
      shape = RoundedCornerShape(24.dp),
      color = MaterialTheme.colorScheme.surface,
      tonalElevation = 6.dp
    ) {
      Column(modifier = Modifier.fillMaxWidth()) {
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 18.dp, vertical = 14.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = "Assign Role to ${member.name}",
              style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold)
            )
            Text(
              text = "Husband, Wife, or Guardian automatically unlocks Parenting Preparedness.",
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
            .padding(18.dp),
          verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
          Text(
            text = "Choose Role Title",
            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
          )
          FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
          ) {
            HouseholdRoleTitle.entries.forEach { preset ->
              FilterChip(
                selected = selectedTitle == preset,
                onClick = {
                  selectedTitle = preset
                  summary = preset.defaultSummary
                },
                label = {
                  Text(
                    text = if (preset.isParentingTitle) "${preset.displayName} ★" else preset.displayName,
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold)
                  )
                },
                modifier = Modifier.testTag("chip_role_preset_${preset.name.lowercase()}")
              )
            }
          }

          if (selectedTitle == HouseholdRoleTitle.CUSTOM) {
            OutlinedTextField(
              value = customTitle,
              onValueChange = { customTitle = it },
              label = { Text("Custom Role Title") },
              placeholder = { Text("e.g., Family Historian, Study Mentor") },
              singleLine = true,
              modifier = Modifier
                .fillMaxWidth()
                .testTag("input_custom_role_title")
            )
          }

          OutlinedTextField(
            value = summary,
            onValueChange = { summary = it },
            label = { Text("Role Summary") },
            minLines = 2,
            maxLines = 4,
            modifier = Modifier
              .fillMaxWidth()
              .testTag("input_role_summary")
          )

          if (selectedTitle != HouseholdRoleTitle.CUSTOM) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween
            ) {
              Column(modifier = Modifier.weight(1f)) {
                Text("Include Starter Responsibilities", style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold))
                Text(
                  "Pre-fill clear, editable duties for ${selectedTitle.displayName}",
                  style = MaterialTheme.typography.labelSmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
                )
              }
              Switch(checked = includeStarterDuties, onCheckedChange = { includeStarterDuties = it })
            }
          }
        }
        HorizontalDivider()
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp),
          horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End)
        ) {
          TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) {
            Text("Cancel")
          }
          Button(
            onClick = {
              if (selectedTitle == HouseholdRoleTitle.CUSTOM && customTitle.isBlank()) return@Button
              onConfirm(selectedTitle, customTitle, summary, includeStarterDuties)
            },
            enabled = selectedTitle != HouseholdRoleTitle.CUSTOM || customTitle.isNotBlank(),
            modifier = Modifier
              .heightIn(min = 48.dp)
              .testTag("btn_confirm_assign_role")
          ) {
            Text("Assign Role")
          }
        }
      }
    }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ResponsibilityEditorDialog(
  roleTitle: String,
  existing: HouseholdResponsibilityItem?,
  onDismiss: () -> Unit,
  onSave: (HouseholdResponsibilityItem) -> Unit
) {
  var title by remember(existing) { mutableStateOf(existing?.title.orEmpty()) }
  var description by remember(existing) { mutableStateOf(existing?.description.orEmpty()) }
  var cadence by remember(existing) { mutableStateOf(existing?.cadence ?: ResponsibilityCadence.WEEKLY) }
  var accountability by remember(existing) { mutableStateOf(existing?.accountabilityNote.orEmpty()) }

  SafeAreaDialogHost(onDismissRequest = onDismiss) {
    Surface(
      modifier = Modifier
        .fillMaxWidth()
        .widthIn(max = 520.dp)
        .padding(16.dp),
      shape = RoundedCornerShape(24.dp),
      color = MaterialTheme.colorScheme.surface,
      tonalElevation = 6.dp
    ) {
      Column(modifier = Modifier.fillMaxWidth()) {
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 18.dp, vertical = 14.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween
        ) {
          Text(
            text = if (existing == null) "Add Responsibility ($roleTitle)" else "Edit Responsibility",
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold)
          )
          IconButton(onClick = onDismiss) { Icon(Icons.Default.Close, contentDescription = "Close") }
        }
        HorizontalDivider()
        Column(
          modifier = Modifier
            .weight(1f, fill = false)
            .verticalScroll(rememberScrollState())
            .padding(18.dp),
          verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
          OutlinedTextField(
            value = title,
            onValueChange = { title = it },
            label = { Text("Responsibility Title") },
            placeholder = { Text("e.g., Weekly Family Budget Review") },
            singleLine = true,
            modifier = Modifier
              .fillMaxWidth()
              .testTag("input_resp_title")
          )
          OutlinedTextField(
            value = description,
            onValueChange = { description = it },
            label = { Text("Clear Expectations / Details") },
            minLines = 2,
            maxLines = 4,
            modifier = Modifier
              .fillMaxWidth()
              .testTag("input_resp_desc")
          )
          Text("Cadence / Rhythm", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold))
          FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            ResponsibilityCadence.entries.forEach { item ->
              FilterChip(
                selected = cadence == item,
                onClick = { cadence = item },
                label = { Text(item.shortLabel) }
              )
            }
          }
          OutlinedTextField(
            value = accountability,
            onValueChange = { accountability = it },
            label = { Text("Accountability / Support Note (Optional)") },
            placeholder = { Text("e.g., Reviewed together Sunday evening") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
          )
        }
        HorizontalDivider()
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp),
          horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End)
        ) {
          TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) { Text("Cancel") }
          Button(
            onClick = {
              onSave(
                (existing ?: HouseholdResponsibilityItem()).copy(
                  title = title.trim(),
                  description = description.trim(),
                  cadence = cadence,
                  accountabilityNote = accountability.trim()
                )
              )
            },
            enabled = title.isNotBlank(),
            modifier = Modifier
              .heightIn(min = 48.dp)
              .testTag("btn_save_responsibility")
          ) {
            Text("Save Duty")
          }
        }
      }
    }
  }
}

@Composable
fun MissionEditorDialog(
  memberName: String,
  initialMission: String,
  onDismiss: () -> Unit,
  onSave: (String) -> Unit
) {
  var mission by remember(initialMission) { mutableStateOf(initialMission) }

  SafeAreaDialogHost(onDismissRequest = onDismiss) {
    Surface(
      modifier = Modifier
        .fillMaxWidth()
        .widthIn(max = 480.dp)
        .padding(16.dp),
      shape = RoundedCornerShape(24.dp),
      color = MaterialTheme.colorScheme.surface,
      tonalElevation = 6.dp
    ) {
      Column(modifier = Modifier.fillMaxWidth()) {
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 18.dp, vertical = 14.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween
        ) {
          Text(
            text = "Mission for $memberName",
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold)
          )
          IconButton(onClick = onDismiss) { Icon(Icons.Default.Close, contentDescription = "Close") }
        }
        HorizontalDivider()
        Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
          OutlinedTextField(
            value = mission,
            onValueChange = { mission = it },
            label = { Text("Household Mission Statement") },
            minLines = 3,
            maxLines = 5,
            modifier = Modifier
              .fillMaxWidth()
              .testTag("input_member_mission")
          )
        }
        HorizontalDivider()
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp),
          horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End)
        ) {
          TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) { Text("Cancel") }
          Button(
            onClick = { onSave(mission) },
            modifier = Modifier
              .heightIn(min = 48.dp)
              .testTag("btn_save_mission")
          ) {
            Text("Save")
          }
        }
      }
    }
  }
}

/**
 * Quick Admin Governance Visibility Sheet right inside the Roles & Parenting Hub:
 * Lets Household Admins control per-member visibility (`All Roles`, `Own Only`, `Hidden`)
 * and Parenting Preparedness Hub access (`Auto`, `Allow`, `Hide`).
 */
@Composable
fun AdminRolesVisibilityDialog(
  members: List<FamilyMember>,
  policy: HouseholdPermissionsPolicy,
  foundingCreatorUid: String,
  coAdminUids: Set<String>,
  onUpdateMemberProfile: (FamilyMember, (MemberPermissionProfile) -> MemberPermissionProfile, String) -> Unit,
  onDismiss: () -> Unit
) {
  SafeAreaDialogHost(onDismissRequest = onDismiss) {
    Surface(
      modifier = Modifier
        .fillMaxWidth()
        .widthIn(max = 580.dp)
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
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
          Icon(
            imageVector = Icons.Default.AdminPanelSettings,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary
          )
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = "Admin Visibility Controls",
              style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold)
            )
            Text(
              text = "Choose who can view Household Roles & Responsibilities and Parenting Prep.",
              style = MaterialTheme.typography.labelSmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
            )
          }
          IconButton(onClick = onDismiss) { Icon(Icons.Default.Close, contentDescription = "Close") }
        }
        HorizontalDivider()
        Column(
          modifier = Modifier
            .weight(1f, fill = false)
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
          verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
          members.forEach { member ->
            val uid = member.linkedUid.orEmpty()
            val isFounder = foundingCreatorUid.isNotBlank() && uid == foundingCreatorUid
            val isCoAdmin = uid.isNotBlank() && uid in coAdminUids
            val profile = policy.resolveProfile(
              member = member,
              memberUid = uid,
              isFoundingCreator = isFounder
            )
            val isMemberAdmin = isFounder || isCoAdmin || profile.isCoAdmin

            Surface(
              modifier = Modifier.fillMaxWidth(),
              shape = RoundedCornerShape(16.dp),
              color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
              border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
              Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
              ) {
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.SpaceBetween
                ) {
                  Text(
                    text = member.name,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold)
                  )
                  Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = if (isMemberAdmin) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.secondaryContainer
                  ) {
                    Text(
                      text = if (isMemberAdmin) "ADMIN (FULL)" else profile.rolePreset.shortLabel.uppercase(),
                      style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                      modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                    )
                  }
                }

                Text(
                  text = "Roles & Responsibilities Visibility",
                  style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold)
                )
                val currentMode = if (isMemberAdmin) RolesVisibilityMode.ALL_ROLES else profile.rolesVisibilityMode
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                  RolesVisibilityMode.entries.forEach { mode ->
                    FilterChip(
                      selected = currentMode == mode,
                      enabled = !isMemberAdmin,
                      onClick = {
                        onUpdateMemberProfile(
                          member,
                          { it.copy(rolesVisibilityMode = mode) },
                          "Updated Roles visibility for ${member.name} to ${mode.shortLabel}."
                        )
                      },
                      label = { Text(mode.shortLabel, style = MaterialTheme.typography.labelSmall) },
                      leadingIcon = {
                        Icon(
                          imageVector = when (mode) {
                            RolesVisibilityMode.ALL_ROLES -> Icons.Default.Visibility
                            RolesVisibilityMode.OWN_ONLY -> Icons.Default.Lock
                            RolesVisibilityMode.HIDDEN -> Icons.Default.VisibilityOff
                          },
                          contentDescription = null,
                          modifier = Modifier.size(14.dp)
                        )
                      },
                      modifier = Modifier
                        .weight(1f)
                        .testTag("vis_mode_${member.id}_${mode.name.lowercase()}")
                    )
                  }
                }

                Text(
                  text = "Parenting Preparedness System Access",
                  style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold)
                )
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                  listOf(
                    Triple(null, "Auto (Role)", "auto"),
                    Triple(true, "Allow", "allow"),
                    Triple(false, "Hide", "hide")
                  ).forEach { (overrideVal, label, key) ->
                    FilterChip(
                      selected = if (isMemberAdmin) overrideVal == true else profile.parentingHubAccessOverride == overrideVal,
                      enabled = !isMemberAdmin,
                      onClick = {
                        onUpdateMemberProfile(
                          member,
                          { it.copy(parentingHubAccessOverride = overrideVal) },
                          "Updated Parenting access for ${member.name} to $label."
                        )
                      },
                      label = { Text(label, style = MaterialTheme.typography.labelSmall) },
                      modifier = Modifier
                        .weight(1f)
                        .testTag("parent_override_${member.id}_$key")
                    )
                  }
                }
              }
            }
          }
        }
        HorizontalDivider()
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp),
          horizontalArrangement = Arrangement.End
        ) {
          Button(
            onClick = onDismiss,
            modifier = Modifier
              .heightIn(min = 48.dp)
              .testTag("btn_close_admin_visibility")
          ) {
            Text("Done")
          }
        }
      }
    }
  }
}
