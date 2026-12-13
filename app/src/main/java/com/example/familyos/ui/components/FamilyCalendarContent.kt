package com.example.familyos.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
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
import androidx.compose.material3.TimePicker
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.familyos.domain.CareOutreachHelper
import com.example.familyos.domain.GoogleCalendarConnector
import com.example.familyos.domain.RelationshipEngine
import com.example.familyos.domain.UpcomingRelationshipDate
import com.example.familyos.model.CalendarEventCategory
import com.example.familyos.model.CareChannel
import com.example.familyos.model.FamilyCalendarEvent
import com.example.familyos.model.FamilyMember
import com.example.familyos.model.HouseholdActivityEvent
import com.example.familyos.model.HouseholdChore
import com.example.familyos.model.MaintenanceTask
import com.example.familyos.model.PlannedMeal
import com.example.familyos.model.Recipe
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.time.temporal.TemporalAdjusters
import java.util.Locale

private data class CalendarTimeBlockItem(
  val id: String,
  val title: String,
  val dateString: String,
  val hour: Int,
  val timeLabel: String,
  val endTimeLabel: String = "",
  val allDay: Boolean = false,
  val memberNames: List<String>,
  val memberIds: List<String> = emptyList(),
  val locationOrNote: String = "",
  val color: Color,
  val categoryLabel: String,
  val deletableEventId: String? = null,
  val sourceEvent: FamilyCalendarEvent? = null,
  val sourceMeal: PlannedMeal? = null,
  val sourceRelationshipDate: UpcomingRelationshipDate? = null
)

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun FamilyCalendarGlassContent(
  calendarEvents: List<FamilyCalendarEvent>,
  plannedMeals: List<PlannedMeal>,
  recipes: List<Recipe>,
  chores: List<HouseholdChore>,
  maintenanceTasks: List<MaintenanceTask>,
  familyMembers: List<FamilyMember>,
  recentActivities: List<HouseholdActivityEvent>,
  onSaveCalendarEvent: (FamilyCalendarEvent) -> Unit,
  onDeleteCalendarEvent: (String) -> Unit,
  onSyncAllToGoogleCalendar: (() -> Unit)? = null,
  onShowBanner: (String) -> Unit = {},
  isAdmin: Boolean = false,
  isClearingActivityLog: Boolean = false,
  onClearActivityLog: () -> Unit = {},
  upcomingRelationshipDates: List<UpcomingRelationshipDate> = emptyList(),
  currencySymbol: String = "$",
  onOpenCareComposer: (UpcomingRelationshipDate, CareChannel) -> Unit = { _, _ -> },
  onOpenGiftSheet: (UpcomingRelationshipDate) -> Unit = {},
  modifier: Modifier = Modifier
) {
  val context = LocalContext.current
  var viewScope by remember { mutableIntStateOf(1) } // 0=Month, 1=Week, 2=Day
  var selectedDate by remember { mutableStateOf(LocalDate.now()) }
  var selectedMemberFilter by remember { mutableStateOf<String?>(null) }
  var showAddOrEditDialog by remember { mutableStateOf(false) }
  var editingEvent by remember { mutableStateOf<FamilyCalendarEvent?>(null) }
  var inspectingBlock by remember { mutableStateOf<CalendarTimeBlockItem?>(null) }

  val isoFmt = remember { DateTimeFormatter.ISO_LOCAL_DATE }
  val rangeFmt = remember { DateTimeFormatter.ofPattern("MMM d", Locale.US) }
  val monthTitleFmt = remember { DateTimeFormatter.ofPattern("MMMM yyyy", Locale.US) }
  val dayTitleFmt = remember { DateTimeFormatter.ofPattern("EEE, MMM d, yyyy", Locale.US) }
  val dayShortFmt = remember { DateTimeFormatter.ofPattern("EEE", Locale.US) }
  val todayDate = remember { LocalDate.now() }
  val todayIso = remember(todayDate) { todayDate.format(isoFmt) }
  val selectedDateIso = remember(selectedDate) { selectedDate.format(isoFmt) }

  val weekStart = remember(selectedDate) {
    selectedDate.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
  }
  val weekDays = remember(weekStart) { (0..6).map { weekStart.plusDays(it.toLong()) } }
  val currentYearMonth = remember(selectedDate) { YearMonth.from(selectedDate) }
  val monthStartIso = remember(currentYearMonth) { currentYearMonth.atDay(1).format(isoFmt) }
  val monthEndIso = remember(currentYearMonth) { currentYearMonth.atEndOfMonth().format(isoFmt) }
  val weekStartIso = remember(weekDays) { weekDays.first().format(isoFmt) }
  val weekEndIso = remember(weekDays) { weekDays.last().format(isoFmt) }

  val recipesMap = remember(recipes) { recipes.associateBy { it.id } }
  val membersById = remember(familyMembers) { familyMembers.associateBy { it.id } }
  val selectedMemberObj = remember(familyMembers, selectedMemberFilter) {
    selectedMemberFilter?.let { filterName ->
      familyMembers.firstOrNull { it.name.equals(filterName, ignoreCase = true) }
    }
  }

  // Merge all real household sources into unified time blocks
  val allBlocks = remember(
    calendarEvents,
    plannedMeals,
    recipesMap,
    chores,
    maintenanceTasks,
    upcomingRelationshipDates,
    currencySymbol,
    membersById,
    selectedMemberFilter,
    selectedMemberObj
  ) {
    val list = mutableListOf<CalendarTimeBlockItem>()
    calendarEvents.forEach { ev ->
      val col = resolveCalendarColorKey(ev.colorKey)
      val resolvedNames = (ev.memberNames + ev.memberIds.mapNotNull { membersById[it]?.name })
        .map { it.trim() }
        .filter { it.isNotBlank() }
        .distinct()
      list.add(
        CalendarTimeBlockItem(
          id = "ev_${ev.id}",
          title = ev.title,
          dateString = ev.dateString,
          hour = if (ev.allDay) 0 else parseHour(ev.startTime, 9),
          timeLabel = if (ev.allDay) "All-Day" else ev.startTime,
          endTimeLabel = if (ev.allDay) "" else ev.endTime,
          allDay = ev.allDay,
          memberNames = resolvedNames,
          memberIds = ev.memberIds,
          locationOrNote = ev.locationOrNote,
          color = col,
          categoryLabel = ev.eventCategory.displayName,
          deletableEventId = ev.id,
          sourceEvent = ev
        )
      )
    }
    plannedMeals.forEach { meal ->
      val title = recipesMap[meal.recipeId]?.title ?: meal.customTitle.ifBlank { meal.mealType.displayName }
      val cookName = meal.assignedMemberId?.let { membersById[it]?.name }
        ?: meal.cookedByMemberName.takeIf { it.isNotBlank() }
      list.add(
        CalendarTimeBlockItem(
          id = "meal_${meal.id}",
          title = "${meal.mealType.displayName}: $title",
          dateString = meal.dateString,
          hour = parseHour(meal.servingTime, 18),
          timeLabel = meal.servingTime,
          allDay = false,
          memberNames = listOfNotNull(cookName),
          memberIds = listOfNotNull(meal.assignedMemberId),
          locationOrNote = meal.notes.ifBlank { "${meal.servings} servings" },
          color = Color(0xFF10B981),
          categoryLabel = "Meal",
          sourceMeal = meal
        )
      )
    }
    chores.filter { !it.isDeleted }.forEach { chore ->
      val resolvedNames = (chore.effectiveAssignedMemberNames +
        chore.effectiveAssignedMemberIds.mapNotNull { membersById[it]?.name })
        .map { it.trim() }
        .filter { it.isNotBlank() }
        .distinct()
      list.add(
        CalendarTimeBlockItem(
          id = "chore_${chore.id}",
          title = chore.title,
          dateString = chore.dueDateString,
          hour = parseHour(chore.dueTime, 15),
          timeLabel = chore.dueTime,
          allDay = false,
          memberNames = resolvedNames,
          memberIds = chore.effectiveAssignedMemberIds,
          locationOrNote = chore.zone.displayName,
          color = Color(0xFF8B5CF6),
          categoryLabel = "Task"
        )
      )
    }
    maintenanceTasks.forEach { task ->
      val resolvedName = task.assignedMemberName.takeIf { it.isNotBlank() }
        ?: membersById[task.assignedMemberId]?.name
      list.add(
        CalendarTimeBlockItem(
          id = "maint_${task.id}",
          title = task.title,
          dateString = task.dueDateString,
          hour = 11,
          timeLabel = "11:00",
          allDay = true,
          memberNames = listOfNotNull(resolvedName),
          memberIds = listOfNotNull(task.assignedMemberId.takeIf { it.isNotBlank() }),
          locationOrNote = task.notes.ifBlank { task.systemCategory.displayName },
          color = Color(0xFFF59E0B),
          categoryLabel = "Maintenance"
        )
      )
    }
    upcomingRelationshipDates.filter { it.nextOccurrenceDateString.isNotBlank() }.forEach { rel ->
      val years = RelationshipEngine.formatMilestoneYearsLabel(rel.milestoneType, rel.yearsCount)
      val titleSuffix = if (years.isNotBlank()) " ($years)" else ""
      val giftNote = if (rel.includeGift && rel.perGiftAmountCents > 0) {
        " • Gift ${CareOutreachHelper.formatGiftAmount(rel.perGiftAmountCents, currencySymbol)}"
      } else {
        ""
      }
      list.add(
        CalendarTimeBlockItem(
          id = "rel_${rel.id}",
          title = "${rel.title}$titleSuffix",
          dateString = rel.nextOccurrenceDateString,
          hour = 9,
          timeLabel = "09:00",
          allDay = true,
          memberNames = listOfNotNull(rel.personName.takeIf { it.isNotBlank() }),
          locationOrNote = "Care via ${rel.preferredCareChannel.shortLabel}$giftNote",
          color = Color(0xFFEC4899),
          categoryLabel = "Care & Gift",
          sourceRelationshipDate = rel
        )
      )
    }

    val filterName = selectedMemberFilter
    if (filterName == null) {
      list
    } else {
      val filterId = selectedMemberObj?.id
      list.filter { item ->
        item.memberNames.any { it.equals(filterName, ignoreCase = true) } ||
          (filterId != null && item.memberIds.contains(filterId))
      }
    }
  }

  // Blocks scoped to the active view range (Month, Week, or Day)
  val scopedBlocks = remember(allBlocks, viewScope, monthStartIso, monthEndIso, weekStartIso, weekEndIso, selectedDateIso) {
    when (viewScope) {
      0 -> allBlocks.filter { it.dateString in monthStartIso..monthEndIso }
      1 -> allBlocks.filter { it.dateString in weekStartIso..weekEndIso }
      else -> allBlocks.filter { it.dateString == selectedDateIso }
    }
  }

  val nextAppointment = remember(calendarEvents, todayIso) {
    calendarEvents.filter { it.dateString >= todayIso }.sortedBy { "${it.dateString}_${it.startTime}" }.firstOrNull()
  }
  val selectedDayBlocks = remember(allBlocks, selectedDateIso) {
    allBlocks.filter { it.dateString == selectedDateIso }
      .sortedWith(compareBy<CalendarTimeBlockItem> { !it.allDay }.thenBy { it.hour }.thenBy { it.timeLabel })
  }
  val weeklyBars = remember(weekDays, allBlocks) {
    weekDays.map { d ->
      val iso = d.format(isoFmt)
      val dayItems = allBlocks.filter { it.dateString == iso }
      val eventsCount = dayItems.count { it.categoryLabel == "Family Event" || it.categoryLabel == "Appointment" }
      val tasksCount = dayItems.count { it.categoryLabel != "Family Event" && it.categoryLabel != "Appointment" }
      WeeklyActivityBarItem(
        dayLabel = d.format(dayShortFmt),
        primaryCount = eventsCount,
        secondaryCount = tasksCount
      )
    }
  }

  val familyEventsCount = remember(scopedBlocks) {
    scopedBlocks.count { it.categoryLabel == CalendarEventCategory.FAMILY.displayName }
  }
  val appointmentsCount = remember(scopedBlocks) {
    scopedBlocks.count { it.categoryLabel == CalendarEventCategory.APPOINTMENT.displayName }
  }
  val tasksCount = remember(scopedBlocks) {
    scopedBlocks.count {
      it.categoryLabel != CalendarEventCategory.FAMILY.displayName &&
        it.categoryLabel != CalendarEventCategory.APPOINTMENT.displayName
    }
  }

  val rangeHeaderText = remember(viewScope, currentYearMonth, weekStart, selectedDate) {
    when (viewScope) {
      0 -> currentYearMonth.format(monthTitleFmt)
      1 -> "${weekStart.format(rangeFmt)} – ${weekStart.plusDays(6).format(rangeFmt)}"
      else -> selectedDate.format(dayTitleFmt)
    }
  }

  fun stepRange(delta: Long) {
    selectedDate = when (viewScope) {
      0 -> selectedDate.plusMonths(delta)
      1 -> selectedDate.plusWeeks(delta)
      else -> selectedDate.plusDays(delta)
    }
  }

  LazyColumn(
    modifier = modifier
      .fillMaxSize()
      .testTag("family_calendar_glass_view"),
    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
    verticalArrangement = Arrangement.spacedBy(14.dp)
  ) {
    // Header + Sync + Add Event
    item {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Text("Family Calendar", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
          Text(
            text = "Manage family events, appointments, meals & chores",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
          )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
          FilledTonalButton(
            onClick = {
              if (onSyncAllToGoogleCalendar != null) {
                onSyncAllToGoogleCalendar()
              } else {
                val res = GoogleCalendarConnector.syncHouseholdScheduleToAndroidCalendar(
                  context = context,
                  calendarEvents = calendarEvents,
                  meals = plannedMeals,
                  recipesMap = recipesMap,
                  familyMembers = familyMembers
                )
                onShowBanner(res.message)
              }
            },
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
            modifier = Modifier
              .heightIn(min = 48.dp)
              .testTag("calendar_sync_google_btn")
          ) {
            Icon(Icons.Filled.CalendarMonth, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(4.dp))
            Text("Sync", maxLines = 1)
          }
          Button(
            onClick = {
              editingEvent = null
              showAddOrEditDialog = true
            },
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
            modifier = Modifier
              .heightIn(min = 48.dp)
              .testTag("calendar_add_event_btn")
          ) {
            Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(4.dp))
            Text("Add Event", maxLines = 1)
          }
        }
      }
    }

    // Reminder Banner
    item {
      val bannerText = if (nextAppointment != null) {
        val timeText = if (nextAppointment.allDay) "All-Day (${nextAppointment.dateString})" else "${nextAppointment.dateString} at ${nextAppointment.startTime}"
        "Dashboard Reminder: ${nextAppointment.title} • $timeText"
      } else {
        "No urgent appointments today — tap + Add Event to schedule a family activity."
      }
      DashboardReminderBanner(text = bannerText)
    }

    // Scope Switcher + Date Range Controls
    item {
      FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalArrangement = Arrangement.spacedBy(8.dp)
      ) {
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
          listOf("Month", "Week", "Day").forEachIndexed { idx, label ->
            FilterChip(
              selected = viewScope == idx,
              onClick = { viewScope = idx },
              label = { Text(label) },
              modifier = Modifier
                .heightIn(min = 48.dp)
                .testTag("calendar_scope_${label.lowercase(Locale.US)}")
            )
          }
          if (selectedDate != todayDate) {
            TextButton(
              onClick = { selectedDate = todayDate },
              modifier = Modifier
                .heightIn(min = 48.dp)
                .testTag("calendar_jump_today_btn")
            ) {
              Text("Today", fontWeight = FontWeight.Bold)
            }
          }
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
          IconButton(
            onClick = { stepRange(-1) },
            modifier = Modifier
              .minimumInteractiveComponentSize()
              .testTag("calendar_prev_range_btn")
          ) {
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = "Previous period")
          }
          Text(
            text = rangeHeaderText,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.testTag("calendar_range_header_label")
          )
          IconButton(
            onClick = { stepRange(1) },
            modifier = Modifier
              .minimumInteractiveComponentSize()
              .testTag("calendar_next_range_btn")
          ) {
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "Next period")
          }
        }
      }
    }

    // Member Filter Legend
    item {
      LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        item {
          FilterChip(
            selected = selectedMemberFilter == null,
            onClick = { selectedMemberFilter = null },
            label = { Text("All Family") },
            modifier = Modifier
              .heightIn(min = 48.dp)
              .testTag("calendar_member_filter_all")
          )
        }
        items(familyMembers, key = { it.id }) { m ->
          FilterChip(
            selected = selectedMemberFilter == m.name,
            onClick = { selectedMemberFilter = if (selectedMemberFilter == m.name) null else m.name },
            label = { Text(m.name) },
            modifier = Modifier
              .heightIn(min = 48.dp)
              .testTag("calendar_member_filter_${m.id}")
          )
        }
      }
    }

    // Interactive Month Grid OR Week/Day Time-Block Grid
    item {
      if (viewScope == 0) {
        InteractiveMonthCalendarGrid(
          yearMonth = currentYearMonth,
          selectedDate = selectedDate,
          todayDate = todayDate,
          allBlocks = allBlocks,
          isoFmt = isoFmt,
          onSelectDate = { clickedDate ->
            selectedDate = clickedDate
          },
          onOpenDayGrid = { clickedDate ->
            selectedDate = clickedDate
            viewScope = 2
          }
        )
      } else {
        val visibleDays = if (viewScope == 2) listOf(selectedDate) else weekDays
        val hourSlots = listOf(6, 8, 10, 12, 14, 16, 18, 20, 22)

        GlassCard(
          modifier = Modifier
            .fillMaxWidth()
            .testTag(if (viewScope == 2) "calendar_day_grid_card" else "calendar_week_grid_card"),
          contentPadding = PaddingValues(12.dp)
        ) {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
          ) {
            // Time Axis Column
            Column(modifier = Modifier.width(50.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
              Spacer(modifier = Modifier.height(34.dp))
              // All-Day Row Label
              Box(
                modifier = Modifier.height(44.dp),
                contentAlignment = Alignment.CenterEnd
              ) {
                Text(
                  text = "ALL DAY",
                  style = MaterialTheme.typography.labelSmall,
                  fontWeight = FontWeight.Bold,
                  color = MaterialTheme.colorScheme.primary
                )
              }
              hourSlots.forEach { hr ->
                Box(
                  modifier = Modifier.height(66.dp),
                  contentAlignment = Alignment.TopEnd
                ) {
                  Text(
                    text = if (hr < 12) "${hr}AM" else if (hr == 12) "12PM" else "${hr - 12}PM",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                  )
                }
              }
            }

            // Day Columns
            visibleDays.forEach { day ->
              val iso = day.format(isoFmt)
              val isToday = iso == todayIso
              val isSelected = iso == selectedDateIso
              val dayItems = allBlocks.filter { it.dateString == iso }
              val allDayItems = dayItems.filter { it.allDay }
              val timedItems = dayItems.filter { !it.allDay }

              Column(
                modifier = Modifier.width(if (viewScope == 2) 280.dp else 120.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
              ) {
                Surface(
                  shape = RoundedCornerShape(10.dp),
                  color = when {
                    isSelected -> MaterialTheme.colorScheme.primary
                    isToday -> MaterialTheme.colorScheme.primaryContainer
                    else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                  },
                  modifier = Modifier
                    .fillMaxWidth()
                    .height(34.dp)
                    .clickable { selectedDate = day }
                    .testTag("calendar_day_header_$iso")
                ) {
                  Box(contentAlignment = Alignment.Center) {
                    Text(
                      text = "${day.format(dayShortFmt)} ${day.dayOfMonth}",
                      style = MaterialTheme.typography.labelMedium,
                      fontWeight = FontWeight.Bold,
                      color = when {
                        isSelected -> MaterialTheme.colorScheme.onPrimary
                        isToday -> MaterialTheme.colorScheme.onPrimaryContainer
                        else -> MaterialTheme.colorScheme.onSurface
                      }
                    )
                  }
                }

                // All-Day Banner Slot
                Box(
                  modifier = Modifier
                    .fillMaxWidth()
                    .height(44.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.25f))
                    .border(
                      width = 1.dp,
                      color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f),
                      shape = RoundedCornerShape(10.dp)
                    )
                    .clickable {
                      selectedDate = day
                      val firstAllDay = allDayItems.firstOrNull()
                      if (firstAllDay != null) {
                        inspectingBlock = firstAllDay
                      } else {
                        editingEvent = FamilyCalendarEvent(
                          title = "",
                          dateString = iso,
                          allDay = true
                        )
                        showAddOrEditDialog = true
                      }
                    }
                    .padding(3.dp)
                    .testTag("calendar_all_day_slot_$iso")
                ) {
                  if (allDayItems.isNotEmpty()) {
                    val primaryAllDay = allDayItems.first()
                    Row(
                      modifier = Modifier
                        .fillMaxSize()
                        .clip(RoundedCornerShape(7.dp))
                        .background(primaryAllDay.color.copy(alpha = 0.90f))
                        .padding(horizontal = 6.dp, vertical = 2.dp),
                      verticalAlignment = Alignment.CenterVertically,
                      horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                      Text(
                        text = primaryAllDay.title,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                      )
                      if (allDayItems.size > 1) {
                        Text(
                          text = "+${allDayItems.size - 1}",
                          style = MaterialTheme.typography.labelSmall,
                          fontWeight = FontWeight.ExtraBold,
                          color = Color.White,
                          modifier = Modifier.padding(start = 4.dp)
                        )
                      }
                    }
                  }
                }

                // Hourly Time Slots with Multi-Event Stacking
                hourSlots.forEach { slotHour ->
                  val slotEvents = timedItems.filter { ev ->
                    if (slotHour == 6) ev.hour < 8
                    else if (slotHour == 22) ev.hour >= 22
                    else ev.hour in slotHour until (slotHour + 2)
                  }
                  Box(
                    modifier = Modifier
                      .fillMaxWidth()
                      .height(66.dp)
                      .clip(RoundedCornerShape(10.dp))
                      .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.28f))
                      .clickable {
                        selectedDate = day
                        if (slotEvents.size == 1) {
                          inspectingBlock = slotEvents.first()
                        } else if (slotEvents.isEmpty()) {
                          val startHr = slotHour.toString().padStart(2, '0') + ":00"
                          val endHr = (slotHour + 1).coerceAtMost(23).toString().padStart(2, '0') + ":00"
                          editingEvent = FamilyCalendarEvent(
                            title = "",
                            dateString = iso,
                            startTime = startHr,
                            endTime = endHr
                          )
                          showAddOrEditDialog = true
                        }
                      }
                      .padding(3.dp)
                      .testTag("calendar_slot_${iso}_$slotHour")
                  ) {
                    if (slotEvents.size == 1) {
                      val ev = slotEvents.first()
                      Column(
                        modifier = Modifier
                          .fillMaxSize()
                          .clip(RoundedCornerShape(8.dp))
                          .background(ev.color.copy(alpha = 0.90f))
                          .clickable { inspectingBlock = ev }
                          .padding(horizontal = 6.dp, vertical = 4.dp)
                          .testTag("calendar_block_${ev.id}"),
                        verticalArrangement = Arrangement.SpaceBetween
                      ) {
                        Text(
                          text = ev.title,
                          style = MaterialTheme.typography.labelSmall,
                          fontWeight = FontWeight.Bold,
                          color = Color.White,
                          maxLines = 2,
                          overflow = TextOverflow.Ellipsis
                        )
                        Text(
                          text = ev.timeLabel,
                          style = MaterialTheme.typography.labelSmall,
                          color = Color.White.copy(alpha = 0.88f),
                          maxLines = 1
                        )
                      }
                    } else if (slotEvents.size > 1) {
                      Column(
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                      ) {
                        slotEvents.take(2).forEachIndexed { index, ev ->
                          Row(
                            modifier = Modifier
                              .fillMaxWidth()
                              .weight(1f)
                              .clip(RoundedCornerShape(6.dp))
                              .background(ev.color.copy(alpha = 0.92f))
                              .clickable { inspectingBlock = ev }
                              .padding(horizontal = 5.dp, vertical = 2.dp)
                              .testTag("calendar_block_${ev.id}"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                          ) {
                            Text(
                              text = ev.title,
                              style = MaterialTheme.typography.labelSmall,
                              fontWeight = FontWeight.Bold,
                              color = Color.White,
                              maxLines = 1,
                              overflow = TextOverflow.Ellipsis,
                              modifier = Modifier.weight(1f)
                            )
                            if (index == 1 && slotEvents.size > 2) {
                              Text(
                                text = "+${slotEvents.size - 2}",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color.White,
                                modifier = Modifier
                                  .padding(start = 4.dp)
                                  .testTag("calendar_slot_overflow_${iso}_$slotHour")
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

    // Selected Day Agenda Summary Card (dynamically reflects selectedDate!)
    item {
      val isSelectedToday = selectedDateIso == todayIso
      val agendaHeading = if (isSelectedToday) {
        "Today (${selectedDate.format(rangeFmt)})"
      } else {
        "Selected Day • ${selectedDate.format(dayTitleFmt)}"
      }

      GlassCard(
        modifier = Modifier
          .fillMaxWidth()
          .testTag("calendar_selected_day_agenda_card")
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween
        ) {
          Text(agendaHeading, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
          SemanticStatusPill(
            text = "${selectedDayBlocks.size} item(s)",
            tone = if (selectedDayBlocks.isEmpty()) StatusPillTone.NEUTRAL else StatusPillTone.INFO,
            leadingIcon = Icons.Filled.WbSunny
          )
        }
        Spacer(modifier = Modifier.height(8.dp))
        if (selectedDayBlocks.isEmpty()) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
          ) {
            Text(
              text = "No events, meals, or tasks scheduled for this date.",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              modifier = Modifier.weight(1f)
            )
            TextButton(
              onClick = {
                editingEvent = FamilyCalendarEvent(title = "", dateString = selectedDateIso)
                showAddOrEditDialog = true
              }
            ) {
              Text("+ Schedule")
            }
          }
        } else {
          Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            selectedDayBlocks.forEach { block ->
              Row(
                modifier = Modifier
                  .fillMaxWidth()
                  .clip(RoundedCornerShape(10.dp))
                  .clickable { inspectingBlock = block }
                  .padding(vertical = 4.dp, horizontal = 4.dp)
                  .testTag("agenda_row_${block.id}"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
              ) {
                Box(
                  modifier = Modifier
                    .width(4.dp)
                    .height(34.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(block.color)
                )
                Column(modifier = Modifier.weight(1f)) {
                  Text(
                    text = block.title,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                  )
                  val timeDesc = if (block.allDay) "All-Day" else if (block.endTimeLabel.isNotBlank()) "${block.timeLabel}–${block.endTimeLabel}" else block.timeLabel
                  val locSuffix = if (block.locationOrNote.isNotBlank()) " • ${block.locationOrNote}" else ""
                  Text(
                    text = "$timeDesc • ${block.categoryLabel}$locSuffix",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                  )
                }
                if (block.memberNames.isNotEmpty()) {
                  MemberAvatarStack(names = block.memberNames, members = familyMembers, avatarSize = 22.dp)
                }
                if (block.sourceEvent != null) {
                  IconButton(
                    onClick = {
                      editingEvent = block.sourceEvent
                      showAddOrEditDialog = true
                    },
                    modifier = Modifier
                      .size(32.dp)
                      .testTag("btn_edit_event_${block.sourceEvent.id}")
                  ) {
                    Icon(Icons.Filled.Edit, contentDescription = "Edit event", modifier = Modifier.size(16.dp))
                  }
                }
                if (block.deletableEventId != null) {
                  IconButton(
                    onClick = { onDeleteCalendarEvent(block.deletableEventId) },
                    modifier = Modifier
                      .size(32.dp)
                      .testTag("btn_delete_event_${block.deletableEventId}")
                  ) {
                    Icon(Icons.Filled.DeleteOutline, contentDescription = "Delete event", modifier = Modifier.size(16.dp))
                  }
                }
              }
            }
          }
        }
      }
    }

    // Weekly Activity Bar Chart + KPI Badges
    item {
      WeeklyActivityBarChart(
        title = "Weekly Family Activity",
        items = weeklyBars,
        primaryLegend = "Events",
        secondaryLegend = "Tasks & Meals"
      )
      Spacer(modifier = Modifier.height(10.dp))
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
      ) {
        SemanticStatusPill("$familyEventsCount Family Events", StatusPillTone.INFO, modifier = Modifier.weight(1f))
        SemanticStatusPill("$appointmentsCount Appointments", StatusPillTone.DANGER, modifier = Modifier.weight(1f))
        SemanticStatusPill("$tasksCount Tasks & Meals", StatusPillTone.VIOLET, modifier = Modifier.weight(1f))
      }
    }

    // Collapsible Recent Activity Feed (collapsed by default)
    item(key = "calendar_collapsible_recent_activity") {
      CollapsibleRecentActivitySection(
        activities = recentActivities,
        title = "Recent Activity",
        members = familyMembers,
        isAdmin = isAdmin,
        isClearingLog = isClearingActivityLog,
        maxVisibleItems = 6,
        initiallyExpanded = false,
        onClearLog = onClearActivityLog,
        headerTestTag = "calendar_recent_activity_toggle",
        clearButtonTestTag = "btn_calendar_clear_activity_log"
      )
    }

    item { Spacer(modifier = Modifier.height(72.dp)) }
  }

  // Event Detail & Quick Action Modal
  inspectingBlock?.let { block ->
    CalendarBlockDetailDialog(
      block = block,
      recipesMap = recipesMap,
      currencySymbol = currencySymbol,
      onDismiss = { inspectingBlock = null },
      onEditEvent = block.sourceEvent?.let { ev ->
        {
          inspectingBlock = null
          editingEvent = ev
          showAddOrEditDialog = true
        }
      },
      onDeleteEvent = block.deletableEventId?.let { id ->
        {
          onDeleteCalendarEvent(id)
          inspectingBlock = null
        }
      },
      onOpenCareComposer = { relDate, channel ->
        inspectingBlock = null
        onOpenCareComposer(relDate, channel)
      },
      onOpenGiftSheet = { relDate ->
        inspectingBlock = null
        onOpenGiftSheet(relDate)
      },
      onExportToGoogleCalendar = {
        when {
          block.sourceEvent != null -> {
            GoogleCalendarConnector.launchGoogleCalendarEventIntent(context, block.sourceEvent)
            onShowBanner("Opened Google Calendar for '${block.sourceEvent.title}'.")
          }
          block.sourceMeal != null -> {
            val recipe = block.sourceMeal.recipeId?.let { recipesMap[it] }
            GoogleCalendarConnector.launchGoogleCalendarMealIntent(
              context = context,
              meal = block.sourceMeal,
              recipe = recipe,
              assignedCookName = block.memberNames.firstOrNull()
            )
            onShowBanner("Opened Google Calendar for '${block.title}'.")
          }
          else -> {
            val synthetic = FamilyCalendarEvent(
              title = block.title,
              dateString = block.dateString,
              startTime = if (block.allDay) "09:00" else block.timeLabel,
              endTime = if (block.allDay) "10:00" else "10:00",
              allDay = block.allDay,
              memberNames = block.memberNames,
              locationOrNote = block.locationOrNote
            )
            GoogleCalendarConnector.launchGoogleCalendarEventIntent(context, synthetic)
            onShowBanner("Opened Google Calendar for '${block.title}'.")
          }
        }
        inspectingBlock = null
      }
    )
  }

  if (showAddOrEditDialog) {
    AddOrEditFamilyCalendarEventDialog(
      members = familyMembers,
      defaultDate = selectedDateIso,
      initialEvent = editingEvent,
      onDismiss = {
        showAddOrEditDialog = false
        editingEvent = null
      },
      onSave = { ev ->
        onSaveCalendarEvent(ev)
        runCatching { LocalDate.parse(ev.dateString, isoFmt) }.getOrNull()?.let { parsed ->
          selectedDate = parsed
        }
        showAddOrEditDialog = false
        editingEvent = null
      }
    )
  }
}

@Composable
private fun InteractiveMonthCalendarGrid(
  yearMonth: YearMonth,
  selectedDate: LocalDate,
  todayDate: LocalDate,
  allBlocks: List<CalendarTimeBlockItem>,
  isoFmt: DateTimeFormatter,
  onSelectDate: (LocalDate) -> Unit,
  onOpenDayGrid: (LocalDate) -> Unit
) {
  val firstOfMonth = remember(yearMonth) { yearMonth.atDay(1) }
  val gridStart = remember(firstOfMonth) {
    firstOfMonth.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
  }
  val lastOfMonth = remember(yearMonth) { yearMonth.atEndOfMonth() }
  val gridEnd = remember(lastOfMonth) {
    lastOfMonth.with(TemporalAdjusters.nextOrSame(DayOfWeek.SUNDAY))
  }
  val gridDays = remember(gridStart, gridEnd) {
    val list = mutableListOf<LocalDate>()
    var cursor = gridStart
    while (!cursor.isAfter(gridEnd)) {
      list.add(cursor)
      cursor = cursor.plusDays(1)
    }
    list
  }
  val weeks = remember(gridDays) { gridDays.chunked(7) }
  val blocksByDate = remember(allBlocks) { allBlocks.groupBy { it.dateString } }

  GlassCard(
    modifier = Modifier
      .fillMaxWidth()
      .testTag("calendar_month_grid_card"),
    contentPadding = PaddingValues(12.dp)
  ) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
      // Day-of-week header
      Row(modifier = Modifier.fillMaxWidth()) {
        listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun").forEach { dow ->
          Text(
            text = dow,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.weight(1f)
          )
        }
      }

      weeks.forEach { weekRow ->
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
          weekRow.forEach { date ->
            val iso = date.format(isoFmt)
            val inCurrentMonth = YearMonth.from(date) == yearMonth
            val isSelected = date == selectedDate
            val isToday = date == todayDate
            val dayItems = blocksByDate[iso].orEmpty()

            val bgColor = when {
              isSelected -> MaterialTheme.colorScheme.primary
              isToday -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)
              inCurrentMonth -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.32f)
              else -> Color.Transparent
            }
            val textColor = when {
              isSelected -> MaterialTheme.colorScheme.onPrimary
              isToday -> MaterialTheme.colorScheme.onPrimaryContainer
              inCurrentMonth -> MaterialTheme.colorScheme.onSurface
              else -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f)
            }

            Column(
              modifier = Modifier
                .weight(1f)
                .heightIn(min = 52.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(bgColor)
                .border(
                  width = if (isToday && !isSelected) 1.5.dp else 0.dp,
                  color = if (isToday && !isSelected) MaterialTheme.colorScheme.primary else Color.Transparent,
                  shape = RoundedCornerShape(10.dp)
                )
                .clickable { onSelectDate(date) }
                .padding(vertical = 6.dp, horizontal = 4.dp)
                .testTag("calendar_month_cell_$iso"),
              horizontalAlignment = Alignment.CenterHorizontally,
              verticalArrangement = Arrangement.SpaceBetween
            ) {
              Text(
                text = date.dayOfMonth.toString(),
                style = MaterialTheme.typography.labelMedium,
                fontWeight = if (isSelected || isToday) FontWeight.ExtraBold else FontWeight.SemiBold,
                color = textColor
              )

              if (dayItems.isNotEmpty()) {
                Row(
                  horizontalArrangement = Arrangement.spacedBy(2.dp),
                  verticalAlignment = Alignment.CenterVertically
                ) {
                  dayItems.take(3).forEach { item ->
                    Box(
                      modifier = Modifier
                        .size(6.dp)
                        .clip(CircleShape)
                        .background(if (isSelected) Color.White else item.color)
                    )
                  }
                  if (dayItems.size > 3) {
                    Text(
                      text = "+${dayItems.size - 3}",
                      style = MaterialTheme.typography.labelSmall,
                      color = textColor,
                      fontWeight = FontWeight.Bold
                    )
                  }
                }
              } else {
                Spacer(modifier = Modifier.height(6.dp))
              }
            }
          }
        }
      }

      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(top = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Text(
          text = "Tap any day to view its agenda below",
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        TextButton(
          onClick = { onOpenDayGrid(selectedDate) },
          modifier = Modifier.testTag("calendar_month_open_day_grid_btn")
        ) {
          Text("Open Day Timeline →", fontWeight = FontWeight.Bold)
        }
      }
    }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CalendarBlockDetailDialog(
  block: CalendarTimeBlockItem,
  recipesMap: Map<String, Recipe>,
  currencySymbol: String = "$",
  onDismiss: () -> Unit,
  onEditEvent: (() -> Unit)?,
  onDeleteEvent: (() -> Unit)?,
  onOpenCareComposer: ((UpcomingRelationshipDate, CareChannel) -> Unit)? = null,
  onOpenGiftSheet: ((UpcomingRelationshipDate) -> Unit)? = null,
  onExportToGoogleCalendar: () -> Unit
) {
  AlertDialog(
    onDismissRequest = onDismiss,
    title = {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
      ) {
        Box(
          modifier = Modifier
            .size(12.dp)
            .clip(CircleShape)
            .background(block.color)
        )
        Text(
          text = block.title,
          style = MaterialTheme.typography.titleMedium,
          fontWeight = FontWeight.Bold,
          modifier = Modifier.testTag("cal_detail_dialog_title")
        )
      }
    },
    text = {
      Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
      ) {
        Surface(
          shape = RoundedCornerShape(8.dp),
          color = block.color.copy(alpha = 0.14f)
        ) {
          Text(
            text = block.categoryLabel,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            color = block.color,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
          )
        }

        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          Icon(Icons.Filled.CalendarToday, contentDescription = null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.primary)
          val timeInfo = when {
            block.allDay -> "${block.dateString} • All-Day"
            block.endTimeLabel.isNotBlank() -> "${block.dateString} • ${block.timeLabel} – ${block.endTimeLabel}"
            else -> "${block.dateString} • ${block.timeLabel}"
          }
          Text(timeInfo, style = MaterialTheme.typography.bodyMedium)
        }

        if (block.memberNames.isNotEmpty()) {
          Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Icon(Icons.Filled.People, contentDescription = null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.primary)
            Text(block.memberNames.joinToString(", "), style = MaterialTheme.typography.bodyMedium)
          }
        }

        if (block.locationOrNote.isNotBlank()) {
          Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Icon(Icons.Filled.LocationOn, contentDescription = null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.primary)
            Text(block.locationOrNote, style = MaterialTheme.typography.bodyMedium)
          }
        }

        if (block.sourceMeal != null) {
          val recipe = block.sourceMeal.recipeId?.let { recipesMap[it] }
          val timing = GoogleCalendarConnector.calculateMealTiming(block.sourceMeal, recipe)
          Text(
            text = "Prep starts ${timing.prepStartTimeFormatted} (${timing.totalPrepAndCookMinutes}m total • ${timing.leadMinutes}m alert lead)",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
          )
        }

        val relDate = block.sourceRelationshipDate
        if (relDate != null) {
          HorizontalDivider()
          Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
              text = "Care & Gift Actions",
              style = MaterialTheme.typography.labelMedium,
              fontWeight = FontWeight.Bold,
              color = MaterialTheme.colorScheme.primary
            )
            if (relDate.includeGift && relDate.perGiftAmountCents > 0) {
              Text(
                text = "Suggested Gift: ${CareOutreachHelper.formatGiftAmount(relDate.perGiftAmountCents, currencySymbol)} (${CareOutreachHelper.formatPercentLabel(relDate.personGiftPercent)}% annual share ÷ ${relDate.personYearlyGiftsCount} gift(s)/yr)",
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.SemiBold
              )
            }
            if (relDate.giftIdeas.isNotBlank()) {
              Text(
                text = "Ideas: ${relDate.giftIdeas}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
              )
            }
            val outreachChannels = relDate.recommendedActions
              .filter { it != CareChannel.GIFT }
              .ifEmpty { listOf(CareChannel.WHATSAPP, CareChannel.EMAIL, CareChannel.INSTAGRAM, CareChannel.CALL) }
            FlowRow(
              horizontalArrangement = Arrangement.spacedBy(6.dp),
              verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
              outreachChannels.forEach { channel ->
                FilledTonalButton(
                  onClick = { onOpenCareComposer?.invoke(relDate, channel) },
                  modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("cal_detail_care_${channel.name.lowercase(Locale.US)}"),
                  contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                ) {
                  Icon(Icons.Filled.Forum, contentDescription = null, modifier = Modifier.size(15.dp))
                  Spacer(modifier = Modifier.width(4.dp))
                  Text(channel.shortLabel, maxLines = 1)
                }
              }
              OutlinedButton(
                onClick = { onOpenGiftSheet?.invoke(relDate) },
                modifier = Modifier
                  .heightIn(min = 48.dp)
                  .testTag("cal_detail_gift_btn"),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
              ) {
                Icon(Icons.Filled.CardGiftcard, contentDescription = null, modifier = Modifier.size(15.dp))
                Spacer(modifier = Modifier.width(4.dp))
                val giftLabel = if (relDate.perGiftAmountCents > 0) {
                  "Gift ${CareOutreachHelper.formatGiftAmount(relDate.perGiftAmountCents, currencySymbol)}"
                } else {
                  "Gift"
                }
                Text(giftLabel, maxLines = 1)
              }
            }
          }
        }

        HorizontalDivider()

        OutlinedButton(
          onClick = onExportToGoogleCalendar,
          modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .testTag("cal_detail_export_google_btn")
        ) {
          Icon(Icons.Filled.CalendarMonth, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(modifier = Modifier.width(6.dp))
          Text("+ Add to Google Calendar")
        }
      }
    },
    confirmButton = {
      Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        if (onDeleteEvent != null) {
          TextButton(
            onClick = onDeleteEvent,
            modifier = Modifier.testTag("cal_detail_delete_btn")
          ) {
            Text("Delete", color = MaterialTheme.colorScheme.error, fontWeight = FontWeight.Bold)
          }
        }
        if (onEditEvent != null) {
          Button(
            onClick = onEditEvent,
            modifier = Modifier.testTag("cal_detail_edit_btn")
          ) {
            Icon(Icons.Filled.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(4.dp))
            Text("Edit")
          }
        } else {
          Button(onClick = onDismiss) {
            Text("Done")
          }
        }
      }
    },
    dismissButton = {
      if (onEditEvent != null) {
        TextButton(onClick = onDismiss) { Text("Close") }
      }
    }
  )
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun AddOrEditFamilyCalendarEventDialog(
  members: List<FamilyMember>,
  defaultDate: String,
  initialEvent: FamilyCalendarEvent?,
  onDismiss: () -> Unit,
  onSave: (FamilyCalendarEvent) -> Unit
) {
  val isEditing = initialEvent != null && initialEvent.title.isNotBlank()
  var title by remember(initialEvent) { mutableStateOf(initialEvent?.title ?: "") }
  var dateString by remember(initialEvent, defaultDate) {
    mutableStateOf(initialEvent?.dateString?.ifBlank { defaultDate } ?: defaultDate)
  }
  var startTime by remember(initialEvent) { mutableStateOf(initialEvent?.startTime?.ifBlank { "16:00" } ?: "16:00") }
  var endTime by remember(initialEvent) { mutableStateOf(initialEvent?.endTime?.ifBlank { "17:00" } ?: "17:00") }
  var allDay by remember(initialEvent) { mutableStateOf(initialEvent?.allDay ?: false) }
  var category by remember(initialEvent) { mutableStateOf(initialEvent?.eventCategory ?: CalendarEventCategory.FAMILY) }
  var colorKey by remember(initialEvent) {
    mutableStateOf(initialEvent?.colorKey?.ifBlank { category.defaultColorKey } ?: CalendarEventCategory.FAMILY.defaultColorKey)
  }
  var selectedMemberNames by remember(initialEvent, members) {
    val initialNames = initialEvent?.memberNames.orEmpty().toSet()
    val fromIds = initialEvent?.memberIds.orEmpty().mapNotNull { id -> members.firstOrNull { it.id == id }?.name }.toSet()
    mutableStateOf(initialNames + fromIds)
  }
  var notes by remember(initialEvent) { mutableStateOf(initialEvent?.locationOrNote ?: "") }

  var showDatePickerModal by remember { mutableStateOf(false) }
  var activeTimePickerTarget by remember { mutableStateOf<String?>(null) } // "START" or "END"

  if (showDatePickerModal) {
    val initialMillis = remember(dateString) {
      runCatching {
        LocalDate.parse(dateString, DateTimeFormatter.ISO_LOCAL_DATE)
          .atStartOfDay(ZoneOffset.UTC)
          .toInstant()
          .toEpochMilli()
      }.getOrNull()
    }
    val datePickerState = rememberDatePickerState(initialSelectedDateMillis = initialMillis)
    DatePickerDialog(
      onDismissRequest = { showDatePickerModal = false },
      confirmButton = {
        TextButton(
          onClick = {
            datePickerState.selectedDateMillis?.let { millis ->
              val picked = Instant.ofEpochMilli(millis).atZone(ZoneOffset.UTC).toLocalDate()
              dateString = picked.format(DateTimeFormatter.ISO_LOCAL_DATE)
            }
            showDatePickerModal = false
          },
          modifier = Modifier.testTag("cal_date_picker_confirm")
        ) {
          Text("OK", fontWeight = FontWeight.Bold)
        }
      },
      dismissButton = {
        TextButton(onClick = { showDatePickerModal = false }) { Text("Cancel") }
      }
    ) {
      DatePicker(state = datePickerState)
    }
  }

  if (activeTimePickerTarget != null) {
    val currentStr = if (activeTimePickerTarget == "START") startTime else endTime
    val parts = currentStr.split(":")
    val initHour = parts.getOrNull(0)?.trim()?.toIntOrNull()?.coerceIn(0, 23) ?: 16
    val initMin = parts.getOrNull(1)?.trim()?.toIntOrNull()?.coerceIn(0, 59) ?: 0
    val timePickerState = rememberTimePickerState(
      initialHour = initHour,
      initialMinute = initMin,
      is24Hour = true
    )
    AdaptiveFormDialog(
      onDismissRequest = { activeTimePickerTarget = null },
      title = if (activeTimePickerTarget == "START") "Select Start Time" else "Select End Time",
      footer = {
        AdaptiveDialogActionFooter(
          cancelLabel = "Cancel",
          confirmLabel = "Apply",
          onCancel = { activeTimePickerTarget = null },
          onConfirm = {
            val formatted = String.format(Locale.US, "%02d:%02d", timePickerState.hour, timePickerState.minute)
            if (activeTimePickerTarget == "START") {
              startTime = formatted
              if (endTime <= startTime) {
                val nextHr = (timePickerState.hour + 1).coerceAtMost(23)
                endTime = String.format(Locale.US, "%02d:%02d", nextHr, timePickerState.minute)
              }
            } else {
              endTime = formatted
            }
            activeTimePickerTarget = null
          },
          confirmTestTag = "cal_time_picker_confirm"
        )
      }
    ) {
      Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        TimePicker(state = timePickerState)
      }
    }
  }

  AdaptiveFormDialog(
    onDismissRequest = onDismiss,
    title = if (isEditing) "Edit Family Calendar Event" else "Add Family Calendar Event",
    subtitle = "Schedule dates, times, color labels & family participants",
    footer = {
      AdaptiveDialogActionFooter(
        cancelLabel = "Cancel",
        confirmLabel = if (isEditing) "Update Event" else "Save Event",
        onCancel = onDismiss,
        onConfirm = {
          if (title.isNotBlank()) {
            val chosenNames = selectedMemberNames.toList()
            val chosenIds = members.filter { it.name in selectedMemberNames }.map { it.id }
            val base = initialEvent ?: FamilyCalendarEvent(title = title.trim(), dateString = defaultDate)
            onSave(
              base.copy(
                title = title.trim(),
                dateString = dateString.trim().ifBlank { defaultDate },
                startTime = if (allDay) "00:00" else startTime.trim().ifBlank { "09:00" },
                endTime = if (allDay) "23:59" else endTime.trim().ifBlank { "10:00" },
                allDay = allDay,
                eventCategory = category,
                memberIds = chosenIds,
                memberNames = chosenNames,
                locationOrNote = notes.trim(),
                colorKey = colorKey.ifBlank { category.defaultColorKey }
              )
            )
          }
        },
        confirmEnabled = title.isNotBlank(),
        confirmTestTag = "cal_dialog_save"
      )
    }
  ) {
    OutlinedTextField(
      value = title,
      onValueChange = { title = it },
      label = { Text("Event Title") },
      placeholder = { Text("e.g., Soccer Practice") },
      singleLine = true,
      modifier = Modifier
        .fillMaxWidth()
        .testTag("cal_dialog_title")
    )

    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
      items(CalendarEventCategory.entries) { cat ->
        FilterChip(
          selected = category == cat,
          onClick = {
            category = cat
            colorKey = cat.defaultColorKey
          },
          label = { Text(cat.displayName) }
        )
      }
    }

    // Color Palette Selector
    Row(
      modifier = Modifier.fillMaxWidth(),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
      Text("Color:", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
      listOf("indigo", "rose", "emerald", "amber", "violet").forEach { key ->
        val col = resolveCalendarColorKey(key)
        val isSel = colorKey.equals(key, ignoreCase = true)
        Box(
          modifier = Modifier
            .size(28.dp)
            .clip(CircleShape)
            .background(col)
            .border(
              width = if (isSel) 2.5.dp else 1.dp,
              color = if (isSel) MaterialTheme.colorScheme.onSurface else Color.Transparent,
              shape = CircleShape
            )
            .clickable { colorKey = key }
            .testTag("cal_dialog_color_$key")
        )
      }
    }

    // Date Picker Trigger + editable fallback field
    Row(
      modifier = Modifier.fillMaxWidth(),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
      OutlinedTextField(
        value = dateString,
        onValueChange = { dateString = it },
        label = { Text("Date (YYYY-MM-DD)") },
        singleLine = true,
        modifier = Modifier
          .weight(1f)
          .testTag("cal_dialog_date_input")
      )
      FilledTonalButton(
        onClick = { showDatePickerModal = true },
        modifier = Modifier
          .heightIn(min = 48.dp)
          .testTag("cal_dialog_open_date_picker_btn")
      ) {
        Icon(Icons.Filled.CalendarToday, contentDescription = "Pick Date", modifier = Modifier.size(16.dp))
        Spacer(modifier = Modifier.width(4.dp))
        Text("Pick")
      }
    }

    // All-Day Toggle
    Row(
      modifier = Modifier.fillMaxWidth(),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween
    ) {
      Text("All-Day Event", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
      Switch(
        checked = allDay,
        onCheckedChange = { allDay = it },
        modifier = Modifier.testTag("cal_dialog_all_day_switch")
      )
    }

    if (!allDay) {
      Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
          OutlinedTextField(
            value = startTime,
            onValueChange = { startTime = it },
            label = { Text("Start") },
            singleLine = true,
            trailingIcon = {
              IconButton(
                onClick = { activeTimePickerTarget = "START" },
                modifier = Modifier.testTag("cal_dialog_open_start_time_picker")
              ) {
                Icon(Icons.Filled.AccessTime, contentDescription = "Pick start time")
              }
            },
            modifier = Modifier
              .fillMaxWidth()
              .testTag("cal_dialog_start_time_input")
          )
        }
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
          OutlinedTextField(
            value = endTime,
            onValueChange = { endTime = it },
            label = { Text("End") },
            singleLine = true,
            trailingIcon = {
              IconButton(
                onClick = { activeTimePickerTarget = "END" },
                modifier = Modifier.testTag("cal_dialog_open_end_time_picker")
              ) {
                Icon(Icons.Filled.AccessTime, contentDescription = "Pick end time")
              }
            },
            modifier = Modifier
              .fillMaxWidth()
              .testTag("cal_dialog_end_time_input")
          )
        }
      }
    }

    if (members.isNotEmpty()) {
      LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        items(members, key = { it.id }) { m ->
          val sel = m.name in selectedMemberNames
          FilterChip(
            selected = sel,
            onClick = {
              selectedMemberNames = if (sel) selectedMemberNames - m.name else selectedMemberNames + m.name
            },
            label = { Text(m.name) }
          )
        }
      }
    }

    OutlinedTextField(
      value = notes,
      onValueChange = { notes = it },
      label = { Text("Location / Note") },
      singleLine = true,
      modifier = Modifier
        .fillMaxWidth()
        .testTag("cal_dialog_notes_input")
    )
  }
}

private fun resolveCalendarColorKey(colorKey: String): Color = when (colorKey.lowercase(Locale.US)) {
  "rose" -> Color(0xFFEC4899)
  "emerald" -> Color(0xFF10B981)
  "amber" -> Color(0xFFF59E0B)
  "violet" -> Color(0xFF8B5CF6)
  else -> Color(0xFF4A66F5)
}

private fun parseHour(timeStr: String, fallback: Int): Int {
  return runCatching {
    timeStr.trim().substringBefore(":").toInt().coerceIn(0, 23)
  }.getOrDefault(fallback)
}
