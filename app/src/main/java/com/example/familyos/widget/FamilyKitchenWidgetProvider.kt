package com.example.familyos.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.view.View
import android.widget.RemoteViews
import com.example.MainActivity
import com.example.R
import com.example.familyos.data.local.AppDatabase
import com.example.familyos.data.local.SettingsStorageManager
import com.example.familyos.data.repository.MealPlanningRepository
import com.example.familyos.domain.AppBrandingController
import com.example.familyos.model.AppBrandingConfig
import com.example.familyos.model.GovernancePolicySerializer
import com.example.familyos.model.PlannedMeal
import com.example.familyos.model.Recipe
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class WidgetSnapshotData(
  val householdName: String,
  val dateSubtitle: String,
  val todayMeals: List<PlannedMeal>,
  val recipesMap: Map<String, Recipe>,
  val unpurchasedGroceryCount: Int,
  val appBranding: AppBrandingConfig = AppBrandingConfig()
)

sealed interface WidgetPinResult {
  data object PromptLaunched : WidgetPinResult
  data object UnsupportedLauncher : WidgetPinResult
}

object WidgetPinHelper {
  fun canRequestPin(context: Context): Boolean {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return false
    val manager = context.getSystemService(AppWidgetManager::class.java) ?: return false
    return runCatching { manager.isRequestPinAppWidgetSupported }.getOrDefault(false)
  }

  fun requestPin(context: Context): WidgetPinResult =
    requestPinProvider(context, FamilyKitchenWidgetProvider::class.java)

  fun requestPinProvider(
    context: Context,
    providerClass: Class<out AppWidgetProvider>
  ): WidgetPinResult {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
      val manager = context.getSystemService(AppWidgetManager::class.java)
      if (manager != null && runCatching { manager.isRequestPinAppWidgetSupported }.getOrDefault(false)) {
        val provider = ComponentName(context, providerClass)
        val launched = runCatching {
          manager.requestPinAppWidget(provider, null, null)
        }.getOrDefault(false)
        if (launched) return WidgetPinResult.PromptLaunched
      }
    }
    return WidgetPinResult.UnsupportedLauncher
  }
}

object WidgetUpdateDispatcher {
  fun refreshAll(context: Context) {
    FinanceWidgetUpdater.refreshAll(context)
    runCatching {
      val appContext = context.applicationContext
      val manager = AppWidgetManager.getInstance(appContext)
      val component = ComponentName(appContext, FamilyKitchenWidgetProvider::class.java)
      val appWidgetIds = manager.getAppWidgetIds(component)
      if (appWidgetIds.isEmpty()) return

      CoroutineScope(Dispatchers.IO).launch {
        runCatching {
          val data = FamilyKitchenWidgetProvider.loadWidgetSnapshot(appContext)
          appWidgetIds.forEach { widgetId ->
            val views = FamilyKitchenWidgetProvider.buildRemoteViews(appContext, data)
            manager.updateAppWidget(widgetId, views)
          }
        }
      }
    }
  }
}

class FamilyKitchenWidgetProvider : AppWidgetProvider() {

  override fun onUpdate(
    context: Context,
    appWidgetManager: AppWidgetManager,
    appWidgetIds: IntArray
  ) {
    if (appWidgetIds.isEmpty()) return
    val pendingResult = goAsync()
    CoroutineScope(Dispatchers.IO).launch {
      try {
        val data = loadWidgetSnapshot(context.applicationContext)
        appWidgetIds.forEach { widgetId ->
          val views = buildRemoteViews(context.applicationContext, data)
          appWidgetManager.updateAppWidget(widgetId, views)
        }
      } catch (_: Exception) {
      } finally {
        pendingResult.finish()
      }
    }
  }

  override fun onReceive(context: Context, intent: Intent) {
    super.onReceive(context, intent)
    if (intent.action == ACTION_REFRESH_WIDGET) {
      val appWidgetManager = AppWidgetManager.getInstance(context)
      val ids = appWidgetManager.getAppWidgetIds(
        ComponentName(context, FamilyKitchenWidgetProvider::class.java)
      )
      if (ids.isNotEmpty()) {
        onUpdate(context, appWidgetManager, ids)
      }
    }
  }

