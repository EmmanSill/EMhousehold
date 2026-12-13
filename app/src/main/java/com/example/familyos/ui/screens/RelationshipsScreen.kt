package com.example.familyos.ui.screens

import com.example.familyos.ui.*
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AccountTree
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.Cake
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.Celebration
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Contacts
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Event
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.familyos.domain.CareOutreachHelper
import com.example.familyos.domain.FamilyTreeNode
import com.example.familyos.domain.GenerationGroup
import com.example.familyos.domain.GiftBudgetPlan
import com.example.familyos.domain.GoogleCalendarConnector
import com.example.familyos.domain.OverdueCheckInAlert
import com.example.familyos.domain.PersonGiftAllocation
import com.example.familyos.domain.RelationshipEngine
import com.example.familyos.domain.RelationshipHealthSummary
import com.example.familyos.domain.UpcomingRelationshipDate
import com.example.familyos.model.CareChannel
import com.example.familyos.model.ExternalContact
import com.example.familyos.model.InteractionChannel
import com.example.familyos.model.LoveLanguage
import com.example.familyos.model.MilestoneType
import com.example.familyos.model.RelationshipCategory
import com.example.familyos.model.RelationshipInteractionLog
import com.example.familyos.model.RelationshipMilestone
import com.example.familyos.model.RelationshipPerson
import com.example.familyos.ui.components.AdaptiveDialogActionFooter
import com.example.familyos.ui.components.AdaptiveFormDialog
import com.example.familyos.ui.components.GlassCard
import com.example.familyos.ui.components.KpiSummaryTile
import com.example.familyos.ui.components.MemberAvatarDot
import com.example.familyos.ui.components.SemanticStatusPill
import com.example.familyos.ui.components.StatusPillTone
import com.example.familyos.ui.components.rememberResponsiveListPadding
import com.example.familyos.ui.components.responsiveScreenContainer
import com.example.familyos.ui.compassDismissedTipKeys
import com.example.familyos.ui.dismissCompassSpaceTip
import com.example.familyos.ui.openFamilyGuideHub
import com.example.familyos.ui.delegates.RelationshipsTab
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RelationshipsScreen(
  selectedTab: RelationshipsTab,
  people: List<RelationshipPerson>,
  interactions: List<RelationshipInteractionLog>,
  milestones: List<RelationshipMilestone>,
  externalContacts: List<ExternalContact>,
  upcomingDates: List<UpcomingRelationshipDate>,
  overdueCheckIns: List<OverdueCheckInAlert>,
  familyTreeGenerations: List<GenerationGroup>,
  healthSummary: RelationshipHealthSummary,
  allTags: List<String>,
  searchQuery: String,
  categoryFilter: RelationshipCategory?,
  tagFilter: String?,
  emergencyOnly: Boolean,
  onSelectTab: (RelationshipsTab) -> Unit,
  onUpdateSearchQuery: (String) -> Unit,
  onSelectCategoryFilter: (RelationshipCategory?) -> Unit,
  onSelectTagFilter: (String?) -> Unit,
  onToggleEmergencyOnly: () -> Unit,
  onClearFilters: () -> Unit,
  onOpenDialog: (RelationshipDialogRequest) -> Unit,
  onQuickLogCheckIn: (targetId: String, displayName: String, isExternal: Boolean) -> Unit,
  onDeletePerson: (personId: String, personName: String) -> Unit,
  onDeleteLink: (linkId: String) -> Unit,
  onDeleteInteraction: (logId: String) -> Unit,
  onDeleteMilestone: (milestoneId: String) -> Unit,
  onDeleteExternalContact: (contactId: String, contactName: String) -> Unit,
  onBack: () -> Unit,
  currentUserUid: String? = null,
  giftBudgetPlan: GiftBudgetPlan = GiftBudgetPlan(120000, 0.0, 100.0, 0, 0, 120000, false, false, emptyList()),
  currencySymbol: String = "$",
  onAutoBalanceGiftShares: () -> Unit = {},
  onQuickPrint: (() -> Unit)? = null,
  socialMasteryContent: (@Composable () -> Unit)? = null,
  quickStartTipContent: (@Composable () -> Unit)? = null,
  modifier: Modifier = Modifier
) {
  BackHandler(onBack = onBack)
  val context = LocalContext.current

  var bondsSearchQuery by remember { mutableStateOf("") }
  var bondsCategoryFilter by remember { mutableStateOf<RelationshipCategory?>(null) }
  var pendingDeletePerson by remember { mutableStateOf<RelationshipPerson?>(null) }
  var pendingDeleteContact by remember { mutableStateOf<ExternalContact?>(null) }

  val allocationsByKey = remember(giftBudgetPlan) {
    giftBudgetPlan.allocations.associateBy { "${it.isExternalContact}|${it.targetId}" }
  }
  val peopleById = remember(people) { people.associateBy { it.id } }
  val contactsById = remember(externalContacts) { externalContacts.associateBy { it.id } }

  val filteredPeople = remember(people, bondsSearchQuery, bondsCategoryFilter) {
    RelationshipEngine.filterPeople(
      people = people,
      query = bondsSearchQuery,
      categoryFilter = bondsCategoryFilter
    )
  }

  val externalContactTags = remember(externalContacts) {
    RelationshipEngine.extractExternalContactTags(externalContacts)
  }

  val filteredExternalContacts = remember(externalContacts, searchQuery, categoryFilter, tagFilter, emergencyOnly) {
    RelationshipEngine.filterExternalContacts(
      contacts = externalContacts,
      query = searchQuery,
      categoryFilter = categoryFilter,
      tagFilter = tagFilter,
      emergencyOnly = emergencyOnly
    )
  }

  pendingDeletePerson?.let { personToDelete ->
    AdaptiveFormDialog(
      onDismissRequest = { pendingDeletePerson = null },
      title = "Remove ${personToDelete.displayName}?",
      subtitle = "Relationships & Family Tree",
      footer = {
        AdaptiveDialogActionFooter(
          cancelLabel = "Cancel",
          confirmLabel = "Remove",
          onCancel = { pendingDeletePerson = null },
          onConfirm = {
            onDeletePerson(personToDelete.id, personToDelete.displayName)
            pendingDeletePerson = null
          },
          isDestructive = true,
          cancelTestTag = "cancel_delete_person_btn",
          confirmTestTag = "confirm_delete_person_btn"
        )
      }
    ) {
      Text(
        text = "This removes ${personToDelete.displayName} from Relationships and disconnects any linked Family Tree connections.",
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant
      )
    }
  }

  pendingDeleteContact?.let { contactToDelete ->
    AdaptiveFormDialog(
      onDismissRequest = { pendingDeleteContact = null },
      title = "Remove ${contactToDelete.fullName}?",
      subtitle = "External Network directory",
      footer = {
        AdaptiveDialogActionFooter(
          cancelLabel = "Cancel",
          confirmLabel = "Remove",
          onCancel = { pendingDeleteContact = null },
          onConfirm = {
            onDeleteExternalContact(contactToDelete.id, contactToDelete.fullName)
            pendingDeleteContact = null
          },
          isDestructive = true,
          cancelTestTag = "cancel_delete_contact_btn",
          confirmTestTag = "confirm_delete_contact_btn"
        )
      }
    ) {
      Text(
        text = "This removes ${contactToDelete.fullName} from your External Network directory.",
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant
      )
    }
  }

  Box(
    modifier = modifier.fillMaxSize(),
    contentAlignment = Alignment.TopCenter
  ) {
    LazyColumn(
      modifier = Modifier
        .responsiveScreenContainer()
        .testTag("relationships_screen_list"),
      contentPadding = rememberResponsiveListPadding(hasFabOrStickyBottom = false),
      verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
      // 0. Contextual FamilyOS Quick-Start Tip
      if (quickStartTipContent != null) {
        item(key = "rel_compass_quick_tip") {
          quickStartTipContent()
        }
      }

      // 1. Header Bar + Segmented Pillar Switcher
      item(key = "rel_header") {
        GlassCard(
          modifier = Modifier.fillMaxWidth(),
          cornerRadius = 22.dp,
          contentPadding = PaddingValues(16.dp)
        ) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
          ) {
            IconButton(
              onClick = onBack,
              modifier = Modifier
                .minimumInteractiveComponentSize()
                .testTag("relationships_back_button")
            ) {
              Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                contentDescription = "Back"
              )
            }
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = "Relationships",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold
              )
              Text(
                text = "Core bonds, heritage tree & trusted external network",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
              )
            }
            if (onQuickPrint != null) {
              IconButton(
                onClick = onQuickPrint,
                modifier = Modifier
                  .minimumInteractiveComponentSize()
                  .testTag("relationships_print_button")
              ) {
                Icon(
                  imageVector = Icons.Filled.Print,
                  contentDescription = "Print relationships sheets",
                  tint = MaterialTheme.colorScheme.primary
                )
              }
            }
            FilledTonalButton(
              onClick = {
                when (selectedTab) {
                  RelationshipsTab.OVERVIEW_BONDS -> onOpenDialog(RelationshipDialogRequest.EditPerson(null))
                  RelationshipsTab.FAMILY_TREE -> onOpenDialog(RelationshipDialogRequest.EditLink(null))
                  RelationshipsTab.EXTERNAL_NETWORK -> onOpenDialog(RelationshipDialogRequest.EditExternalContact(null))
                  RelationshipsTab.SOCIAL_MASTERY -> onOpenDialog(RelationshipDialogRequest.LogInteraction())
                }
              },
              modifier = Modifier
                .minimumInteractiveComponentSize()
                .testTag("relationships_primary_add_button")
            ) {
              Icon(
                imageVector = Icons.Filled.Add,
                contentDescription = null,
                modifier = Modifier.size(18.dp)
              )
              Spacer(modifier = Modifier.width(4.dp))
              Text(
                text = when (selectedTab) {
                  RelationshipsTab.OVERVIEW_BONDS -> "Add"
                  RelationshipsTab.FAMILY_TREE -> "Link"
                  RelationshipsTab.EXTERNAL_NETWORK -> "Contact"
                  RelationshipsTab.SOCIAL_MASTERY -> "Log"
                }
              )
            }
          }

          Spacer(modifier = Modifier.height(14.dp))

          // Top Segmented Switcher (Bonds | Tree | Network | Mastery)
          Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)
          ) {
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .padding(4.dp),
              horizontalArrangement = Arrangement.spacedBy(3.dp)
            ) {
              RelationshipsTab.entries.forEach { tab ->
                val isSelected = tab == selectedTab
                val icon = when (tab) {
                  RelationshipsTab.OVERVIEW_BONDS -> Icons.Filled.Favorite
                  RelationshipsTab.FAMILY_TREE -> Icons.Filled.AccountTree
                  RelationshipsTab.EXTERNAL_NETWORK -> Icons.Filled.Contacts
                  RelationshipsTab.SOCIAL_MASTERY -> Icons.Filled.AutoFixHigh
                }
                Box(
                  modifier = Modifier
                    .weight(1f)
                    .minimumInteractiveComponentSize()
                    .clip(RoundedCornerShape(12.dp))
                    .background(
                      if (isSelected) MaterialTheme.colorScheme.primary
                      else Color.Transparent
                    )
                    .clickable { onSelectTab(tab) }
                    .padding(horizontal = 4.dp, vertical = 10.dp)
                    .testTag("relationships_tab_${tab.name.lowercase()}"),
                  contentAlignment = Alignment.Center
                ) {
                  Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                  ) {
                    Icon(
                      imageVector = icon,
                      contentDescription = tab.title,
                      tint = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                      modifier = Modifier.size(15.dp)
                    )
                    Text(
                      text = tab.shortLabel,
                      style = MaterialTheme.typography.labelMedium,
                      fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                      color = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                      maxLines = 1,
                      overflow = TextOverflow.Ellipsis
                    )
                  }
                }
              }
            }
          }

          Spacer(modifier = Modifier.height(10.dp))

          // Quick Action Strip
          LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            item {
              OutlinedButton(
                onClick = { onOpenDialog(RelationshipDialogRequest.LogInteraction()) },
                modifier = Modifier.testTag("rel_quick_log_checkin")
              ) {
                Icon(Icons.Filled.Forum, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Log Check-In")
              }
            }
            item {
              OutlinedButton(
                onClick = { onOpenDialog(RelationshipDialogRequest.EditMilestone(null)) },
                modifier = Modifier.testTag("rel_quick_add_milestone")
              ) {
                Icon(Icons.Filled.Celebration, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Add Milestone")
              }
            }
            item {
              OutlinedButton(
                onClick = { onOpenDialog(RelationshipDialogRequest.OpenGiftPlanner) },
                modifier = Modifier.testTag("rel_quick_gift_planner")
              ) {
                Icon(Icons.Filled.CardGiftcard, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Gift Budget")
              }
            }
            item {
              OutlinedButton(
                onClick = { onOpenDialog(RelationshipDialogRequest.EditPerson(null)) },
                modifier = Modifier.testTag("rel_quick_add_person")
              ) {
                Icon(Icons.Filled.PersonAdd, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Add Family")
              }
            }
            item {
              OutlinedButton(
                onClick = { onOpenDialog(RelationshipDialogRequest.EditLink(null)) },
                modifier = Modifier.testTag("rel_quick_add_link")
              ) {
                Icon(Icons.Filled.Link, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Link Tree")
              }
            }
          }
        }
      }

      // =========================================================================
      // TAB 1: OVERVIEW & BONDS
      // =========================================================================
      if (selectedTab == RelationshipsTab.OVERVIEW_BONDS) {
        item(key = "rel_kpis") {
          Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
              KpiSummaryTile(
                title = "Family Bonds",
                primaryMetric = "${healthSummary.totalPeople}",
                secondaryMetric = "${healthSummary.immediateCount} core • ${healthSummary.extendedCount} extended",
                icon = Icons.Filled.Favorite,
                accentColor = MaterialTheme.colorScheme.primary,
                modifier = Modifier.weight(1f)
              )
              KpiSummaryTile(
                title = "Overdue Check-Ins",
                primaryMetric = "${overdueCheckIns.size}",
                secondaryMetric = if (overdueCheckIns.isEmpty()) "All caught up" else "Tap to reconnect",
                icon = Icons.Filled.NotificationsActive,
                accentColor = if (overdueCheckIns.isEmpty()) Color(0xFF10B981) else Color(0xFFF59E0B),
                modifier = Modifier.weight(1f)
              )
            }
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
              KpiSummaryTile(
                title = "Upcoming Dates",
                primaryMetric = "${upcomingDates.size}",
                secondaryMetric = upcomingDates.firstOrNull()?.let { "${it.title} (${it.daysUntil}d)" } ?: "Next 60 days",
                icon = Icons.Filled.Cake,
                accentColor = Color(0xFF8B5CF6),
                modifier = Modifier.weight(1f)
              )
              KpiSummaryTile(
                title = "Trusted Network",
                primaryMetric = "${healthSummary.externalContactCount}",
                secondaryMetric = "${healthSummary.emergencyContactCount} emergency contacts",
                icon = Icons.Filled.Shield,
                accentColor = Color(0xFF0EA5E9),
                modifier = Modifier.weight(1f),
                onClick = { onSelectTab(RelationshipsTab.EXTERNAL_NETWORK) }
              )
            }
          }
        }

        // Annual Gift Budget & 100% Allocation Meter Card
        item(key = "rel_gift_budget_summary") {
          val meterTone = when {
            giftBudgetPlan.isBalancedExact -> StatusPillTone.SUCCESS
            giftBudgetPlan.isOverAllocated -> StatusPillTone.DANGER
            else -> StatusPillTone.WARNING
          }
          val meterColor = when {
            giftBudgetPlan.isBalancedExact -> Color(0xFF10B981)
            giftBudgetPlan.isOverAllocated -> Color(0xFFEF4444)
            else -> Color(0xFFF59E0B)
          }
          GlassCard(
            modifier = Modifier
              .fillMaxWidth()
              .testTag("rel_gift_budget_summary_card")
          ) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween
            ) {
              Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Filled.CardGiftcard, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Column {
                  Text(
                    text = "Annual Gift Budget: ${CareOutreachHelper.formatGiftAmount(giftBudgetPlan.annualBudgetCents, currencySymbol)}",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                  )
                  Text(
                    text = "${giftBudgetPlan.totalGiftsThisYear} planned gifts/yr • ${CareOutreachHelper.formatGiftAmount(giftBudgetPlan.totalAllocatedCents, currencySymbol)} allocated",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                  )
                }
              }
              SemanticStatusPill(
                text = CareOutreachHelper.formatPercentLabel(giftBudgetPlan.totalAllocatedPercent),
                tone = meterTone
              )
            }
            Spacer(modifier = Modifier.height(8.dp))
            LinearProgressIndicator(
              progress = { (giftBudgetPlan.totalAllocatedPercent / 100.0).toFloat().coerceIn(0f, 1f) },
              color = meterColor,
              modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(10.dp))
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
              FilledTonalButton(
                onClick = { onOpenDialog(RelationshipDialogRequest.OpenGiftPlanner) },
                modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("rel_open_gift_planner_button")
              ) {
                Icon(Icons.Filled.CardGiftcard, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Plan Shares")
              }
              if (!giftBudgetPlan.isBalancedExact && giftBudgetPlan.allocations.any { it.giftEligible }) {
                OutlinedButton(
                  onClick = onAutoBalanceGiftShares,
                  modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("rel_autobalance_gift_button")
                ) {
                  Icon(Icons.Filled.AutoFixHigh, contentDescription = null, modifier = Modifier.size(16.dp))
                  Spacer(modifier = Modifier.width(6.dp))
                  Text("Balance 100%")
                }
              }
            }
          }
        }

        // Overdue Check-In Alerts
        if (overdueCheckIns.isNotEmpty()) {
          item(key = "rel_overdue_section") {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
              ) {
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                  Icon(
                    imageVector = Icons.Filled.NotificationsActive,
                    contentDescription = "Overdue check-ins",
                    tint = Color(0xFFF59E0B)
                  )
                  Text(
                    text = "Reconnect Nudges",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                  )
                }
                SemanticStatusPill(
                  text = "${overdueCheckIns.size} overdue",
                  tone = StatusPillTone.WARNING
                )
              }
              Spacer(modifier = Modifier.height(10.dp))
              Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                overdueCheckIns.take(5).forEach { alert ->
                  Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                    modifier = Modifier.fillMaxWidth()
                  ) {
                    Row(
                      modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                      verticalAlignment = Alignment.CenterVertically,
                      horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                      Column(modifier = Modifier.weight(1f)) {
                        Text(
                          text = alert.displayName,
                          style = MaterialTheme.typography.titleSmall,
                          fontWeight = FontWeight.Bold
                        )
                        Text(
                          text = "Haven't connected in ${alert.daysSinceLastContact} days (${alert.frequency.displayName})",
                          style = MaterialTheme.typography.bodySmall,
                          color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                      }
                      val personTarget = if (!alert.isExternalContact) peopleById[alert.targetId] else null
                      val contactTarget = if (alert.isExternalContact) contactsById[alert.targetId] else null
                      IconButton(
                        onClick = {
                          onOpenDialog(
                            RelationshipDialogRequest.OpenCareComposer(
                              targetId = alert.targetId,
                              displayName = alert.displayName,
                              isExternalContact = alert.isExternalContact,
                              occasionTitle = "Checking in",
                              initialChannel = personTarget?.preferredCareChannel ?: contactTarget?.preferredCareChannel ?: CareChannel.WHATSAPP,
                              phone = personTarget?.phone ?: contactTarget?.phone ?: alert.phone,
                              whatsappNumber = personTarget?.whatsappNumber ?: contactTarget?.whatsappNumber ?: alert.phone,
                              email = personTarget?.email ?: contactTarget?.email.orEmpty(),
                              instagramHandle = personTarget?.instagramHandle ?: contactTarget?.instagramHandle.orEmpty(),
                              preferencesNotes = personTarget?.preferencesNotes.orEmpty()
                            )
                          )
                        },
                        modifier = Modifier.minimumInteractiveComponentSize().testTag("rel_overdue_care_${alert.targetId}")
                      ) {
                        Icon(Icons.Filled.Forum, contentDescription = "Reach out to ${alert.displayName}")
                      }
                      FilledTonalButton(
                        onClick = {
                          onQuickLogCheckIn(alert.targetId, alert.displayName, alert.isExternalContact)
                        },
                        modifier = Modifier
                          .minimumInteractiveComponentSize()
                          .testTag("rel_quick_checkin_${alert.targetId}")
                      ) {
                        Icon(Icons.Filled.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Checked In")
                      }
                    }
                  }
                }
              }
            }
          }
        }

        // Upcoming Important Dates (Birthdays, Anniversaries, Milestones)
        item(key = "rel_upcoming_dates") {
          GlassCard(modifier = Modifier.fillMaxWidth()) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween
            ) {
              Text(
                text = "Upcoming Care & Gift Moments",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
              )
              TextButton(
                onClick = { onOpenDialog(RelationshipDialogRequest.EditMilestone(null)) },
                modifier = Modifier.minimumInteractiveComponentSize()
              ) {
                Text("+ Milestone")
              }
            }
            Spacer(modifier = Modifier.height(8.dp))
            if (upcomingDates.isEmpty()) {
              Text(
                text = "No birthdays, anniversaries, or milestones in the next 60 days. Add one to stay ahead.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
              )
            } else {
              Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                upcomingDates.take(8).forEach { upcoming ->
                  val tone = when {
                    upcoming.daysUntil <= 3 -> StatusPillTone.DANGER
                    upcoming.daysUntil <= 14 -> StatusPillTone.WARNING
                    else -> StatusPillTone.VIOLET
                  }
                  val countdown = when (upcoming.daysUntil) {
                    0 -> "Today"
                    1 -> "Tomorrow"
                    else -> "In ${upcoming.daysUntil}d"
                  }
                  val personObj = peopleById[upcoming.personId]
                  Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.48f),
                    modifier = Modifier.fillMaxWidth().testTag("rel_upcoming_card_${upcoming.id}")
                  ) {
                    Column(
                      modifier = Modifier.fillMaxWidth().padding(12.dp),
                      verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                      Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                      ) {
                        Icon(
                          imageVector = if (upcoming.milestoneType == MilestoneType.BIRTHDAY) Icons.Filled.Cake else Icons.Filled.Celebration,
                          contentDescription = upcoming.milestoneType.displayName,
                          tint = MaterialTheme.colorScheme.primary
                        )
                        Column(modifier = Modifier.weight(1f)) {
                          val yearsLabel = RelationshipEngine.formatMilestoneYearsLabel(
                            upcoming.milestoneType,
                            upcoming.yearsCount
                          )
                          Text(
                            text = if (yearsLabel.isNotBlank()) "${upcoming.title} ($yearsLabel)" else upcoming.title,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold
                          )
                          Text(
                            text = "${upcoming.nextOccurrenceDateString} • ${upcoming.notes.ifBlank { upcoming.milestoneType.displayName }}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                          )
                        }
                        SemanticStatusPill(text = countdown, tone = tone)
                        IconButton(
                          onClick = {
                            GoogleCalendarConnector.launchGoogleCalendarRelationshipMilestoneIntent(context, upcoming)
                          },
                          modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("rel_calendar_export_${upcoming.id}")
                        ) {
                          Icon(
                            imageVector = Icons.Filled.Event,
                            contentDescription = "Add ${upcoming.title} to Calendar"
                          )
                        }
                      }

                      // Care Actions Strip: WhatsApp, Email, IG, Call, Gift ($Amount)
                      LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        val messageChannels = listOf(
                          CareChannel.WHATSAPP,
                          CareChannel.EMAIL,
                          CareChannel.INSTAGRAM,
                          CareChannel.CALL
                        )
                        items(messageChannels, key = { "${upcoming.id}_${it.name}" }) { channel ->
                          AssistChip(
                            onClick = {
                              onOpenDialog(
                                RelationshipDialogRequest.OpenCareComposer(
                                  targetId = upcoming.personId,
                                  displayName = upcoming.personName.ifBlank { upcoming.title },
                                  isExternalContact = upcoming.isExternalContact,
                                  occasionTitle = upcoming.title,
                                  milestoneType = upcoming.milestoneType,
                                  yearsCount = upcoming.yearsCount,
                                  initialChannel = channel,
                                  phone = upcoming.phone,
                                  whatsappNumber = upcoming.whatsappNumber,
                                  email = upcoming.email,
                                  instagramHandle = upcoming.instagramHandle,
                                  preferencesNotes = personObj?.preferencesNotes.orEmpty(),
                                  giftIdeas = upcoming.giftIdeas,
                                  daysUntil = upcoming.daysUntil
                                )
                              )
                            },
                            label = { Text(channel.shortLabel) },
                            leadingIcon = {
                              Icon(
                                imageVector = when (channel) {
                                  CareChannel.EMAIL -> Icons.Filled.Email
                                  CareChannel.CALL -> Icons.Filled.Call
                                  CareChannel.INSTAGRAM -> Icons.Filled.Share
                                  else -> Icons.Filled.Forum
                                },
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                              )
                            },
                            modifier = Modifier.testTag("rel_care_${channel.name.lowercase()}_${upcoming.id}")
                          )
                        }
                        if (upcoming.includeGift) {
                          item(key = "${upcoming.id}_gift") {
                            val giftLabel = if (upcoming.perGiftAmountCents > 0) {
                              "Gift ${CareOutreachHelper.formatGiftAmount(upcoming.perGiftAmountCents, currencySymbol)}"
                            } else {
                              "Plan Gift"
                            }
                            FilterChip(
                              selected = upcoming.giftStatus != com.example.familyos.model.GiftStatus.NONE,
                              onClick = {
                                onOpenDialog(
                                  RelationshipDialogRequest.OpenGiftSheet(
                                    targetId = upcoming.personId,
                                    displayName = upcoming.personName.ifBlank { upcoming.title },
                                    isExternalContact = upcoming.isExternalContact,
                                    milestoneId = upcoming.milestoneId,
                                    occasionTitle = upcoming.title
                                  )
                                )
                              },
                              label = { Text(giftLabel, fontWeight = FontWeight.SemiBold) },
                              leadingIcon = {
                                Icon(Icons.Filled.CardGiftcard, contentDescription = null, modifier = Modifier.size(16.dp))
                              },
                              modifier = Modifier.testTag("rel_gift_chip_${upcoming.id}")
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

        // Core & Household Bonds Cards
        item(key = "rel_people_heading") {
          Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween
            ) {
              Text(
                text = "Core & Family Bonds (${filteredPeople.size})",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
              )
              TextButton(
                onClick = { onOpenDialog(RelationshipDialogRequest.EditPerson(null)) },
                modifier = Modifier.minimumInteractiveComponentSize()
              ) {
                Text("+ Add Person")
              }
            }
            if (people.isNotEmpty()) {
              OutlinedTextField(
                value = bondsSearchQuery,
                onValueChange = { bondsSearchQuery = it },
                modifier = Modifier
                  .fillMaxWidth()
                  .testTag("rel_bonds_search_input"),
                placeholder = { Text("Search family, notes, tags...") },
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                trailingIcon = {
                  if (bondsSearchQuery.isNotBlank()) {
                    IconButton(onClick = { bondsSearchQuery = "" }) {
                      Icon(Icons.Filled.Close, contentDescription = "Clear family search")
                    }
                  }
                },
                singleLine = true,
                shape = RoundedCornerShape(14.dp)
              )
              FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
              ) {
                FilterChip(
                  selected = bondsCategoryFilter == null,
                  onClick = { bondsCategoryFilter = null },
                  label = { Text("All (${people.size})") }
                )
                listOf(
                  RelationshipCategory.IMMEDIATE_FAMILY,
                  RelationshipCategory.EXTENDED_FAMILY,
                  RelationshipCategory.FRIEND
                ).forEach { cat ->
                  FilterChip(
                    selected = bondsCategoryFilter == cat,
                    onClick = { bondsCategoryFilter = if (bondsCategoryFilter == cat) null else cat },
                    label = { Text(cat.shortLabel) }
                  )
                }
              }
            }
          }
        }

        if (filteredPeople.isEmpty()) {
          item(key = "rel_people_empty") {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
              Text(
                text = if (people.isEmpty()) {
                  "Add your partner, children, or extended family to track love languages, birthdays, preferences, and check-ins."
                } else {
                  "No family members match the current search or filter."
                },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
              )
            }
          }
        } else {
          items(filteredPeople, key = { it.id }) { person ->
            val canViewPrivate = person.createdByUid.isBlank() ||
              currentUserUid.isNullOrBlank() ||
              person.createdByUid == currentUserUid
            val allocation = allocationsByKey["false|${person.id}"]
            RelationshipBondCard(
              person = person,
              allocation = allocation,
              currencySymbol = currencySymbol,
              canViewPrivateNotes = canViewPrivate,
              onQuickCheckIn = {
                onOpenDialog(RelationshipDialogRequest.LogInteraction(preselectedPersonId = person.id))
              },
              onOpenCareChannel = { ch ->
                onOpenDialog(
                  RelationshipDialogRequest.OpenCareComposer(
                    targetId = person.id,
                    displayName = person.displayName,
                    isExternalContact = false,
                    initialChannel = ch,
                    phone = person.phone,
                    whatsappNumber = person.whatsappNumber,
                    email = person.email,
                    instagramHandle = person.instagramHandle,
                    preferencesNotes = person.preferencesNotes,
                    giftIdeas = person.giftIdeas
                  )
                )
              },
              onOpenGiftSheet = {
                onOpenDialog(
                  RelationshipDialogRequest.OpenGiftSheet(
                    targetId = person.id,
                    displayName = person.displayName,
                    isExternalContact = false
                  )
                )
              },
              onEdit = { onOpenDialog(RelationshipDialogRequest.EditPerson(person)) },
              onDelete = { pendingDeletePerson = person }
            )
          }
        }

        // Recent Check-In & Interaction History
        if (interactions.isNotEmpty()) {
          item(key = "rel_interactions_card") {
            val dateFmt = remember { SimpleDateFormat("MMM d, h:mm a", Locale.US) }
            GlassCard(modifier = Modifier.fillMaxWidth()) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
              ) {
                Text(
                  text = "Recent Check-In History",
                  style = MaterialTheme.typography.titleMedium,
                  fontWeight = FontWeight.Bold
                )
                TextButton(onClick = { onOpenDialog(RelationshipDialogRequest.LogInteraction()) }) {
                  Text("+ Log")
                }
              }
              Spacer(modifier = Modifier.height(8.dp))
              Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                interactions.take(6).forEach { log ->
                  Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                    modifier = Modifier.fillMaxWidth()
                  ) {
                    Row(
                      modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                      verticalAlignment = Alignment.Top,
                      horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                      Column(modifier = Modifier.weight(1f)) {
                        Row(
                          verticalAlignment = Alignment.CenterVertically,
                          horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                          Text(
                            text = log.personName,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                          )
                          SemanticStatusPill(text = log.channel.displayName, tone = StatusPillTone.INFO)
                        }
                        Spacer(modifier = Modifier.height(3.dp))
                        Text(
                          text = log.summary,
                          style = MaterialTheme.typography.bodyMedium
                        )
                        if (log.notes.isNotBlank()) {
                          Text(
                            text = log.notes,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                          )
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                          text = dateFmt.format(Date(log.interactionTimestamp)) +
                            if (log.followUpDateString.isNotBlank()) " • Follow-up: ${log.followUpDateString}" else "",
                          style = MaterialTheme.typography.labelSmall,
                          color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                      }
                      IconButton(
                        onClick = { onDeleteInteraction(log.id) },
                        modifier = Modifier.minimumInteractiveComponentSize()
                      ) {
                        Icon(
                          imageVector = Icons.Filled.DeleteOutline,
                          contentDescription = "Delete interaction log"
                        )
                      }
                    }
                  }
                }
              }
            }
          }
        }

        // Saved Milestones List
        if (milestones.isNotEmpty()) {
          item(key = "rel_milestones_list") {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
              Text(
                text = "Shared Milestones (${milestones.size})",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
              )
              Spacer(modifier = Modifier.height(8.dp))
              Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                milestones.forEach { milestone ->
                  Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                  ) {
                    Column(modifier = Modifier.weight(1f)) {
                      Text(
                        text = milestone.title,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold
                      )
                      Text(
                        text = "${milestone.dateString} • ${milestone.milestoneType.displayName}" +
                          if (milestone.isRecurringYearly) " • Yearly" else "",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                      )
                    }
                    IconButton(
                      onClick = { onOpenDialog(RelationshipDialogRequest.EditMilestone(milestone)) },
                      modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                      Icon(Icons.Filled.Edit, contentDescription = "Edit milestone")
                    }
                    IconButton(
                      onClick = { onDeleteMilestone(milestone.id) },
                      modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                      Icon(Icons.Filled.DeleteOutline, contentDescription = "Delete milestone")
                    }
                  }
                }
              }
            }
          }
        }
      }

      // =========================================================================
      // TAB 2: EXTENDED FAMILY & HERITAGE MAP (FAMILY TREE)
      // =========================================================================
      if (selectedTab == RelationshipsTab.FAMILY_TREE) {
        item(key = "rel_tree_banner") {
          GlassCard(modifier = Modifier.fillMaxWidth()) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween
            ) {
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = "Extended Family & Heritage Map",
                  style = MaterialTheme.typography.titleMedium,
                  fontWeight = FontWeight.Bold
                )
                Text(
                  text = "Organized automatically across generations from your family links.",
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant
                )
              }
              Button(
                onClick = { onOpenDialog(RelationshipDialogRequest.EditLink(null)) },
                modifier = Modifier
                  .minimumInteractiveComponentSize()
                  .testTag("rel_tree_link_members_button")
              ) {
                Icon(Icons.Filled.Link, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Link")
              }
            }
          }
        }

        if (familyTreeGenerations.isEmpty()) {
          item(key = "rel_tree_empty") {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
              Text(
                text = "No family members mapped yet. Add family members and connect parent, child, sibling, or spouse relationships.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
              )
            }
          }
        } else {
          items(familyTreeGenerations, key = { "gen_${it.generationIndex}" }) { group ->
            GenerationTierCard(
              group = group,
              allocationsByKey = allocationsByKey,
              currencySymbol = currencySymbol,
              onCarePerson = { person ->
                onOpenDialog(
                  RelationshipDialogRequest.OpenCareComposer(
                    targetId = person.id,
                    displayName = person.displayName,
                    isExternalContact = false,
                    initialChannel = person.preferredCareChannel,
                    phone = person.phone,
                    whatsappNumber = person.whatsappNumber,
                    email = person.email,
                    instagramHandle = person.instagramHandle,
                    preferencesNotes = person.preferencesNotes,
                    giftIdeas = person.giftIdeas
                  )
                )
              },
              onGiftPerson = { person ->
                onOpenDialog(
                  RelationshipDialogRequest.OpenGiftSheet(
                    targetId = person.id,
                    displayName = person.displayName,
                    isExternalContact = false
                  )
                )
              },
              onEditPerson = { onOpenDialog(RelationshipDialogRequest.EditPerson(it)) },
              onLinkFromPerson = { onOpenDialog(RelationshipDialogRequest.EditLink(it.id)) },
              onDeleteLink = onDeleteLink
            )
          }
        }
      }

      // =========================================================================
      // TAB 3: EXTERNAL NETWORK CRM
      // =========================================================================
      if (selectedTab == RelationshipsTab.EXTERNAL_NETWORK) {
        item(key = "rel_crm_filters") {
          GlassCard(modifier = Modifier.fillMaxWidth()) {
            OutlinedTextField(
              value = searchQuery,
              onValueChange = onUpdateSearchQuery,
              modifier = Modifier
                .fillMaxWidth()
                .testTag("rel_crm_search_input"),
              placeholder = { Text("Search doctors, teachers, sitters, neighbors, tags...") },
              leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
              trailingIcon = {
                if (searchQuery.isNotBlank()) {
                  IconButton(onClick = { onUpdateSearchQuery("") }) {
                    Icon(Icons.Filled.Close, contentDescription = "Clear search")
                  }
                }
              },
              singleLine = true,
              shape = RoundedCornerShape(14.dp)
            )
            Spacer(modifier = Modifier.height(10.dp))
            FlowRow(
              horizontalArrangement = Arrangement.spacedBy(6.dp),
              verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
              FilterChip(
                selected = categoryFilter == null && !emergencyOnly && tagFilter == null,
                onClick = onClearFilters,
                label = { Text("All (${externalContacts.size})") }
              )
              FilterChip(
                selected = emergencyOnly,
                onClick = onToggleEmergencyOnly,
                label = { Text("Emergency") },
                leadingIcon = {
                  Icon(Icons.Filled.Shield, contentDescription = null, modifier = Modifier.size(16.dp))
                },
                modifier = Modifier.testTag("rel_crm_emergency_chip")
              )
              listOf(
                RelationshipCategory.FRIEND,
                RelationshipCategory.COMMUNITY,
                RelationshipCategory.PROFESSIONAL
              ).forEach { cat ->
                FilterChip(
                  selected = categoryFilter == cat,
                  onClick = { onSelectCategoryFilter(if (categoryFilter == cat) null else cat) },
                  label = { Text(cat.shortLabel) }
                )
              }
            }
            if (externalContactTags.isNotEmpty()) {
              Spacer(modifier = Modifier.height(6.dp))
              LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(externalContactTags, key = { "tag_$it" }) { tag ->
                  FilterChip(
                    selected = tagFilter.equals(tag, ignoreCase = true),
                    onClick = { onSelectTagFilter(tag) },
                    label = { Text("#$tag") }
                  )
                }
              }
            }
          }
        }

        if (filteredExternalContacts.isEmpty()) {
          item(key = "rel_crm_empty") {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
              Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                  text = "No matching contacts found.",
                  style = MaterialTheme.typography.titleSmall,
                  fontWeight = FontWeight.SemiBold
                )
                Text(
                  text = "Add trusted doctors, teachers, babysitters, neighbors, or close friends to your household CRM.",
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Button(
                  onClick = { onOpenDialog(RelationshipDialogRequest.EditExternalContact(null)) },
                  modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                  Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                  Spacer(modifier = Modifier.width(6.dp))
                  Text("Add External Contact")
                }
              }
            }
          }
        } else {
          items(filteredExternalContacts, key = { it.id }) { contact ->
            val allocation = allocationsByKey["true|${contact.id}"]
            ExternalContactCrmCard(
              contact = contact,
              allocation = allocation,
              currencySymbol = currencySymbol,
              onOpenCareChannel = { ch ->
                onOpenDialog(
                  RelationshipDialogRequest.OpenCareComposer(
                    targetId = contact.id,
                    displayName = contact.fullName,
                    isExternalContact = true,
                    initialChannel = ch,
                    phone = contact.phone,
                    whatsappNumber = contact.whatsappNumber,
                    email = contact.email,
                    instagramHandle = contact.instagramHandle,
                    giftIdeas = contact.giftIdeas
                  )
                )
              },
              onOpenGiftSheet = {
                onOpenDialog(
                  RelationshipDialogRequest.OpenGiftSheet(
                    targetId = contact.id,
                    displayName = contact.fullName,
                    isExternalContact = true
                  )
                )
              },
              onLogCheckIn = {
                onOpenDialog(RelationshipDialogRequest.LogInteraction(preselectedContactId = contact.id))
              },
              onEdit = { onOpenDialog(RelationshipDialogRequest.EditExternalContact(contact)) },
              onDelete = { pendingDeleteContact = contact }
            )
          }
        }
      }

      // =========================================================================
      // TAB 4: COMMUNICATION, ETHICAL LEADERSHIP & SOCIAL PSYCHOLOGY MASTERY
      // =========================================================================
      if (selectedTab == RelationshipsTab.SOCIAL_MASTERY && socialMasteryContent != null) {
        item(key = "rel_social_mastery_host") {
          socialMasteryContent()
        }
      }
    }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun RelationshipBondCard(
  person: RelationshipPerson,
  allocation: PersonGiftAllocation?,
  currencySymbol: String,
  canViewPrivateNotes: Boolean,
  onQuickCheckIn: () -> Unit,
  onOpenCareChannel: (CareChannel) -> Unit,
  onOpenGiftSheet: () -> Unit,
  onEdit: () -> Unit,
  onDelete: () -> Unit
) {
  var showPrivateNotes by remember(person.id) { mutableStateOf(false) }

  GlassCard(
    modifier = Modifier
      .fillMaxWidth()
      .testTag("rel_person_card_${person.id}")
  ) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
      MemberAvatarDot(
        name = person.displayName,
        colorHex = person.avatarColorHex,
        size = 44.dp
      )
      Column(modifier = Modifier.weight(1f)) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
          Text(
            text = person.displayName,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f, fill = false)
          )
          SemanticStatusPill(
            text = person.category.shortLabel,
            tone = if (person.category == RelationshipCategory.IMMEDIATE_FAMILY) StatusPillTone.INFO else StatusPillTone.VIOLET
          )
        }
        Text(
          text = buildString {
            if (person.roleOrTitle.isNotBlank()) append(person.roleOrTitle).append(" • ")
            append("Last check-in: ")
            append(RelationshipEngine.formatDaysAgoLabel(person.lastContactedAt))
          },
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant
        )
      }
      Row(verticalAlignment = Alignment.CenterVertically) {
        repeat(person.healthScore.coerceIn(1, 5)) {
          Icon(
            imageVector = Icons.Filled.Star,
            contentDescription = null,
            tint = Color(0xFFF59E0B),
            modifier = Modifier.size(14.dp)
          )
        }
      }
    }

    Spacer(modifier = Modifier.height(10.dp))

    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
      if (person.loveLanguage != LoveLanguage.UNSPECIFIED) {
        SemanticStatusPill(
          text = person.loveLanguage.displayName,
          tone = StatusPillTone.SUCCESS,
          leadingIcon = Icons.Filled.Favorite
        )
      }
      if (person.birthDateString.isNotBlank()) {
        SemanticStatusPill(
          text = "Birthday ${person.birthDateString}",
          tone = StatusPillTone.VIOLET,
          leadingIcon = Icons.Filled.Cake
        )
      }
      if (person.anniversaryDateString.isNotBlank()) {
        SemanticStatusPill(
          text = "Anniversary ${person.anniversaryDateString}",
          tone = StatusPillTone.WARNING,
          leadingIcon = Icons.Filled.Celebration
        )
      }
      if (person.giftEligible && allocation != null) {
        SemanticStatusPill(
          text = "${CareOutreachHelper.formatPercentLabel(allocation.sharePercent)} • ${CareOutreachHelper.formatGiftAmount(allocation.perGiftAmountCents, currencySymbol)}/gift (${allocation.yearlyGiftsCount}/yr)",
          tone = StatusPillTone.INFO,
          leadingIcon = Icons.Filled.CardGiftcard
        )
      }
      person.tags.take(4).forEach { tag ->
        SemanticStatusPill(text = "#$tag", tone = StatusPillTone.NEUTRAL)
      }
    }

    if (person.preferencesNotes.isNotBlank() || person.sharedNotes.isNotBlank()) {
      Spacer(modifier = Modifier.height(8.dp))
      if (person.preferencesNotes.isNotBlank()) {
        Text(
          text = "Preferences: ${person.preferencesNotes}",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurface
        )
      }
      if (person.sharedNotes.isNotBlank()) {
        Spacer(modifier = Modifier.height(2.dp))
        Text(
          text = "Shared note: ${person.sharedNotes}",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant
        )
      }
    }

    if (canViewPrivateNotes && person.privateNotes.isNotBlank()) {
      Spacer(modifier = Modifier.height(6.dp))
      Row(
        modifier = Modifier
          .clip(RoundedCornerShape(8.dp))
          .clickable { showPrivateNotes = !showPrivateNotes }
          .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
      ) {
        Icon(
          imageVector = Icons.Filled.Lock,
          contentDescription = "Private note",
          tint = MaterialTheme.colorScheme.primary,
          modifier = Modifier.size(14.dp)
        )
        Text(
          text = if (showPrivateNotes) "Private: ${person.privateNotes}" else "Tap to reveal private note",
          style = MaterialTheme.typography.labelMedium,
          color = MaterialTheme.colorScheme.primary
        )
      }
    }

    Spacer(modifier = Modifier.height(8.dp))
    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
      val channels = listOf(CareChannel.WHATSAPP, CareChannel.EMAIL, CareChannel.INSTAGRAM, CareChannel.CALL)
      items(channels, key = { "${person.id}_${it.name}" }) { ch ->
        AssistChip(
          onClick = { onOpenCareChannel(ch) },
          label = { Text(ch.shortLabel) },
          leadingIcon = {
            Icon(
              imageVector = when (ch) {
                CareChannel.EMAIL -> Icons.Filled.Email
                CareChannel.CALL -> Icons.Filled.Call
                CareChannel.INSTAGRAM -> Icons.Filled.Share
                else -> Icons.Filled.Forum
              },
              contentDescription = null,
              modifier = Modifier.size(16.dp)
            )
          }
        )
      }
      if (person.giftEligible) {
        item(key = "${person.id}_gift") {
          AssistChip(
            onClick = onOpenGiftSheet,
            label = {
              val amt = allocation?.perGiftAmountCents ?: 0
              Text(if (amt > 0) "Gift ${CareOutreachHelper.formatGiftAmount(amt, currencySymbol)}" else "Gift")
            },
            leadingIcon = {
              Icon(Icons.Filled.CardGiftcard, contentDescription = null, modifier = Modifier.size(16.dp))
            }
          )
        }
      }
    }

    Spacer(modifier = Modifier.height(8.dp))
    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
    Spacer(modifier = Modifier.height(6.dp))

    Row(
      modifier = Modifier.fillMaxWidth(),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween
    ) {
      FilledTonalButton(
        onClick = onQuickCheckIn,
        modifier = Modifier.minimumInteractiveComponentSize()
      ) {
        Icon(Icons.Filled.Forum, contentDescription = null, modifier = Modifier.size(16.dp))
        Spacer(modifier = Modifier.width(6.dp))
        Text("Log Check-In")
      }
      Row {
        IconButton(onClick = onEdit, modifier = Modifier.minimumInteractiveComponentSize()) {
          Icon(Icons.Filled.Edit, contentDescription = "Edit ${person.displayName}")
        }
        IconButton(onClick = onDelete, modifier = Modifier.minimumInteractiveComponentSize()) {
          Icon(Icons.Filled.DeleteOutline, contentDescription = "Delete ${person.displayName}")
        }
      }
    }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun GenerationTierCard(
  group: GenerationGroup,
  allocationsByKey: Map<String, PersonGiftAllocation>,
  currencySymbol: String,
  onCarePerson: (RelationshipPerson) -> Unit,
  onGiftPerson: (RelationshipPerson) -> Unit,
  onEditPerson: (RelationshipPerson) -> Unit,
  onLinkFromPerson: (RelationshipPerson) -> Unit,
  onDeleteLink: (String) -> Unit
) {
  GlassCard(
    modifier = Modifier
      .fillMaxWidth()
      .testTag("rel_tree_generation_${group.generationIndex}")
  ) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
      ) {
        Box(
          modifier = Modifier
            .size(10.dp)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.primary)
        )
        Text(
          text = group.label,
          style = MaterialTheme.typography.titleMedium,
          fontWeight = FontWeight.Bold
        )
      }
      SemanticStatusPill(
        text = "${group.nodes.size} member${if (group.nodes.size == 1) "" else "s"}",
        tone = StatusPillTone.INFO
      )
    }

    Spacer(modifier = Modifier.height(10.dp))

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
      group.nodes.forEach { node ->
        FamilyTreeNodeRow(
          node = node,
          allocation = allocationsByKey["false|${node.person.id}"],
          currencySymbol = currencySymbol,
          onCare = { onCarePerson(node.person) },
          onGift = { onGiftPerson(node.person) },
          onEdit = { onEditPerson(node.person) },
          onLink = { onLinkFromPerson(node.person) },
          onDeleteLink = onDeleteLink
        )
      }
    }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FamilyTreeNodeRow(
  node: FamilyTreeNode,
  allocation: PersonGiftAllocation?,
  currencySymbol: String,
  onCare: () -> Unit,
  onGift: () -> Unit,
  onEdit: () -> Unit,
  onLink: () -> Unit,
  onDeleteLink: (String) -> Unit
) {
  Surface(
    shape = RoundedCornerShape(16.dp),
    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.52f),
    modifier = Modifier
      .fillMaxWidth()
      .border(
        width = 1.dp,
        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f),
        shape = RoundedCornerShape(16.dp)
      )
  ) {
    Column(
      modifier = Modifier.padding(12.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
      ) {
        MemberAvatarDot(
          name = node.person.displayName,
          colorHex = node.person.avatarColorHex,
          size = 38.dp
        )
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = node.person.displayName,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold
          )
          Text(
            text = buildString {
              append(node.person.roleOrTitle.ifBlank { node.person.category.displayName })
              if (allocation != null && allocation.giftEligible && allocation.perGiftAmountCents > 0) {
                append(" • Gift ")
                append(CareOutreachHelper.formatGiftAmount(allocation.perGiftAmountCents, currencySymbol))
              }
            },
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
          )
        }
        IconButton(onClick = onCare, modifier = Modifier.minimumInteractiveComponentSize()) {
          Icon(Icons.Filled.Forum, contentDescription = "Send care message to ${node.person.displayName}")
        }
        if (node.person.giftEligible) {
          IconButton(onClick = onGift, modifier = Modifier.minimumInteractiveComponentSize()) {
            Icon(Icons.Filled.CardGiftcard, contentDescription = "Gift plan for ${node.person.displayName}")
          }
        }
        IconButton(onClick = onLink, modifier = Modifier.minimumInteractiveComponentSize()) {
          Icon(Icons.Filled.Link, contentDescription = "Link ${node.person.displayName}")
        }
        IconButton(onClick = onEdit, modifier = Modifier.minimumInteractiveComponentSize()) {
          Icon(Icons.Filled.Edit, contentDescription = "Edit ${node.person.displayName}")
        }
      }

      if (node.connections.isNotEmpty()) {
        FlowRow(
          horizontalArrangement = Arrangement.spacedBy(6.dp),
          verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
          node.connections.forEach { conn ->
            Surface(
              shape = RoundedCornerShape(999.dp),
              color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f),
              contentColor = MaterialTheme.colorScheme.onPrimaryContainer
            ) {
              Row(
                modifier = Modifier.padding(start = 12.dp, end = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp)
              ) {
                Text(
                  text = conn.displayRelation,
                  style = MaterialTheme.typography.labelSmall,
                  fontWeight = FontWeight.SemiBold
                )
                IconButton(
                  onClick = { onDeleteLink(conn.link.id) },
                  modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                  Icon(
                    imageVector = Icons.Filled.Close,
                    contentDescription = "Remove link ${conn.displayRelation}",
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ExternalContactCrmCard(
  contact: ExternalContact,
  allocation: PersonGiftAllocation?,
  currencySymbol: String,
  onOpenCareChannel: (CareChannel) -> Unit,
  onOpenGiftSheet: () -> Unit,
  onLogCheckIn: () -> Unit,
  onEdit: () -> Unit,
  onDelete: () -> Unit
) {
  GlassCard(
    modifier = Modifier
      .fillMaxWidth()
      .testTag("rel_contact_card_${contact.id}")
  ) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
      MemberAvatarDot(
        name = contact.fullName,
        colorHex = if (contact.isEmergencyContact) "#EF4444" else "#0EA5E9",
        size = 42.dp
      )
      Column(modifier = Modifier.weight(1f)) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
          Text(
            text = contact.fullName,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f, fill = false)
          )
          if (contact.isEmergencyContact) {
            SemanticStatusPill(
              text = "Emergency",
              tone = StatusPillTone.DANGER,
              leadingIcon = Icons.Filled.Shield
            )
          }
        }
        Text(
          text = listOf(contact.roleOrSpecialty, contact.organization)
            .filter { it.isNotBlank() }
            .joinToString(" • ")
            .ifBlank { contact.category.displayName },
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant
        )
      }
      SemanticStatusPill(text = contact.category.shortLabel, tone = StatusPillTone.INFO)
    }

    Spacer(modifier = Modifier.height(8.dp))

    if (contact.phone.isNotBlank() || contact.email.isNotBlank() || contact.instagramHandle.isNotBlank() || contact.address.isNotBlank()) {
      Text(
        text = listOf(
          contact.phone,
          contact.email,
          if (contact.instagramHandle.isNotBlank()) "@${contact.instagramHandle.removePrefix("@")}" else "",
          contact.address
        ).filter { it.isNotBlank() }.joinToString(" • "),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurface
      )
      Spacer(modifier = Modifier.height(6.dp))
    }

    Text(
      text = "Last contacted: ${RelationshipEngine.formatDaysAgoLabel(contact.lastContactedAt)}" +
        if (contact.nextFollowUpDateString.isNotBlank()) " • Follow-up: ${contact.nextFollowUpDateString}" else "",
      style = MaterialTheme.typography.labelSmall,
      color = MaterialTheme.colorScheme.onSurfaceVariant
    )

    if (contact.notes.isNotBlank()) {
      Spacer(modifier = Modifier.height(6.dp))
      Text(
        text = contact.notes,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant
      )
    }

    if (contact.tags.isNotEmpty() || (contact.giftEligible && allocation != null)) {
      Spacer(modifier = Modifier.height(8.dp))
      FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        if (contact.giftEligible && allocation != null) {
          SemanticStatusPill(
            text = "${CareOutreachHelper.formatPercentLabel(allocation.sharePercent)} • ${CareOutreachHelper.formatGiftAmount(allocation.perGiftAmountCents, currencySymbol)}/gift",
            tone = StatusPillTone.INFO,
            leadingIcon = Icons.Filled.CardGiftcard
          )
        }
        contact.tags.forEach { tag ->
          SemanticStatusPill(text = "#$tag", tone = StatusPillTone.NEUTRAL)
        }
      }
    }

    Spacer(modifier = Modifier.height(8.dp))
    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
      val channels = listOf(CareChannel.WHATSAPP, CareChannel.EMAIL, CareChannel.INSTAGRAM, CareChannel.CALL)
      items(channels, key = { "${contact.id}_${it.name}" }) { ch ->
        AssistChip(
          onClick = { onOpenCareChannel(ch) },
          label = { Text(ch.shortLabel) },
          leadingIcon = {
            Icon(
              imageVector = when (ch) {
                CareChannel.EMAIL -> Icons.Filled.Email
                CareChannel.CALL -> Icons.Filled.Call
                CareChannel.INSTAGRAM -> Icons.Filled.Share
                else -> Icons.Filled.Forum
              },
              contentDescription = null,
              modifier = Modifier.size(16.dp)
            )
          }
        )
      }
      if (contact.giftEligible) {
        item(key = "${contact.id}_gift") {
          AssistChip(
            onClick = onOpenGiftSheet,
            label = {
              val amt = allocation?.perGiftAmountCents ?: 0
              Text(if (amt > 0) "Gift ${CareOutreachHelper.formatGiftAmount(amt, currencySymbol)}" else "Gift")
            },
            leadingIcon = {
              Icon(Icons.Filled.CardGiftcard, contentDescription = null, modifier = Modifier.size(16.dp))
            }
          )
        }
      }
    }

    Spacer(modifier = Modifier.height(8.dp))
    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
    Spacer(modifier = Modifier.height(6.dp))

    Row(
      modifier = Modifier.fillMaxWidth(),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween
    ) {
      OutlinedButton(
        onClick = onLogCheckIn,
        modifier = Modifier.minimumInteractiveComponentSize()
      ) {
        Text("Log Check-In")
      }
      Row {
        IconButton(onClick = onEdit, modifier = Modifier.minimumInteractiveComponentSize()) {
          Icon(Icons.Filled.Edit, contentDescription = "Edit ${contact.fullName}")
        }
        IconButton(onClick = onDelete, modifier = Modifier.minimumInteractiveComponentSize()) {
          Icon(Icons.Filled.DeleteOutline, contentDescription = "Delete ${contact.fullName}")
        }
      }
    }
  }
}

