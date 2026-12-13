package com.example.familyos.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.familyos.domain.suspendRunCatching
import com.example.familyos.model.AppMoodTheme
import com.example.familyos.model.AppSettings
import com.example.familyos.model.CalendarSyncModulePreferences
import com.example.familyos.model.DeviceNotificationPreferences
import com.example.familyos.model.EmailRecipientPreset
import com.example.familyos.model.EmailRecipientPresetSerializer
import com.example.familyos.model.FoodBudget
import com.example.familyos.model.MealBoardCardStyle
import com.example.familyos.model.MeasurementSystemPreference
import com.example.familyos.model.ReminderSettings
import com.example.familyos.model.ThemeModePreference
import com.example.familyos.model.UiDesignEdition
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.io.IOException

private val Context.familySettingsDataStore: DataStore<Preferences> by preferencesDataStore(
  name = "familyos_settings_datastore"
)

data class PersistedSettingsBundle(
  val appSettings: AppSettings = AppSettings(),
  val reminderSettings: ReminderSettings = ReminderSettings(),
  val foodBudget: FoodBudget = FoodBudget(),
  val lastBackupTimestampMillis: Long = 0L,
  val deviceNotificationPrefs: DeviceNotificationPreferences = DeviceNotificationPreferences(),
  val permissionsPolicyJson: String = "{}",
  val appliedResetEpochMillis: Long = 0L,
  val handledLauncherIconRevision: Long = 0L,
  val activeLocalAccountId: String = "",
  val activityClearedBeforeMillis: Long = 0L,
  val printCenterInkMode: String = "COLOR",
  val printCenterPaperSize: String = "A4",
  val printCenterDateWindowDays: Int = 30,
  val printCenterIncludeBranding: Boolean = true,
  val printCenterSelectedSheetsCsv: String = "",
  val calendarSyncPrefs: CalendarSyncModulePreferences = CalendarSyncModulePreferences(),
  val emailRecipientPresets: List<EmailRecipientPreset> = EmailRecipientPresetSerializer.defaultPresets()
)

class SettingsStorageManager(context: Context) {
  private val appContext = context.applicationContext
  private val dataStore = appContext.familySettingsDataStore

  private object Keys {
    // AppSettings
    val THEME_MODE = stringPreferencesKey("app_theme_mode")
    val DESIGN_EDITION = stringPreferencesKey("app_design_edition")
    val MOOD_THEME = stringPreferencesKey("app_mood_theme")
    val FONT_SCALE = floatPreferencesKey("app_font_scale")
    val MEASUREMENT_SYSTEM = stringPreferencesKey("app_measurement_system")
    val AUTO_CONVERT_UNITS = booleanPreferencesKey("app_auto_convert_units")
    val CURRENCY_SYMBOL = stringPreferencesKey("app_currency_symbol")
    val DEFAULT_MIN_STOCK = doublePreferencesKey("app_default_min_stock")
    val DEFAULT_CARD_STYLE = stringPreferencesKey("app_default_card_style")
    val PRINT_INVENTORY_GROUPED = booleanPreferencesKey("app_print_inventory_grouped")
    val PRINT_SHOPPING_SCOPE = intPreferencesKey("app_print_shopping_scope")
    val PRINT_INCLUDE_PRICES = booleanPreferencesKey("app_print_include_prices")
    val PRINT_INCLUDE_PHOTOS = booleanPreferencesKey("app_print_include_photos")
    // Chores, Wardrobe & Body Care Rules
    val CHORES_REQUIRE_APPROVAL = booleanPreferencesKey("app_chores_require_approval")
    val AUTO_GENERATE_MEAL_CHORES = booleanPreferencesKey("app_auto_generate_meal_chores")
    val CHORE_STREAK_BONUS = booleanPreferencesKey("app_chore_streak_bonus")
    val WARDROBE_DEFAULT_MAX_WEARS = intPreferencesKey("app_wardrobe_default_max_wears")
    val WARDROBE_AUTO_LAUNDRY_CHORE = booleanPreferencesKey("app_wardrobe_auto_laundry_chore")
    val WARDROBE_DEFAULT_PRIVATE = booleanPreferencesKey("app_wardrobe_default_private")
    val BODY_CARE_EXPIRY_WARN_DAYS = intPreferencesKey("app_body_care_expiry_warn_days")
    val BODY_CARE_AUTO_REFILLS = booleanPreferencesKey("app_body_care_auto_refills")
    val BODY_CARE_DEFAULT_PRIVATE = booleanPreferencesKey("app_body_care_default_private")
    val CUSTOM_ACCOUNT_AVATAR_URI = stringPreferencesKey("app_custom_account_avatar_uri")
    val SIDEBAR_PINNED_IDS_CSV = stringPreferencesKey("app_sidebar_pinned_ids_csv")
    val SIDEBAR_COLLAPSED_GROUPS_CSV = stringPreferencesKey("app_sidebar_collapsed_groups_csv")
    val SIDEBAR_COMPACT_RAIL_MODE = booleanPreferencesKey("app_sidebar_compact_rail_mode")
    val SIDEBAR_SELECTED_CATEGORIES_CSV = stringPreferencesKey("app_sidebar_selected_categories_csv")
    val DESKTOP_COMPACT_DENSITY = booleanPreferencesKey("app_desktop_compact_density")
    val SHOW_KEYBOARD_SHORTCUT_HINTS = booleanPreferencesKey("app_show_keyboard_shortcut_hints")

    // ReminderSettings
    val REM_MEAL_ENABLED = booleanPreferencesKey("rem_meal_enabled")
    val REM_EXPIRY_ENABLED = booleanPreferencesKey("rem_expiry_enabled")
    val REM_GROCERY_ENABLED = booleanPreferencesKey("rem_grocery_enabled")
    val REM_BREAKFAST_TIME = stringPreferencesKey("rem_breakfast_time")
    val REM_LUNCH_TIME = stringPreferencesKey("rem_lunch_time")
    val REM_DINNER_TIME = stringPreferencesKey("rem_dinner_time")
    val REM_SNACK_TIME = stringPreferencesKey("rem_snack_time")
    val REM_MEAL_LEAD_MIN = intPreferencesKey("rem_meal_lead_min")
    val REM_EXPIRY_WARN_HRS = intPreferencesKey("rem_expiry_warn_hrs")
    val REM_GROCERY_DAY = stringPreferencesKey("rem_grocery_day")
    val REM_GROCERY_TIME = stringPreferencesKey("rem_grocery_time")
    val REM_AUTO_SYNC_CALENDAR = booleanPreferencesKey("rem_auto_sync_calendar")
    val REM_CHORE_ENABLED = booleanPreferencesKey("rem_chore_enabled")
    val REM_CHORE_DIGEST_TIME = stringPreferencesKey("rem_chore_digest_time")
    val REM_WARDROBE_WASH_ENABLED = booleanPreferencesKey("rem_wardrobe_wash_enabled")
    val REM_BODY_CARE_ENABLED = booleanPreferencesKey("rem_body_care_enabled")
    val REM_BODY_MORNING_TIME = stringPreferencesKey("rem_body_morning_time")
    val REM_BODY_EVENING_TIME = stringPreferencesKey("rem_body_evening_time")
    val REM_RELATIONSHIP_ENABLED = booleanPreferencesKey("rem_relationship_enabled")
    val REM_RELATIONSHIP_LEAD_DAYS = intPreferencesKey("rem_relationship_lead_days")
    val REM_CALENDAR_EVENTS_ENABLED = booleanPreferencesKey("rem_calendar_events_enabled")
    val REM_CALENDAR_EVENTS_LEAD_MIN = intPreferencesKey("rem_calendar_events_lead_min")
    val REM_MAINTENANCE_ENABLED = booleanPreferencesKey("rem_maintenance_enabled")
    val REM_BUDGET_ALERTS_ENABLED = booleanPreferencesKey("rem_budget_alerts_enabled")
    val REM_BUDGET_THRESHOLD_PCT = intPreferencesKey("rem_budget_threshold_pct")

