package com.example.familyos.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Autorenew
import androidx.compose.material.icons.filled.Bathroom
import androidx.compose.material.icons.filled.Bed
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckBox
import androidx.compose.material.icons.filled.CheckBoxOutlineBlank
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Dining
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.Kitchen
import androidx.compose.material.icons.filled.LocalDining
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.LocalLaundryService
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Pets
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.Recycling
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.filled.Weekend
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.familyos.domain.ChoreEngine
import com.example.familyos.domain.UnitConverter
import com.example.familyos.model.ChoreActivityLog
import com.example.familyos.model.ChoreAssignmentMode
import com.example.familyos.model.ChoreAttachmentFile
import com.example.familyos.model.ChoreFileCategory
import com.example.familyos.model.ChoreLogEntryType
import com.example.familyos.model.ChoreReward
import com.example.familyos.model.ChoreStatus
import com.example.familyos.model.ChoreSupplyItem
import com.example.familyos.model.ChoreZone
import com.example.familyos.model.FamilyMember
import com.example.familyos.model.HouseholdChore
import com.example.familyos.model.MemberChoreStats
import com.example.familyos.model.StockLevel
import com.example.ui.theme.adaptiveForestAccent
import com.example.ui.theme.adaptiveHoneyAccent
import com.example.ui.theme.adaptivePlumAccent
import com.example.ui.theme.adaptiveSageAccent
import com.example.ui.theme.adaptiveSlateAccent
import com.example.ui.theme.adaptiveTerracottaAccent
import com.example.ui.theme.moodHeroAccent
import com.example.ui.theme.moodHeroAccentSoft
import com.example.ui.theme.moodHeroDeepSurface
import com.example.ui.theme.moodHeroInk
import com.example.ui.theme.moodHeroOnAccent
import com.example.ui.theme.moodHeroSurface
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun iconForChoreZone(zone: ChoreZone): Pair<ImageVector, Color> = when (zone) {
  ChoreZone.KITCHEN -> Icons.Default.Kitchen to adaptiveForestAccent()
  ChoreZone.DINING -> Icons.Default.Dining to adaptiveHoneyAccent()
  ChoreZone.LIVING_ROOM -> Icons.Default.Weekend to adaptiveSlateAccent()
  ChoreZone.LAUNDRY -> Icons.Default.LocalLaundryService to adaptivePlumAccent()
  ChoreZone.BEDROOMS -> Icons.Default.Bed to adaptiveSageAccent()
  ChoreZone.BATHROOM -> Icons.Default.Bathroom to adaptiveSlateAccent()
  ChoreZone.PETS -> Icons.Default.Pets to adaptiveHoneyAccent()
  ChoreZone.OUTDOOR -> Icons.Default.Recycling to adaptiveForestAccent()
}