@Composable
fun RelationshipsScreenHost(
  viewModel: com.example.familyos.ui.MainViewModel,
  onOpenDialog: (RelationshipDialogRequest) -> Unit,
  onBack: () -> Unit,
  modifier: Modifier = Modifier
) {
  val selectedTab by viewModel.relationshipsSelectedTab.collectAsStateWithLifecycle()
  val people by viewModel.relationshipPeople.collectAsStateWithLifecycle()
  val interactions by viewModel.relationshipInteractions.collectAsStateWithLifecycle()
  val milestones by viewModel.relationshipMilestones.collectAsStateWithLifecycle()
  val externalContacts by viewModel.externalContacts.collectAsStateWithLifecycle()
  val upcomingDates by viewModel.upcomingRelationshipDates.collectAsStateWithLifecycle()
  val overdueCheckIns by viewModel.overdueRelationshipCheckIns.collectAsStateWithLifecycle()
  val familyTreeGenerations by viewModel.familyTreeGenerations.collectAsStateWithLifecycle()
  val healthSummary by viewModel.relationshipHealthSummary.collectAsStateWithLifecycle()
  val allTags by viewModel.relationshipAllTags.collectAsStateWithLifecycle()
  val searchQuery by viewModel.relationshipsSearchQuery.collectAsStateWithLifecycle()
  val categoryFilter by viewModel.relationshipsCategoryFilter.collectAsStateWithLifecycle()
  val tagFilter by viewModel.relationshipsTagFilter.collectAsStateWithLifecycle()
  val emergencyOnly by viewModel.relationshipsEmergencyOnly.collectAsStateWithLifecycle()
  val giftBudgetPlan by viewModel.giftBudgetPlan.collectAsStateWithLifecycle()
  val foodBudget by viewModel.foodBudget.collectAsStateWithLifecycle()

  val authState by viewModel.authSessionState.collectAsStateWithLifecycle()
  val currentUid = (authState as? com.example.familyos.model.AuthSessionState.SignedIn)?.uid
  val compassDismissedTips by viewModel.compassDismissedTipKeys.collectAsStateWithLifecycle()

  RelationshipsScreen(
    selectedTab = selectedTab,
    people = people,
    interactions = interactions,
    milestones = milestones,
    externalContacts = externalContacts,
    upcomingDates = upcomingDates,
    overdueCheckIns = overdueCheckIns,
    familyTreeGenerations = familyTreeGenerations,
    healthSummary = healthSummary,
    allTags = allTags,
    searchQuery = searchQuery,
    categoryFilter = categoryFilter,
    tagFilter = tagFilter,
    emergencyOnly = emergencyOnly,
    onSelectTab = { viewModel.selectRelationshipsTab(it) },
    onUpdateSearchQuery = { viewModel.updateRelationshipsSearchQuery(it) },
    onSelectCategoryFilter = { viewModel.selectRelationshipsCategoryFilter(it) },
    onSelectTagFilter = { viewModel.selectRelationshipsTagFilter(it) },
    onToggleEmergencyOnly = { viewModel.toggleRelationshipsEmergencyOnly() },
    onClearFilters = { viewModel.clearRelationshipsFilters() },
    onOpenDialog = onOpenDialog,
    onQuickLogCheckIn = { targetId, displayName, isExternal ->
      viewModel.quickLogRelationshipCheckIn(targetId, displayName, isExternal)
    },
    onDeletePerson = { id, name -> viewModel.deleteRelationshipPerson(id, name) },
    onDeleteLink = { id -> viewModel.deleteRelationshipLink(id) },
    onDeleteInteraction = { id -> viewModel.deleteRelationshipInteraction(id) },
    onDeleteMilestone = { id -> viewModel.deleteRelationshipMilestone(id) },
    onDeleteExternalContact = { id, name -> viewModel.deleteExternalContact(id, name) },
    onBack = onBack,
    currentUserUid = currentUid,
    giftBudgetPlan = giftBudgetPlan,
    currencySymbol = foodBudget.currencySymbol,
    onAutoBalanceGiftShares = { viewModel.autoBalanceGiftPercentages() },
    onQuickPrint = {
      viewModel.openQuickPrint(
        title = "Relationships & Care Binder",
        sheets = listOf(
          com.example.familyos.model.PrintableSheetType.RELATIONSHIPS_DATES_CALENDAR,
          com.example.familyos.model.PrintableSheetType.GIFT_BUDGET_ALLOCATION,
          com.example.familyos.model.PrintableSheetType.EMERGENCY_EXTERNAL_CONTACTS
        ),
        recommendedDateWindowDays = 365
      )
    },
    socialMasteryContent = {
      com.example.familyos.relationships.ui.CommunicationMasteryTabHost(
        viewModel = viewModel,
        people = people,
        externalContacts = externalContacts
      )
    },
    quickStartTipContent = {
      com.example.familyos.guide.ui.SpaceQuickStartTipCard(
        tipKey = "tip_relationships",
        dismissedTipKeys = compassDismissedTips,
        onDismissTip = { viewModel.dismissCompassSpaceTip(it) },
        onOpenGuideHub = { viewModel.openFamilyGuideHub() }
      )
    },
    modifier = modifier
  )
}