    // FoodBudget
    val BUDGET_WEEKLY_CENTS = intPreferencesKey("budget_weekly_cents")
    val BUDGET_MONTHLY_CENTS = intPreferencesKey("budget_monthly_cents")
    val BUDGET_CURRENCY = stringPreferencesKey("budget_currency")
    val BUDGET_ANNUAL_GIFT_CENTS = intPreferencesKey("budget_annual_gift_cents")

    // Backup & Alert Metadata
    val LAST_BACKUP_MILLIS = longPreferencesKey("meta_last_backup_millis")
    val LAST_DAILY_DIGEST_DATE = stringPreferencesKey("meta_last_daily_digest_date")

    // Device-Local Notification Preferences
    val DEV_NOTIF_QUIET_ENABLED = booleanPreferencesKey("dev_notif_quiet_enabled")
    val DEV_NOTIF_QUIET_START = stringPreferencesKey("dev_notif_quiet_start")
    val DEV_NOTIF_QUIET_END = stringPreferencesKey("dev_notif_quiet_end")
    val DEV_NOTIF_ALLOW_URGENT = booleanPreferencesKey("dev_notif_allow_urgent")
    val DEV_NOTIF_ALLOW_FINANCE_URGENT = booleanPreferencesKey("dev_notif_allow_finance_urgent")
    val DEV_NOTIF_MY_TASKS_ONLY = booleanPreferencesKey("dev_notif_my_tasks_only")
    val DEV_NOTIF_ACTIVE_MEMBER_ID = stringPreferencesKey("dev_notif_active_member_id")
    val DEV_NOTIF_ACTIVE_MEMBER_NAME = stringPreferencesKey("dev_notif_active_member_name")
    val DEV_NOTIF_SNOOZE_MINUTES = intPreferencesKey("dev_notif_snooze_minutes")
    val DEV_NOTIF_KITCHEN_ENABLED = booleanPreferencesKey("dev_notif_kitchen_enabled")
    val DEV_NOTIF_CALENDAR_ENABLED = booleanPreferencesKey("dev_notif_calendar_enabled")
    val DEV_NOTIF_CHORE_ENABLED = booleanPreferencesKey("dev_notif_chore_enabled")
    val DEV_NOTIF_MAINTENANCE_ENABLED = booleanPreferencesKey("dev_notif_maintenance_enabled")
    val DEV_NOTIF_WARDROBE_ENABLED = booleanPreferencesKey("dev_notif_wardrobe_enabled")
    val DEV_NOTIF_BODY_CARE_ENABLED = booleanPreferencesKey("dev_notif_body_care_enabled")
    val DEV_NOTIF_RELATIONSHIP_ENABLED = booleanPreferencesKey("dev_notif_relationship_enabled")
    val DEV_NOTIF_BUDGET_ENABLED = booleanPreferencesKey("dev_notif_budget_enabled")
    val DEV_NOTIF_FINANCE_BILLS_ENABLED = booleanPreferencesKey("dev_notif_finance_bills_enabled")
    val DEV_NOTIF_FINANCE_FORESIGHT_ENABLED = booleanPreferencesKey("dev_notif_finance_foresight_enabled")
    val DEV_NOTIF_HOME_BANK_ENABLED = booleanPreferencesKey("dev_notif_home_bank_enabled")
    val DEV_NOTIF_BRIEFING_ENABLED = booleanPreferencesKey("dev_notif_briefing_enabled")
    val DEV_NOTIF_HOUSEHOLD_ENABLED = booleanPreferencesKey("dev_notif_household_enabled")
    val DEV_NOTIF_MORNING_BRIEFING_ENABLED = booleanPreferencesKey("dev_notif_morning_briefing_enabled")
    val DEV_NOTIF_MORNING_BRIEFING_TIME = stringPreferencesKey("dev_notif_morning_briefing_time")
    val DEV_NOTIF_EVENING_BRIEFING_ENABLED = booleanPreferencesKey("dev_notif_evening_briefing_enabled")
    val DEV_NOTIF_EVENING_BRIEFING_TIME = stringPreferencesKey("dev_notif_evening_briefing_time")
    val DEV_NOTIF_INCLUDE_FINANCE_PULSE = booleanPreferencesKey("dev_notif_include_finance_pulse")
    val DEV_NOTIF_WEEKLY_EMAIL_ENABLED = booleanPreferencesKey("dev_notif_weekly_email_enabled")
    val DEV_NOTIF_WEEKLY_EMAIL_DAY = stringPreferencesKey("dev_notif_weekly_email_day")
    val DEV_NOTIF_WEEKLY_EMAIL_TIME = stringPreferencesKey("dev_notif_weekly_email_time")
    val DEV_NOTIF_LOW_CASH_FLOOR_CENTS = longPreferencesKey("dev_notif_low_cash_floor_cents")
    val DEV_NOTIF_CREDIT_UTIL_PCT = intPreferencesKey("dev_notif_credit_util_pct")
    val DEV_NOTIF_RUNWAY_MONTHS = floatPreferencesKey("dev_notif_runway_months")
    val DEV_NOTIF_BILL_SPIKE_MULT = floatPreferencesKey("dev_notif_bill_spike_mult")
    val DEV_NOTIF_BILL_LEAD_DAYS = intPreferencesKey("dev_notif_bill_lead_days")

    // Household Permissions & Reset Sync Epoch
    val PERMISSIONS_POLICY_JSON = stringPreferencesKey("gov_permissions_policy_json")
    val APPLIED_RESET_EPOCH_MILLIS = longPreferencesKey("gov_applied_reset_epoch_millis")
    val HANDLED_LAUNCHER_ICON_REVISION = longPreferencesKey("gov_handled_launcher_icon_revision")
    val ACTIVE_LOCAL_ACCOUNT_ID = stringPreferencesKey("auth_active_local_account_id")
    val ACTIVITY_CLEARED_BEFORE_MILLIS = longPreferencesKey("activity_cleared_before_millis")

    // Print Center Device Preferences
    val PRINT_CENTER_INK_MODE = stringPreferencesKey("print_center_ink_mode")
    val PRINT_CENTER_PAPER_SIZE = stringPreferencesKey("print_center_paper_size")
    val PRINT_CENTER_DATE_WINDOW_DAYS = intPreferencesKey("print_center_date_window_days")
    val PRINT_CENTER_INCLUDE_BRANDING = booleanPreferencesKey("print_center_include_branding")
    val PRINT_CENTER_SELECTED_SHEETS_CSV = stringPreferencesKey("print_center_selected_sheets_csv")