@Composable
fun ChoresSanctuaryHeroCard(
  activeMemberStats: MemberChoreStats?,
  activePersonName: String,
  dueTodayCount: Int,
  overdueCount: Int,
  completedTodayCount: Int,
  awaitingApprovalCount: Int,
  autoGenerateMealChores: Boolean,
  onToggleAutoMealChores: (Boolean) -> Unit,
  onSyncMealChoresNow: () -> Unit,
  onPrintChoreChart: () -> Unit,
  onAddChore: () -> Unit,
  lowSuppliesCount: Int = 0,
  manualsCount: Int = 0,
  trashedChoresCount: Int = 0,
  onOpenTrash: () -> Unit = {},
  canCreateChore: Boolean = true,
  canSyncMeals: Boolean = true
) {
  val totalTodayDenominator = (dueTodayCount + completedTodayCount).coerceAtLeast(1)
  val progress = (completedTodayCount.toFloat() / totalTodayDenominator.toFloat()).coerceIn(0f, 1f)
  val pts = activeMemberStats?.availablePoints ?: 0
  val streak = activeMemberStats?.currentStreakDays ?: 0

  val heroSurface = moodHeroSurface()
  val heroDeep = moodHeroDeepSurface()
  val heroInk = moodHeroInk()
  val heroAccent = moodHeroAccent()
  val heroAccentSoft = moodHeroAccentSoft()
  val heroOnAccent = moodHeroOnAccent()

  Card(
    modifier = Modifier
      .fillMaxWidth()
      .border(1.dp, heroAccent.copy(alpha = 0.35f), RoundedCornerShape(22.dp))
      .testTag("chores_hero_card"),
    shape = RoundedCornerShape(22.dp),
    colors = CardDefaults.cardColors(containerColor = heroDeep)
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .background(Brush.verticalGradient(listOf(heroDeep, heroSurface)))
        .padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = "${activePersonName.ifBlank { "Family" }}'s Chore Pulse",
            style = MaterialTheme.typography.titleMedium.copy(
              color = heroInk,
              fontWeight = FontWeight.Bold
            ),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
          )
          Text(
            text = buildString {
              append("$dueTodayCount due today")
              if (overdueCount > 0) append(" • $overdueCount overdue")
              if (awaitingApprovalCount > 0) append(" • $awaitingApprovalCount to review")
              if (lowSuppliesCount > 0) append(" • $lowSuppliesCount low supplies")
              if (manualsCount > 0) append(" • $manualsCount SOPs")
            },
            style = MaterialTheme.typography.bodySmall.copy(
              color = heroAccentSoft.copy(alpha = 0.9f)
            )
          )
        }

        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          Row(
            modifier = Modifier
              .clip(RoundedCornerShape(12.dp))
              .background(heroAccent)
              .padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
          ) {
            Icon(
              Icons.Default.Star,
              contentDescription = null,
              tint = heroOnAccent,
              modifier = Modifier.size(14.dp)
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
              text = "$pts pts",
              style = MaterialTheme.typography.labelMedium.copy(
                color = heroOnAccent,
                fontWeight = FontWeight.Bold
              )
            )
          }

          Row(
            modifier = Modifier
              .clip(RoundedCornerShape(12.dp))
              .background(Color.White.copy(alpha = 0.14f))
              .padding(horizontal = 9.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
          ) {
            Icon(
              Icons.Default.LocalFireDepartment,
              contentDescription = null,
              tint = heroAccent,
              modifier = Modifier.size(14.dp)
            )
            Spacer(modifier = Modifier.width(3.dp))
            Text(
              text = "${streak}d",
              style = MaterialTheme.typography.labelMedium.copy(
                color = heroInk,
                fontWeight = FontWeight.Bold
              )
            )
          }
        }
      }

      Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween
        ) {
          Text(
            text = "Daily Rhythm Progress",
            style = MaterialTheme.typography.labelSmall.copy(color = heroInk.copy(alpha = 0.8f))
          )
          Text(
            text = "$completedTodayCount completed",
            style = MaterialTheme.typography.labelSmall.copy(
              color = heroAccent,
              fontWeight = FontWeight.SemiBold
            )
          )
        }
        LinearProgressIndicator(
          progress = { progress },
          color = heroAccent,
          trackColor = Color.White.copy(alpha = 0.16f),
          modifier = Modifier
            .fillMaxWidth()
            .height(7.dp)
            .clip(RoundedCornerShape(6.dp))
        )
      }

      // Action bar: Add Chore, Sync Meal Duties, Print PDF Chart
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
      ) {
        if (canCreateChore) {
          Button(
            onClick = onAddChore,
            modifier = Modifier
              .weight(1f)
              .heightIn(min = 48.dp)
              .testTag("btn_chores_add"),
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.buttonColors(
              containerColor = heroAccent,
              contentColor = heroOnAccent
            ),
            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp)
          ) {
            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(4.dp))
            Text("Add Chore", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), maxLines = 1)
          }
        }

        OutlinedButton(
          onClick = onSyncMealChoresNow,
          enabled = canSyncMeals,
          modifier = Modifier
            .weight(1f)
            .heightIn(min = 48.dp)
            .testTag("btn_chores_sync_meals"),
          shape = RoundedCornerShape(12.dp),
          border = BorderStroke(1.dp, heroAccent.copy(alpha = 0.65f)),
          colors = ButtonDefaults.outlinedButtonColors(contentColor = heroInk),
          contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp)
        ) {
          Icon(Icons.Default.Restaurant, contentDescription = null, modifier = Modifier.size(15.dp))
          Spacer(modifier = Modifier.width(4.dp))
          Text("Meal Duties", style = MaterialTheme.typography.labelMedium, maxLines = 1)
        }

        OutlinedButton(
          onClick = onPrintChoreChart,
          modifier = Modifier
            .heightIn(min = 48.dp)
            .testTag("btn_chores_print_pdf"),
          shape = RoundedCornerShape(12.dp),
          border = BorderStroke(1.dp, Color.White.copy(alpha = 0.35f)),
          colors = ButtonDefaults.outlinedButtonColors(contentColor = heroInk),
          contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp)
        ) {
          Icon(Icons.Default.Print, contentDescription = "Print Weekly Chore Chart PDF", modifier = Modifier.size(17.dp))
        }

        OutlinedButton(
          onClick = onOpenTrash,
          modifier = Modifier
            .heightIn(min = 48.dp)
            .testTag("btn_chores_open_trash"),
          shape = RoundedCornerShape(12.dp),
          border = BorderStroke(
            1.dp,
            if (trashedChoresCount > 0) heroAccent else Color.White.copy(alpha = 0.35f)
          ),
          colors = ButtonDefaults.outlinedButtonColors(
            containerColor = if (trashedChoresCount > 0) heroAccent.copy(alpha = 0.16f) else Color.Transparent,
            contentColor = if (trashedChoresCount > 0) heroAccent else heroInk
          ),
          contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp)
        ) {
          Icon(Icons.Default.DeleteOutline, contentDescription = "Open Chore Trash Bin", modifier = Modifier.size(17.dp))
          if (trashedChoresCount > 0) {
            Spacer(modifier = Modifier.width(3.dp))
            Text(
              text = "$trashedChoresCount",
              style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold)
            )
          }
        }
      }

      // Auto-link toggle row
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .clip(RoundedCornerShape(12.dp))
          .background(Color.White.copy(alpha = 0.08f))
          .padding(horizontal = 12.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
          Icon(
            Icons.Default.Sync,
            contentDescription = null,
            tint = heroAccent,
            modifier = Modifier.size(16.dp)
          )
          Spacer(modifier = Modifier.width(8.dp))
          Text(
            text = "Auto-add Set Table, Dishes & Wipe Down for dinners",
            style = MaterialTheme.typography.labelSmall.copy(color = heroInk),
            maxLines = 2
          )
        }
        Switch(
          checked = autoGenerateMealChores,
          onCheckedChange = onToggleAutoMealChores,
          enabled = canSyncMeals,
          modifier = Modifier.testTag("switch_auto_meal_chores")
        )
      }
    }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ChoreTaskCard(
  chore: HouseholdChore,
  familyMembers: List<FamilyMember>,
  isOverdue: Boolean,
  onCompleteOrSubmit: () -> Unit,
  onClaimOpen: () -> Unit,
  onEdit: () -> Unit,
  supplies: List<ChoreSupplyItem> = emptyList(),
  onToggleChecklistStep: (String) -> Unit = {},
  onOpenAttachment: (ChoreAttachmentFile) -> Unit = {},
  onDelete: (() -> Unit)? = null,
  onUndoCompletion: (() -> Unit)? = null,
  canUndoCompletion: Boolean = false,
  canEditOrDelete: Boolean = true,
  canEdit: Boolean = canEditOrDelete,
  canDelete: Boolean = canEditOrDelete,
  canCheckOff: Boolean = true
) {
  val (zoneIcon, zoneTint) = iconForChoreZone(chore.zone)
  val upNextMember = ChoreEngine.peekUpNextMember(chore, familyMembers)
  val isDone = chore.status == ChoreStatus.COMPLETED
  val isAwaiting = chore.status == ChoreStatus.AWAITING_APPROVAL
  val isOpenClaim = chore.assignmentMode == ChoreAssignmentMode.OPEN_CLAIM && chore.assignedMemberId.isNullOrBlank()
  val assigneeNames = ChoreEngine.effectiveAssigneeNames(chore, familyMembers)
  val isMultiMember = chore.assignmentMode == ChoreAssignmentMode.ASSIGNED_MEMBER && assigneeNames.size >= 2
  val linkedSupplies = supplies.filter { it.id in chore.requiredSupplyIds }
  val (doneSteps, totalSteps) = ChoreEngine.checklistProgress(chore)

  val forestAccent = adaptiveForestAccent()
  val honeyAccent = adaptiveHoneyAccent()
  val terracottaAccent = adaptiveTerracottaAccent()
  val sageAccent = adaptiveSageAccent()
  val heroSurface = moodHeroSurface()
  val heroInk = moodHeroInk()
  val heroAccentSoft = moodHeroAccentSoft()
  val heroOnAccent = moodHeroOnAccent()

  Card(
    modifier = Modifier
      .fillMaxWidth()
      .testTag("chore_card_${chore.id}"),
    shape = RoundedCornerShape(18.dp),
    colors = CardDefaults.cardColors(
      containerColor = when {
        isOverdue -> MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.25f)
        isDone -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
        else -> MaterialTheme.colorScheme.surface
      }
    ),
    border = BorderStroke(
      1.dp,
      when {
        isOverdue -> terracottaAccent.copy(alpha = 0.55f)
        isAwaiting -> honeyAccent.copy(alpha = 0.65f)
        !chore.linkedMealId.isNullOrBlank() -> forestAccent.copy(alpha = 0.35f)
        else -> MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.8f)
      }
    )
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(14.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
      ) {
        if (chore.referencePhotoUri.isNotBlank()) {
          AsyncImage(
            model = chore.referencePhotoUri,
            contentDescription = "${chore.title} reference photo",
            contentScale = ContentScale.Crop,
            modifier = Modifier
              .size(44.dp)
              .clip(RoundedCornerShape(12.dp))
              .border(1.dp, zoneTint.copy(alpha = 0.4f), RoundedCornerShape(12.dp))
          )
        } else {
          Box(
            modifier = Modifier
              .size(42.dp)
              .clip(RoundedCornerShape(12.dp))
              .background(zoneTint.copy(alpha = 0.14f)),
            contentAlignment = Alignment.Center
          ) {
            Icon(
              imageVector = zoneIcon,
              contentDescription = chore.zone.displayName,
              tint = zoneTint,
              modifier = Modifier.size(20.dp)
            )
          }
        }

        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = chore.title,
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
          )
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
          ) {
            Text(
              text = "${chore.zone.shortLabel} • ${chore.timeBlock.shortLabel} (${chore.estimatedDurationMinutes}m) • ${chore.dueDateString} ${chore.dueTime}",
              style = MaterialTheme.typography.labelSmall.copy(
                color = if (isOverdue) terracottaAccent else MaterialTheme.colorScheme.onSurfaceVariant,
                fontWeight = if (isOverdue) FontWeight.Bold else FontWeight.Normal
              ),
              maxLines = 1,
              overflow = TextOverflow.Ellipsis
            )
            if (chore.reminderEnabled && !isDone) {
              Icon(
                Icons.Default.NotificationsActive,
                contentDescription = "Reminder Armed",
                tint = honeyAccent,
                modifier = Modifier.size(12.dp)
              )
            }
          }
        }

        Box(
          modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .background(heroAccentSoft)
            .padding(horizontal = 8.dp, vertical = 4.dp)
        ) {
          Text(
            text = "+${chore.points} pts",
            style = MaterialTheme.typography.labelSmall.copy(
              color = heroOnAccent,
              fontWeight = FontWeight.Bold
            )
          )
        }
      }

      if (chore.description.isNotBlank()) {
        Text(
          text = chore.description,
          style = MaterialTheme.typography.bodySmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant),
          maxLines = 2,
          overflow = TextOverflow.Ellipsis
        )
      }

      if (chore.approvalNote.isNotBlank() && chore.status == ChoreStatus.PENDING) {
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(honeyAccent.copy(alpha = 0.14f))
            .padding(horizontal = 10.dp, vertical = 6.dp),
          verticalAlignment = Alignment.CenterVertically
        ) {
          Icon(Icons.Default.Schedule, contentDescription = null, tint = honeyAccent, modifier = Modifier.size(14.dp))
          Spacer(modifier = Modifier.width(6.dp))
          Text(
            text = "Parent Note: ${chore.approvalNote}",
            style = MaterialTheme.typography.labelSmall.copy(color = honeyAccent, fontWeight = FontWeight.SemiBold)
          )
        }
      }

      // Meta tags: Assignee, Rotation Up Next, Meal-Link, Photo Proof, Scheduled Days
      FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
      ) {
        val ownerText = when {
          isOpenClaim -> "Anyone Can Claim"
          assigneeNames.isNotEmpty() -> ChoreEngine.formatAssigneeSummary(chore, familyMembers)
          else -> "Unassigned"
        }
        Row(
          modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(
              if (isMultiMember) heroAccentSoft else MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
            )
            .padding(horizontal = 8.dp, vertical = 3.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
          if (isMultiMember) {
            Icon(
              imageVector = Icons.Default.Groups,
              contentDescription = "Shared across ${assigneeNames.size} members",
              tint = heroOnAccent,
              modifier = Modifier.size(12.dp)
            )
          }
          Text(
            text = if (isMultiMember) "$ownerText (${assigneeNames.size} • shared pts)" else ownerText,
            style = MaterialTheme.typography.labelSmall.copy(
              color = if (isMultiMember) heroOnAccent else MaterialTheme.colorScheme.onPrimaryContainer,
              fontWeight = FontWeight.SemiBold,
              fontSize = 10.sp
            )
          )
        }

        if (upNextMember != null && upNextMember.id != chore.assignedMemberId && !isDone) {
          Box(
            modifier = Modifier
              .clip(RoundedCornerShape(8.dp))
              .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f))
              .padding(horizontal = 7.dp, vertical = 3.dp)
          ) {
            Text(
              text = "Next: ${upNextMember.name}",
              style = MaterialTheme.typography.labelSmall.copy(
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 10.sp
              )
            )
          }
        }

        if (!chore.linkedMealId.isNullOrBlank()) {
          Row(
            modifier = Modifier
              .clip(RoundedCornerShape(8.dp))
              .background(honeyAccent.copy(alpha = 0.15f))
              .padding(horizontal = 7.dp, vertical = 3.dp),
            verticalAlignment = Alignment.CenterVertically
          ) {
            Icon(Icons.Default.LocalDining, contentDescription = null, tint = honeyAccent, modifier = Modifier.size(11.dp))
            Spacer(modifier = Modifier.width(3.dp))
            Text(
              text = "Meal Duty",
              style = MaterialTheme.typography.labelSmall.copy(
                color = honeyAccent,
                fontWeight = FontWeight.Bold,
                fontSize = 10.sp
              )
            )
          }
        }

        if (chore.requirePhotoProof || chore.beforePhotoUri.isNotBlank() || chore.afterPhotoUri.isNotBlank()) {
          val hasProof = chore.beforePhotoUri.isNotBlank() || chore.afterPhotoUri.isNotBlank()
          val proofAccent = if (hasProof) adaptiveForestAccent() else adaptiveSlateAccent()
          Row(
            modifier = Modifier
              .clip(RoundedCornerShape(8.dp))
              .background(proofAccent.copy(alpha = 0.16f))
              .padding(horizontal = 7.dp, vertical = 3.dp),
            verticalAlignment = Alignment.CenterVertically
          ) {
            Icon(
              Icons.Default.CameraAlt,
              contentDescription = null,
              tint = proofAccent,
              modifier = Modifier.size(11.dp)
            )
            Spacer(modifier = Modifier.width(3.dp))
            Text(
              text = if (hasProof) "Before/After Proof Attached" else "Photo Proof Required",
              style = MaterialTheme.typography.labelSmall.copy(
                color = proofAccent,
                fontWeight = FontWeight.SemiBold,
                fontSize = 10.sp
              )
            )
          }
        }

        if (chore.scheduledDaysOfWeek.isNotEmpty() && chore.scheduledDaysOfWeek.size < 7) {
          Box(
            modifier = Modifier
              .clip(RoundedCornerShape(8.dp))
              .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f))
              .padding(horizontal = 7.dp, vertical = 3.dp)
          ) {
            Text(
              text = chore.scheduledDaysOfWeek.joinToString(", "),
              style = MaterialTheme.typography.labelSmall.copy(
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 10.sp
              )
            )
          }
        }

        if (chore.requiresApproval) {
          Icon(
            Icons.Default.VerifiedUser,
            contentDescription = "Requires Parent Approval",
            tint = adaptiveSageAccent(),
            modifier = Modifier.size(14.dp)
          )
        }

        OwnershipLockBadge(
          createdByName = chore.createdByName,
          canEditOrDelete = canEdit && canDelete,
          canEdit = canEdit,
          canDelete = canDelete
        )
      }

      // Linked Cleaning Supplies & Attached Manuals/Warranties/SOPs
      if (linkedSupplies.isNotEmpty() || chore.attachments.isNotEmpty()) {
        val forestAccent = adaptiveForestAccent()
        val terracottaAccent = adaptiveTerracottaAccent()
        FlowRow(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(6.dp),
          verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
          linkedSupplies.forEach { supply ->
            val isLow = ChoreEngine.supplyNeedsRestock(supply)
            val supplyAccent = if (isLow) terracottaAccent else forestAccent
            Row(
              modifier = Modifier
                .clip(RoundedCornerShape(8.dp))
                .background(supplyAccent.copy(alpha = 0.14f))
                .border(
                  1.dp,
                  supplyAccent.copy(alpha = 0.45f),
                  RoundedCornerShape(8.dp)
                )
                .padding(horizontal = 7.dp, vertical = 3.dp),
              verticalAlignment = Alignment.CenterVertically
            ) {
              Icon(
                imageVector = if (isLow) Icons.Default.Warning else Icons.Default.CleaningServices,
                contentDescription = null,
                tint = supplyAccent,
                modifier = Modifier.size(11.dp)
              )
              Spacer(modifier = Modifier.width(4.dp))
              Text(
                text = if (isLow) "${supply.name} (${supply.stockLevel.displayName})" else supply.name,
                style = MaterialTheme.typography.labelSmall.copy(
                  color = supplyAccent,
                  fontWeight = FontWeight.SemiBold,
                  fontSize = 10.sp
                )
              )
            }
          }

          chore.attachments.forEach { attachment ->
            Row(
              modifier = Modifier
                .clip(RoundedCornerShape(8.dp))
                .background(heroAccentSoft)
                .border(1.dp, honeyAccent.copy(alpha = 0.45f), RoundedCornerShape(8.dp))
                .clickable { onOpenAttachment(attachment) }
                .padding(horizontal = 8.dp, vertical = 4.dp)
                .testTag("btn_open_attachment_${attachment.id}"),
              verticalAlignment = Alignment.CenterVertically
            ) {
              Icon(
                imageVector = Icons.AutoMirrored.Filled.MenuBook,
                contentDescription = null,
                tint = heroOnAccent,
                modifier = Modifier.size(11.dp)
              )
              Spacer(modifier = Modifier.width(4.dp))
              Text(
                text = "${attachment.category.shortLabel}: ${attachment.title.take(22)}",
                style = MaterialTheme.typography.labelSmall.copy(
                  color = heroOnAccent,
                  fontWeight = FontWeight.Bold,
                  fontSize = 10.sp
                )
              )
            }
          }
        }
      }

      // Interactive Multi-Step Checklist
      if (totalSteps > 0) {
        val forestAccent = adaptiveForestAccent()
        val honeyAccent = adaptiveHoneyAccent()
        val stepFraction = (doneSteps.toFloat() / totalSteps.toFloat()).coerceIn(0f, 1f)
        Column(
          modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f))
            .padding(10.dp),
          verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
          ) {
            Text(
              text = "Step-by-Step Checklist",
              style = MaterialTheme.typography.labelSmall.copy(
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
              )
            )
            Text(
              text = "$doneSteps / $totalSteps done",
              style = MaterialTheme.typography.labelSmall.copy(
                fontWeight = FontWeight.Bold,
                color = if (doneSteps == totalSteps) forestAccent else honeyAccent
              )
            )
          }
          LinearProgressIndicator(
            progress = { stepFraction },
            color = forestAccent,
            trackColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
            modifier = Modifier
              .fillMaxWidth()
              .height(5.dp)
              .clip(RoundedCornerShape(4.dp))
          )

          chore.checklist.forEach { step ->
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(8.dp))
                .clickable(enabled = !isDone && canCheckOff) { onToggleChecklistStep(step.id) }
                .padding(vertical = 4.dp, horizontal = 4.dp)
                .testTag("checklist_step_${chore.id}_${step.id}"),
              verticalAlignment = Alignment.CenterVertically
            ) {
              Icon(
                imageVector = if (step.isCompleted) Icons.Default.CheckBox else Icons.Default.CheckBoxOutlineBlank,
                contentDescription = if (step.isCompleted) "Completed step" else "Incomplete step",
                tint = if (step.isCompleted) forestAccent else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp)
              )
              Spacer(modifier = Modifier.width(8.dp))
              Text(
                text = step.title,
                style = MaterialTheme.typography.bodySmall.copy(
                  color = if (step.isCompleted) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                  textDecoration = if (step.isCompleted) TextDecoration.LineThrough else TextDecoration.None,
                  fontWeight = if (step.isCompleted) FontWeight.Normal else FontWeight.Medium
                ),
                modifier = Modifier.weight(1f)
              )
              if (step.requiresPhoto) {
                Icon(
                  imageVector = Icons.Default.CameraAlt,
                  contentDescription = "Photo proof step",
                  tint = honeyAccent,
                  modifier = Modifier.size(13.dp)
                )
              }
            }
          }
        }
      }

      HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))

      if ((isDone || isAwaiting) && onUndoCompletion != null) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(6.dp),
          verticalAlignment = Alignment.CenterVertically
        ) {
          OutlinedButton(
            onClick = onUndoCompletion,
            enabled = canCheckOff,
            modifier = Modifier
              .weight(1f)
              .heightIn(min = 48.dp)
              .testTag("btn_undo_chore_${chore.id}"),
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, honeyAccent.copy(alpha = 0.8f)),
            colors = ButtonDefaults.outlinedButtonColors(contentColor = forestAccent)
          ) {
            Icon(
              imageVector = Icons.AutoMirrored.Filled.Undo,
              contentDescription = null,
              modifier = Modifier.size(17.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
              text = if (isAwaiting) "Undo Submission" else "Undo Checkoff & Reopen",
              fontWeight = FontWeight.Bold,
              fontSize = 12.sp,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis
            )
          }

          if (canEdit) {
            IconButton(
              onClick = onEdit,
              modifier = Modifier
                .minimumInteractiveComponentSize()
                .testTag("btn_edit_chore_${chore.id}")
            ) {
              Icon(
                Icons.Default.Edit,
                contentDescription = "Edit Chore",
                tint = MaterialTheme.colorScheme.onSurfaceVariant
              )
            }
          }

          if (canDelete && onDelete != null) {
            IconButton(
              onClick = onDelete,
              modifier = Modifier
                .minimumInteractiveComponentSize()
                .testTag("btn_card_delete_chore_${chore.id}")
            ) {
              Icon(
                Icons.Default.DeleteOutline,
                contentDescription = "Delete Chore",
                tint = terracottaAccent
              )
            }
          }
        }
      } else {
        if (canUndoCompletion && onUndoCompletion != null) {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .clip(RoundedCornerShape(10.dp))
              .background(sageAccent.copy(alpha = 0.14f))
              .padding(horizontal = 10.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
          ) {
            Text(
              text = "Completed by ${chore.completedByMemberName.ifBlank { "family" }} • Rolled to ${chore.dueDateString}",
              style = MaterialTheme.typography.labelSmall.copy(
                color = forestAccent,
                fontWeight = FontWeight.SemiBold,
                fontSize = 11.sp
              ),
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
              modifier = Modifier.weight(1f)
            )
            OutlinedButton(
              onClick = onUndoCompletion,
              enabled = canCheckOff,
              modifier = Modifier
                .heightIn(min = 48.dp)
                .testTag("btn_undo_chore_${chore.id}"),
              shape = RoundedCornerShape(10.dp),
              contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
              border = BorderStroke(1.dp, forestAccent.copy(alpha = 0.5f)),
              colors = ButtonDefaults.outlinedButtonColors(contentColor = forestAccent)
            ) {
              Icon(
                imageVector = Icons.AutoMirrored.Filled.Undo,
                contentDescription = "Undo Checkoff",
                modifier = Modifier.size(15.dp)
              )
              Spacer(modifier = Modifier.width(4.dp))
              Text("Undo", fontSize = 11.sp, fontWeight = FontWeight.Bold)
            }
          }
        }

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(6.dp),
          verticalAlignment = Alignment.CenterVertically
        ) {
          if (isOpenClaim && !isDone && !isAwaiting) {
            OutlinedButton(
              onClick = onClaimOpen,
              enabled = canCheckOff,
              modifier = Modifier
                .heightIn(min = 48.dp)
                .testTag("btn_claim_chore_${chore.id}"),
              shape = RoundedCornerShape(12.dp)
            ) {
              Text("Claim It", fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
            }
          }

          Button(
            onClick = onCompleteOrSubmit,
            enabled = !isDone && !isAwaiting && canCheckOff,
            modifier = Modifier
              .weight(1f)
              .heightIn(min = 48.dp)
              .testTag("btn_complete_chore_${chore.id}"),
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.buttonColors(
              containerColor = when {
                isDone -> sageAccent
                isAwaiting -> honeyAccent
                else -> heroSurface
              },
              contentColor = heroInk
            )
          ) {
            Icon(
              imageVector = when {
                isDone -> Icons.Default.CheckCircle
                chore.requirePhotoProof -> Icons.Default.CameraAlt
                else -> Icons.Default.Check
              },
              contentDescription = null,
              modifier = Modifier.size(17.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
              text = when {
                isDone -> "Completed"
                isAwaiting -> "Waiting Parent Review"
                chore.requirePhotoProof -> "Done & Add Photo Proof"
                chore.requiresApproval -> "Mark Done / Submit"
                else -> "Complete (+${chore.points} pts)"
              },
              fontWeight = FontWeight.Bold,
              fontSize = 12.sp,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis
            )
          }

          if (canEdit) {
            IconButton(
              onClick = onEdit,
              modifier = Modifier
                .minimumInteractiveComponentSize()
                .testTag("btn_edit_chore_${chore.id}")
            ) {
              Icon(
                Icons.Default.Edit,
                contentDescription = "Edit Chore",
                tint = MaterialTheme.colorScheme.onSurfaceVariant
              )
            }
          }

          if (canDelete && onDelete != null) {
            IconButton(
              onClick = onDelete,
              modifier = Modifier
                .minimumInteractiveComponentSize()
                .testTag("btn_card_delete_chore_${chore.id}")
            ) {
              Icon(
                Icons.Default.DeleteOutline,
                contentDescription = "Delete Chore",
                tint = terracottaAccent
              )
            }
          }
        }
      }
    }
  }
}

