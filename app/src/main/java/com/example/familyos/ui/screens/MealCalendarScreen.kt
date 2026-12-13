package com.example.familyos.ui.screens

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
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.familyos.domain.AllergySentinel
import com.example.familyos.domain.UnitConverter
import com.example.familyos.model.ActorGovernanceContext
import com.example.familyos.model.FamilyMember
import com.example.familyos.model.GovernanceSpace
import com.example.familyos.model.MealType
import com.example.familyos.model.PlannedMeal
import com.example.familyos.model.PrepStatus
import com.example.familyos.model.Recipe
import com.example.familyos.ui.components.AllergyAlertBanner
import com.example.familyos.ui.components.GovernanceActionBanner
import com.example.familyos.ui.components.OwnershipLockBadge
import com.example.familyos.ui.components.drawCardDecorativePattern
import com.example.ui.theme.AmberAlert
import com.example.ui.theme.AmberAlertContainer
import com.example.ui.theme.MintPrimary
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.UUID

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MealCalendarScreen(
  selectedDate: String,
  plannedMeals: List<PlannedMeal>,
  recipes: List<Recipe>,
  familyMembers: List<FamilyMember>,
  onSelectDate: (String) -> Unit,
  onSaveMeal: (PlannedMeal) -> Unit,
  onDeleteMeal: (String) -> Unit,
  onSwapMeals: (PlannedMeal, PlannedMeal) -> Unit,
  onStartCooking: (Recipe, PlannedMeal?) -> Unit,
  onSelectRecipeDetail: (Recipe) -> Unit,
  onOpenCookbook: () -> Unit = {},
  onSaveRecipe: (Recipe) -> Unit = {},
  onOpenRemindersHub: () -> Unit = {},
  onOpenShoppingList: () -> Unit = {},
  onShowBanner: (String) -> Unit = {},
  calendarEvents: List<com.example.familyos.model.FamilyCalendarEvent> = emptyList(),
  actorGovernance: ActorGovernanceContext = ActorGovernanceContext(isFoundingCreator = true),
  modifier: Modifier = Modifier
) {
  var viewMode by remember { mutableIntStateOf(0) } // 0: Daily, 1: Weekly, 2: Monthly
  var showAddDialog by remember { mutableStateOf(false) }
  var addDialogTargetDate by remember(selectedDate) { mutableStateOf(selectedDate) }
  var addDialogInitialMealType by remember { mutableStateOf(MealType.DINNER) }
  var swappingSourceMeal by remember { mutableStateOf<PlannedMeal?>(null) }
  var designingMealAndRecipe by remember { mutableStateOf<Pair<PlannedMeal?, Recipe>?>(null) }
  val canCreateKitchen = actorGovernance.canCreate(GovernanceSpace.KITCHEN)

  val recipesMap = recipes.associateBy { it.id }
  val dateFormat = remember { SimpleDateFormat("yyyy-MM-dd", Locale.US) }
  val displayFormat = remember { SimpleDateFormat("EEE, MMM d", Locale.US) }
  val todayDateString = remember { dateFormat.format(Date()) }

  fun shiftIsoDate(baseIso: String, daysDelta: Int): String {
    val cal = Calendar.getInstance()
    runCatching { dateFormat.parse(baseIso) }.getOrNull()?.let { cal.time = it }
    cal.add(Calendar.DAY_OF_YEAR, daysDelta)
    return dateFormat.format(cal.time)
  }

  designingMealAndRecipe?.let { (targetMeal, targetRecipe) ->
    val initialStyle = com.example.familyos.ui.components.CardStylePaletteHelper.resolveEffectiveStyle(
      meal = targetMeal,
      recipe = targetRecipe
    )
    com.example.familyos.ui.components.MealBoardCardDesignerDialog(
      recipe = targetRecipe,
      initialStyle = initialStyle,
      mealTypeContext = targetMeal?.mealType,
      titleLabel = if (targetMeal != null) {
        "Edit Meal Board Card Design (${targetMeal.mealType.displayName})"
      } else {
        "Meal Board Card Design Studio"
      },
      onDismiss = { designingMealAndRecipe = null },
      onSaveStyle = { newStyle ->
        onSaveRecipe(targetRecipe.copy(cardStyle = newStyle))
        if (targetMeal != null) {
          onSaveMeal(targetMeal.copy(cardStyleOverride = newStyle.serialize()))
        }
        onShowBanner("Updated '${newStyle.preset.displayName}' card design & color for ${targetRecipe.title}!")
        designingMealAndRecipe = null
      },
      onApplyToAllCategoryRecipes = { chosenPreset ->
        recipes.filter { it.category == targetRecipe.category }.forEach { catRec ->
          onSaveRecipe(
            catRec.copy(
              cardStyle = catRec.cardStyle.copy(
                preset = chosenPreset,
                primaryBgHex = "",
                secondaryBgHex = "",
                bannerBgHex = "",
                borderHex = "",
                accentBadgeHex = "",
                notePaperHex = ""
              )
            )
          )
        }
        onShowBanner("Applied '${chosenPreset.displayName}' color theme to all ${targetRecipe.category.displayName} cards!")
      }
    )
  }

  // Generate 14 selectable days anchored around selectedDate so user can navigate any past/future week
  val calendarDays = remember(selectedDate) {
    val list = mutableListOf<Pair<String, String>>()
    val cal = Calendar.getInstance()
    runCatching { dateFormat.parse(selectedDate) }.getOrNull()?.let { cal.time = it }
    cal.add(Calendar.DAY_OF_YEAR, -2) // Show 2 days prior to selectedDate
    for (i in 0 until 14) {
      val d = cal.time
      list.add(Pair(dateFormat.format(d), displayFormat.format(d)))
      cal.add(Calendar.DAY_OF_YEAR, 1)
    }
    list
  }

  val metrics = com.example.familyos.ui.components.rememberResponsiveMetrics()
  Box(
    modifier = modifier.fillMaxSize(),
    contentAlignment = Alignment.TopCenter
  ) {
    Column(
      modifier = Modifier
        .fillMaxSize()
        .then(com.example.familyos.ui.components.responsiveScreenContainerModifier())
    ) {
      // 1. View Mode Tabs (Daily, Weekly, Monthly)
      TabRow(
        selectedTabIndex = viewMode,
        containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.78f),
        contentColor = MaterialTheme.colorScheme.primary
      ) {
        Tab(
          selected = viewMode == 0,
          onClick = { viewMode = 0 },
          text = {
            Text(
              text = if (metrics.isCompactNarrow) "Daily" else "Daily Agenda",
              style = MaterialTheme.typography.labelLarge,
              fontWeight = FontWeight.Bold,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis
            )
          },
          modifier = Modifier.testTag("tab_daily")
        )
        Tab(
          selected = viewMode == 1,
          onClick = { viewMode = 1 },
          text = {
            Text(
              text = if (metrics.isCompactNarrow) "Weekly" else "Weekly Plan",
              style = MaterialTheme.typography.labelLarge,
              fontWeight = FontWeight.Bold,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis
            )
          },
          modifier = Modifier.testTag("tab_weekly")
        )
        Tab(
          selected = viewMode == 2,
          onClick = { viewMode = 2 },
          text = {
            Text(
              text = if (metrics.isCompactNarrow) "Monthly" else "Monthly Overview",
              style = MaterialTheme.typography.labelLarge,
              fontWeight = FontWeight.Bold,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis
            )
          },
          modifier = Modifier.testTag("tab_monthly")
        )
      }

      // 2. Compact Date Selector Carousel with Prev Week / Today / Next Week controls
      val context = androidx.compose.ui.platform.LocalContext.current
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.65f))
          .padding(horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
      ) {
        IconButton(
          onClick = { onSelectDate(shiftIsoDate(selectedDate, -7)) },
          modifier = Modifier
            .minimumInteractiveComponentSize()
            .testTag("meal_cal_prev_week_btn")
        ) {
          Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = "Previous week")
        }
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
          Text(
            text = "Anchor: $selectedDate",
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold
          )
          if (selectedDate != todayDateString) {
            TextButton(
              onClick = { onSelectDate(todayDateString) },
              modifier = Modifier
                .minimumInteractiveComponentSize()
                .testTag("meal_cal_today_btn")
            ) {
              Text("Today", fontWeight = FontWeight.Bold)
            }
          }
        }
        IconButton(
          onClick = { onSelectDate(shiftIsoDate(selectedDate, 7)) },
          modifier = Modifier
            .minimumInteractiveComponentSize()
            .testTag("meal_cal_next_week_btn")
        ) {
          Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "Next week")
        }
      }
      LazyRow(
        modifier = Modifier
          .fillMaxWidth()
          .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.65f))
          .padding(vertical = metrics.verticalPadding),
        horizontalArrangement = Arrangement.spacedBy(metrics.itemSpacing)
      ) {
        items(calendarDays) { (dateStr, displayStr) ->
          val isSelected = dateStr == selectedDate
          Card(
            modifier = Modifier
              .minimumInteractiveComponentSize()
              .clickable { onSelectDate(dateStr) }
              .testTag("date_pill_$dateStr"),
            shape = RoundedCornerShape(12.dp),
            colors = CardDefaults.cardColors(
              containerColor = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.85f)
            )
          ) {
            Column(
              modifier = Modifier.padding(
                horizontal = if (metrics.isCompactNarrow) 10.dp else 14.dp,
                vertical = 6.dp
              ),
              horizontalAlignment = Alignment.CenterHorizontally
            ) {
              val parts = displayStr.split(", ")
              Text(
                text = parts.firstOrNull() ?: "",
                style = MaterialTheme.typography.labelSmall.copy(
                  color = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                )
              )
              Text(
                text = parts.getOrNull(1) ?: "",
                style = MaterialTheme.typography.labelLarge.copy(
                  fontWeight = FontWeight.Bold,
                  color = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                )
              )
            }
          }
        }
      }

      if (swappingSourceMeal != null) {
        Surface(
          modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
          color = AmberAlertContainer,
          shape = RoundedCornerShape(10.dp)
        ) {
          Row(
            modifier = Modifier.padding(horizontal = metrics.cardInnerPadding, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
          ) {
            Text(
              text = "Swapping: ${swappingSourceMeal?.customTitle}. Select another meal below to swap.",
              style = MaterialTheme.typography.bodySmall.copy(color = AmberAlert, fontWeight = FontWeight.Bold),
              modifier = Modifier.weight(1f)
            )
            TextButton(onClick = { swappingSourceMeal = null }) {
              Text("Cancel", color = AmberAlert)
            }
          }
        }
      }

      // 3. Meals List & Printable Schedule Table Preview for Selected View Mode
      val weekDatesList = remember(selectedDate) {
        com.example.familyos.domain.FamilyDocumentPrinter.buildWeekDates(selectedDate)
      }
      val monthDatesList = remember(selectedDate) {
        com.example.familyos.domain.FamilyDocumentPrinter.buildMonthDates(selectedDate)
      }
      val weekIsoSet = remember(weekDatesList) { weekDatesList.map { it.first }.toSet() }
      val monthIsoSet = remember(monthDatesList) { monthDatesList.map { it.first }.toSet() }

      val currentMeals = remember(plannedMeals, viewMode, selectedDate, weekIsoSet, monthIsoSet) {
        plannedMeals.filter { meal ->
          when (viewMode) {
            0 -> meal.dateString == selectedDate
            1 -> meal.dateString in weekIsoSet
            else -> meal.dateString in monthIsoSet
          }
        }.sortedBy { "${it.dateString}_${it.servingTime}" }
      }

      LazyColumn(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(metrics.sectionSpacing),
        contentPadding = PaddingValues(top = metrics.verticalPadding, bottom = metrics.bottomFabSafePadding)
      ) {
        item(key = "meal_planner_glass_hero") {
          com.example.familyos.ui.components.MealPlannerGlassHeroSection(
            selectedDate = selectedDate,
            dayMeals = plannedMeals.filter { it.dateString == selectedDate },
            recipes = recipes,
            onStartCooking = onStartCooking,
            onSelectRecipeDetail = onSelectRecipeDetail,
            onOpenGroceryList = onOpenShoppingList,
            onOpenRemindersHub = onOpenRemindersHub,
            onQuickAddMeal = {
              addDialogTargetDate = selectedDate
              addDialogInitialMealType = MealType.DINNER
              showAddDialog = true
            }
          )
        }
        if (!canCreateKitchen) {
          item(key = "calendar_governance_banner") {
            GovernanceActionBanner(
              message = actorGovernance.explainCreateLockReason(GovernanceSpace.KITCHEN)
            )
          }
        }
        // Print Weekly/Monthly Meal Schedule + Card Design + Google Calendar & Alerts
        item(key = "calendar_action_tools") {
          Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = com.example.ui.theme.moodHeroSurface())
          ) {
            Column(
              modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
              verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
              Text(
                text = "Schedule PDF, Cards & Calendar",
                style = MaterialTheme.typography.labelLarge.copy(
                  color = com.example.ui.theme.moodHeroInk(),
                  fontWeight = FontWeight.Bold
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
              )

              LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
              ) {
                if (actorGovernance.isAdmin) {
                  item {
                    Button(
                      onClick = {
                        val targetMeal = plannedMeals.firstOrNull { it.dateString == selectedDate }
                          ?: plannedMeals.firstOrNull()
                        val targetRec = targetMeal?.recipeId?.let { recipesMap[it] }
                          ?: recipes.firstOrNull()
                        if (targetRec != null) {
                          designingMealAndRecipe = targetMeal to targetRec
                        }
                      },
                      contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                      shape = RoundedCornerShape(12.dp),
                      colors = androidx.compose.material3.ButtonDefaults.buttonColors(containerColor = com.example.ui.theme.moodHeroSoftSurface()),
                      modifier = Modifier
                        .heightIn(min = 40.dp)
                        .testTag("btn_open_calendar_card_designer")
                    ) {
                      Text(
                        text = "Card Design",
                        style = MaterialTheme.typography.labelSmall.copy(
                          color = com.example.ui.theme.moodHeroInk(),
                          fontWeight = FontWeight.Bold
                        ),
                        maxLines = 1
                      )
                    }
                  }
                }
                item {
                  Button(
                    onClick = {
                      com.example.familyos.domain.FamilyDocumentPrinter.printWeeklyMealSchedulePdf(
                        context = context,
                        anchorDate = selectedDate,
                        plannedMeals = plannedMeals,
                        recipes = recipes,
                        familyMembers = familyMembers
                      )
                    },
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    shape = RoundedCornerShape(12.dp),
                    colors = androidx.compose.material3.ButtonDefaults.buttonColors(containerColor = com.example.ui.theme.moodHeroAccent()),
                    modifier = Modifier
                      .heightIn(min = 40.dp)
                      .testTag("btn_print_weekly_schedule")
                  ) {
                    Text(
                      text = "Print Weekly",
                      style = MaterialTheme.typography.labelSmall.copy(
                        color = com.example.ui.theme.moodHeroOnAccent(),
                        fontWeight = FontWeight.Bold
                      ),
                      maxLines = 1
                    )
                  }
                }
                item {
                  Button(
                    onClick = {
                      com.example.familyos.domain.FamilyDocumentPrinter.printMonthlyMealSchedulePdf(
                        context = context,
                        anchorDate = selectedDate,
                        plannedMeals = plannedMeals,
                        recipes = recipes,
                        familyMembers = familyMembers
                      )
                    },
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    shape = RoundedCornerShape(12.dp),
                    colors = androidx.compose.material3.ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
                    modifier = Modifier
                      .heightIn(min = 40.dp)
                      .testTag("btn_print_monthly_schedule")
                  ) {
                    Text(
                      text = "Print Monthly",
                      style = MaterialTheme.typography.labelSmall.copy(
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        fontWeight = FontWeight.Bold
                      ),
                      maxLines = 1
                    )
                  }
                }
                item {
                  Button(
                    onClick = {
                      val res = com.example.familyos.domain.GoogleCalendarConnector.syncHouseholdScheduleToAndroidCalendar(
                        context = context,
                        calendarEvents = calendarEvents,
                        meals = plannedMeals,
                        recipesMap = recipesMap,
                        familyMembers = familyMembers
                      )
                      onShowBanner(res.message)
                    },
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    shape = RoundedCornerShape(12.dp),
                    colors = androidx.compose.material3.ButtonDefaults.buttonColors(containerColor = com.example.ui.theme.adaptiveSlateAccent()),
                    modifier = Modifier
                      .heightIn(min = 40.dp)
                      .testTag("btn_sync_week_google_calendar")
                  ) {
                    Text(
                      text = "+ Google Calendar",
                      style = MaterialTheme.typography.labelSmall.copy(
                        color = MaterialTheme.colorScheme.onPrimary,
                        fontWeight = FontWeight.Bold
                      ),
                      maxLines = 1
                    )
                  }
                }
                item {
                  Button(
                    onClick = onOpenRemindersHub,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    shape = RoundedCornerShape(12.dp),
                    colors = androidx.compose.material3.ButtonDefaults.buttonColors(containerColor = com.example.ui.theme.adaptiveSageAccent()),
                    modifier = Modifier
                      .heightIn(min = 40.dp)
                      .testTag("btn_open_reminders_hub")
                  ) {
                    Text(
                      text = "Alerts & Lead Time",
                      style = MaterialTheme.typography.labelSmall.copy(
                        color = MaterialTheme.colorScheme.onPrimary,
                        fontWeight = FontWeight.Bold
                      ),
                      maxLines = 1
                    )
                  }
                }
              }
            }
          }
        }

        // When in Weekly Plan (1) or Monthly Overview (2), render a structured Color-Coded Schedule Table View at top
        if (viewMode == 1 || viewMode == 2) {
          item {
            val isMonthly = viewMode == 2
            val scheduleDates = if (isMonthly) monthDatesList else weekDatesList
            Card(
              modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(16.dp))
                .testTag(if (isMonthly) "monthly_schedule_table" else "weekly_schedule_table"),
              shape = RoundedCornerShape(16.dp),
              colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
              Column(modifier = Modifier.padding(14.dp)) {
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.SpaceBetween,
                  verticalAlignment = Alignment.CenterVertically
                ) {
                  Text(
                    text = if (isMonthly) "Monthly Meal Schedule (28 Days)" else "Weekly Meal Schedule (7 Days)",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                  )
                  TextButton(
                    onClick = {
                      if (isMonthly) {
                        com.example.familyos.domain.FamilyDocumentPrinter.printMonthlyMealSchedulePdf(
                          context, selectedDate, plannedMeals, recipes, familyMembers
                        )
                      } else {
                        com.example.familyos.domain.FamilyDocumentPrinter.printWeeklyMealSchedulePdf(
                          context, selectedDate, plannedMeals, recipes, familyMembers
                        )
                      }
                    },
                    modifier = Modifier.minimumInteractiveComponentSize()
                  ) {
                    Text(if (isMonthly) "Print Monthly" else "Print Weekly", fontWeight = FontWeight.Bold)
                  }
                }

                // Table Header
                Row(
                  modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(com.example.ui.theme.moodHeroSurface())
                    .padding(horizontal = 10.dp, vertical = 10.dp)
                ) {
                  Text("Date", style = MaterialTheme.typography.labelSmall, color = com.example.ui.theme.moodHeroInk(), fontWeight = FontWeight.Bold, modifier = Modifier.weight(0.25f))
                  Text("Breakfast", style = MaterialTheme.typography.labelSmall, color = com.example.ui.theme.moodHeroAccent(), fontWeight = FontWeight.Bold, modifier = Modifier.weight(0.25f))
                  Text("Lunch", style = MaterialTheme.typography.labelSmall, color = Color(0xFFB7DEC8), fontWeight = FontWeight.Bold, modifier = Modifier.weight(0.25f))
                  Text("Dinner", style = MaterialTheme.typography.labelSmall, color = Color(0xFFC5E1E6), fontWeight = FontWeight.Bold, modifier = Modifier.weight(0.25f))
                }

                scheduleDates.forEachIndexed { idx, (iso, disp) ->
                  val dayMeals = plannedMeals.filter { it.dateString == iso }
                  val bMeal = dayMeals.firstOrNull { it.mealType == MealType.BREAKFAST }
                  val lMeal = dayMeals.firstOrNull { it.mealType == MealType.LUNCH }
                  val dMeal = dayMeals.firstOrNull { it.mealType == MealType.DINNER }
                  Row(
                    modifier = Modifier
                      .fillMaxWidth()
                      .background(
                        if (idx % 2 == 1) MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
                        else Color.Transparent
                      )
                      .padding(horizontal = 8.dp, vertical = 8.dp)
                      .testTag("schedule_table_row_$iso"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                  ) {
                    Text(
                      text = disp,
                      style = MaterialTheme.typography.labelSmall,
                      fontWeight = FontWeight.Bold,
                      modifier = Modifier
                        .weight(0.25f)
                        .clickable { onSelectDate(iso) }
                    )
                    listOf(
                      bMeal to MealType.BREAKFAST,
                      lMeal to MealType.LUNCH,
                      dMeal to MealType.DINNER
                    ).forEach { (slotMeal, mType) ->
                      val slotRecipe = slotMeal?.recipeId?.let { recipesMap[it] }
                      val slotStyle = com.example.familyos.ui.components.CardStylePaletteHelper.resolveEffectiveStyle(slotMeal, slotRecipe)
                      val slotColors = slotStyle.resolveColors(slotRecipe?.category ?: com.example.familyos.model.RecipeCategory.DINNER, mType)
                      val pillColor = com.example.familyos.ui.components.CardStylePaletteHelper.parseComposeColor(slotColors.primaryBgHex)
                      Box(
                        modifier = Modifier
                          .weight(0.25f)
                          .clip(RoundedCornerShape(8.dp))
                          .background(
                            if (slotMeal != null) pillColor else Color.Transparent
                          )
                          .clickable(enabled = slotMeal != null || canCreateKitchen) {
                            if (slotRecipe != null) {
                              onSelectRecipeDetail(slotRecipe)
                            } else if (slotMeal != null) {
                              onOpenCookbook()
                            } else if (canCreateKitchen) {
                              onSelectDate(iso)
                              addDialogTargetDate = iso
                              addDialogInitialMealType = mType
                              showAddDialog = true
                            }
                          }
                          .padding(horizontal = 6.dp, vertical = 6.dp)
                          .testTag("schedule_cell_${iso}_${mType.name.lowercase(Locale.US)}")
                      ) {
                        Text(
                          text = slotMeal?.customTitle?.ifBlank { slotRecipe?.title ?: "—" } ?: "+ Add",
                          style = MaterialTheme.typography.labelSmall,
                          color = if (slotMeal != null) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                          fontWeight = if (slotMeal != null) FontWeight.Bold else FontWeight.Normal,
                          maxLines = 1,
                          overflow = TextOverflow.Ellipsis
                        )
                      }
                    }
                  }
                }
              }
            }
          }
        }

        val mealTypes = listOf(MealType.BREAKFAST, MealType.LUNCH, MealType.DINNER, MealType.SNACK)

        for (mType in mealTypes) {
          val mealsForSlot = currentMeals.filter { it.mealType == mType }

          item {
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .padding(top = 8.dp),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically
            ) {
              Text(
                text = mType.displayName,
                style = MaterialTheme.typography.titleMedium.copy(
                  fontWeight = FontWeight.Bold,
                  color = MaterialTheme.colorScheme.primary
                )
              )
              Text(
                text = "${mealsForSlot.size} scheduled",
                style = MaterialTheme.typography.labelSmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
              )
            }
          }

          if (mealsForSlot.isEmpty()) {
            item {
              Card(
                modifier = Modifier
                  .fillMaxWidth()
                  .clickable(enabled = canCreateKitchen) {
                    addDialogTargetDate = selectedDate
                    addDialogInitialMealType = mType
                    showAddDialog = true
                  }
                  .testTag("empty_meal_slot_${mType.name.lowercase(Locale.US)}"),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)),
                shape = RoundedCornerShape(12.dp)
              ) {
                Row(
                  modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                  verticalAlignment = Alignment.CenterVertically
                ) {
                  if (canCreateKitchen) {
                    Icon(
                      Icons.Default.Add,
                      contentDescription = null,
                      tint = MaterialTheme.colorScheme.onSurfaceVariant,
                      modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                  }
                  Text(
                    text = if (canCreateKitchen) "Tap to add ${mType.displayName.lowercase()}" else "No ${mType.displayName.lowercase()} planned",
                    style = MaterialTheme.typography.bodyMedium.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
                  )
                }
              }
            }
          } else {
            items(mealsForSlot, key = { it.id }) { meal ->
              val recipe = meal.recipeId?.let { recipesMap[it] }
              val cook = familyMembers.find { it.id == meal.assignedMemberId }
              val conflict = recipe?.let { AllergySentinel.checkRecipe(it, familyMembers) }
              val canEditOrDelete = actorGovernance.canEditOrDelete(
                createdByUid = meal.createdByUid,
                createdByMemberId = meal.createdByMemberId,
                createdByName = meal.createdByName
              )

              // Resolve Custom Card Style & Colors for this Meal Card
              val effectiveStyle = com.example.familyos.ui.components.CardStylePaletteHelper.resolveEffectiveStyle(meal, recipe)
              val resolvedColors = effectiveStyle.resolveColors(
                category = recipe?.category ?: com.example.familyos.model.RecipeCategory.DINNER,
                mealType = meal.mealType
              )
              val cardPrimaryBg = com.example.familyos.ui.components.CardStylePaletteHelper.parseComposeColor(resolvedColors.primaryBgHex)
              val cardSecondaryBg = com.example.familyos.ui.components.CardStylePaletteHelper.parseComposeColor(resolvedColors.secondaryBgHex)
              val cardBannerBg = com.example.familyos.ui.components.CardStylePaletteHelper.parseComposeColor(resolvedColors.bannerBgHex)
              val cardBorderCol = com.example.familyos.ui.components.CardStylePaletteHelper.parseComposeColor(resolvedColors.borderHex)
              val cardAccentCol = com.example.familyos.ui.components.CardStylePaletteHelper.parseComposeColor(resolvedColors.accentBadgeHex)
              val cardFontFamily = com.example.familyos.ui.components.CardStylePaletteHelper.resolveFontFamily(effectiveStyle.fontStyle)

              Card(
                modifier = Modifier
                  .fillMaxWidth()
                  .border(
                    width = when (effectiveStyle.borderStyle) {
                      com.example.familyos.model.CardBorderStyle.BOLD_SOLID -> 3.dp
                      com.example.familyos.model.CardBorderStyle.DOUBLE_CREST -> 2.dp
                      else -> 1.5.dp
                    },
                    color = cardBorderCol,
                    shape = RoundedCornerShape(16.dp)
                  )
                  .testTag("meal_board_card_${meal.id}"),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
              ) {
                Column {
                  // Styled & Colored Meal Board Card Header Banner with Decorative Pattern
                  val mealTitle = meal.customTitle.ifBlank { recipe?.title ?: "Planned Meal" }
                  Box(
                    modifier = Modifier
                      .fillMaxWidth()
                      .background(
                        androidx.compose.ui.graphics.Brush.linearGradient(
                          colors = listOf(cardPrimaryBg, cardSecondaryBg)
                        )
                      )
                  ) {
                    androidx.compose.foundation.Canvas(modifier = Modifier.matchParentSize()) {
                      drawCardDecorativePattern(
                        patternStyle = effectiveStyle.patternStyle,
                        patternColor = cardBorderCol.copy(alpha = 0.38f)
                      )
                    }

                    Row(
                      modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                      verticalAlignment = Alignment.CenterVertically
                    ) {
                      // Monogram Crest Badge
                      Box(
                        modifier = Modifier
                          .size(32.dp)
                          .clip(CircleShape)
                          .background(cardBannerBg)
                          .border(1.dp, cardBorderCol, CircleShape),
                        contentAlignment = Alignment.Center
                      ) {
                        Text(
                          text = effectiveStyle.monogram.ifBlank { "E&M" },
                          style = MaterialTheme.typography.labelSmall.copy(
                            color = Color.White,
                            fontFamily = cardFontFamily,
                            fontWeight = FontWeight.Bold
                          )
                        )
                      }

                      Spacer(modifier = Modifier.width(8.dp))

                      com.example.familyos.ui.components.RecipePhoto(
                        title = mealTitle,
                        photoUri = recipe?.photoUri.orEmpty(),
                        recipeId = recipe?.id.orEmpty(),
                        photoFileName = recipe?.photoFileName.orEmpty(),
                        photoSource = recipe?.photoSource.orEmpty(),
                        syncedPhotoData = recipe?.syncedPhotoData.orEmpty(),
                        modifier = Modifier
                          .size(if (metrics.isCompactNarrow) 46.dp else 54.dp)
                          .clip(
                            if (effectiveStyle.layoutStyle == com.example.familyos.model.CardLayoutStyle.CLASSIC_CIRCULAR) {
                              CircleShape
                            } else {
                              RoundedCornerShape(10.dp)
                            }
                          )
                          .border(
                            2.dp,
                            Color.White,
                            if (effectiveStyle.layoutStyle == com.example.familyos.model.CardLayoutStyle.CLASSIC_CIRCULAR) {
                              CircleShape
                            } else {
                              RoundedCornerShape(10.dp)
                            }
                          )
                          .clickable {
                            if (recipe != null) onSelectRecipeDetail(recipe) else onOpenCookbook()
                          },
                        contentScale = androidx.compose.ui.layout.ContentScale.Crop
                      )
                      Spacer(modifier = Modifier.width(8.dp))
                      Column(
                        modifier = Modifier
                          .weight(1f)
                          .clickable {
                            if (recipe != null) onSelectRecipeDetail(recipe) else onOpenCookbook()
                          }
                      ) {
                        Text(
                          text = mealTitle,
                          style = MaterialTheme.typography.titleMedium.copy(
                            color = Color.White,
                            fontFamily = cardFontFamily,
                            fontWeight = FontWeight.ExtraBold
                          ),
                          maxLines = 2,
                          overflow = TextOverflow.Ellipsis
                        )
                        if (recipe != null) {
                          Text(
                            text = "${recipe.cookTimeMinutes} min • ${meal.servings} srv • ${UnitConverter.formatPrice(recipe.estimatedCostCents)}",
                            style = MaterialTheme.typography.bodySmall.copy(
                              color = Color.White.copy(alpha = 0.88f)
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                          )
                        }
                      }
                      if (canEditOrDelete) {
                        Row(
                          verticalAlignment = Alignment.CenterVertically,
                          horizontalArrangement = Arrangement.spacedBy(0.dp)
                        ) {
                          // Customize Card Design & Color Button
                          IconButton(
                            onClick = {
                              val targetRec = recipe ?: Recipe(
                                id = "custom_${meal.id}",
                                title = mealTitle,
                                description = meal.notes,
                                category = com.example.familyos.model.RecipeCategory.DINNER,
                                prepTimeMinutes = 15,
                                cookTimeMinutes = 20,
                                servings = meal.servings,
                                cardStyle = effectiveStyle
                              )
                              designingMealAndRecipe = meal to targetRec
                            },
                            modifier = Modifier
                              .size(44.dp)
                              .testTag("btn_color_meal_${meal.id}")
                          ) {
                            Icon(
                              androidx.compose.material.icons.Icons.Default.Edit,
                              contentDescription = "Customize Card Design & Color",
                              tint = Color.White,
                              modifier = Modifier.size(18.dp)
                            )
                          }
                          // Swap button
                          IconButton(
                            onClick = {
                              val sourceMeal = swappingSourceMeal
                              if (sourceMeal == null) {
                                swappingSourceMeal = meal
                              } else if (sourceMeal.id != meal.id) {
                                onSwapMeals(sourceMeal, meal)
                                swappingSourceMeal = null
                              }
                            },
                            modifier = Modifier.size(44.dp)
                          ) {
                            Icon(
                              Icons.Default.SwapHoriz,
                              contentDescription = "Swap Meal",
                              tint = Color.White,
                              modifier = Modifier.size(18.dp)
                            )
                          }
                          // Delete button
                          IconButton(
                            onClick = { onDeleteMeal(meal.id) },
                            modifier = Modifier.size(44.dp)
                          ) {
                            Icon(
                              Icons.Default.Delete,
                              contentDescription = "Delete",
                              tint = Color(0xFFFFB4AB),
                              modifier = Modifier.size(18.dp)
                            )
                          }
                        }
                      }
                    }
                  }

                  Column(modifier = Modifier.padding(12.dp)) {
                    // Quick Color Swatch Bar on the Meal Card (Creator + Admin) or Ownership Lock Badge
                    if (canEditOrDelete) {
                      FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                      ) {
                        Row(
                          horizontalArrangement = Arrangement.spacedBy(6.dp),
                          verticalAlignment = Alignment.CenterVertically
                        ) {
                          Text(
                            text = "Color:",
                            style = MaterialTheme.typography.labelSmall.copy(
                              color = MaterialTheme.colorScheme.onSurfaceVariant,
                              fontWeight = FontWeight.Bold
                            )
                          )
                          listOf(
                            com.example.familyos.model.CardThemePreset.BOTANICAL_TEAL,
                            com.example.familyos.model.CardThemePreset.SAFFRON_SUNRISE,
                            com.example.familyos.model.CardThemePreset.SAGE_GARDEN,
                            com.example.familyos.model.CardThemePreset.TERRACOTTA_BISTRO,
                            com.example.familyos.model.CardThemePreset.BERRY_PLUM,
                            com.example.familyos.model.CardThemePreset.OCEAN_COBALT,
                            com.example.familyos.model.CardThemePreset.MIDNIGHT_SLATE
                          ).forEach { preset ->
                            val presetColor = com.example.familyos.ui.components.CardStylePaletteHelper.parseComposeColor(preset.primaryBgHex)
                            val isPresetSelected = resolvedColors.primaryBgHex.equals(preset.primaryBgHex, ignoreCase = true)
                            Box(
                              modifier = Modifier
                                .size(20.dp)
                                .clip(CircleShape)
                                .background(presetColor)
                                .border(
                                  width = if (isPresetSelected) 2.dp else 1.dp,
                                  color = if (isPresetSelected) MaterialTheme.colorScheme.onSurface else Color.LightGray,
                                  shape = CircleShape
                                )
                                .clickable {
                                  val updatedStyle = effectiveStyle.copy(
                                    preset = preset,
                                    primaryBgHex = "",
                                    secondaryBgHex = "",
                                    bannerBgHex = "",
                                    borderHex = "",
                                    accentBadgeHex = "",
                                    notePaperHex = ""
                                  )
                                  onSaveMeal(meal.copy(cardStyleOverride = updatedStyle.serialize()))
                                  if (recipe != null) {
                                    onSaveRecipe(recipe.copy(cardStyle = updatedStyle))
                                  }
                                }
                                .testTag("meal_${meal.id}_color_${preset.name}")
                            )
                          }
                        }

                        TextButton(
                          onClick = {
                            val targetRec = recipe ?: Recipe(
                              id = "custom_${meal.id}",
                              title = mealTitle,
                              description = meal.notes,
                              category = com.example.familyos.model.RecipeCategory.DINNER,
                              prepTimeMinutes = 15,
                              cookTimeMinutes = 20,
                              servings = meal.servings,
                              cardStyle = effectiveStyle
                            )
                            designingMealAndRecipe = meal to targetRec
                          },
                          contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp)
                        ) {
                          Text(
                            text = "Design Studio",
                            style = MaterialTheme.typography.labelSmall.copy(
                              color = cardPrimaryBg,
                              fontWeight = FontWeight.ExtraBold
                            )
                          )
                        }
                      }
                    } else {
                      OwnershipLockBadge(
                        createdByName = meal.createdByName,
                        canEditOrDelete = false
                      )
                    }

                    if (conflict?.hasConflict == true) {
                      Spacer(modifier = Modifier.height(6.dp))
                      AllergyAlertBanner(message = conflict.details)
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    // Smart Reminder Timing & Per-Meal Custom Lead Time Row
                    val timing = com.example.familyos.domain.GoogleCalendarConnector.calculateMealTiming(meal, recipe)
                    Column(
                      modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f))
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                      verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                      Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                      ) {
                        Text(
                          text = "🔔 Prep Alert: ${timing.reminderTimeFormatted} (${timing.leadMinutes}m lead) • Serve ${timing.servingTimeFormatted}",
                          style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                          )
                        )
                        if (meal.syncedToGoogleCalendar) {
                          Text(
                            text = "✓ In Calendar",
                            style = MaterialTheme.typography.labelSmall.copy(
                              color = MaterialTheme.colorScheme.primary,
                              fontWeight = FontWeight.ExtraBold
                            )
                          )
                        }
                      }

                      FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                      ) {
                        Row(
                          horizontalArrangement = Arrangement.spacedBy(4.dp),
                          verticalAlignment = Alignment.CenterVertically
                        ) {
                          Text(
                            text = "Lead:",
                            style = MaterialTheme.typography.labelSmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
                          )
                          listOf(15, 30, 45, 60, 120).forEach { mins ->
                            val isLeadSel = meal.reminderLeadMinutes == mins
                            Box(
                              modifier = Modifier
                                .heightIn(min = 32.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(
                                  if (isLeadSel) cardPrimaryBg
                                  else MaterialTheme.colorScheme.surface
                                )
                                .clickable {
                                  onSaveMeal(meal.copy(reminderLeadMinutes = mins, reminderEnabled = true))
                                }
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                                .testTag("meal_${meal.id}_lead_$mins"),
                              contentAlignment = Alignment.Center
                            ) {
                              Text(
                                text = if (mins >= 60) "${mins / 60}h" else "${mins}m",
                                style = MaterialTheme.typography.labelSmall.copy(
                                  fontWeight = FontWeight.Bold,
                                  color = if (isLeadSel) Color.White else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                              )
                            }
                          }
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                          TextButton(
                            onClick = {
                              com.example.familyos.domain.GoogleCalendarConnector.launchGoogleCalendarMealIntent(
                                context = context,
                                meal = meal,
                                recipe = recipe,
                                assignedCookName = cook?.name
                              )
                              onSaveMeal(meal.copy(syncedToGoogleCalendar = true))
                              onShowBanner("Opened Google Calendar reminder for $mealTitle!")
                            },
                            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp),
                            modifier = Modifier.testTag("btn_meal_google_calendar_${meal.id}")
                          ) {
                            Text(
                              text = "+ Google Calendar",
                              style = MaterialTheme.typography.labelSmall.copy(
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.ExtraBold
                              )
                            )
                          }

                          TextButton(
                            onClick = {
                              com.example.familyos.domain.FamilyNotificationHelper.postMealPrepNotification(
                                context = context,
                                meal = meal,
                                recipe = recipe
                              )
                              com.example.familyos.domain.FamilyNotificationHelper.scheduleMealAlarm(
                                context = context,
                                meal = meal,
                                recipe = recipe
                              )
                              onShowBanner("Sent & armed notification for $mealTitle (${timing.leadMinutes}m lead time)!")
                            },
                            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp),
                            modifier = Modifier.testTag("btn_meal_notify_${meal.id}")
                          ) {
                            Text(
                              text = "Notify",
                              style = MaterialTheme.typography.labelSmall.copy(
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.ExtraBold
                              )
                            )
                          }
                        }
                      }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    Row(
                      modifier = Modifier.fillMaxWidth(),
                      horizontalArrangement = Arrangement.SpaceBetween,
                      verticalAlignment = Alignment.CenterVertically
                    ) {
                      // Assigned cook avatar
                      Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                          modifier = Modifier
                            .size(16.dp)
                            .clip(CircleShape)
                            .background(
                              try {
                                Color(android.graphics.Color.parseColor(cook?.avatarColorHex ?: "#10B981"))
                              } catch (_: Exception) {
                                MintPrimary
                              }
                            )
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                          text = cook?.let { "Cook: ${it.name}" } ?: "Open cook duty",
                          style = MaterialTheme.typography.labelSmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
                        )
                      }

                      if (recipe != null) {
                        Button(
                          onClick = { onStartCooking(recipe, meal) },
                          contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                          shape = RoundedCornerShape(16.dp),
                          colors = androidx.compose.material3.ButtonDefaults.buttonColors(containerColor = cardAccentCol)
                        ) {
                          Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(14.dp), tint = Color.White)
                          Spacer(modifier = Modifier.width(4.dp))
                          Text("Cook", style = MaterialTheme.typography.labelSmall.copy(color = Color.White, fontWeight = FontWeight.Bold))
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

    // Floating Action Button to schedule meal (when Kitchen creation is allowed)
    if (canCreateKitchen) {
      FloatingActionButton(
        onClick = {
          addDialogTargetDate = selectedDate
          addDialogInitialMealType = MealType.DINNER
          showAddDialog = true
        },
        modifier = Modifier
          .align(Alignment.BottomEnd)
          .padding(16.dp)
          .testTag("fab_add_meal"),
        containerColor = MaterialTheme.colorScheme.primary,
        contentColor = MaterialTheme.colorScheme.onPrimary
      ) {
        Icon(Icons.Default.Add, contentDescription = "Schedule Meal")
      }
    }

    // Add Meal Dialog
    if (showAddDialog) {
      AddMealDialog(
        selectedDate = addDialogTargetDate,
        initialMealType = addDialogInitialMealType,
        recipes = recipes,
        familyMembers = familyMembers,
        onDismiss = { showAddDialog = false },
        onConfirm = { newMeal ->
          onSaveMeal(newMeal)
          showAddDialog = false
        }
      )
    }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AddMealDialog(
  selectedDate: String,
  initialMealType: MealType = MealType.DINNER,
  recipes: List<Recipe>,
  familyMembers: List<FamilyMember>,
  onDismiss: () -> Unit,
  onConfirm: (PlannedMeal) -> Unit
) {
  val context = androidx.compose.ui.platform.LocalContext.current
  val metrics = com.example.familyos.ui.components.rememberResponsiveMetrics()
  var selectedType by remember(initialMealType) { mutableStateOf(initialMealType) }
  var selectedRecipe by remember { mutableStateOf<Recipe?>(recipes.firstOrNull()) }
  var customTitle by remember { mutableStateOf("") }
  var selectedCook by remember { mutableStateOf<FamilyMember?>(familyMembers.firstOrNull()) }
  var servings by remember { mutableStateOf("4") }
  var servingTime by remember(initialMealType) {
    mutableStateOf(
      when (initialMealType) {
        MealType.BREAKFAST -> "08:00"
        MealType.LUNCH -> "12:30"
        MealType.DINNER -> "18:30"
        MealType.SNACK -> "15:30"
      }
    )
  }
  var reminderLeadMinutes by remember { mutableIntStateOf(30) }
  var addToGoogleCalendarOnSave by remember { mutableStateOf(false) }

  com.example.familyos.ui.components.AdaptiveFormDialog(
    onDismissRequest = onDismiss,
    title = "Schedule Meal for $selectedDate",
    subtitle = "Pick a recipe or custom dish, cook, and prep alert",
    footer = {
      com.example.familyos.ui.components.AdaptiveDialogActionFooter(
        cancelLabel = "Cancel",
        confirmLabel = "Save Meal",
        onCancel = onDismiss,
        onConfirm = {
          val title = customTitle.ifBlank { selectedRecipe?.title ?: "New Meal" }
          val newMeal = PlannedMeal(
            id = "meal_${UUID.randomUUID()}",
            dateString = selectedDate,
            mealType = selectedType,
            recipeId = selectedRecipe?.id,
            customTitle = title,
            servings = servings.toIntOrNull() ?: 4,
            assignedMemberId = selectedCook?.id,
            servingTime = servingTime,
            reminderLeadMinutes = reminderLeadMinutes,
            reminderEnabled = true,
            syncedToGoogleCalendar = addToGoogleCalendarOnSave
          )
          if (addToGoogleCalendarOnSave) {
            com.example.familyos.domain.GoogleCalendarConnector.launchGoogleCalendarMealIntent(
              context = context,
              meal = newMeal,
              recipe = selectedRecipe,
              assignedCookName = selectedCook?.name
            )
          }
          onConfirm(newMeal)
        }
      )
    }
  ) {

        // Meal Type Selector (auto-applies Smart Default Time)
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
          for (t in MealType.values()) {
            val isSel = t == selectedType
            Box(
              modifier = Modifier
                .weight(1f)
                .clip(RoundedCornerShape(8.dp))
                .background(if (isSel) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant)
                .clickable {
                  selectedType = t
                  servingTime = when (t) {
                    MealType.BREAKFAST -> "08:00"
                    MealType.LUNCH -> "12:30"
                    MealType.DINNER -> "18:30"
                    MealType.SNACK -> "15:30"
                  }
                }
                .padding(vertical = 8.dp),
              contentAlignment = Alignment.Center
            ) {
              Text(
                text = t.displayName.take(3),
                style = MaterialTheme.typography.labelSmall.copy(
                  fontWeight = FontWeight.Bold,
                  color = if (isSel) Color.White else MaterialTheme.colorScheme.onSurfaceVariant
                )
              )
            }
          }
        }

        // Recipe Picker
        Text(
          text = "Select from Cookbook (or type custom title):",
          style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold)
        )

        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          items(recipes) { rec ->
            val isSel = selectedRecipe?.id == rec.id
            Card(
              modifier = Modifier.clickable {
                selectedRecipe = rec
                customTitle = rec.title
              },
              shape = RoundedCornerShape(8.dp),
              colors = CardDefaults.cardColors(
                containerColor = if (isSel) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant
              )
            ) {
              Text(
                text = rec.title,
                style = MaterialTheme.typography.labelSmall.copy(
                  fontWeight = if (isSel) FontWeight.Bold else FontWeight.Normal
                ),
                modifier = Modifier.padding(8.dp)
              )
            }
          }
        }

        OutlinedTextField(
          value = customTitle,
          onValueChange = { customTitle = it },
          label = { Text("Meal Title") },
          modifier = Modifier.fillMaxWidth(),
          singleLine = true
        )

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          OutlinedTextField(
            value = servings,
            onValueChange = { servings = it },
            label = { Text("Servings") },
            modifier = Modifier.weight(1f),
            singleLine = true
          )
          OutlinedTextField(
            value = servingTime,
            onValueChange = { servingTime = it },
            label = { Text("Smart Time (HH:mm)") },
            modifier = Modifier.weight(1f),
            singleLine = true
          )
        }

        // Custom Per-Meal Reminder Lead Time Selector
        Text(
          text = "Reminder Lead Time (before prep starts):",
          style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold)
        )
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
          listOf(15, 30, 45, 60, 120).forEach { mins ->
            val isLeadSel = reminderLeadMinutes == mins
            Box(
              modifier = Modifier
                .weight(1f)
                .clip(RoundedCornerShape(8.dp))
                .background(if (isLeadSel) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant)
                .clickable { reminderLeadMinutes = mins }
                .padding(vertical = 6.dp),
              contentAlignment = Alignment.Center
            ) {
              Text(
                text = if (mins >= 60) "${mins / 60}h" else "${mins}m",
                style = MaterialTheme.typography.labelSmall.copy(
                  fontWeight = FontWeight.Bold,
                  color = if (isLeadSel) Color.White else MaterialTheme.colorScheme.onSurfaceVariant
                )
              )
            }
          }
        }

        // Assigned Cook
        Text(
          text = "Assigned Cook:",
          style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold)
        )
        FlowRow(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
          for (member in familyMembers) {
            val isSel = selectedCook?.id == member.id
            Box(
              modifier = Modifier
                .clip(RoundedCornerShape(12.dp))
                .background(if (isSel) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant)
                .clickable { selectedCook = member }
                .padding(horizontal = 10.dp, vertical = 6.dp)
            ) {
              Text(
                text = member.name,
                style = MaterialTheme.typography.labelSmall.copy(
                  color = if (isSel) Color.White else MaterialTheme.colorScheme.onSurfaceVariant
                )
              )
            }
          }
        }

        // Toggle to also open in Google Calendar on save
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(com.example.ui.theme.adaptiveSlateAccent().copy(alpha = 0.12f))
            .clickable { addToGoogleCalendarOnSave = !addToGoogleCalendarOnSave }
            .padding(horizontal = 12.dp, vertical = 8.dp),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically
        ) {
          Text(
            text = "Also open Google Calendar reminder on save",
            style = MaterialTheme.typography.labelSmall.copy(
              color = com.example.ui.theme.adaptiveSlateAccent(),
              fontWeight = FontWeight.Bold
            )
          )
          Text(
            text = if (addToGoogleCalendarOnSave) "ON" else "OFF",
            style = MaterialTheme.typography.labelSmall.copy(
              color = com.example.ui.theme.adaptiveSlateAccent(),
              fontWeight = FontWeight.ExtraBold
            )
          )
        }

  }
}