    // Two-Way Calendar Sync & Email Recipient Presets
    val CAL_SYNC_SELECTED_ID = longPreferencesKey("cal_sync_selected_id")
    val CAL_SYNC_SELECTED_NAME = stringPreferencesKey("cal_sync_selected_name")
    val CAL_SYNC_EVENTS = booleanPreferencesKey("cal_sync_events")
    val CAL_SYNC_MEALS = booleanPreferencesKey("cal_sync_meals")
    val CAL_SYNC_RELATIONSHIPS = booleanPreferencesKey("cal_sync_relationships")
    val CAL_SYNC_MAINTENANCE = booleanPreferencesKey("cal_sync_maintenance")
    val CAL_SYNC_CHORES = booleanPreferencesKey("cal_sync_chores")
    val CAL_SYNC_GROCERY = booleanPreferencesKey("cal_sync_grocery")
    val CAL_SYNC_TWO_WAY_IMPORT = booleanPreferencesKey("cal_sync_two_way_import")
    val CAL_SYNC_IMPORT_WINDOW_DAYS = intPreferencesKey("cal_sync_import_window_days")
    val CAL_SYNC_LAST_SYNCED_MILLIS = longPreferencesKey("cal_sync_last_synced_millis")
    val CAL_SYNC_LAST_IMPORTED_COUNT = intPreferencesKey("cal_sync_last_imported_count")
    val EMAIL_RECIPIENT_PRESETS_JSON = stringPreferencesKey("email_recipient_presets_json")
  }

  private fun readLegacyMeasurementSystem(): MeasurementSystemPreference? {
    val raw = runCatching {
      appContext.getSharedPreferences("familyos_auth_prefs", Context.MODE_PRIVATE)
        .getString("measurement_system", null)
    }.getOrNull() ?: return null
    return MeasurementSystemPreference.entries.firstOrNull { it.name == raw }
  }

  val settingsFlow: Flow<PersistedSettingsBundle> = dataStore.data
    .catch { exception ->
      if (exception is IOException) {
        emit(emptyPreferences())
      } else {
        throw exception
      }
    }
    .map { prefs -> mapPreferencesToBundle(prefs) }

  suspend fun getCurrentBundle(): PersistedSettingsBundle {
    val prefs = suspendRunCatching { dataStore.data.first() }.getOrElse { emptyPreferences() }
    val bundle = mapPreferencesToBundle(prefs)
    runCatching {
      val branding = com.example.familyos.model.GovernancePolicySerializer
        .fromJson(bundle.permissionsPolicyJson)
        .appBranding
        .sanitized()
      com.example.familyos.domain.AppBrandingController.cacheBranding(appContext, branding)
    }
    return bundle
  }

  suspend fun saveAppSettings(settings: AppSettings) {
    dataStore.edit { prefs ->
      writeAppSettings(prefs, settings)
    }
    runCatching {
      appContext.getSharedPreferences("familyos_auth_prefs", Context.MODE_PRIVATE)
        .edit()
        .putString("measurement_system", settings.measurementSystem.name)
        .apply()
    }
  }

  suspend fun saveReminderSettings(settings: ReminderSettings) {
    dataStore.edit { prefs ->
      writeReminderSettings(prefs, settings)
    }
  }

  suspend fun saveFoodBudget(budget: FoodBudget) {
    dataStore.edit { prefs ->
      writeFoodBudget(prefs, budget)
    }
  }

  suspend fun saveAllSettings(
    appSettings: AppSettings,
    reminderSettings: ReminderSettings,
    foodBudget: FoodBudget
  ) {
    dataStore.edit { prefs ->
      writeAppSettings(prefs, appSettings)
      writeReminderSettings(prefs, reminderSettings)
      writeFoodBudget(prefs, foodBudget)
    }
    runCatching {
      appContext.getSharedPreferences("familyos_auth_prefs", Context.MODE_PRIVATE)
        .edit()
        .putString("measurement_system", appSettings.measurementSystem.name)
        .apply()
    }
  }

  suspend fun saveLastBackupTimestamp(timestampMillis: Long) {
    dataStore.edit { prefs ->
      prefs[Keys.LAST_BACKUP_MILLIS] = timestampMillis
    }
  }

  suspend fun getLastDailyDigestDate(): String? {
    val prefs = suspendRunCatching { dataStore.data.first() }.getOrNull() ?: return null
    return prefs[Keys.LAST_DAILY_DIGEST_DATE]
  }

  suspend fun setLastDailyDigestDate(dateString: String) {
    dataStore.edit { prefs ->
      prefs[Keys.LAST_DAILY_DIGEST_DATE] = dateString
    }
  }

  suspend fun saveDeviceNotificationPrefs(notifPrefs: DeviceNotificationPreferences) {
    dataStore.edit { prefs ->
      writeDeviceNotificationPrefs(prefs, notifPrefs)
    }
  }

  suspend fun saveActiveFilterMember(memberId: String, memberName: String) {
    dataStore.edit { prefs ->
      prefs[Keys.DEV_NOTIF_ACTIVE_MEMBER_ID] = memberId
      prefs[Keys.DEV_NOTIF_ACTIVE_MEMBER_NAME] = memberName
    }
  }

  suspend fun savePermissionsPolicyJson(policyJson: String) {
    dataStore.edit { prefs ->
      prefs[Keys.PERMISSIONS_POLICY_JSON] = policyJson
    }
    runCatching {
      val branding = com.example.familyos.model.GovernancePolicySerializer
        .fromJson(policyJson)
        .appBranding
        .sanitized()
      com.example.familyos.domain.AppBrandingController.cacheBranding(appContext, branding)
    }
  }

  suspend fun saveAppliedResetEpochMillis(epochMillis: Long) {
    dataStore.edit { prefs ->
      prefs[Keys.APPLIED_RESET_EPOCH_MILLIS] = epochMillis
    }
  }

  suspend fun saveHandledLauncherIconRevision(revision: Long) {
    dataStore.edit { prefs ->
      prefs[Keys.HANDLED_LAUNCHER_ICON_REVISION] = revision.coerceAtLeast(0L)
    }
  }

  suspend fun saveActiveLocalAccountId(accountId: String) {
    dataStore.edit { prefs ->
      prefs[Keys.ACTIVE_LOCAL_ACCOUNT_ID] = accountId.trim()
    }
  }

  suspend fun saveActivityClearedBeforeMillis(epochMillis: Long) {
    dataStore.edit { prefs ->
      prefs[Keys.ACTIVITY_CLEARED_BEFORE_MILLIS] = epochMillis.coerceAtLeast(0L)
    }
  }

  suspend fun savePrintCenterPreferences(
    inkModeName: String,
    paperSizeName: String,
    dateWindowDays: Int,
    includeBrandingHeader: Boolean,
    selectedSheetsCsv: String
  ) {
    dataStore.edit { prefs ->
      prefs[Keys.PRINT_CENTER_INK_MODE] = inkModeName
      prefs[Keys.PRINT_CENTER_PAPER_SIZE] = paperSizeName
      prefs[Keys.PRINT_CENTER_DATE_WINDOW_DAYS] = dateWindowDays.coerceIn(7, 365)
      prefs[Keys.PRINT_CENTER_INCLUDE_BRANDING] = includeBrandingHeader
      prefs[Keys.PRINT_CENTER_SELECTED_SHEETS_CSV] = selectedSheetsCsv
    }
  }