@Composable
fun ChoreSupplyCard(
  supply: ChoreSupplyItem,
  linkedChoresCount: Int,
  onCycleStock: () -> Unit,
  onSendToShopping: () -> Unit,
  onEdit: () -> Unit,
  onDelete: () -> Unit
) {
  val isLowOrEmpty = ChoreEngine.supplyNeedsRestock(supply)
  val forestAccent = adaptiveForestAccent()
  val sageAccent = adaptiveSageAccent()
  val honeyAccent = adaptiveHoneyAccent()
  val terracottaAccent = adaptiveTerracottaAccent()
  val badgeBg = when (supply.stockLevel) {
    StockLevel.FULL -> forestAccent.copy(alpha = 0.16f)
    StockLevel.HALF -> sageAccent.copy(alpha = 0.18f)
    StockLevel.LOW -> honeyAccent.copy(alpha = 0.2f)
    StockLevel.EMPTY -> terracottaAccent.copy(alpha = 0.18f)
  }
  val badgeText = when (supply.stockLevel) {
    StockLevel.FULL -> forestAccent
    StockLevel.HALF -> sageAccent
    StockLevel.LOW -> honeyAccent
    StockLevel.EMPTY -> terracottaAccent
  }

  Card(
    modifier = Modifier
      .fillMaxWidth()
      .testTag("supply_card_${supply.id}"),
    shape = RoundedCornerShape(18.dp),
    colors = CardDefaults.cardColors(
      containerColor = if (isLowOrEmpty) {
        MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.15f)
      } else {
        MaterialTheme.colorScheme.surface
      }
    ),
    border = BorderStroke(
      1.dp,
      if (isLowOrEmpty) terracottaAccent.copy(alpha = 0.45f)
      else MaterialTheme.colorScheme.outlineVariant
    )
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
        if (supply.photoUri.isNotBlank()) {
          AsyncImage(
            model = supply.photoUri,
            contentDescription = supply.name,
            contentScale = ContentScale.Crop,
            modifier = Modifier
              .size(46.dp)
              .clip(RoundedCornerShape(12.dp))
              .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(12.dp))
          )
        } else {
          Box(
            modifier = Modifier
              .size(44.dp)
              .clip(RoundedCornerShape(12.dp))
              .background(forestAccent.copy(alpha = 0.14f)),
            contentAlignment = Alignment.Center
          ) {
            Icon(
              imageVector = Icons.Default.CleaningServices,
              contentDescription = supply.category.displayName,
              tint = forestAccent,
              modifier = Modifier.size(21.dp)
            )
          }
        }

        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = supply.name,
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
          )
          Text(
            text = "${supply.category.shortLabel} • ${supply.storageLocation}",
            style = MaterialTheme.typography.bodySmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
          )
          Text(
            text = "${UnitConverter.formatQuantity(supply.quantity)} ${supply.unit} (Min ${UnitConverter.formatQuantity(supply.minQuantity)}) • Est. ${UnitConverter.formatPrice(supply.estimatedCostCents)}",
            style = MaterialTheme.typography.labelSmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
          )
        }

        Box(
          modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .background(badgeBg)
            .clickable { onCycleStock() }
            .padding(horizontal = 9.dp, vertical = 5.dp)
            .testTag("btn_cycle_supply_stock_${supply.id}")
        ) {
          Text(
            text = supply.stockLevel.displayName,
            style = MaterialTheme.typography.labelSmall.copy(
              color = badgeText,
              fontWeight = FontWeight.Bold
            )
          )
        }
      }

      if (supply.notes.isNotBlank() || linkedChoresCount > 0) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically
        ) {
          if (supply.notes.isNotBlank()) {
            Text(
              text = supply.notes,
              style = MaterialTheme.typography.bodySmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant),
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
              modifier = Modifier.weight(1f)
            )
          } else {
            Spacer(modifier = Modifier.weight(1f))
          }
          if (linkedChoresCount > 0) {
            Text(
              text = "Used in $linkedChoresCount chore${if (linkedChoresCount == 1) "" else "s"}",
              style = MaterialTheme.typography.labelSmall.copy(
                color = forestAccent,
                fontWeight = FontWeight.SemiBold
              )
            )
          }
        }
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
      ) {
        OutlinedButton(
          onClick = onCycleStock,
          modifier = Modifier
            .heightIn(min = 48.dp)
            .weight(0.9f),
          shape = RoundedCornerShape(12.dp),
          contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
        ) {
          Icon(Icons.Default.Inventory2, contentDescription = null, modifier = Modifier.size(15.dp))
          Spacer(modifier = Modifier.width(4.dp))
          Text("Stock Level", fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
        }

        val heroSurface = moodHeroSurface()
        val heroInk = moodHeroInk()
        val heroAccent = moodHeroAccent()
        val heroOnAccent = moodHeroOnAccent()
        Button(
          onClick = onSendToShopping,
          modifier = Modifier
            .heightIn(min = 48.dp)
            .weight(1.2f)
            .testTag("btn_supply_to_shopping_${supply.id}"),
          shape = RoundedCornerShape(12.dp),
          colors = ButtonDefaults.buttonColors(
            containerColor = if (isLowOrEmpty) heroAccent else heroSurface,
            contentColor = if (isLowOrEmpty) heroOnAccent else heroInk
          ),
          contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
        ) {
          Icon(Icons.Default.ShoppingCart, contentDescription = null, modifier = Modifier.size(15.dp))
          Spacer(modifier = Modifier.width(4.dp))
          Text("+ Kitchen List", fontSize = 11.sp, fontWeight = FontWeight.Bold)
        }

        IconButton(
          onClick = onEdit,
          modifier = Modifier
            .minimumInteractiveComponentSize()
            .testTag("btn_edit_supply_${supply.id}")
        ) {
          Icon(Icons.Default.Edit, contentDescription = "Edit Supply", tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }

        IconButton(
          onClick = onDelete,
          modifier = Modifier
            .minimumInteractiveComponentSize()
            .testTag("btn_delete_supply_${supply.id}")
        ) {
          Icon(Icons.Default.DeleteOutline, contentDescription = "Delete Supply", tint = terracottaAccent)
        }
      }
    }
  }
}