  companion object {
    const val ACTION_REFRESH_WIDGET = "com.example.familyos.widget.ACTION_REFRESH_WIDGET"

    suspend fun loadWidgetSnapshot(context: Context): WidgetSnapshotData {
      val repo = MealPlanningRepository(AppDatabase.getDatabase(context))
      repo.initializeSeedDataIfNeeded()

      val todayIso = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
      val todayLabel = SimpleDateFormat("EEE, MMM d", Locale.US).format(Date())

      val allMeals = repo.allPlannedMeals.first()
      val recipesMap = repo.allRecipes.first().associateBy { it.id }
      val groceries = repo.allGroceryItems.first()
      val unpurchasedCount = groceries.count { !it.isPurchased }

      val todayMeals = allMeals
        .filter { it.dateString == todayIso }
        .sortedWith(compareBy<PlannedMeal> { it.mealType.ordinal }.thenBy { it.servingTime })
        .take(3)

      val branding = runCatching {
        val policyJson = SettingsStorageManager(context).getCurrentBundle().permissionsPolicyJson
        if (policyJson.isNotBlank()) {
          GovernancePolicySerializer.fromJson(policyJson).appBranding.sanitized()
        } else {
          AppBrandingController.getCachedBranding(context)
        }
      }.getOrElse { AppBrandingController.getCachedBranding(context) }

      val prefs = runCatching {
        context.getSharedPreferences("familyos_auth_prefs", Context.MODE_PRIVATE)
      }.getOrNull()
      val storedHouseholdName = (prefs?.all?.entries
        ?.firstOrNull { it.key.startsWith("household_name_") }
        ?.value as? String)?.trim().orEmpty()

      val hasCustomAppName = branding.appName.isNotBlank() &&
        !branding.effectiveAppName.equals(AppBrandingConfig.DEFAULT_APP_NAME, ignoreCase = true)
      val resolvedTitle = when {
        hasCustomAppName -> branding.effectiveAppName
        storedHouseholdName.isNotBlank() -> storedHouseholdName
        else -> branding.effectiveAppName
      }
      val subtitlePrefix = if (
        hasCustomAppName &&
        storedHouseholdName.isNotBlank() &&
        !storedHouseholdName.equals(branding.effectiveAppName, ignoreCase = true)
      ) {
        "$storedHouseholdName • $todayLabel"
      } else {
        "$todayLabel • Today's Table"
      }

      return WidgetSnapshotData(
        householdName = resolvedTitle,
        dateSubtitle = subtitlePrefix,
        todayMeals = todayMeals,
        recipesMap = recipesMap,
        unpurchasedGroceryCount = unpurchasedCount,
        appBranding = branding
      )
    }

    fun buildRemoteViews(
      context: Context,
      data: WidgetSnapshotData
    ): RemoteViews {
      val views = RemoteViews(context.packageName, R.layout.widget_family_kitchen)

      val titleText = data.householdName.ifBlank { data.appBranding.effectiveAppName }
      views.setTextViewText(R.id.widget_household_title, titleText)
      views.setTextViewText(R.id.widget_date_subtitle, data.dateSubtitle)
      if (data.appBranding.hasCustomPhoto) {
        val rawLogo = AppBrandingController.loadBestLogoBitmap(context, data.appBranding, preferHighRes = false)
        val circularLogo = rawLogo?.let {
          try {
            AppBrandingController.createCircularLogoBitmap(it, 96)
          } finally {
            it.recycle()
          }
        }
        if (circularLogo != null) {
          views.setImageViewBitmap(R.id.widget_household_logo, circularLogo)
        } else {
          views.setImageViewResource(R.id.widget_household_logo, R.mipmap.ic_launcher)
        }
      } else {
        views.setImageViewResource(R.id.widget_household_logo, R.mipmap.ic_launcher)
      }
      val badgeText = if (data.unpurchasedGroceryCount == 0) {
        "All stocked"
      } else {
        "${data.unpurchasedGroceryCount} needed"
      }
      views.setTextViewText(R.id.widget_grocery_badge, badgeText)

      // Bind up to 3 meal rows or empty state
      val rowIds = listOf(
        Triple(R.id.widget_meal_row_1, R.id.widget_meal_1_meta, R.id.widget_meal_1_title) to R.id.widget_meal_1_status,
        Triple(R.id.widget_meal_row_2, R.id.widget_meal_2_meta, R.id.widget_meal_2_title) to R.id.widget_meal_2_status,
        Triple(R.id.widget_meal_row_3, R.id.widget_meal_3_meta, R.id.widget_meal_3_title) to R.id.widget_meal_3_status
      )

      if (data.todayMeals.isEmpty()) {
        views.setViewVisibility(R.id.widget_empty_meals_state, View.VISIBLE)
        rowIds.forEach { (triple, _) ->
          views.setViewVisibility(triple.first, View.GONE)
        }
      } else {
        views.setViewVisibility(R.id.widget_empty_meals_state, View.GONE)
        rowIds.forEachIndexed { index, (triple, statusId) ->
          val meal = data.todayMeals.getOrNull(index)
          if (meal == null) {
            views.setViewVisibility(triple.first, View.GONE)
          } else {
            val recipe = meal.recipeId?.let { data.recipesMap[it] }
            val title = meal.customTitle.ifBlank { recipe?.title ?: "Planned Meal" }
            val meta = "${meal.mealType.displayName.uppercase(Locale.US)} • ${meal.servingTime}"
            views.setViewVisibility(triple.first, View.VISIBLE)
            views.setTextViewText(triple.second, meta)
            views.setTextViewText(triple.third, title)
            views.setTextViewText(statusId, meal.prepStatus.displayName)
            val rowLink = if (recipe != null) "familyos://recipe/${recipe.id}" else "familyos://calendar"
            views.setOnClickPendingIntent(
              triple.first,
              deepLinkPendingIntent(context, rowLink, 5100 + index)
            )
          }
        }
      }

      // Click intents
      views.setOnClickPendingIntent(
        R.id.widget_header_open_app,
        deepLinkPendingIntent(context, "familyos://today", 5001)
      )
      views.setOnClickPendingIntent(
        R.id.widget_empty_meals_state,
        deepLinkPendingIntent(context, "familyos://calendar", 5002)
      )
      views.setOnClickPendingIntent(
        R.id.widget_grocery_badge,
        deepLinkPendingIntent(context, "familyos://grocery", 5003)
      )
      views.setOnClickPendingIntent(
        R.id.widget_action_calendar,
        deepLinkPendingIntent(context, "familyos://calendar", 5004)
      )
      views.setOnClickPendingIntent(
        R.id.widget_action_shop,
        deepLinkPendingIntent(context, "familyos://grocery", 5005)
      )
      views.setOnClickPendingIntent(
        R.id.widget_action_pantry,
        deepLinkPendingIntent(context, "familyos://inventory", 5006)
      )
      views.setOnClickPendingIntent(
        R.id.widget_action_import,
        deepLinkPendingIntent(context, "familyos://importer", 5007)
      )

      val refreshIntent = Intent(context, FamilyKitchenWidgetProvider::class.java).apply {
        action = ACTION_REFRESH_WIDGET
      }
      val refreshPending = PendingIntent.getBroadcast(
        context,
        5099,
        refreshIntent,
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
      )
      views.setOnClickPendingIntent(R.id.widget_btn_refresh, refreshPending)

      return views
    }

    private fun deepLinkPendingIntent(
      context: Context,
      uriString: String,
      requestCode: Int
    ): PendingIntent {
      val intent = Intent(context, MainActivity::class.java).apply {
        action = Intent.ACTION_VIEW
        data = Uri.parse(uriString)
        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
      }
      return PendingIntent.getActivity(
        context,
        requestCode,
        intent,
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
      )
    }
  }
}