  suspend fun saveCalendarSyncPreferences(calPrefs: CalendarSyncModulePreferences) {
    dataStore.edit { prefs ->
      prefs[Keys.CAL_SYNC_SELECTED_ID] = calPrefs.selectedCalendarId
      prefs[Keys.CAL_SYNC_SELECTED_NAME] = calPrefs.selectedCalendarName
      prefs[Keys.CAL_SYNC_EVENTS] = calPrefs.syncFamilyEvents
      prefs[Keys.CAL_SYNC_MEALS] = calPrefs.syncPlannedMeals
      prefs[Keys.CAL_SYNC_RELATIONSHIPS] = calPrefs.syncRelationships
      prefs[Keys.CAL_SYNC_MAINTENANCE] = calPrefs.syncHomeMaintenance
      prefs[Keys.CAL_SYNC_CHORES] = calPrefs.syncChores
      prefs[Keys.CAL_SYNC_GROCERY] = calPrefs.syncGroceryTrip
      prefs[Keys.CAL_SYNC_TWO_WAY_IMPORT] = calPrefs.twoWayImportEnabled
      prefs[Keys.CAL_SYNC_IMPORT_WINDOW_DAYS] = calPrefs.importWindowDays.coerceIn(7, 90)
      prefs[Keys.CAL_SYNC_LAST_SYNCED_MILLIS] = calPrefs.lastSyncedAtMillis
      prefs[Keys.CAL_SYNC_LAST_IMPORTED_COUNT] = calPrefs.lastImportedCount
    }
  }

  suspend fun saveEmailRecipientPresets(presets: List<EmailRecipientPreset>) {
    dataStore.edit { prefs ->
      prefs[Keys.EMAIL_RECIPIENT_PRESETS_JSON] = EmailRecipientPresetSerializer.toJson(presets)
    }
  }

  suspend fun resetHouseholdSettingsAndBudgetsToDefault(
    keepAppearancePrefs: Boolean = true
  ) {
    val current = getCurrentBundle()
    val defaultApp = AppSettings()
    val nextApp = if (keepAppearancePrefs) {
      defaultApp.copy(
        themeMode = current.appSettings.themeMode,
        designEdition = current.appSettings.designEdition,
        moodTheme = current.appSettings.moodTheme,
        fontScaleMultiplier = current.appSettings.fontScaleMultiplier,
        customAccountAvatarUri = current.appSettings.customAccountAvatarUri,
        pinnedSidebarItemIdsCsv = current.appSettings.pinnedSidebarItemIdsCsv,
        collapsedSidebarGroupsCsv = current.appSettings.collapsedSidebarGroupsCsv,
        sidebarCompactRailMode = current.appSettings.sidebarCompactRailMode,
        selectedSystemCategoriesCsv = current.appSettings.selectedSystemCategoriesCsv,
        desktopCompactDensity = current.appSettings.desktopCompactDensity,
        showKeyboardShortcutHints = current.appSettings.showKeyboardShortcutHints
      )
    } else {
      defaultApp
    }
    saveAllSettings(
      appSettings = nextApp,
      reminderSettings = ReminderSettings(),
      foodBudget = FoodBudget()
    )
  }

