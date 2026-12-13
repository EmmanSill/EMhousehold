package com.example.familyos.ui.screens

import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Bedtime
import androidx.compose.material.icons.filled.Brush
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.MarkEmailUnread
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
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
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.familyos.data.remote.CloudHouseholdMembership
import com.example.familyos.domain.CareOutreachHelper
import com.example.familyos.domain.GiftBudgetPlan
import com.example.familyos.domain.UpcomingRelationshipDate
import com.example.familyos.model.ActorGovernanceContext
import com.example.familyos.model.AdminAuditCategory
import com.example.familyos.model.AdminAuditLogEntry
import com.example.familyos.model.CareChannel
import com.example.familyos.model.FamilyMember
import androidx.compose.material.icons.filled.Visibility
import com.example.familyos.model.GovernanceSpace
import com.example.familyos.model.GovernanceSpaceGroup
import com.example.familyos.model.HouseholdPermissionsPolicy
import com.example.familyos.model.HouseholdRolePreset
import com.example.familyos.model.HouseholdRule
import com.example.familyos.model.MemberPermissionProfile
import com.example.familyos.model.RecordMutationScope
import com.example.familyos.model.RelationshipPerson
import com.example.familyos.model.SpacePermission
import com.example.familyos.ui.components.GovernanceActionBanner
import com.example.familyos.ui.components.MergedFinanceAndCapabilitiesSection
import com.example.familyos.ui.components.SpaceMutationScopeSelector
import com.example.familyos.ui.components.spaceIcon
import com.example.ui.theme.RoseAllergy
import com.example.ui.theme.RoseAllergyContainer
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

enum class AdminHouseholdTab(
  val shortLabel: String,
  val icon: ImageVector,
  val testTag: String
) {
  MEMBERS("Members", Icons.Default.Group, "admin_tab_members"),
  PERMISSIONS("Roles", Icons.Default.AdminPanelSettings, "admin_tab_permissions"),
  RULES_SPACES("Rules", Icons.Default.Tune, "admin_tab_rules"),
  AUDIT_LOG("Audit", Icons.Default.History, "admin_tab_audit")
}