@Composable
fun ChoreAttachmentFileCard(
  attachment: ChoreAttachmentFile,
  choreTitle: String,
  choreZone: ChoreZone,
  onOpen: () -> Unit,
  onEditParentChore: () -> Unit,
  canEditParentChore: Boolean = true,
  parentCreatedByName: String = ""
) {
  val catColor = when (attachment.category) {
    ChoreFileCategory.INSTRUCTION_MANUAL -> adaptiveSlateAccent()
    ChoreFileCategory.WARRANTY_PDF -> adaptiveHoneyAccent()
    ChoreFileCategory.SOP_GUIDE -> adaptiveForestAccent()
    ChoreFileCategory.MAINTENANCE_RECEIPT -> adaptivePlumAccent()
  }

  Card(
    modifier = Modifier
      .fillMaxWidth()
      .testTag("attachment_card_${attachment.id}"),
    shape = RoundedCornerShape(18.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(14.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
      ) {
        Box(
          modifier = Modifier
            .size(42.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(catColor.copy(alpha = 0.15f)),
          contentAlignment = Alignment.Center
        ) {
          Icon(
            imageVector = Icons.Default.Description,
            contentDescription = attachment.category.displayName,
            tint = catColor,
            modifier = Modifier.size(20.dp)
          )
        }

        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = attachment.title,
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
          )
          Text(
            text = "Chore: $choreTitle (${choreZone.shortLabel})",
            style = MaterialTheme.typography.bodySmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
          )
          val metaParts = buildList {
            if (attachment.applianceModel.isNotBlank()) add("Model: ${attachment.applianceModel}")
            if (attachment.warrantyExpiryDate.isNotBlank()) add("Warranty: ${attachment.warrantyExpiryDate}")
          }
          if (metaParts.isNotEmpty()) {
            Text(
              text = metaParts.joinToString(" • "),
              style = MaterialTheme.typography.labelSmall.copy(
                color = adaptiveHoneyAccent(),
                fontWeight = FontWeight.SemiBold
              )
            )
          }
        }

        Box(
          modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(catColor.copy(alpha = 0.14f))
            .padding(horizontal = 8.dp, vertical = 4.dp)
        ) {
          Text(
            text = attachment.category.shortLabel,
            style = MaterialTheme.typography.labelSmall.copy(
              color = catColor,
              fontWeight = FontWeight.Bold
            )
          )
        }
      }

      if (attachment.sopNotes.isNotBlank()) {
        Text(
          text = attachment.sopNotes,
          style = MaterialTheme.typography.bodySmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant),
          maxLines = 2,
          overflow = TextOverflow.Ellipsis
        )
      }

      if (!canEditParentChore) {
        OwnershipLockBadge(
          createdByName = parentCreatedByName,
          canEditOrDelete = false
        )
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
      ) {
        Button(
          onClick = onOpen,
          modifier = Modifier
            .weight(1f)
            .heightIn(min = 48.dp)
            .testTag("btn_view_sop_${attachment.id}"),
          shape = RoundedCornerShape(12.dp),
          colors = ButtonDefaults.buttonColors(
            containerColor = moodHeroSurface(),
            contentColor = moodHeroInk()
          )
        ) {
          Icon(Icons.AutoMirrored.Filled.MenuBook, contentDescription = null, modifier = Modifier.size(16.dp))
          Spacer(modifier = Modifier.width(6.dp))
          Text(
            text = if (attachment.fileUri.isNotBlank()) "View SOP & Open File" else "Read SOP / Warranty Guide",
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold
          )
        }

        if (canEditParentChore) {
          OutlinedButton(
            onClick = onEditParentChore,
            modifier = Modifier.heightIn(min = 48.dp),
            shape = RoundedCornerShape(12.dp)
          ) {
            Icon(Icons.Default.Edit, contentDescription = "Edit Chore Files", modifier = Modifier.size(16.dp))
          }
        }
      }
    }
  }
}