  private fun mapPreferencesToBundle(prefs: Preferences): PersistedSettingsBundle {
    val defaultApp = AppSettings()
    val defaultRem = ReminderSettings()
    val defaultBudget = FoodBudget()

    val themeMode = prefs[Keys.THEME_MODE]?.let { raw ->
      ThemeModePreference.entries.firstOrNull { it.name == raw }
    } ?: defaultApp.themeMode

    val designEdition = prefs[Keys.DESIGN_EDITION]?.let { raw ->
      UiDesignEdition.entries.firstOrNull { it.name == raw }
    } ?: defaultApp.designEdition

    val moodTheme = prefs[Keys.MOOD_THEME]?.let { raw ->
      AppMoodTheme.entries.firstOrNull { it.name == raw }
    } ?: defaultApp.moodTheme

    val measurementSystem = prefs[Keys.MEASUREMENT_SYSTEM]?.let { raw ->
      MeasurementSystemPreference.entries.firstOrNull { it.name == raw }
    } ?: readLegacyMeasurementSystem() ?: defaultApp.measurementSystem

    val appSettings = AppSettings(
      themeMode = themeMode,
      designEdition = designEdition,
      moodTheme = moodTheme,
      fontScaleMultiplier = prefs[Keys.FONT_SCALE] ?: defaultApp.fontScaleMultiplier,
      measurementSystem = measurementSystem,
      autoConvertUnits = prefs[Keys.AUTO_CONVERT_UNITS] ?: defaultApp.autoConvertUnits,
      currencySymbol = prefs[Keys.CURRENCY_SYMBOL] ?: defaultApp.currencySymbol,
      defaultMinStockLevel = prefs[Keys.DEFAULT_MIN_STOCK] ?: defaultApp.defaultMinStockLevel,
      defaultCardStyle = MealBoardCardStyle.deserialize(prefs[Keys.DEFAULT_CARD_STYLE]),
      defaultInventoryPrintGroupedByLocation = prefs[Keys.PRINT_INVENTORY_GROUPED]
        ?: defaultApp.defaultInventoryPrintGroupedByLocation,
      defaultShoppingPrintScope = prefs[Keys.PRINT_SHOPPING_SCOPE]
        ?: defaultApp.defaultShoppingPrintScope,
      includePricesOnPrintedPdfs = prefs[Keys.PRINT_INCLUDE_PRICES]
        ?: defaultApp.includePricesOnPrintedPdfs,
      includePhotosOnPrintedPdfs = prefs[Keys.PRINT_INCLUDE_PHOTOS]
        ?: defaultApp.includePhotosOnPrintedPdfs,
      defaultChoresRequireApproval = prefs[Keys.CHORES_REQUIRE_APPROVAL]
        ?: defaultApp.defaultChoresRequireApproval,
      autoGenerateMealChores = prefs[Keys.AUTO_GENERATE_MEAL_CHORES]
        ?: defaultApp.autoGenerateMealChores,
      choreStreakBonusEnabled = prefs[Keys.CHORE_STREAK_BONUS]
        ?: defaultApp.choreStreakBonusEnabled,
      defaultMaxWearsBeforeWash = (prefs[Keys.WARDROBE_DEFAULT_MAX_WEARS]
        ?: defaultApp.defaultMaxWearsBeforeWash).coerceIn(1, 20),
      autoCreateLaundryChoreFromWashQueue = prefs[Keys.WARDROBE_AUTO_LAUNDRY_CHORE]
        ?: defaultApp.autoCreateLaundryChoreFromWashQueue,
      wardrobeDefaultPrivate = prefs[Keys.WARDROBE_DEFAULT_PRIVATE]
        ?: defaultApp.wardrobeDefaultPrivate,
      bodyCareExpiryWarningDays = (prefs[Keys.BODY_CARE_EXPIRY_WARN_DAYS]
        ?: defaultApp.bodyCareExpiryWarningDays).coerceIn(7, 90),
      autoSuggestBodyCareRefills = prefs[Keys.BODY_CARE_AUTO_REFILLS]
        ?: defaultApp.autoSuggestBodyCareRefills,
      bodyCareDefaultPrivate = prefs[Keys.BODY_CARE_DEFAULT_PRIVATE]
        ?: defaultApp.bodyCareDefaultPrivate,
      customAccountAvatarUri = prefs[Keys.CUSTOM_ACCOUNT_AVATAR_URI]
        ?: defaultApp.customAccountAvatarUri,
      pinnedSidebarItemIdsCsv = prefs[Keys.SIDEBAR_PINNED_IDS_CSV]
        ?: defaultApp.pinnedSidebarItemIdsCsv,
      collapsedSidebarGroupsCsv = prefs[Keys.SIDEBAR_COLLAPSED_GROUPS_CSV]
        ?: defaultApp.collapsedSidebarGroupsCsv,
      sidebarCompactRailMode = prefs[Keys.SIDEBAR_COMPACT_RAIL_MODE]
        ?: defaultApp.sidebarCompactRailMode,
      selectedSystemCategoriesCsv = prefs[Keys.SIDEBAR_SELECTED_CATEGORIES_CSV]
        ?: defaultApp.selectedSystemCategoriesCsv,
      desktopCompactDensity = prefs[Keys.DESKTOP_COMPACT_DENSITY]
        ?: defaultApp.desktopCompactDensity,
      showKeyboardShortcutHints = prefs[Keys.SHOW_KEYBOARD_SHORTCUT_HINTS]
        ?: defaultApp.showKeyboardShortcutHints
    )

    val reminderSettings = ReminderSettings(
      mealRemindersEnabled = prefs[Keys.REM_MEAL_ENABLED] ?: defaultRem.mealRemindersEnabled,
      expiryAlertsEnabled = prefs[Keys.REM_EXPIRY_ENABLED] ?: defaultRem.expiryAlertsEnabled,
      groceryRemindersEnabled = prefs[Keys.REM_GROCERY_ENABLED] ?: defaultRem.groceryRemindersEnabled,
      breakfastDefaultTime = prefs[Keys.REM_BREAKFAST_TIME] ?: defaultRem.breakfastDefaultTime,
      lunchDefaultTime = prefs[Keys.REM_LUNCH_TIME] ?: defaultRem.lunchDefaultTime,
      dinnerDefaultTime = prefs[Keys.REM_DINNER_TIME] ?: defaultRem.dinnerDefaultTime,
      snackDefaultTime = prefs[Keys.REM_SNACK_TIME] ?: defaultRem.snackDefaultTime,
      defaultMealLeadMinutes = prefs[Keys.REM_MEAL_LEAD_MIN] ?: defaultRem.defaultMealLeadMinutes,
      expiryWarningHours = prefs[Keys.REM_EXPIRY_WARN_HRS] ?: defaultRem.expiryWarningHours,
      groceryTripDay = prefs[Keys.REM_GROCERY_DAY] ?: defaultRem.groceryTripDay,
      groceryTripTime = prefs[Keys.REM_GROCERY_TIME] ?: defaultRem.groceryTripTime,
      autoSyncMealsToGoogleCalendar = prefs[Keys.REM_AUTO_SYNC_CALENDAR]
        ?: defaultRem.autoSyncMealsToGoogleCalendar,
      calendarEventRemindersEnabled = prefs[Keys.REM_CALENDAR_EVENTS_ENABLED]
        ?: defaultRem.calendarEventRemindersEnabled,
      calendarEventLeadMinutes = (prefs[Keys.REM_CALENDAR_EVENTS_LEAD_MIN]
        ?: defaultRem.calendarEventLeadMinutes).coerceIn(5, 180),
      choreRemindersEnabled = prefs[Keys.REM_CHORE_ENABLED] ?: defaultRem.choreRemindersEnabled,
      choreDailyDigestTime = prefs[Keys.REM_CHORE_DIGEST_TIME] ?: defaultRem.choreDailyDigestTime,
      maintenanceRemindersEnabled = prefs[Keys.REM_MAINTENANCE_ENABLED]
        ?: defaultRem.maintenanceRemindersEnabled,
      wardrobeWashRemindersEnabled = prefs[Keys.REM_WARDROBE_WASH_ENABLED]
        ?: defaultRem.wardrobeWashRemindersEnabled,
      bodyCareRemindersEnabled = prefs[Keys.REM_BODY_CARE_ENABLED] ?: defaultRem.bodyCareRemindersEnabled,
      bodyCareDefaultMorningTime = prefs[Keys.REM_BODY_MORNING_TIME] ?: defaultRem.bodyCareDefaultMorningTime,
      bodyCareDefaultEveningTime = prefs[Keys.REM_BODY_EVENING_TIME] ?: defaultRem.bodyCareDefaultEveningTime,
      relationshipRemindersEnabled = prefs[Keys.REM_RELATIONSHIP_ENABLED]
        ?: defaultRem.relationshipRemindersEnabled,
      relationshipLeadDays = (prefs[Keys.REM_RELATIONSHIP_LEAD_DAYS]
        ?: defaultRem.relationshipLeadDays).coerceIn(0, 90),
      budgetAlertsEnabled = prefs[Keys.REM_BUDGET_ALERTS_ENABLED]
        ?: defaultRem.budgetAlertsEnabled,
      budgetAlertThresholdPercent = (prefs[Keys.REM_BUDGET_THRESHOLD_PCT]
        ?: defaultRem.budgetAlertThresholdPercent).coerceIn(50, 100)
    )

    val foodBudget = FoodBudget(
      weeklyBudgetCents = prefs[Keys.BUDGET_WEEKLY_CENTS] ?: defaultBudget.weeklyBudgetCents,
      monthlyBudgetCents = prefs[Keys.BUDGET_MONTHLY_CENTS] ?: defaultBudget.monthlyBudgetCents,
      currencySymbol = prefs[Keys.BUDGET_CURRENCY] ?: appSettings.currencySymbol,
      annualGiftBudgetCents = (prefs[Keys.BUDGET_ANNUAL_GIFT_CENTS]
        ?: defaultBudget.annualGiftBudgetCents).coerceAtLeast(0)
    )

    val defaultDevNotif = DeviceNotificationPreferences()
    val deviceNotificationPrefs = DeviceNotificationPreferences(
      quietHoursEnabled = prefs[Keys.DEV_NOTIF_QUIET_ENABLED] ?: defaultDevNotif.quietHoursEnabled,
      quietHoursStart = prefs[Keys.DEV_NOTIF_QUIET_START] ?: defaultDevNotif.quietHoursStart,
      quietHoursEnd = prefs[Keys.DEV_NOTIF_QUIET_END] ?: defaultDevNotif.quietHoursEnd,
      allowUrgentDuringQuietHours = prefs[Keys.DEV_NOTIF_ALLOW_URGENT] ?: defaultDevNotif.allowUrgentDuringQuietHours,
      allowFinanceUrgentDuringQuietHours = prefs[Keys.DEV_NOTIF_ALLOW_FINANCE_URGENT] ?: defaultDevNotif.allowFinanceUrgentDuringQuietHours,
      myTasksOnlyOnDevice = prefs[Keys.DEV_NOTIF_MY_TASKS_ONLY] ?: defaultDevNotif.myTasksOnlyOnDevice,
      activeFilterMemberId = prefs[Keys.DEV_NOTIF_ACTIVE_MEMBER_ID] ?: defaultDevNotif.activeFilterMemberId,
      activeFilterMemberName = prefs[Keys.DEV_NOTIF_ACTIVE_MEMBER_NAME] ?: defaultDevNotif.activeFilterMemberName,
      defaultSnoozeMinutes = (prefs[Keys.DEV_NOTIF_SNOOZE_MINUTES] ?: defaultDevNotif.defaultSnoozeMinutes)
        .coerceIn(5, 180),
      kitchenAlertsEnabled = prefs[Keys.DEV_NOTIF_KITCHEN_ENABLED] ?: defaultDevNotif.kitchenAlertsEnabled,
      calendarAlertsEnabled = prefs[Keys.DEV_NOTIF_CALENDAR_ENABLED] ?: defaultDevNotif.calendarAlertsEnabled,
      choreAlertsEnabled = prefs[Keys.DEV_NOTIF_CHORE_ENABLED] ?: defaultDevNotif.choreAlertsEnabled,
      maintenanceAlertsEnabled = prefs[Keys.DEV_NOTIF_MAINTENANCE_ENABLED] ?: defaultDevNotif.maintenanceAlertsEnabled,
      wardrobeAlertsEnabled = prefs[Keys.DEV_NOTIF_WARDROBE_ENABLED] ?: defaultDevNotif.wardrobeAlertsEnabled,
      bodyCareAlertsEnabled = prefs[Keys.DEV_NOTIF_BODY_CARE_ENABLED] ?: defaultDevNotif.bodyCareAlertsEnabled,
      relationshipAlertsEnabled = prefs[Keys.DEV_NOTIF_RELATIONSHIP_ENABLED] ?: defaultDevNotif.relationshipAlertsEnabled,
      budgetAlertsEnabled = prefs[Keys.DEV_NOTIF_BUDGET_ENABLED] ?: defaultDevNotif.budgetAlertsEnabled,
      financeBillsAlertsEnabled = prefs[Keys.DEV_NOTIF_FINANCE_BILLS_ENABLED] ?: defaultDevNotif.financeBillsAlertsEnabled,
      financeForesightAlertsEnabled = prefs[Keys.DEV_NOTIF_FINANCE_FORESIGHT_ENABLED] ?: defaultDevNotif.financeForesightAlertsEnabled,
      homeBankAlertsEnabled = prefs[Keys.DEV_NOTIF_HOME_BANK_ENABLED] ?: defaultDevNotif.homeBankAlertsEnabled,
      dailyBriefingAlertsEnabled = prefs[Keys.DEV_NOTIF_BRIEFING_ENABLED] ?: defaultDevNotif.dailyBriefingAlertsEnabled,
      householdUpdatesEnabled = prefs[Keys.DEV_NOTIF_HOUSEHOLD_ENABLED] ?: defaultDevNotif.householdUpdatesEnabled,
      morningBriefingEnabled = prefs[Keys.DEV_NOTIF_MORNING_BRIEFING_ENABLED] ?: defaultDevNotif.morningBriefingEnabled,
      morningBriefingTime = prefs[Keys.DEV_NOTIF_MORNING_BRIEFING_TIME] ?: defaultDevNotif.morningBriefingTime,
      eveningBriefingEnabled = prefs[Keys.DEV_NOTIF_EVENING_BRIEFING_ENABLED] ?: defaultDevNotif.eveningBriefingEnabled,
      eveningBriefingTime = prefs[Keys.DEV_NOTIF_EVENING_BRIEFING_TIME] ?: defaultDevNotif.eveningBriefingTime,
      includeFinancePulseInBriefing = prefs[Keys.DEV_NOTIF_INCLUDE_FINANCE_PULSE] ?: defaultDevNotif.includeFinancePulseInBriefing,
      weeklyEmailReminderEnabled = prefs[Keys.DEV_NOTIF_WEEKLY_EMAIL_ENABLED] ?: defaultDevNotif.weeklyEmailReminderEnabled,
      weeklyEmailReminderDay = prefs[Keys.DEV_NOTIF_WEEKLY_EMAIL_DAY] ?: defaultDevNotif.weeklyEmailReminderDay,
      weeklyEmailReminderTime = prefs[Keys.DEV_NOTIF_WEEKLY_EMAIL_TIME] ?: defaultDevNotif.weeklyEmailReminderTime,
      lowCashFloorThresholdCents = (prefs[Keys.DEV_NOTIF_LOW_CASH_FLOOR_CENTS] ?: defaultDevNotif.lowCashFloorThresholdCents)
        .coerceIn(0L, 10_000_000L),
      creditUtilizationAlertPercent = (prefs[Keys.DEV_NOTIF_CREDIT_UTIL_PCT] ?: defaultDevNotif.creditUtilizationAlertPercent)
        .coerceIn(10, 95),
      emergencyRunwayAlertMonths = (prefs[Keys.DEV_NOTIF_RUNWAY_MONTHS] ?: defaultDevNotif.emergencyRunwayAlertMonths)
        .coerceIn(0.5f, 12.0f),
      billSpikeMultiplier = (prefs[Keys.DEV_NOTIF_BILL_SPIKE_MULT] ?: defaultDevNotif.billSpikeMultiplier)
        .coerceIn(1.1f, 3.0f),
      billDueLeadDays = (prefs[Keys.DEV_NOTIF_BILL_LEAD_DAYS] ?: defaultDevNotif.billDueLeadDays)
        .coerceIn(1, 14)
    )

    val defaultCalSync = CalendarSyncModulePreferences()
    val calendarSyncPrefs = CalendarSyncModulePreferences(
      selectedCalendarId = prefs[Keys.CAL_SYNC_SELECTED_ID] ?: defaultCalSync.selectedCalendarId,
      selectedCalendarName = prefs[Keys.CAL_SYNC_SELECTED_NAME] ?: defaultCalSync.selectedCalendarName,
      syncFamilyEvents = prefs[Keys.CAL_SYNC_EVENTS] ?: defaultCalSync.syncFamilyEvents,
      syncPlannedMeals = prefs[Keys.CAL_SYNC_MEALS] ?: defaultCalSync.syncPlannedMeals,
      syncRelationships = prefs[Keys.CAL_SYNC_RELATIONSHIPS] ?: defaultCalSync.syncRelationships,
      syncHomeMaintenance = prefs[Keys.CAL_SYNC_MAINTENANCE] ?: defaultCalSync.syncHomeMaintenance,
      syncChores = prefs[Keys.CAL_SYNC_CHORES] ?: defaultCalSync.syncChores,
      syncGroceryTrip = prefs[Keys.CAL_SYNC_GROCERY] ?: defaultCalSync.syncGroceryTrip,
      twoWayImportEnabled = prefs[Keys.CAL_SYNC_TWO_WAY_IMPORT] ?: defaultCalSync.twoWayImportEnabled,
      importWindowDays = (prefs[Keys.CAL_SYNC_IMPORT_WINDOW_DAYS] ?: defaultCalSync.importWindowDays).coerceIn(7, 90),
      lastSyncedAtMillis = prefs[Keys.CAL_SYNC_LAST_SYNCED_MILLIS] ?: 0L,
      lastImportedCount = prefs[Keys.CAL_SYNC_LAST_IMPORTED_COUNT] ?: 0
    )

    val emailPresets = EmailRecipientPresetSerializer.fromJson(
      prefs[Keys.EMAIL_RECIPIENT_PRESETS_JSON].orEmpty()
    )

    return PersistedSettingsBundle(
      appSettings = appSettings,
      reminderSettings = reminderSettings,
      foodBudget = foodBudget,
      lastBackupTimestampMillis = prefs[Keys.LAST_BACKUP_MILLIS] ?: 0L,
      deviceNotificationPrefs = deviceNotificationPrefs,
      permissionsPolicyJson = prefs[Keys.PERMISSIONS_POLICY_JSON] ?: "{}",
      appliedResetEpochMillis = prefs[Keys.APPLIED_RESET_EPOCH_MILLIS] ?: 0L,
      handledLauncherIconRevision = prefs[Keys.HANDLED_LAUNCHER_ICON_REVISION] ?: 0L,
      activeLocalAccountId = prefs[Keys.ACTIVE_LOCAL_ACCOUNT_ID] ?: "",
      activityClearedBeforeMillis = prefs[Keys.ACTIVITY_CLEARED_BEFORE_MILLIS] ?: 0L,
      printCenterInkMode = prefs[Keys.PRINT_CENTER_INK_MODE] ?: "COLOR",
      printCenterPaperSize = prefs[Keys.PRINT_CENTER_PAPER_SIZE] ?: "A4",
      printCenterDateWindowDays = (prefs[Keys.PRINT_CENTER_DATE_WINDOW_DAYS] ?: 30).coerceIn(7, 365),
      printCenterIncludeBranding = prefs[Keys.PRINT_CENTER_INCLUDE_BRANDING] ?: true,
      printCenterSelectedSheetsCsv = prefs[Keys.PRINT_CENTER_SELECTED_SHEETS_CSV] ?: "",
      calendarSyncPrefs = calendarSyncPrefs,
      emailRecipientPresets = emailPresets
    )
  }