@OptIn(ExperimentalLayoutApi::class)
fun LazyListScope.membersInvitesTabItems(
  familyMembers: List<FamilyMember>,
  householdName: String,
  householdInviteCode: String,
  invitesLocked: Boolean,
  isHouseholdCreator: Boolean,
  actorGovernance: ActorGovernanceContext,
  permissionsPolicy: HouseholdPermissionsPolicy,
  foundingCreatorUid: String,
  foundingCreatorMemberId: String,
  pendingJoinRequests: List<CloudHouseholdMembership>,
  selectedApprovalPresets: MutableMap<String, HouseholdRolePreset>,
  relationshipPeople: List<RelationshipPerson>,
  upcomingRelationshipDates: List<UpcomingRelationshipDate>,
  giftBudgetPlan: GiftBudgetPlan?,
  currencySymbol: String,
  onToggleInvitesLocked: (Boolean) -> Unit,
  onRequestRegenerateCode: () -> Unit,
  onApproveJoinRequest: (CloudHouseholdMembership, HouseholdRolePreset) -> Unit,
  onDeclineJoinRequest: (CloudHouseholdMembership) -> Unit,
  onEditMemberProfile: (FamilyMember) -> Unit,
  onInspectMemberPermissions: (FamilyMember) -> Unit,
  onRequestRemoveMember: (FamilyMember) -> Unit,
  onShowBanner: (String) -> Unit,
  onOpenCareComposer: (RelationshipPerson, CareChannel, UpcomingRelationshipDate?) -> Unit,
  onOpenGiftSheet: (RelationshipPerson) -> Unit
) {
  // 1. Invite Pass & Lock Card
  item(key = "invite_pass_card") {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    Card(
      modifier = Modifier.fillMaxWidth(),
      shape = RoundedCornerShape(18.dp),
      colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
      border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
      elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.weight(1f)
          ) {
            Icon(
              imageVector = Icons.Default.Key,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.primary,
              modifier = Modifier.size(20.dp)
            )
            Text(
              text = "Family Invite Pass",
              style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold)
            )
          }
          Surface(
            shape = RoundedCornerShape(999.dp),
            color = if (invitesLocked) {
              MaterialTheme.colorScheme.errorContainer
            } else {
              MaterialTheme.colorScheme.primaryContainer
            }
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
              Icon(
                imageVector = if (invitesLocked) Icons.Default.Lock else Icons.Default.LockOpen,
                contentDescription = null,
                tint = if (invitesLocked) MaterialTheme.colorScheme.onErrorContainer else MaterialTheme.colorScheme.onPrimaryContainer,
                modifier = Modifier.size(13.dp)
              )
              Text(
                text = if (invitesLocked) "Joins Paused" else "Open",
                style = MaterialTheme.typography.labelSmall.copy(
                  fontWeight = FontWeight.ExtraBold,
                  color = if (invitesLocked) MaterialTheme.colorScheme.onErrorContainer else MaterialTheme.colorScheme.onPrimaryContainer
                )
              )
            }
          }
        }

        if (householdInviteCode.isNotBlank()) {
          Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f))
          ) {
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically
            ) {
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = "UNIQUE FAMILY CODE",
                  style = MaterialTheme.typography.labelSmall.copy(
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontWeight = FontWeight.Bold
                  )
                )
                Text(
                  text = householdInviteCode,
                  style = MaterialTheme.typography.headlineSmall.copy(
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Black,
                    letterSpacing = 2.sp,
                    color = MaterialTheme.colorScheme.primary
                  ),
                  modifier = Modifier.testTag("text_family_invite_code")
                )
              }
              if (actorGovernance.canManageInvites()) {
                OutlinedButton(
                  onClick = onRequestRegenerateCode,
                  modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("btn_regenerate_family_code"),
                  shape = RoundedCornerShape(12.dp),
                  contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                ) {
                  Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                  Spacer(modifier = Modifier.width(6.dp))
                  Text("Rotate", fontWeight = FontWeight.Bold)
                }
              }
            }
          }

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
          ) {
            FilledTonalButton(
              onClick = {
                clipboard.setText(AnnotatedString(householdInviteCode))
                onShowBanner("Copied Family Code $householdInviteCode.")
              },
              modifier = Modifier
                .weight(1f)
                .heightIn(min = 48.dp)
                .testTag("btn_copy_family_code"),
              shape = RoundedCornerShape(12.dp)
            ) {
              Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
              Spacer(modifier = Modifier.width(6.dp))
              Text("Copy Code", fontWeight = FontWeight.Bold)
            }
            Button(
              onClick = {
                val shareText = "Join our \"$householdName\" household on FamilyOS!\n\n" +
                  "1. Sign in with Google\n" +
                  "2. Choose 'Join Existing Family'\n" +
                  "3. Enter Unique Family Code: $householdInviteCode"
                val shareIntent = Intent(Intent.ACTION_SEND).apply {
                  type = "text/plain"
                  putExtra(Intent.EXTRA_SUBJECT, "Join $householdName on FamilyOS")
                  putExtra(Intent.EXTRA_TEXT, shareText)
                }
                runCatching {
                  val chooser = Intent.createChooser(shareIntent, "Share Family Invite Pass").apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                  }
                  context.startActivity(chooser)
                }
              },
              enabled = !invitesLocked,
              modifier = Modifier
                .weight(1f)
                .heightIn(min = 48.dp)
                .testTag("btn_share_family_code"),
              shape = RoundedCornerShape(12.dp)
            ) {
              Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(16.dp))
              Spacer(modifier = Modifier.width(6.dp))
              Text("Share Pass", fontWeight = FontWeight.Bold)
            }
          }
        } else {
          GovernanceActionBanner(
            message = "Sign in with Google and create or join a cloud household to generate a live Unique Family Code for other devices."
          )
        }

        if (actorGovernance.canManageInvites()) {
          HorizontalDivider()
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .minimumInteractiveComponentSize(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
          ) {
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = "Pause New Joins (Invite Lock)",
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold)
              )
              Text(
                text = "Blocks new code requests server-side while keeping existing members synced",
                style = MaterialTheme.typography.labelSmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
              )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Switch(
              checked = invitesLocked,
              onCheckedChange = onToggleInvitesLocked,
              modifier = Modifier.testTag("switch_lock_household_invites")
            )
          }
        }
      }
    }
  }

  // 2. Pending Join Requests Queue (Creator)
  if (isHouseholdCreator && pendingJoinRequests.isNotEmpty()) {
    item(key = "pending_queue_header") {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
          Icon(
            imageVector = Icons.Default.MarkEmailUnread,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.error,
            modifier = Modifier.size(20.dp)
          )
          Text(
            text = "Approval Queue (${pendingJoinRequests.size})",
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold)
          )
        }
      }
    }

    items(pendingJoinRequests, key = { "pending_${it.id}" }) { req ->
      val chosenPreset = selectedApprovalPresets[req.id] ?: HouseholdRolePreset.ADULT
      val assignablePresets = listOf(
        HouseholdRolePreset.ADULT,
        HouseholdRolePreset.TEEN,
        HouseholdRolePreset.CHILD,
        HouseholdRolePreset.READ_ONLY
      )
      Card(
        modifier = Modifier
          .fillMaxWidth()
          .testTag("pending_request_card_${req.id}"),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.2.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f))
      ) {
        Column(
          modifier = Modifier
            .fillMaxWidth()
            .padding(14.dp),
          verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
          ) {
            Box(
              modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primaryContainer),
              contentAlignment = Alignment.Center
            ) {
              Text(
                text = req.displayName.firstOrNull()?.uppercaseChar()?.toString() ?: "?",
                style = MaterialTheme.typography.titleMedium.copy(
                  color = MaterialTheme.colorScheme.onPrimaryContainer,
                  fontWeight = FontWeight.ExtraBold
                )
              )
            }
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = req.displayName,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
              )
              Text(
                text = req.email.ifBlank { "Requested role: ${req.role}" },
                style = MaterialTheme.typography.labelSmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
              )
            }
          }

          Text(
            text = "Assign Starting Role",
            style = MaterialTheme.typography.labelMedium.copy(
              color = MaterialTheme.colorScheme.primary,
              fontWeight = FontWeight.Bold
            )
          )
          FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.fillMaxWidth()
          ) {
            assignablePresets.forEach { preset ->
              FilterChip(
                selected = chosenPreset == preset,
                onClick = { selectedApprovalPresets[req.id] = preset },
                label = { Text(preset.shortLabel, fontWeight = FontWeight.Bold) },
                leadingIcon = if (chosenPreset == preset) {
                  { Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(14.dp)) }
                } else null,
                modifier = Modifier.heightIn(min = 48.dp)
              )
            }
          }

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
          ) {
            OutlinedButton(
              onClick = { onDeclineJoinRequest(req) },
              modifier = Modifier
                .weight(1f)
                .heightIn(min = 48.dp)
                .testTag("btn_decline_join_${req.id}"),
              shape = RoundedCornerShape(12.dp)
            ) {
              Icon(Icons.Default.Close, contentDescription = null, modifier = Modifier.size(16.dp))
              Spacer(modifier = Modifier.width(6.dp))
              Text("Decline", fontWeight = FontWeight.Bold)
            }
            Button(
              onClick = { onApproveJoinRequest(req, chosenPreset) },
              modifier = Modifier
                .weight(1f)
                .heightIn(min = 48.dp)
                .testTag("btn_approve_join_${req.id}"),
              shape = RoundedCornerShape(12.dp)
            ) {
              Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp))
              Spacer(modifier = Modifier.width(6.dp))
              Text("Approve", fontWeight = FontWeight.ExtraBold)
            }
          }
        }
      }
    }
  }

  // 3. Household Roster Section
  item(key = "roster_header") {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically
    ) {
      Text(
        text = "Household Roster (${familyMembers.size})",
        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold)
      )
      Surface(
        shape = RoundedCornerShape(999.dp),
        color = MaterialTheme.colorScheme.secondaryContainer
      ) {
        Text(
          text = "${familyMembers.count { it.linkedUid.isNotBlank() }} Cloud-Linked",
          style = MaterialTheme.typography.labelSmall.copy(
            color = MaterialTheme.colorScheme.onSecondaryContainer,
            fontWeight = FontWeight.Bold
          ),
          modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
        )
      }
    }
  }

  items(familyMembers, key = { "member_${it.id}" }) { member ->
    val isCreatorMember = (foundingCreatorUid.isNotBlank() && member.linkedUid == foundingCreatorUid) ||
      (foundingCreatorMemberId.isNotBlank() && member.id == foundingCreatorMemberId)
    val resolvedProfile = remember(member, permissionsPolicy, isCreatorMember) {
      permissionsPolicy.resolveProfile(member, member.linkedUid, isCreatorMember)
    }
    val badgeText = when {
      isCreatorMember -> "CREATOR"
      resolvedProfile.isCoAdmin -> "CO-ADMIN"
      else -> resolvedProfile.rolePreset.shortLabel.uppercase()
    }
    val fallbackColor = MaterialTheme.colorScheme.primary
    val avatarColor = remember(member.avatarColorHex) {
      runCatching { Color(android.graphics.Color.parseColor(member.avatarColorHex)) }
        .getOrDefault(fallbackColor)
    }
    val canEditThisMember = actorGovernance.isAdmin ||
      (member.linkedUid.isNotBlank() && member.linkedUid == actorGovernance.actorUid)
    val canRemoveThisMember = actorGovernance.canRemoveMembers() && !isCreatorMember

    Card(
      modifier = Modifier
        .fillMaxWidth()
        .testTag("member_roster_card_${member.id}"),
      shape = RoundedCornerShape(18.dp),
      colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
      border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
      ) {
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
              text = member.name.firstOrNull()?.uppercaseChar()?.toString() ?: "M",
              style = MaterialTheme.typography.titleMedium.copy(
                color = Color.White,
                fontWeight = FontWeight.ExtraBold
              )
            )
          }
          Column(modifier = Modifier.weight(1f)) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
              Text(
                text = member.name,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f, fill = false)
              )
              if (member.linkedUid.isNotBlank()) {
                Icon(
                  imageVector = Icons.Default.VerifiedUser,
                  contentDescription = "Google-linked member",
                  tint = MaterialTheme.colorScheme.primary,
                  modifier = Modifier.size(16.dp)
                )
              }
            }
            FlowRow(
              horizontalArrangement = Arrangement.spacedBy(6.dp),
              verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
              Surface(
                shape = RoundedCornerShape(8.dp),
                color = if (isCreatorMember || resolvedProfile.isCoAdmin) {
                  MaterialTheme.colorScheme.primaryContainer
                } else {
                  MaterialTheme.colorScheme.surfaceVariant
                }
              ) {
                Text(
                  text = badgeText,
                  style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = FontWeight.ExtraBold,
                    color = if (isCreatorMember || resolvedProfile.isCoAdmin) {
                      MaterialTheme.colorScheme.onPrimaryContainer
                    } else {
                      MaterialTheme.colorScheme.onSurfaceVariant
                    }
                  ),
                  modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                )
              }
              if (member.linkedUid.isNotBlank()) {
                Surface(
                  shape = RoundedCornerShape(8.dp),
                  color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f)
                ) {
                  Text(
                    text = "Synced Account",
                    style = MaterialTheme.typography.labelSmall.copy(
                      color = MaterialTheme.colorScheme.onSecondaryContainer,
                      fontWeight = FontWeight.SemiBold
                    ),
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                  )
                }
              }
            }
          }
        }

        // Allergies & Preferences summary
        if (member.allergies.isNotEmpty() || member.dietaryRestrictions.isNotEmpty() || member.dislikes.isNotEmpty()) {
          FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
          ) {
            member.allergies.forEach { allergy ->
              Surface(
                shape = RoundedCornerShape(8.dp),
                color = RoseAllergyContainer
              ) {
                Row(
                  modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                  Icon(
                    imageVector = Icons.Default.Warning,
                    contentDescription = null,
                    tint = RoseAllergy,
                    modifier = Modifier.size(12.dp)
                  )
                  Text(
                    text = "Allergy: $allergy",
                    style = MaterialTheme.typography.labelSmall.copy(
                      color = RoseAllergy,
                      fontWeight = FontWeight.Bold
                    )
                  )
                }
              }
            }
            if (member.dietaryRestrictions.isNotEmpty()) {
              Text(
                text = "Diet: ${member.dietaryRestrictions.joinToString(", ")}",
                style = MaterialTheme.typography.bodySmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
              )
            }
            if (member.dislikes.isNotEmpty()) {
              Text(
                text = "Dislikes: ${member.dislikes.joinToString(", ")}",
                style = MaterialTheme.typography.bodySmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
              )
            }
          }
        }

        // Action Row (Edit Profile, Manage Role, Remove)
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalAlignment = Alignment.CenterVertically
        ) {
          if (canEditThisMember) {
            OutlinedButton(
              onClick = { onEditMemberProfile(member) },
              modifier = Modifier
                .weight(1f)
                .heightIn(min = 48.dp)
                .testTag("btn_edit_member_${member.id}"),
              shape = RoundedCornerShape(12.dp),
              contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
            ) {
              Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(15.dp))
              Spacer(modifier = Modifier.width(6.dp))
              Text("Dietary", maxLines = 1, overflow = TextOverflow.Ellipsis, fontWeight = FontWeight.Bold)
            }
          }
          if (actorGovernance.canManageMemberPermissions()) {
            FilledTonalButton(
              onClick = { onInspectMemberPermissions(member) },
              modifier = Modifier
                .weight(1f)
                .heightIn(min = 48.dp)
                .testTag("btn_member_permissions_${member.id}"),
              shape = RoundedCornerShape(12.dp),
              contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
            ) {
              Icon(Icons.Default.AdminPanelSettings, contentDescription = null, modifier = Modifier.size(15.dp))
              Spacer(modifier = Modifier.width(6.dp))
              Text("Access", maxLines = 1, overflow = TextOverflow.Ellipsis, fontWeight = FontWeight.Bold)
            }
          }
          if (canRemoveThisMember) {
            IconButton(
              onClick = { onRequestRemoveMember(member) },
              modifier = Modifier
                .size(48.dp)
                .testTag("btn_remove_member_${member.id}")
            ) {
              Icon(
                imageVector = Icons.Default.Delete,
                contentDescription = "Remove ${member.name}",
                tint = MaterialTheme.colorScheme.error
              )
            }
          }
        }

        // Preserved Relationship Care & Gift outreach links
        val matchedRelPerson = remember(relationshipPeople, member) {
          relationshipPeople.firstOrNull {
            !it.isDeleted && (
              it.linkedFamilyMemberId == member.id ||
                it.fullName.equals(member.name, ignoreCase = true) ||
                it.nickname.equals(member.name, ignoreCase = true)
              )
          }
        }
        if (matchedRelPerson != null) {
          val nextRelDate = remember(upcomingRelationshipDates, matchedRelPerson.id) {
            upcomingRelationshipDates.firstOrNull { !it.isExternalContact && it.personId == matchedRelPerson.id }
          }
          val giftAlloc = remember(giftBudgetPlan, matchedRelPerson.id) {
            giftBudgetPlan?.allocations?.firstOrNull { !it.isExternalContact && it.targetId == matchedRelPerson.id }
          }
          HorizontalDivider()
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
          ) {
            FilledTonalButton(
              onClick = { onOpenCareComposer(matchedRelPerson, matchedRelPerson.preferredCareChannel, nextRelDate) },
              modifier = Modifier
                .weight(1f)
                .heightIn(min = 48.dp)
                .testTag("btn_profile_care_${member.id}"),
              shape = RoundedCornerShape(10.dp),
              contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
            ) {
              Icon(Icons.Default.Forum, contentDescription = null, modifier = Modifier.size(15.dp))
              Spacer(modifier = Modifier.width(6.dp))
              Text("Care", maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            OutlinedButton(
              onClick = { onOpenGiftSheet(matchedRelPerson) },
              modifier = Modifier
                .weight(1f)
                .heightIn(min = 48.dp)
                .testTag("btn_profile_gift_${member.id}"),
              shape = RoundedCornerShape(10.dp),
              contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
            ) {
              Icon(Icons.Default.CardGiftcard, contentDescription = null, modifier = Modifier.size(15.dp))
              Spacer(modifier = Modifier.width(6.dp))
              val giftLabel = if (giftAlloc != null && giftAlloc.perGiftAmountCents > 0) {
                "Gift ${CareOutreachHelper.formatGiftAmount(giftAlloc.perGiftAmountCents, currencySymbol)}"
              } else "Gift Plan"
              Text(giftLabel, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
          }
        }
      }
    }
  }
}