@Composable
fun ChoreRotationCard(
  chore: HouseholdChore,
  familyMembers: List<FamilyMember>,
  onRotateNow: () -> Unit,
  onEdit: () -> Unit,
  canEditOrDelete: Boolean = true,
  canRotate: Boolean = true
) {
  val pool = ChoreEngine.effectiveRotationPool(chore, familyMembers)
  val upNext = ChoreEngine.peekUpNextMember(chore, familyMembers)

  Card(
    modifier = Modifier
      .fillMaxWidth()
      .testTag("rotation_card_${chore.id}"),
    shape = RoundedCornerShape(18.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(14.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = chore.title,
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
          )
          Text(
            text = "${chore.zone.displayName} • ${chore.timeBlock.shortLabel} (${chore.estimatedDurationMinutes}m) • ${chore.recurrence.displayName} • +${chore.points} pts",
            style = MaterialTheme.typography.bodySmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
          )
        }
        if (canEditOrDelete) {
          IconButton(onClick = onEdit, modifier = Modifier.minimumInteractiveComponentSize()) {
            Icon(Icons.Default.Edit, contentDescription = "Edit Rotation")
          }
        } else {
          OwnershipLockBadge(
            createdByName = chore.createdByName,
            canEditOrDelete = false
          )
        }
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically
      ) {
        val heroSurface = moodHeroSurface()
        val heroInk = moodHeroInk()
        val heroAccentSoft = moodHeroAccentSoft()
        val heroOnAccent = moodHeroOnAccent()
        pool.forEach { member ->
          val isCurrent = member.id == chore.assignedMemberId
          val isNext = upNext?.id == member.id && !isCurrent
          Box(
            modifier = Modifier
              .clip(RoundedCornerShape(10.dp))
              .background(
                when {
                  isCurrent -> heroSurface
                  isNext -> heroAccentSoft
                  else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                }
              )
              .padding(horizontal = 9.dp, vertical = 5.dp)
          ) {
            Text(
              text = when {
                isCurrent -> "${member.name} (Now)"
                isNext -> "${member.name} (Next)"
                else -> member.name
              },
              style = MaterialTheme.typography.labelSmall.copy(
                color = when {
                  isCurrent -> heroInk
                  isNext -> heroOnAccent
                  else -> MaterialTheme.colorScheme.onSurfaceVariant
                },
                fontWeight = if (isCurrent || isNext) FontWeight.Bold else FontWeight.Normal,
                fontSize = 11.sp
              )
            )
          }
        }
      }

      OutlinedButton(
        onClick = onRotateNow,
        enabled = canRotate,
        modifier = Modifier
          .fillMaxWidth()
          .heightIn(min = 48.dp)
          .testTag("btn_rotate_chore_${chore.id}"),
        shape = RoundedCornerShape(12.dp)
      ) {
        Icon(Icons.Default.Autorenew, contentDescription = null, modifier = Modifier.size(17.dp))
        Spacer(modifier = Modifier.width(6.dp))
        Text(
          text = "Rotate Turn to ${upNext?.name ?: "Next Member"}",
          fontWeight = FontWeight.SemiBold
        )
      }
    }
  }
}