  private fun writeAppSettings(
    prefs: androidx.datastore.preferences.core.MutablePreferences,
    settings: AppSettings
  ) {
    prefs[Keys.THEME_MODE] = settings.themeMode.name
    prefs[Keys.DESIGN_EDITION] = settings.designEdition.name
    prefs[Keys.MOOD_THEME] = settings.moodTheme.name
    prefs[Keys.FONT_SCALE] = settings.fontScaleMultiplier
    prefs[Keys.MEASUREMENT_SYSTEM] = settings.measurementSystem.name
    prefs[Keys.AUTO_CONVERT_UNITS] = settings.autoConvertUnits
    prefs[Keys.CURRENCY_SYMBOL] = settings.currencySymbol
    prefs[Keys.DEFAULT_MIN_STOCK] = settings.defaultMinStockLevel
    prefs[Keys.DEFAULT_CARD_STYLE] = settings.defaultCardStyle.serialize()
    prefs[Keys.PRINT_INVENTORY_GROUPED] = settings.defaultInventoryPrintGroupedByLocation
    prefs[Keys.PRINT_SHOPPING_SCOPE] = settings.defaultShoppingPrintScope
    prefs[Keys.PRINT_INCLUDE_PRICES] = settings.includePricesOnPrintedPdfs
    prefs[Keys.PRINT_INCLUDE_PHOTOS] = settings.includePhotosOnPrintedPdfs
    prefs[Keys.CHORES_REQUIRE_APPROVAL] = settings.defaultChoresRequireApproval
    prefs[Keys.AUTO_GENERATE_MEAL_CHORES] = settings.autoGenerateMealChores
    prefs[Keys.CHORE_STREAK_BONUS] = settings.choreStreakBonusEnabled
    prefs[Keys.WARDROBE_DEFAULT_MAX_WEARS] = settings.defaultMaxWearsBeforeWash.coerceIn(1, 20)
    prefs[Keys.WARDROBE_AUTO_LAUNDRY_CHORE] = settings.autoCreateLaundryChoreFromWashQueue
    prefs[Keys.WARDROBE_DEFAULT_PRIVATE] = settings.wardrobeDefaultPrivate
    prefs[Keys.BODY_CARE_EXPIRY_WARN_DAYS] = settings.bodyCareExpiryWarningDays.coerceIn(7, 90)
    prefs[Keys.BODY_CARE_AUTO_REFILLS] = settings.autoSuggestBodyCareRefills
    prefs[Keys.BODY_CARE_DEFAULT_PRIVATE] = settings.bodyCareDefaultPrivate
    prefs[Keys.CUSTOM_ACCOUNT_AVATAR_URI] = settings.customAccountAvatarUri
    prefs[Keys.SIDEBAR_PINNED_IDS_CSV] = settings.pinnedSidebarItemIdsCsv
    prefs[Keys.SIDEBAR_COLLAPSED_GROUPS_CSV] = settings.collapsedSidebarGroupsCsv
    prefs[Keys.SIDEBAR_COMPACT_RAIL_MODE] = settings.sidebarCompactRailMode
    prefs[Keys.SIDEBAR_SELECTED_CATEGORIES_CSV] = settings.selectedSystemCategoriesCsv
    prefs[Keys.DESKTOP_COMPACT_DENSITY] = settings.desktopCompactDensity
    prefs[Keys.SHOW_KEYBOARD_SHORTCUT_HINTS] = settings.showKeyboardShortcutHints
  }