@OptIn(ExperimentalLayoutApi::class)
fun LazyListScope.permissionsRolesTabItems(
  familyMembers: List<FamilyMember>,
  selectedMemberId: String,
  onSelectMember: (String) -> Unit,
  selectedSpaceGroup: GovernanceSpaceGroup? = null,
  onSelectSpaceGroup: (GovernanceSpaceGroup?) -> Unit = {},
  actorGovernance: ActorGovernanceContext,
  permissionsPolicy: HouseholdPermissionsPolicy,
  foundingCreatorUid: String,
  foundingCreatorMemberId: String,
  transferCandidates: List<FamilyMember>,
  onApplyRolePreset: (FamilyMember, HouseholdRolePreset) -> Unit,
  onUpdateSpacePermission: (FamilyMember, GovernanceSpace, SpacePermission) -> Unit,
  onUpdateSystemPrivilege: (FamilyMember, Boolean, Boolean) -> Unit,
  onUpdateMemberProfile: (FamilyMember, (MemberPermissionProfile) -> MemberPermissionProfile, String) -> Unit = { _, _, _ -> },
  onStartPreviewAsMember: (FamilyMember) -> Unit = {},
  onToggleCoAdmin: (FamilyMember, Boolean) -> Unit,
  onOpenTransferOwnership: () -> Unit
) {
  val canManage = actorGovernance.canManageMemberPermissions()
  val selectedMember = familyMembers.firstOrNull { it.id == selectedMemberId } ?: familyMembers.firstOrNull()
  val isTargetFoundingCreator = selectedMember != null && (
    (foundingCreatorUid.isNotBlank() && selectedMember.linkedUid == foundingCreatorUid) ||
      (foundingCreatorMemberId.isNotBlank() && selectedMember.id == foundingCreatorMemberId)
    )
  val targetProfile = selectedMember?.let {
    permissionsPolicy.resolveProfile(it, it.linkedUid, isTargetFoundingCreator)
  }

  if (!canManage) {
    item(key = "perm_readonly_banner") {
      GovernanceActionBanner(
        message = "You are viewing permissions in read-only mode. Only the Founding Creator or a Co-Admin can update roles.",
        isWarning = true
      )
    }
  }

  item(key = "perm_member_selector") {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Text(
          text = "1. Select Member",
          style = MaterialTheme.typography.titleSmall.copy(
            color = MaterialTheme.colorScheme.primary,
            fontWeight = FontWeight.ExtraBold
          )
        )
        if (selectedMember != null && (actorGovernance.isAdmin || actorGovernance.realActorIsAdmin)) {
          FilledTonalButton(
            onClick = { onStartPreviewAsMember(selectedMember) },
            modifier = Modifier
              .heightIn(min = 48.dp)
              .testTag("cmd_btn_preview_as_member"),
            shape = RoundedCornerShape(12.dp),
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
          ) {
            Icon(Icons.Default.Visibility, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text("Preview as ${selectedMember.name}", fontWeight = FontWeight.ExtraBold)
          }
        }
      }
      LazyRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.fillMaxWidth()
      ) {
        items(familyMembers, key = { "perm_sel_${it.id}" }) { member ->
          val isCreatorMember = (foundingCreatorUid.isNotBlank() && member.linkedUid == foundingCreatorUid) ||
            (foundingCreatorMemberId.isNotBlank() && member.id == foundingCreatorMemberId)
          val profile = permissionsPolicy.resolveProfile(member, member.linkedUid, isCreatorMember)
          val badge = when {
            isCreatorMember -> "CREATOR"
            profile.isCoAdmin -> "CO-ADMIN"
            else -> profile.rolePreset.shortLabel.uppercase()
          }
          val isSelected = selectedMember?.id == member.id
          val fallbackColor = MaterialTheme.colorScheme.primary
          val avatarColor = remember(member.avatarColorHex) {
            runCatching { Color(android.graphics.Color.parseColor(member.avatarColorHex)) }
              .getOrDefault(fallbackColor)
          }
          Surface(
            modifier = Modifier
              .heightIn(min = 52.dp)
              .clip(RoundedCornerShape(14.dp))
              .clickable { onSelectMember(member.id) }
              .testTag("cmd_perm_member_${member.id}"),
            shape = RoundedCornerShape(14.dp),
            color = if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
            border = BorderStroke(
              width = if (isSelected) 1.5.dp else 1.dp,
              color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
            )
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
              Box(
                modifier = Modifier
                  .size(30.dp)
                  .clip(CircleShape)
                  .background(avatarColor),
                contentAlignment = Alignment.Center
              ) {
                Text(
                  text = member.name.firstOrNull()?.uppercaseChar()?.toString() ?: "M",
                  style = MaterialTheme.typography.labelMedium.copy(color = Color.White, fontWeight = FontWeight.ExtraBold)
                )
              }
              Column {
                Text(
                  text = member.name,
                  style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis
                )
                Text(
                  text = badge,
                  style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (isCreatorMember || profile.isCoAdmin) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                  )
                )
              }
            }
          }
        }
      }
    }
  }

  if (selectedMember != null && targetProfile != null) {
    val matrixEditable = canManage && !isTargetFoundingCreator && !targetProfile.isCoAdmin
    val fullAdminAuthority = isTargetFoundingCreator || targetProfile.isCoAdmin

    // 2. Role Presets Card
    item(key = "perm_role_presets") {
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
          Text(
            text = "2. Role Preset for ${selectedMember.name}",
            style = MaterialTheme.typography.titleSmall.copy(
              color = MaterialTheme.colorScheme.primary,
              fontWeight = FontWeight.ExtraBold
            )
          )
          FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.fillMaxWidth()
          ) {
            HouseholdRolePreset.entries.forEach { preset ->
              val isSelected = if (isTargetFoundingCreator) {
                preset == HouseholdRolePreset.CO_ADMIN
              } else {
                targetProfile.rolePreset == preset && (preset != HouseholdRolePreset.CO_ADMIN || targetProfile.isCoAdmin)
              }
              val enabled = canManage && !isTargetFoundingCreator &&
                (preset != HouseholdRolePreset.CO_ADMIN || actorGovernance.canPromoteCoAdmins())
              FilterChip(
                selected = isSelected,
                onClick = {
                  if (preset == HouseholdRolePreset.CO_ADMIN) {
                    onToggleCoAdmin(selectedMember, true)
                  } else {
                    if (targetProfile.isCoAdmin && actorGovernance.canPromoteCoAdmins()) {
                      onToggleCoAdmin(selectedMember, false)
                    }
                    onApplyRolePreset(selectedMember, preset)
                  }
                },
                enabled = enabled,
                label = { Text(preset.shortLabel, fontWeight = FontWeight.Bold) },
                leadingIcon = if (isSelected) {
                  { Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp)) }
                } else null,
                modifier = Modifier
                  .heightIn(min = 48.dp)
                  .testTag("cmd_preset_${preset.name.lowercase()}")
              )
            }
          }
          Text(
            text = if (isTargetFoundingCreator) {
              "Founding Creator holds permanent full Admin authority across all ${GovernanceSpace.entries.size} spaces."
            } else {
              targetProfile.rolePreset.description
            },
            style = MaterialTheme.typography.bodySmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
          )
        }
      }
    }

    // 3. Full 12-Space Matrix Header + Group Filters
    item(key = "perm_matrix_header") {
      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
          text = "3. 12-Space Visibility, Edit & Delete Matrix",
          style = MaterialTheme.typography.titleSmall.copy(
            color = MaterialTheme.colorScheme.primary,
            fontWeight = FontWeight.ExtraBold
          )
        )
        LazyRow(
          horizontalArrangement = Arrangement.spacedBy(6.dp),
          modifier = Modifier.fillMaxWidth()
        ) {
          item(key = "grp_all") {
            FilterChip(
              selected = selectedSpaceGroup == null,
              onClick = { onSelectSpaceGroup(null) },
              label = { Text("All (${GovernanceSpace.entries.size})", fontWeight = FontWeight.Bold) },
              modifier = Modifier
                .heightIn(min = 48.dp)
                .testTag("cmd_space_group_all")
            )
          }
          items(GovernanceSpaceGroup.entries, key = { "grp_${it.name}" }) { group ->
            FilterChip(
              selected = selectedSpaceGroup == group,
              onClick = { onSelectSpaceGroup(group) },
              label = { Text(group.shortLabel, fontWeight = FontWeight.Bold) },
              modifier = Modifier
                .heightIn(min = 48.dp)
                .testTag("cmd_space_group_${group.name.lowercase()}")
            )
          }
        }
        if (!matrixEditable && fullAdminAuthority) {
          GovernanceActionBanner(
            message = "Founding Creator & Co-Admins automatically have full View, Add, Check-Off, Edit Any & Delete Any access across all ${GovernanceSpace.entries.size} spaces."
          )
        }
      }
    }

    val visibleSpaces = GovernanceSpace.entries.filter {
      selectedSpaceGroup == null || it.group == selectedSpaceGroup
    }

    items(visibleSpaces, key = { "space_perm_${it.name}" }) { space ->
      val currentPerm = targetProfile.forSpace(space)
      val spaceEnabled = permissionsPolicy.isSpaceEnabled(space)
      Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
      ) {
        Column(
          modifier = Modifier.padding(14.dp),
          verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(8.dp),
              modifier = Modifier.weight(1f)
            ) {
              Icon(
                imageVector = spaceIcon(space),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(20.dp)
              )
              Column {
                Text(
                  text = space.displayName,
                  style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis
                )
                Text(
                  text = space.subtitle,
                  style = MaterialTheme.typography.labelSmall.copy(
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 11.sp
                  ),
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis
                )
              }
            }
            if (!spaceEnabled) {
              Surface(
                shape = RoundedCornerShape(8.dp),
                color = MaterialTheme.colorScheme.surfaceVariant
              ) {
                Text(
                  text = "Space Paused",
                  style = MaterialTheme.typography.labelSmall.copy(
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontWeight = FontWeight.Bold
                  ),
                  modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                )
              }
            }
          }

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
          ) {
            CommandSpaceChip(
              label = "View",
              selected = if (fullAdminAuthority) true else currentPerm.canView,
              enabled = matrixEditable,
              onClick = {
                val nextView = !currentPerm.canView
                onUpdateSpacePermission(
                  selectedMember,
                  space,
                  if (!nextView) {
                    SpacePermission(
                      canView = false,
                      canCreate = false,
                      canCheckOff = false,
                      editScope = RecordMutationScope.NONE,
                      deleteScope = RecordMutationScope.NONE
                    )
                  } else {
                    currentPerm.copy(canView = true)
                  }
                )
              },
              modifier = Modifier
                .weight(1f)
                .testTag("cmd_perm_${space.name.lowercase()}_view")
            )
            CommandSpaceChip(
              label = "Add",
              selected = if (fullAdminAuthority) true else currentPerm.canCreate,
              enabled = matrixEditable,
              onClick = {
                val nextCreate = !currentPerm.canCreate
                onUpdateSpacePermission(
                  selectedMember,
                  space,
                  currentPerm.copy(
                    canView = if (nextCreate) true else currentPerm.canView,
                    canCreate = nextCreate
                  )
                )
              },
              modifier = Modifier
                .weight(1f)
                .testTag("cmd_perm_${space.name.lowercase()}_create")
            )
            CommandSpaceChip(
              label = "Check Off",
              selected = if (fullAdminAuthority) true else currentPerm.canCheckOff,
              enabled = matrixEditable,
              onClick = {
                val nextCheck = !currentPerm.canCheckOff
                onUpdateSpacePermission(
                  selectedMember,
                  space,
                  currentPerm.copy(
                    canView = if (nextCheck) true else currentPerm.canView,
                    canCheckOff = nextCheck
                  )
                )
              },
              modifier = Modifier
                .weight(1f)
                .testTag("cmd_perm_${space.name.lowercase()}_checkoff")
            )
          }

          SpaceMutationScopeSelector(
            label = "Edit Records",
            selectedScope = currentPerm.editScope,
            enabled = matrixEditable && (fullAdminAuthority || currentPerm.canView),
            isAdminOverridden = fullAdminAuthority,
            onSelectScope = { scope ->
              onUpdateSpacePermission(
                selectedMember,
                space,
                currentPerm.copy(
                  canView = if (scope != RecordMutationScope.NONE) true else currentPerm.canView,
                  editScope = scope
                )
              )
            },
            testTagPrefix = "cmd_perm_${space.name.lowercase()}_edit"
          )

          SpaceMutationScopeSelector(
            label = "Delete Records",
            selectedScope = currentPerm.deleteScope,
            enabled = matrixEditable && (fullAdminAuthority || currentPerm.canView),
            isAdminOverridden = fullAdminAuthority,
            onSelectScope = { scope ->
              onUpdateSpacePermission(
                selectedMember,
                space,
                currentPerm.copy(
                  canView = if (scope != RecordMutationScope.NONE) true else currentPerm.canView,
                  deleteScope = scope
                )
              )
            },
            testTagPrefix = "cmd_perm_${space.name.lowercase()}_delete"
          )
        }
      }
    }

    // 4 & 5. Merged Finance & Home Bank Access + Special Capabilities + Leadership Delegation
    item(key = "perm_system_and_delegation") {
      Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        MergedFinanceAndCapabilitiesSection(
          selectedMember = selectedMember,
          targetProfile = targetProfile,
          isTargetFoundingCreator = isTargetFoundingCreator,
          matrixEditable = matrixEditable,
          onUpdateSystemPrivilege = onUpdateSystemPrivilege,
          onUpdateMemberProfile = onUpdateMemberProfile,
          testTagPrefix = "cmd_perm"
        )

        // Co-Admin Delegation & Ownership Transfer
        Card(
          modifier = Modifier.fillMaxWidth(),
          shape = RoundedCornerShape(18.dp),
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
          Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
              Icon(
                imageVector = Icons.Default.Shield,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary
              )
              Text(
                text = "Leadership & Delegation",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold)
              )
            }

            Row(
              modifier = Modifier
                .fillMaxWidth()
                .minimumInteractiveComponentSize(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically
            ) {
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = if (isTargetFoundingCreator) {
                    "${selectedMember.name} is Founding Creator"
                  } else {
                    "Co-Admin Delegation (${selectedMember.name})"
                  },
                  style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold)
                )
                Text(
                  text = if (isTargetFoundingCreator) {
                    "Permanent Founding Creator authority"
                  } else {
                    "Shares permission editing, house rules, branding & space reset tools"
                  },
                  style = MaterialTheme.typography.labelSmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
                )
              }
              Switch(
                checked = isTargetFoundingCreator || targetProfile.isCoAdmin,
                onCheckedChange = { promote -> onToggleCoAdmin(selectedMember, promote) },
                enabled = actorGovernance.canPromoteCoAdmins() && !isTargetFoundingCreator,
                modifier = Modifier.testTag("cmd_switch_coadmin_${selectedMember.id}")
              )
            }

            if (actorGovernance.canTransferOwnership()) {
              HorizontalDivider()
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
              ) {
                Column(modifier = Modifier.weight(1f)) {
                  Text(
                    text = "Transfer Household Ownership",
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold)
                  )
                  Text(
                    text = if (transferCandidates.isEmpty()) {
                      "Approve another Google-linked member first to enable handoff"
                    } else {
                      "Safely pass Founding Creator control to another approved member"
                    },
                    style = MaterialTheme.typography.labelSmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
                  )
                }
                Spacer(modifier = Modifier.width(10.dp))
                OutlinedButton(
                  onClick = onOpenTransferOwnership,
                  enabled = transferCandidates.isNotEmpty(),
                  modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("btn_open_transfer_ownership"),
                  shape = RoundedCornerShape(12.dp),
                  colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                  border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.55f))
                ) {
                  Icon(Icons.Default.SwapHoriz, contentDescription = null, modifier = Modifier.size(16.dp))
                  Spacer(modifier = Modifier.width(6.dp))
                  Text("Transfer", fontWeight = FontWeight.Bold)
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
private fun CommandSpaceChip(
  label: String,
  selected: Boolean,
  enabled: Boolean,
  onClick: () -> Unit,
  modifier: Modifier = Modifier
) {
  FilterChip(
    selected = selected,
    onClick = onClick,
    enabled = enabled,
    modifier = modifier.heightIn(min = 48.dp),
    label = {
      Text(
        text = label,
        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
        maxLines = 1,
        overflow = TextOverflow.Ellipsis
      )
    },
    leadingIcon = if (selected) {
      { Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(14.dp)) }
    } else null,
    colors = FilterChipDefaults.filterChipColors(
      selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
      selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
    )
  )
}