@Composable
fun ChoreLeaderboardRow(
  rank: Int,
  stats: MemberChoreStats,
  isCurrentActor: Boolean
) {
  val heroSurface = moodHeroSurface()
  val heroAccent = moodHeroAccent()
  val heroOnAccent = moodHeroOnAccent()
  Card(
    modifier = Modifier
      .fillMaxWidth()
      .testTag("leaderboard_row_${stats.member.id}"),
    shape = RoundedCornerShape(16.dp),
    colors = CardDefaults.cardColors(
      containerColor = if (isCurrentActor) {
        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
      } else {
        MaterialTheme.colorScheme.surface
      }
    ),
    border = BorderStroke(
      1.dp,
      if (rank == 1) heroAccent else MaterialTheme.colorScheme.outlineVariant
    )
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 14.dp, vertical = 12.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
      Box(
        modifier = Modifier
          .size(34.dp)
          .clip(CircleShape)
          .background(if (rank == 1) heroAccent else MaterialTheme.colorScheme.surfaceVariant),
        contentAlignment = Alignment.Center
      ) {
        if (rank == 1) {
          Icon(Icons.Default.EmojiEvents, contentDescription = "1st Place", tint = heroOnAccent, modifier = Modifier.size(18.dp))
        } else {
          Text("#$rank", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold))
        }
      }

      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = stats.member.name,
          style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
        )
        Text(
          text = "${stats.weeklyPoints} weekly pts • ${stats.completedCount} done • ${stats.currentStreakDays}d streak",
          style = MaterialTheme.typography.bodySmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
        )
      }

      Box(
        modifier = Modifier
          .clip(RoundedCornerShape(10.dp))
          .background(heroSurface)
          .padding(horizontal = 10.dp, vertical = 5.dp)
      ) {
        Text(
          text = "${stats.availablePoints} pts",
          style = MaterialTheme.typography.labelMedium.copy(
            color = heroAccent,
            fontWeight = FontWeight.Bold
          )
        )
      }
    }
  }
}