  private fun writeReminderSettings(
    prefs: androidx.datastore.preferences.core.MutablePreferences,
    settings: ReminderSettings
  ) {
    prefs[Keys.REM_MEAL_ENABLED] = settings.mealRemindersEnabled
    prefs[Keys.REM_EXPIRY_ENABLED] = settings.expiryAlertsEnabled
    prefs[Keys.REM_GROCERY_ENABLED] = settings.groceryRemindersEnabled
    prefs[Keys.REM_BREAKFAST_TIME] = settings.breakfastDefaultTime
    prefs[Keys.REM_LUNCH_TIME] = settings.lunchDefaultTime
    prefs[Keys.REM_DINNER_TIME] = settings.dinnerDefaultTime
    prefs[Keys.REM_SNACK_TIME] = settings.snackDefaultTime
    prefs[Keys.REM_MEAL_LEAD_MIN] = settings.defaultMealLeadMinutes
    prefs[Keys.REM_EXPIRY_WARN_HRS] = settings.expiryWarningHours
    prefs[Keys.REM_GROCERY_DAY] = settings.groceryTripDay
    prefs[Keys.REM_GROCERY_TIME] = settings.groceryTripTime
    prefs[Keys.REM_AUTO_SYNC_CALENDAR] = settings.autoSyncMealsToGoogleCalendar
    prefs[Keys.REM_CALENDAR_EVENTS_ENABLED] = settings.calendarEventRemindersEnabled
    prefs[Keys.REM_CALENDAR_EVENTS_LEAD_MIN] = settings.calendarEventLeadMinutes.coerceIn(5, 180)
    prefs[Keys.REM_CHORE_ENABLED] = settings.choreRemindersEnabled
    prefs[Keys.REM_CHORE_DIGEST_TIME] = settings.choreDailyDigestTime
    prefs[Keys.REM_MAINTENANCE_ENABLED] = settings.maintenanceRemindersEnabled
    prefs[Keys.REM_WARDROBE_WASH_ENABLED] = settings.wardrobeWashRemindersEnabled
    prefs[Keys.REM_BODY_CARE_ENABLED] = settings.bodyCareRemindersEnabled
    prefs[Keys.REM_BODY_MORNING_TIME] = settings.bodyCareDefaultMorningTime
    prefs[Keys.REM_BODY_EVENING_TIME] = settings.bodyCareDefaultEveningTime
    prefs[Keys.REM_RELATIONSHIP_ENABLED] = settings.relationshipRemindersEnabled
    prefs[Keys.REM_RELATIONSHIP_LEAD_DAYS] = settings.relationshipLeadDays.coerceIn(0, 90)
    prefs[Keys.REM_BUDGET_ALERTS_ENABLED] = settings.budgetAlertsEnabled
    prefs[Keys.REM_BUDGET_THRESHOLD_PCT] = settings.budgetAlertThresholdPercent.coerceIn(50, 100)
  }