@OptIn(ExperimentalLayoutApi::class)
fun LazyListScope.rulesSpacesTabItems(
  actorGovernance: ActorGovernanceContext,
  permissionsPolicy: HouseholdPermissionsPolicy,
  onToggleSpaceEnabled: (GovernanceSpace, Boolean) -> Unit,
  onOpenQuietHoursEditor: () -> Unit,
  onOpenAddRule: () -> Unit,
  onEditRule: (HouseholdRule) -> Unit,
  onToggleRulePinned: (String) -> Unit,
  onDeleteRule: (String) -> Unit,
  onOpenBrandingStudio: () -> Unit,
  onOpenCleanSlateReset: () -> Unit,
  onOpenSyncCenter: () -> Unit
) {
  val canEditRules = actorGovernance.canManageHouseRulesAndSpaces()
  val activeSpaces = permissionsPolicy.effectiveEnabledSpaces()

  // 1. Household Space Toggles (all 6 spaces)
  item(key = "rules_spaces_toggles") {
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
              text = "Active Household Spaces",
              style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold)
            )
            Text(
              text = "Toggle which of the ${GovernanceSpace.entries.size} spaces are active across the household",
              style = MaterialTheme.typography.labelSmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
            )
          }
          Surface(
            shape = RoundedCornerShape(999.dp),
            color = MaterialTheme.colorScheme.primaryContainer
          ) {
            Text(
              text = "${activeSpaces.size}/${GovernanceSpace.entries.size} On",
              style = MaterialTheme.typography.labelSmall.copy(
                fontWeight = FontWeight.ExtraBold,
                color = MaterialTheme.colorScheme.onPrimaryContainer
              ),
              modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
            )
          }
        }

        GovernanceSpace.entries.forEachIndexed { index, space ->
          val isEnabled = space in activeSpaces
          val isLastRemaining = isEnabled && activeSpaces.size <= 1
          if (index > 0) HorizontalDivider()
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .minimumInteractiveComponentSize(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(10.dp),
              modifier = Modifier.weight(1f)
            ) {
              Icon(
                imageVector = spaceIcon(space),
                contentDescription = null,
                tint = if (isEnabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp)
              )
              Column {
                Text(
                  text = space.displayName,
                  style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold)
                )
                Text(
                  text = when {
                    isLastRemaining -> "Active • At least one space must stay enabled"
                    isEnabled -> "Visible and synced for members with access"
                    else -> "Paused household-wide"
                  },
                  style = MaterialTheme.typography.labelSmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
                )
              }
            }
            Switch(
              checked = isEnabled,
              onCheckedChange = { checked -> onToggleSpaceEnabled(space, checked) },
              enabled = canEditRules && !isLastRemaining,
              modifier = Modifier.testTag("switch_space_enabled_${space.name.lowercase()}")
            )
          }
        }
      }
    }
  }

  // 2. Household Quiet Hours Card
  item(key = "rules_quiet_hours_card") {
    val quiet = permissionsPolicy.quietHours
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
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.weight(1f)
          ) {
            Box(
              modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.secondaryContainer),
              contentAlignment = Alignment.Center
            ) {
              Icon(
                imageVector = Icons.Default.Bedtime,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSecondaryContainer,
                modifier = Modifier.size(20.dp)
              )
            }
            Column {
              Text(
                text = "Household Quiet Hours",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold)
              )
              Text(
                text = if (quiet.enabled) "Active • ${quiet.startTime} – ${quiet.endTime}" else "Off • No shared quiet window",
                style = MaterialTheme.typography.labelMedium.copy(
                  color = if (quiet.enabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                  fontWeight = FontWeight.Bold
                )
              )
            }
          }
          if (canEditRules) {
            FilledTonalButton(
              onClick = onOpenQuietHoursEditor,
              modifier = Modifier
                .heightIn(min = 48.dp)
                .testTag("btn_edit_quiet_hours"),
              shape = RoundedCornerShape(12.dp)
            ) {
              Text("Configure", fontWeight = FontWeight.Bold)
            }
          }
        }
        if (quiet.enabled) {
          Text(
            text = if (quiet.allowUrgentOnly) {
              "Urgent safety alerts still break through during quiet hours."
            } else {
              "All non-critical household alerts are muted during quiet hours."
            },
            style = MaterialTheme.typography.bodySmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
          )
        }
      }
    }
  }

  // 3. Shared House Rules Board
  item(key = "house_rules_header") {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
      ) {
        Icon(
          imageVector = Icons.Default.Gavel,
          contentDescription = null,
          tint = MaterialTheme.colorScheme.primary,
          modifier = Modifier.size(20.dp)
        )
        Text(
          text = "House Rules (${permissionsPolicy.houseRules.size})",
          style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold)
        )
      }
      if (canEditRules) {
        Button(
          onClick = onOpenAddRule,
          modifier = Modifier
            .heightIn(min = 48.dp)
            .testTag("btn_add_house_rule"),
          shape = RoundedCornerShape(12.dp),
          contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp)
        ) {
          Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(modifier = Modifier.width(6.dp))
          Text("Add Rule", fontWeight = FontWeight.ExtraBold)
        }
      }
    }
  }

  if (permissionsPolicy.houseRules.isEmpty()) {
    item(key = "house_rules_empty") {
      Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
      ) {
        Column(
          modifier = Modifier.padding(18.dp),
          verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
          Text(
            text = "No shared house rules posted yet",
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
          )
          Text(
            text = "Post household agreements for kitchen cleanup, study focus hours, bedtime routines, or chores so every member stays aligned.",
            style = MaterialTheme.typography.bodySmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
          )
        }
      }
    }
  } else {
    items(permissionsPolicy.houseRules, key = { "rule_${it.id}" }) { rule ->
      Card(
        modifier = Modifier
          .fillMaxWidth()
          .testTag("house_rule_card_${rule.id}"),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(
          width = if (rule.pinned) 1.4.dp else 1.dp,
          color = if (rule.pinned) MaterialTheme.colorScheme.primary.copy(alpha = 0.55f) else MaterialTheme.colorScheme.outlineVariant
        )
      ) {
        Column(
          modifier = Modifier.padding(14.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
          ) {
            FlowRow(
              horizontalArrangement = Arrangement.spacedBy(6.dp),
              verticalArrangement = Arrangement.spacedBy(4.dp),
              modifier = Modifier.weight(1f)
            ) {
              Surface(
                shape = RoundedCornerShape(8.dp),
                color = MaterialTheme.colorScheme.secondaryContainer
              ) {
                Text(
                  text = rule.category.displayName,
                  style = MaterialTheme.typography.labelSmall.copy(
                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                    fontWeight = FontWeight.Bold
                  ),
                  modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                )
              }
              if (rule.pinned) {
                Surface(
                  shape = RoundedCornerShape(8.dp),
                  color = MaterialTheme.colorScheme.primaryContainer
                ) {
                  Text(
                    text = "Pinned",
                    style = MaterialTheme.typography.labelSmall.copy(
                      color = MaterialTheme.colorScheme.onPrimaryContainer,
                      fontWeight = FontWeight.ExtraBold
                    ),
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                  )
                }
              }
            }
            if (canEditRules) {
              Row {
                IconButton(
                  onClick = { onToggleRulePinned(rule.id) },
                  modifier = Modifier.size(48.dp)
                ) {
                  Icon(
                    imageVector = Icons.Default.PushPin,
                    contentDescription = if (rule.pinned) "Unpin rule" else "Pin rule",
                    tint = if (rule.pinned) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                  )
                }
                IconButton(
                  onClick = { onEditRule(rule) },
                  modifier = Modifier.size(48.dp)
                ) {
                  Icon(Icons.Default.Edit, contentDescription = "Edit rule")
                }
                IconButton(
                  onClick = { onDeleteRule(rule.id) },
                  modifier = Modifier.size(48.dp)
                ) {
                  Icon(
                    imageVector = Icons.Default.Delete,
                    contentDescription = "Delete rule",
                    tint = MaterialTheme.colorScheme.error
                  )
                }
              }
            }
          }
          Text(
            text = rule.title,
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold)
          )
          if (rule.description.isNotBlank()) {
            Text(
              text = rule.description,
              style = MaterialTheme.typography.bodySmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
            )
          }
        }
      }
    }
  }

  // 4. Quick Admin Launchers
  item(key = "admin_quick_tools") {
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
        Text(
          text = "Admin Tools & Diagnostics",
          style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold)
        )
        if (actorGovernance.isAdmin) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
          ) {
            FilledTonalButton(
              onClick = onOpenBrandingStudio,
              modifier = Modifier
                .weight(1f)
                .heightIn(min = 48.dp)
                .testTag("btn_admin_cmd_branding"),
              shape = RoundedCornerShape(12.dp)
            ) {
              Icon(Icons.Default.Brush, contentDescription = null, modifier = Modifier.size(16.dp))
              Spacer(modifier = Modifier.width(6.dp))
              Text("App Branding", maxLines = 1, overflow = TextOverflow.Ellipsis, fontWeight = FontWeight.Bold)
            }
            OutlinedButton(
              onClick = onOpenCleanSlateReset,
              modifier = Modifier
                .weight(1f)
                .heightIn(min = 48.dp)
                .testTag("btn_admin_cmd_reset"),
              shape = RoundedCornerShape(12.dp),
              colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
              border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.5f))
            ) {
              Icon(Icons.Default.DeleteSweep, contentDescription = null, modifier = Modifier.size(16.dp))
              Spacer(modifier = Modifier.width(6.dp))
              Text("Space Reset", maxLines = 1, overflow = TextOverflow.Ellipsis, fontWeight = FontWeight.Bold)
            }
          }
        }
        OutlinedButton(
          onClick = onOpenSyncCenter,
          modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .testTag("btn_admin_cmd_sync_center"),
          shape = RoundedCornerShape(12.dp)
        ) {
          Icon(Icons.Default.CloudSync, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(modifier = Modifier.width(8.dp))
          Text("Open Cloud Sync & Diagnostics", fontWeight = FontWeight.Bold)
        }
      }
    }
  }
}