@Composable
fun ChoreRewardCard(
  reward: ChoreReward,
  activeStats: MemberChoreStats?,
  isParentOrCreator: Boolean,
  onRedeem: () -> Unit,
  onDelete: () -> Unit,
  canDeleteReward: Boolean = isParentOrCreator,
  canRedeem: Boolean = true
) {
  val canAfford = ChoreEngine.canRedeemReward(activeStats, reward)
  val heroSurface = moodHeroSurface()
  val heroInk = moodHeroInk()
  val heroAccentSoft = moodHeroAccentSoft()
  val heroOnAccent = moodHeroOnAccent()
  Card(
    modifier = Modifier
      .fillMaxWidth()
      .testTag("reward_card_${reward.id}"),
    shape = RoundedCornerShape(18.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(14.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
      Box(
        modifier = Modifier
          .size(42.dp)
          .clip(RoundedCornerShape(12.dp))
          .background(heroAccentSoft),
        contentAlignment = Alignment.Center
      ) {
        Icon(
          imageVector = rewardIconForKey(reward.iconKey),
          contentDescription = null,
          tint = heroOnAccent,
          modifier = Modifier.size(21.dp)
        )
      }

      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = reward.title,
          style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
        )
        if (reward.description.isNotBlank()) {
          Text(
            text = reward.description,
            style = MaterialTheme.typography.bodySmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant),
            maxLines = 2
          )
        }
        Spacer(modifier = Modifier.height(4.dp))
        Row(
          horizontalArrangement = Arrangement.spacedBy(6.dp),
          verticalAlignment = Alignment.CenterVertically
        ) {
          Text(
            text = "${reward.pointCost} pts",
            style = MaterialTheme.typography.labelMedium.copy(
              color = adaptiveHoneyAccent(),
              fontWeight = FontWeight.Bold
            )
          )
          OwnershipLockBadge(
            createdByName = reward.createdByName,
            canEditOrDelete = canDeleteReward
          )
        }
      }

      Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Button(
          onClick = onRedeem,
          enabled = canAfford && canRedeem,
          modifier = Modifier
            .heightIn(min = 48.dp)
            .testTag("btn_redeem_${reward.id}"),
          shape = RoundedCornerShape(12.dp),
          colors = ButtonDefaults.buttonColors(
            containerColor = heroSurface,
            contentColor = heroInk
          )
        ) {
          Text(if (canAfford) "Redeem" else "Need ${reward.pointCost}", fontSize = 12.sp, fontWeight = FontWeight.Bold)
        }
        if (canDeleteReward) {
          IconButton(onClick = onDelete, modifier = Modifier.minimumInteractiveComponentSize()) {
            Icon(Icons.Default.DeleteOutline, contentDescription = "Delete Reward", tint = adaptiveTerracottaAccent())
          }
        }
      }
    }
  }
}