  private fun writeFoodBudget(
    prefs: androidx.datastore.preferences.core.MutablePreferences,
    budget: FoodBudget
  ) {
    prefs[Keys.BUDGET_WEEKLY_CENTS] = budget.weeklyBudgetCents
    prefs[Keys.BUDGET_MONTHLY_CENTS] = budget.monthlyBudgetCents
    prefs[Keys.BUDGET_CURRENCY] = budget.currencySymbol
    prefs[Keys.BUDGET_ANNUAL_GIFT_CENTS] = budget.annualGiftBudgetCents.coerceAtLeast(0)
  }

  private fun writeDeviceNotificationPrefs(
    prefs: androidx.datastore.preferences.core.MutablePreferences,
    notifPrefs: DeviceNotificationPreferences
  ) {
    prefs[Keys.DEV_NOTIF_QUIET_ENABLED] = notifPrefs.quietHoursEnabled
    prefs[Keys.DEV_NOTIF_QUIET_START] = notifPrefs.quietHoursStart
    prefs[Keys.DEV_NOTIF_QUIET_END] = notifPrefs.quietHoursEnd
    prefs[Keys.DEV_NOTIF_ALLOW_URGENT] = notifPrefs.allowUrgentDuringQuietHours
    prefs[Keys.DEV_NOTIF_ALLOW_FINANCE_URGENT] = notifPrefs.allowFinanceUrgentDuringQuietHours
    prefs[Keys.DEV_NOTIF_MY_TASKS_ONLY] = notifPrefs.myTasksOnlyOnDevice
    prefs[Keys.DEV_NOTIF_ACTIVE_MEMBER_ID] = notifPrefs.activeFilterMemberId
    prefs[Keys.DEV_NOTIF_ACTIVE_MEMBER_NAME] = notifPrefs.activeFilterMemberName
    prefs[Keys.DEV_NOTIF_SNOOZE_MINUTES] = notifPrefs.defaultSnoozeMinutes.coerceIn(5, 180)
    prefs[Keys.DEV_NOTIF_KITCHEN_ENABLED] = notifPrefs.kitchenAlertsEnabled
    prefs[Keys.DEV_NOTIF_CALENDAR_ENABLED] = notifPrefs.calendarAlertsEnabled
    prefs[Keys.DEV_NOTIF_CHORE_ENABLED] = notifPrefs.choreAlertsEnabled
    prefs[Keys.DEV_NOTIF_MAINTENANCE_ENABLED] = notifPrefs.maintenanceAlertsEnabled
    prefs[Keys.DEV_NOTIF_WARDROBE_ENABLED] = notifPrefs.wardrobeAlertsEnabled
    prefs[Keys.DEV_NOTIF_BODY_CARE_ENABLED] = notifPrefs.bodyCareAlertsEnabled
    prefs[Keys.DEV_NOTIF_RELATIONSHIP_ENABLED] = notifPrefs.relationshipAlertsEnabled
    prefs[Keys.DEV_NOTIF_BUDGET_ENABLED] = notifPrefs.budgetAlertsEnabled
    prefs[Keys.DEV_NOTIF_FINANCE_BILLS_ENABLED] = notifPrefs.financeBillsAlertsEnabled
    prefs[Keys.DEV_NOTIF_FINANCE_FORESIGHT_ENABLED] = notifPrefs.financeForesightAlertsEnabled
    prefs[Keys.DEV_NOTIF_HOME_BANK_ENABLED] = notifPrefs.homeBankAlertsEnabled
    prefs[Keys.DEV_NOTIF_BRIEFING_ENABLED] = notifPrefs.dailyBriefingAlertsEnabled
    prefs[Keys.DEV_NOTIF_HOUSEHOLD_ENABLED] = notifPrefs.householdUpdatesEnabled
    prefs[Keys.DEV_NOTIF_MORNING_BRIEFING_ENABLED] = notifPrefs.morningBriefingEnabled
    prefs[Keys.DEV_NOTIF_MORNING_BRIEFING_TIME] = notifPrefs.morningBriefingTime
    prefs[Keys.DEV_NOTIF_EVENING_BRIEFING_ENABLED] = notifPrefs.eveningBriefingEnabled
    prefs[Keys.DEV_NOTIF_EVENING_BRIEFING_TIME] = notifPrefs.eveningBriefingTime
    prefs[Keys.DEV_NOTIF_INCLUDE_FINANCE_PULSE] = notifPrefs.includeFinancePulseInBriefing
    prefs[Keys.DEV_NOTIF_WEEKLY_EMAIL_ENABLED] = notifPrefs.weeklyEmailReminderEnabled
    prefs[Keys.DEV_NOTIF_WEEKLY_EMAIL_DAY] = notifPrefs.weeklyEmailReminderDay
    prefs[Keys.DEV_NOTIF_WEEKLY_EMAIL_TIME] = notifPrefs.weeklyEmailReminderTime
    prefs[Keys.DEV_NOTIF_LOW_CASH_FLOOR_CENTS] = notifPrefs.lowCashFloorThresholdCents.coerceIn(0L, 10_000_000L)
    prefs[Keys.DEV_NOTIF_CREDIT_UTIL_PCT] = notifPrefs.creditUtilizationAlertPercent.coerceIn(10, 95)
    prefs[Keys.DEV_NOTIF_RUNWAY_MONTHS] = notifPrefs.emergencyRunwayAlertMonths.coerceIn(0.5f, 12.0f)
    prefs[Keys.DEV_NOTIF_BILL_SPIKE_MULT] = notifPrefs.billSpikeMultiplier.coerceIn(1.1f, 3.0f)
    prefs[Keys.DEV_NOTIF_BILL_LEAD_DAYS] = notifPrefs.billDueLeadDays.coerceIn(1, 14)
  }
}