@OptIn(ExperimentalLayoutApi::class)
fun LazyListScope.auditOversightTabItems(
  auditLogs: List<AdminAuditLogEntry>,
  searchQuery: String,
  onSearchQueryChange: (String) -> Unit,
  selectedCategory: AdminAuditCategory?,
  onSelectCategory: (AdminAuditCategory?) -> Unit,
  canClearLogs: Boolean,
  onRequestClearLogs: () -> Unit
) {
  val filtered = auditLogs.filter { entry ->
    val matchesCat = selectedCategory == null || entry.category == selectedCategory
    val q = searchQuery.trim()
    val matchesQuery = q.isEmpty() ||
      entry.summary.contains(q, ignoreCase = true) ||
      entry.actorName.contains(q, ignoreCase = true) ||
      entry.targetLabel.contains(q, ignoreCase = true) ||
      entry.action.displayName.contains(q, ignoreCase = true)
    matchesCat && matchesQuery
  }

  item(key = "audit_controls") {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = "Governance Audit Log",
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold)
          )
          Text(
            text = "${filtered.size} event(s) synced across household devices",
            style = MaterialTheme.typography.labelSmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
          )
        }
        if (canClearLogs && auditLogs.isNotEmpty()) {
          TextButton(
            onClick = onRequestClearLogs,
            modifier = Modifier
              .heightIn(min = 48.dp)
              .testTag("btn_clear_audit_logs"),
            colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)
          ) {
            Text("Clear Log", fontWeight = FontWeight.Bold)
          }
        }
      }

      OutlinedTextField(
        value = searchQuery,
        onValueChange = onSearchQueryChange,
        placeholder = { Text("Search member, role, or action...") },
        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
        trailingIcon = if (searchQuery.isNotEmpty()) {
          {
            IconButton(onClick = { onSearchQueryChange("") }) {
              Icon(Icons.Default.Close, contentDescription = "Clear search")
            }
          }
        } else null,
        singleLine = true,
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier
          .fillMaxWidth()
          .testTag("input_audit_search")
      )

      FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
        modifier = Modifier.fillMaxWidth()
      ) {
        FilterChip(
          selected = selectedCategory == null,
          onClick = { onSelectCategory(null) },
          label = { Text("All", fontWeight = FontWeight.Bold) },
          modifier = Modifier.heightIn(min = 48.dp)
        )
        AdminAuditCategory.entries.forEach { cat ->
          FilterChip(
            selected = selectedCategory == cat,
            onClick = { onSelectCategory(if (selectedCategory == cat) null else cat) },
            label = { Text(cat.displayName, fontWeight = FontWeight.Bold) },
            modifier = Modifier
              .heightIn(min = 48.dp)
              .testTag("audit_cat_${cat.name.lowercase()}")
          )
        }
      }
    }
  }

  if (filtered.isEmpty()) {
    item(key = "audit_empty") {
      Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
      ) {
        Column(
          modifier = Modifier.padding(20.dp),
          verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
          Text(
            text = if (auditLogs.isEmpty()) "No governance events recorded yet" else "No matching audit events",
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
          )
          Text(
            text = "Role changes, member approvals, invite lock toggles, house rule edits, ownership transfers, and clean-slate resets are automatically logged here.",
            style = MaterialTheme.typography.bodySmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
          )
        }
      }
    }
  } else {
    items(filtered, key = { "audit_${it.id}" }) { entry ->
      val formattedTime = remember(entry.timestampMillis) {
        SimpleDateFormat("MMM d, h:mm a", Locale.getDefault()).format(Date(entry.timestampMillis))
      }
      val accentColor = when (entry.category) {
        AdminAuditCategory.ACCESS_ROLES -> MaterialTheme.colorScheme.primary
        AdminAuditCategory.MEMBERS -> MaterialTheme.colorScheme.secondary
        AdminAuditCategory.RULES_SPACES -> MaterialTheme.colorScheme.tertiary
        AdminAuditCategory.RESETS_SYNC -> MaterialTheme.colorScheme.error
        AdminAuditCategory.BRANDING -> MaterialTheme.colorScheme.primary
      }
      Card(
        modifier = Modifier
          .fillMaxWidth()
          .testTag("audit_entry_${entry.id}"),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
      ) {
        Column(
          modifier = Modifier.padding(14.dp),
          verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(8.dp),
              modifier = Modifier.weight(1f)
            ) {
              Surface(
                shape = RoundedCornerShape(8.dp),
                color = accentColor.copy(alpha = 0.14f)
              ) {
                Text(
                  text = entry.action.displayName,
                  style = MaterialTheme.typography.labelSmall.copy(
                    color = accentColor,
                    fontWeight = FontWeight.ExtraBold
                  ),
                  modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis
                )
              }
            }
            Text(
              text = formattedTime,
              style = MaterialTheme.typography.labelSmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
            )
          }
          Text(
            text = entry.summary,
            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold)
          )
          FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
          ) {
            Text(
              text = "By ${entry.actorName} (${entry.actorRoleBadge})",
              style = MaterialTheme.typography.labelSmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
            )
            if (entry.targetLabel.isNotBlank()) {
              Text(
                text = "• ${entry.targetLabel}",
                style = MaterialTheme.typography.labelSmall.copy(
                  color = MaterialTheme.colorScheme.primary,
                  fontWeight = FontWeight.Bold
                )
              )
            }
          }
        }
      }
    }
  }
}