@Composable
fun PendingApprovalChoreCard(
  chore: HouseholdChore,
  onApprove: () -> Unit,
  onSendBack: () -> Unit,
  onUndoSubmission: (() -> Unit)? = null,
  canApprove: Boolean = true,
  canUndoSubmission: Boolean = true
) {
  val (doneSteps, totalSteps) = ChoreEngine.checklistProgress(chore)
  val hasPhotos = chore.referencePhotoUri.isNotBlank() ||
    chore.beforePhotoUri.isNotBlank() ||
    chore.afterPhotoUri.isNotBlank()
  val heroSurface = moodHeroSurface()
  val heroInk = moodHeroInk()
  val heroAccentSoft = moodHeroAccentSoft()
  val honeyAccent = adaptiveHoneyAccent()
  val forestAccent = adaptiveForestAccent()

  Card(
    modifier = Modifier
      .fillMaxWidth()
      .testTag("approval_card_${chore.id}"),
    shape = RoundedCornerShape(18.dp),
    colors = CardDefaults.cardColors(containerColor = heroAccentSoft.copy(alpha = 0.35f)),
    border = BorderStroke(1.dp, honeyAccent.copy(alpha = 0.6f))
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(14.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = chore.title,
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
          )
          Text(
            text = buildString {
              append("Submitted by ${chore.completedByMemberName.ifBlank { chore.assignedMemberName }} • +${chore.points} pts")
              if (totalSteps > 0) append(" • Checklist $doneSteps/$totalSteps")
            },
            style = MaterialTheme.typography.bodySmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
          )
        }
        if (onUndoSubmission != null && canUndoSubmission) {
          IconButton(
            onClick = onUndoSubmission,
            modifier = Modifier
              .minimumInteractiveComponentSize()
              .testTag("btn_undo_approval_${chore.id}")
          ) {
            Icon(
              imageVector = Icons.AutoMirrored.Filled.Undo,
              contentDescription = "Undo Submission",
              tint = forestAccent
            )
          }
        } else {
          Icon(Icons.Default.VerifiedUser, contentDescription = null, tint = honeyAccent)
        }
      }

      if (hasPhotos) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
          if (chore.referencePhotoUri.isNotBlank()) {
            ProofPhotoThumbnailBox(
              uri = chore.referencePhotoUri,
              label = "Target Standard",
              modifier = Modifier.weight(1f)
            )
          }
          if (chore.beforePhotoUri.isNotBlank()) {
            ProofPhotoThumbnailBox(
              uri = chore.beforePhotoUri,
              label = "Before Photo",
              modifier = Modifier.weight(1f)
            )
          }
          if (chore.afterPhotoUri.isNotBlank()) {
            ProofPhotoThumbnailBox(
              uri = chore.afterPhotoUri,
              label = "After Proof",
              modifier = Modifier.weight(1f)
            )
          }
        }
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
      ) {
        OutlinedButton(
          onClick = onSendBack,
          enabled = canApprove,
          modifier = Modifier
            .weight(1f)
            .heightIn(min = 48.dp)
            .testTag("btn_reject_chore_${chore.id}"),
          shape = RoundedCornerShape(12.dp)
        ) {
          Text("Needs Pass")
        }
        Button(
          onClick = onApprove,
          enabled = canApprove,
          modifier = Modifier
            .weight(1.3f)
            .heightIn(min = 48.dp)
            .testTag("btn_approve_chore_${chore.id}"),
          shape = RoundedCornerShape(12.dp),
          colors = ButtonDefaults.buttonColors(
            containerColor = heroSurface,
            contentColor = heroInk
          )
        ) {
          Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp))
          Spacer(modifier = Modifier.width(6.dp))
          Text("Approve (+${chore.points})", fontWeight = FontWeight.Bold)
        }
      }
    }
  }
}

@Composable
private fun ProofPhotoThumbnailBox(
  uri: String,
  label: String,
  modifier: Modifier = Modifier
) {
  Column(
    modifier = modifier
      .clip(RoundedCornerShape(12.dp))
      .background(MaterialTheme.colorScheme.surface)
      .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(12.dp))
      .padding(6.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
    verticalArrangement = Arrangement.spacedBy(4.dp)
  ) {
    AsyncImage(
      model = uri,
      contentDescription = label,
      contentScale = ContentScale.Crop,
      modifier = Modifier
        .fillMaxWidth()
        .height(78.dp)
        .clip(RoundedCornerShape(8.dp))
    )
    Text(
      text = label,
      style = MaterialTheme.typography.labelSmall.copy(
        fontWeight = FontWeight.SemiBold,
        fontSize = 10.sp
      ),
      maxLines = 1,
      overflow = TextOverflow.Ellipsis
    )
  }
}

@Composable
fun ChoreActivityLogRow(log: ChoreActivityLog) {
  val isSpend = log.entryType == ChoreLogEntryType.REWARD_REDEEMED || log.pointsDelta < 0
  val timeStr = SimpleDateFormat("MMM d, h:mm a", Locale.US).format(Date(log.timestampMillis))
  Row(
    modifier = Modifier
      .fillMaxWidth()
      .clip(RoundedCornerShape(14.dp))
      .background(MaterialTheme.colorScheme.surface)
      .border(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f), RoundedCornerShape(14.dp))
      .padding(horizontal = 12.dp, vertical = 10.dp),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.CenterVertically
  ) {
    Column(modifier = Modifier.weight(1f)) {
      Text(
        text = "${log.memberName} • ${log.title}",
        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
        maxLines = 1,
        overflow = TextOverflow.Ellipsis
      )
      Text(
        text = "${log.entryType.displayName} • $timeStr",
        style = MaterialTheme.typography.labelSmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
      )
    }
    Text(
      text = if (log.pointsDelta >= 0) "+${log.pointsDelta} pts" else "${log.pointsDelta} pts",
      style = MaterialTheme.typography.labelLarge.copy(
        color = if (isSpend) adaptiveTerracottaAccent() else adaptiveForestAccent(),
        fontWeight = FontWeight.Bold
      )
    )
  }
}
