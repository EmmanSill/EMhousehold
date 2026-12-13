package com.example.familyos.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.view.View
import android.widget.RemoteViews
import com.example.MainActivity
import com.example.R
import com.example.familyos.data.local.AppDatabase
import com.example.familyos.data.local.SettingsStorageManager
import com.example.familyos.data.repository.FinanceRepository
import com.example.familyos.data.repository.MealPlanningRepository
import com.example.familyos.domain.CashFlowSummary
import com.example.familyos.domain.FinanceCalculationEngine
import com.example.familyos.domain.HomeBankBackingAudit
import com.example.familyos.model.CoupleMilestone
import com.example.familyos.model.FinanceScope
import com.example.familyos.model.FinanceWishlistItem
import com.example.familyos.model.HomeBankAccountType
import com.example.familyos.model.TransferRequestStatus
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.util.Calendar
import java.util.Locale

data class FinanceWidgetBillRow(
  val title: String,
  val meta: String,
  val amountCents: Long,
  val dueDay: Int
)

data class FinanceWidgetGoalRow(
  val title: String,
  val savedCents: Long,
  val targetCents: Long,
  val progressPercent: Int
)

data class FinanceWidgetSnapshot(
  val householdTitle: String,
  val currencyCode: String,
  val hideBalances: Boolean,
  val summary: CashFlowSummary,
  val upcomingBills: List<FinanceWidgetBillRow>,
  val totalUpcomingDueCents: Long,
  val homeBankAudit: HomeBankBackingAudit,
  val spendJarTotalCents: Long,
  val saveJarTotalCents: Long,
  val giveJarTotalCents: Long,
  val activeJarsCount: Int,
  val pendingApprovalsCount: Int,
  val topGoals: List<FinanceWidgetGoalRow>,
  val overallGoalFundedPercent: Int
)

object FinanceWidgetPreferencesStore {
  private const val PREFS_NAME = "familyos_finance_widget_prefs"
  private const val KEY_HIDE_BALANCES = "hide_balances"
  private const val KEY_LAST_REFRESH_MILLIS = "last_refresh_millis"

  fun isHideBalances(context: Context): Boolean =
    context.applicationContext
      .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
      .getBoolean(KEY_HIDE_BALANCES, false)

  fun setHideBalances(context: Context, hide: Boolean) {
    context.applicationContext
      .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
      .edit()
      .putBoolean(KEY_HIDE_BALANCES, hide)
      .apply()
  }

  fun toggleHideBalances(context: Context): Boolean {
    val next = !isHideBalances(context)
    setHideBalances(context, next)
    return next
  }

  fun markRefreshed(context: Context, nowMillis: Long = System.currentTimeMillis()) {
    context.applicationContext
      .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
      .edit()
      .putLong(KEY_LAST_REFRESH_MILLIS, nowMillis)
      .apply()
  }

  fun getLastRefreshedMillis(context: Context): Long =
    context.applicationContext
      .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
      .getLong(KEY_LAST_REFRESH_MILLIS, 0L)
}

object FinanceWidgetDataLoader {

  suspend fun loadSnapshot(
    context: Context,
    scope: FinanceScope = FinanceScope.FAMILY_SHARED
  ): FinanceWidgetSnapshot {
    val appContext = context.applicationContext
    val db = AppDatabase.getDatabase(appContext)
    val financeRepo = FinanceRepository(db)
    val mealRepo = MealPlanningRepository(db)
    val settingsBundle = runCatching { SettingsStorageManager(appContext).getCurrentBundle() }.getOrNull()

    val profiles = financeRepo.getProfilesSnapshot().filter { it.scope == scope }
    val profile = profiles.firstOrNull()
    val currencyCode = profile?.currencyCode?.ifBlank { "USD" } ?: "USD"
    val locations = financeRepo.getMoneyLocationsSnapshot().filter { it.scope == scope }
    val deposits = financeRepo.getRecurringDepositsSnapshot().filter { it.scope == scope }
    val expenses = financeRepo.getRecurringExpensesSnapshot().filter { it.scope == scope }
    val cards = financeRepo.getCreditCardsSnapshot().filter { it.scope == scope }
    val milestones = financeRepo.getMilestonesSnapshot().filter { it.scope == scope }
    val wishlist = financeRepo.getFinanceWishlistSnapshot().filter { it.scope == scope }
    val hbAccounts = financeRepo.getHomeBankAccountsSnapshot()
    val hbRequests = financeRepo.getHomeBankTransferRequestsSnapshot()
    val groceries = runCatching { mealRepo.allGroceryItems.first() }.getOrDefault(emptyList())
    val purchasedGroceryCents = groceries.filter { it.isPurchased }.sumOf { it.estimatedCostCents.toLong() }
    val foodBudget = settingsBundle?.foodBudget ?: com.example.familyos.model.FoodBudget()

    val summary = FinanceCalculationEngine.computeCashFlowSummary(
      profile = profile,
      locations = locations,
      deposits = deposits,
      expenses = expenses,
      creditCards = cards,
      milestones = milestones,
      foodBudget = foodBudget,
      purchasedGroceriesThisMonthCents = purchasedGroceryCents,
      annualGiftBudgetCents = foodBudget.annualGiftBudgetCents.toLong()
    )

    val todayDom = Calendar.getInstance().get(Calendar.DAY_OF_MONTH)
    val upcomingRows = buildList {
      expenses.filter { !it.paidThisMonth }.forEach { exp ->
        val tag = if (exp.isAutoPay) "Auto-Pay" else "Manual"
        add(
          FinanceWidgetBillRow(
            title = exp.name.ifBlank { exp.category.label },
            meta = "Due Day ${exp.dueDayOfMonth} • $tag",
            amountCents = exp.amountCents,
            dueDay = exp.dueDayOfMonth
          )
        )
      }
      cards.filter { it.statementBalanceCents > 0L }.forEach { card ->
        val planned = maxOf(card.plannedMonthlyPaymentCents, card.minimumPaymentCents)
        add(
          FinanceWidgetBillRow(
            title = card.nickname.ifBlank { card.issuer.ifBlank { "Credit Card" } },
            meta = "Card Due Day ${card.dueDayOfMonth}",
            amountCents = planned,
            dueDay = card.dueDayOfMonth
          )
        )
      }
    }.sortedBy { row ->
      val delta = row.dueDay - todayDom
      if (delta >= 0) delta else delta + 31
    }

    val governanceRules = financeRepo.getGovernanceRulesSnapshot()
    val hbAudit = FinanceCalculationEngine.auditHomeBankBacking(
      locations = locations,
      accounts = hbAccounts,
      governanceRules = governanceRules
    )
    val spendTotal = hbAccounts.filter { it.accountType == HomeBankAccountType.SPEND_JAR }.sumOf { it.balanceCents }
    val saveTotal = hbAccounts.filter { it.accountType == HomeBankAccountType.SAVE_JAR }.sumOf { it.balanceCents }
    val giveTotal = hbAccounts.filter { it.accountType == HomeBankAccountType.GIVE_JAR }.sumOf { it.balanceCents }
    val activeJars = hbAccounts.count { it.accountType != HomeBankAccountType.TREASURY_BACKING }
    val pendingApprovals = hbRequests.count {
      it.status == TransferRequestStatus.PENDING_REAL_ACTION || it.status == TransferRequestStatus.MARKED_PAID
    }

    val goalRows = buildGoalRows(milestones, wishlist)
    val totalTarget = goalRows.sumOf { it.targetCents.coerceAtLeast(0L) }
    val totalSaved = goalRows.sumOf { it.savedCents.coerceAtLeast(0L) }
    val overallPct = if (totalTarget > 0L) ((totalSaved * 100L) / totalTarget).toInt().coerceIn(0, 100) else 0

    val householdTitle = profile?.displayName?.ifBlank { "Family Finance" } ?: "Family Finance"
    FinanceWidgetPreferencesStore.markRefreshed(appContext)

    return FinanceWidgetSnapshot(
      householdTitle = householdTitle,
      currencyCode = currencyCode,
      hideBalances = FinanceWidgetPreferencesStore.isHideBalances(appContext),
      summary = summary,
      upcomingBills = upcomingRows.take(3),
      totalUpcomingDueCents = upcomingRows.sumOf { it.amountCents },
      homeBankAudit = hbAudit,
      spendJarTotalCents = spendTotal,
      saveJarTotalCents = saveTotal,
      giveJarTotalCents = giveTotal,
      activeJarsCount = activeJars,
      pendingApprovalsCount = pendingApprovals,
      topGoals = goalRows.take(2),
      overallGoalFundedPercent = overallPct
    )
  }

  private fun buildGoalRows(
    milestones: List<CoupleMilestone>,
    wishlist: List<FinanceWishlistItem>
  ): List<FinanceWidgetGoalRow> {
    val rows = mutableListOf<FinanceWidgetGoalRow>()
    milestones.sortedBy { it.priorityRank }.forEach { m ->
      val pct = if (m.targetAmountCents > 0L) {
        ((m.savedSoFarCents * 100L) / m.targetAmountCents).toInt().coerceIn(0, 100)
      } else 0
      rows += FinanceWidgetGoalRow(
        title = m.title.ifBlank { m.type.label },
        savedCents = m.savedSoFarCents,
        targetCents = m.targetAmountCents,
        progressPercent = pct
      )
    }
    wishlist.filter { !it.purchased }.sortedBy { it.priorityRank }.forEach { w ->
      val pct = if (w.priceCents > 0L) {
        ((w.savedForGoalCents * 100L) / w.priceCents).toInt().coerceIn(0, 100)
      } else 0
      rows += FinanceWidgetGoalRow(
        title = w.title.ifBlank { "Savings Goal" },
        savedCents = w.savedForGoalCents,
        targetCents = w.priceCents,
        progressPercent = pct
      )
    }
    return rows
  }

  fun formatDisplayAmount(cents: Long, currencyCode: String, hideBalances: Boolean): String =
    if (hideBalances) "••••" else FinanceCalculationEngine.formatCurrencyCents(cents, currencyCode)
}

object FinanceWidgetUpdater {
  fun refreshAll(context: Context) {
    runCatching {
      val appContext = context.applicationContext
      val manager = AppWidgetManager.getInstance(appContext)
      val overviewIds = manager.getAppWidgetIds(ComponentName(appContext, FinancialOverviewWidgetProvider::class.java))
      val billsIds = manager.getAppWidgetIds(ComponentName(appContext, UpcomingBillsWidgetProvider::class.java))
      val hbIds = manager.getAppWidgetIds(ComponentName(appContext, HomeBankJarsWidgetProvider::class.java))
      val goalsIds = manager.getAppWidgetIds(ComponentName(appContext, GoalsWishlistWidgetProvider::class.java))
      if (overviewIds.isEmpty() && billsIds.isEmpty() && hbIds.isEmpty() && goalsIds.isEmpty()) return

      CoroutineScope(Dispatchers.IO).launch {
        runCatching {
          val snapshot = FinanceWidgetDataLoader.loadSnapshot(appContext)
          overviewIds.forEach { id ->
            manager.updateAppWidget(id, FinancialOverviewWidgetProvider.buildRemoteViews(appContext, snapshot))
          }
          billsIds.forEach { id ->
            manager.updateAppWidget(id, UpcomingBillsWidgetProvider.buildRemoteViews(appContext, snapshot))
          }
          hbIds.forEach { id ->
            manager.updateAppWidget(id, HomeBankJarsWidgetProvider.buildRemoteViews(appContext, snapshot))
          }
          goalsIds.forEach { id ->
            manager.updateAppWidget(id, GoalsWishlistWidgetProvider.buildRemoteViews(appContext, snapshot))
          }
        }
      }
    }
  }
}

class FinanceWidgetActionReceiver : BroadcastReceiver() {
  override fun onReceive(context: Context, intent: Intent) {
    when (intent.action) {
      ACTION_TOGGLE_BALANCE_MASK -> {
        FinanceWidgetPreferencesStore.toggleHideBalances(context)
        FinanceWidgetUpdater.refreshAll(context)
      }
      ACTION_REFRESH_FINANCE_WIDGETS -> {
        FinanceWidgetUpdater.refreshAll(context)
      }
    }
  }

  companion object {
    const val ACTION_REFRESH_FINANCE_WIDGETS = "com.example.familyos.widget.ACTION_REFRESH_FINANCE_WIDGETS"
    const val ACTION_TOGGLE_BALANCE_MASK = "com.example.familyos.widget.ACTION_TOGGLE_BALANCE_MASK"
  }
}

private fun financeDeepLinkPendingIntent(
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

private fun financeActionBroadcastIntent(
  context: Context,
  actionName: String,
  requestCode: Int
): PendingIntent {
  val intent = Intent(context, FinanceWidgetActionReceiver::class.java).apply {
    action = actionName
  }
  return PendingIntent.getBroadcast(
    context,
    requestCode,
    intent,
    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
  )
}

class FinancialOverviewWidgetProvider : AppWidgetProvider() {
  override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
    if (appWidgetIds.isEmpty()) return
    val pendingResult = goAsync()
    CoroutineScope(Dispatchers.IO).launch {
      try {
        val snapshot = FinanceWidgetDataLoader.loadSnapshot(context.applicationContext)
        appWidgetIds.forEach { id ->
          appWidgetManager.updateAppWidget(id, buildRemoteViews(context.applicationContext, snapshot))
        }
      } catch (_: Exception) {
      } finally {
        pendingResult.finish()
      }
    }
  }

  companion object {
    fun buildRemoteViews(context: Context, snapshot: FinanceWidgetSnapshot): RemoteViews {
      val views = RemoteViews(context.packageName, R.layout.widget_finance_overview)
      val hide = snapshot.hideBalances
      val cur = snapshot.currencyCode
      views.setTextViewText(R.id.widget_fin_overview_title, snapshot.householdTitle)
      views.setTextViewText(R.id.widget_fin_health_badge, "Score ${snapshot.summary.healthScore}")
      views.setTextViewText(R.id.widget_fin_mask_toggle, if (hide) "Show" else "Hide")
      views.setTextViewText(
        R.id.widget_fin_liquid_value,
        FinanceWidgetDataLoader.formatDisplayAmount(snapshot.summary.totalLiquidCashCents, cur, hide)
      )
      val surplusText = FinanceWidgetDataLoader.formatDisplayAmount(snapshot.summary.estimatedMonthlySurplusCents, cur, hide)
      val runwayText = String.format(Locale.US, "%.1f mo", snapshot.summary.emergencyRunwayMonths)
      views.setTextViewText(R.id.widget_fin_metrics_line, "Surplus $surplusText/mo • Runway $runwayText")
      views.setTextViewText(
        R.id.widget_fin_bills_left_value,
        FinanceWidgetDataLoader.formatDisplayAmount(snapshot.summary.unpaidBillsRemainingThisMonthCents, cur, hide)
      )
      views.setTextViewText(R.id.widget_fin_emergency_value, "${snapshot.summary.emergencyFundedPercent}% funded")

      val openHub = financeDeepLinkPendingIntent(context, "familyos://finance", 6101)
      views.setOnClickPendingIntent(R.id.widget_fin_overview_header, openHub)
      views.setOnClickPendingIntent(R.id.widget_fin_balance_card, openHub)
      views.setOnClickPendingIntent(R.id.widget_fin_action_hub, openHub)
      views.setOnClickPendingIntent(
        R.id.widget_fin_bills_tile,
        financeDeepLinkPendingIntent(context, "familyos://finance_bills", 6102)
      )
      views.setOnClickPendingIntent(
        R.id.widget_fin_homebank_tile,
        financeDeepLinkPendingIntent(context, "familyos://finance_homebank", 6103)
      )
      views.setOnClickPendingIntent(
        R.id.widget_fin_action_forecast,
        financeDeepLinkPendingIntent(context, "familyos://finance_forecast", 6104)
      )
      views.setOnClickPendingIntent(
        R.id.widget_fin_mask_toggle,
        financeActionBroadcastIntent(context, FinanceWidgetActionReceiver.ACTION_TOGGLE_BALANCE_MASK, 6105)
      )
      views.setOnClickPendingIntent(
        R.id.widget_fin_btn_refresh,
        financeActionBroadcastIntent(context, FinanceWidgetActionReceiver.ACTION_REFRESH_FINANCE_WIDGETS, 6106)
      )
      return views
    }
  }
}

class UpcomingBillsWidgetProvider : AppWidgetProvider() {
  override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
    if (appWidgetIds.isEmpty()) return
    val pendingResult = goAsync()
    CoroutineScope(Dispatchers.IO).launch {
      try {
        val snapshot = FinanceWidgetDataLoader.loadSnapshot(context.applicationContext)
        appWidgetIds.forEach { id ->
          appWidgetManager.updateAppWidget(id, buildRemoteViews(context.applicationContext, snapshot))
        }
      } catch (_: Exception) {
      } finally {
        pendingResult.finish()
      }
    }
  }

  companion object {
    fun buildRemoteViews(context: Context, snapshot: FinanceWidgetSnapshot): RemoteViews {
      val views = RemoteViews(context.packageName, R.layout.widget_upcoming_bills)
      val hide = snapshot.hideBalances
      val cur = snapshot.currencyCode
      val dueText = FinanceWidgetDataLoader.formatDisplayAmount(snapshot.totalUpcomingDueCents, cur, hide)
      views.setTextViewText(R.id.widget_bills_total_badge, "$dueText due")

      val rows = listOf(
        Triple(R.id.widget_bill_row_1, R.id.widget_bill_1_title, R.id.widget_bill_1_meta) to R.id.widget_bill_1_amount,
        Triple(R.id.widget_bill_row_2, R.id.widget_bill_2_title, R.id.widget_bill_2_meta) to R.id.widget_bill_2_amount,
        Triple(R.id.widget_bill_row_3, R.id.widget_bill_3_title, R.id.widget_bill_3_meta) to R.id.widget_bill_3_amount
      )
      if (snapshot.upcomingBills.isEmpty()) {
        views.setViewVisibility(R.id.widget_bills_empty, View.VISIBLE)
        rows.forEach { (ids, _) -> views.setViewVisibility(ids.first, View.GONE) }
      } else {
        views.setViewVisibility(R.id.widget_bills_empty, View.GONE)
        rows.forEachIndexed { idx, (ids, amountId) ->
          val item = snapshot.upcomingBills.getOrNull(idx)
          if (item == null) {
            views.setViewVisibility(ids.first, View.GONE)
          } else {
            views.setViewVisibility(ids.first, View.VISIBLE)
            views.setTextViewText(ids.second, item.title)
            views.setTextViewText(ids.third, item.meta)
            views.setTextViewText(
              amountId,
              FinanceWidgetDataLoader.formatDisplayAmount(item.amountCents, cur, hide)
            )
          }
        }
      }
      val openBills = financeDeepLinkPendingIntent(context, "familyos://finance_bills", 6201)
      views.setOnClickPendingIntent(R.id.widget_bills_header, openBills)
      views.setOnClickPendingIntent(R.id.widget_bills_open_cta, openBills)
      views.setOnClickPendingIntent(
        R.id.widget_bills_btn_refresh,
        financeActionBroadcastIntent(context, FinanceWidgetActionReceiver.ACTION_REFRESH_FINANCE_WIDGETS, 6202)
      )
      return views
    }
  }
}

class HomeBankJarsWidgetProvider : AppWidgetProvider() {
  override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
    if (appWidgetIds.isEmpty()) return
    val pendingResult = goAsync()
    CoroutineScope(Dispatchers.IO).launch {
      try {
        val snapshot = FinanceWidgetDataLoader.loadSnapshot(context.applicationContext)
        appWidgetIds.forEach { id ->
          appWidgetManager.updateAppWidget(id, buildRemoteViews(context.applicationContext, snapshot))
        }
      } catch (_: Exception) {
      } finally {
        pendingResult.finish()
      }
    }
  }

  companion object {
    fun buildRemoteViews(context: Context, snapshot: FinanceWidgetSnapshot): RemoteViews {
      val views = RemoteViews(context.packageName, R.layout.widget_home_bank_jars)
      val hide = snapshot.hideBalances
      val cur = snapshot.currencyCode
      val backingLabel = if (snapshot.homeBankAudit.isFullyBacked) {
        "100% Real-Cash Backed"
      } else {
        "Action Needed: Top Up Backing"
      }
      views.setTextViewText(R.id.widget_hb_backing_status, backingLabel)
      views.setTextViewText(R.id.widget_hb_pending_badge, "${snapshot.pendingApprovalsCount} pending")
      views.setTextViewText(
        R.id.widget_hb_spend_value,
        FinanceWidgetDataLoader.formatDisplayAmount(snapshot.spendJarTotalCents, cur, hide)
      )
      views.setTextViewText(
        R.id.widget_hb_save_value,
        FinanceWidgetDataLoader.formatDisplayAmount(snapshot.saveJarTotalCents, cur, hide)
      )
      views.setTextViewText(
        R.id.widget_hb_give_value,
        FinanceWidgetDataLoader.formatDisplayAmount(snapshot.giveJarTotalCents, cur, hide)
      )
      val reserveText = FinanceWidgetDataLoader.formatDisplayAmount(snapshot.homeBankAudit.backedRealMoneyCents, cur, hide)
      views.setTextViewText(
        R.id.widget_hb_summary_line,
        "Treasury Reserve: $reserveText • ${snapshot.activeJarsCount} active jars"
      )
      val openHb = financeDeepLinkPendingIntent(context, "familyos://finance_homebank", 6301)
      views.setOnClickPendingIntent(R.id.widget_hb_header, openHb)
      views.setOnClickPendingIntent(R.id.widget_hb_open_cta, openHb)
      views.setOnClickPendingIntent(
        R.id.widget_hb_btn_refresh,
        financeActionBroadcastIntent(context, FinanceWidgetActionReceiver.ACTION_REFRESH_FINANCE_WIDGETS, 6302)
      )
      return views
    }
  }
}

class GoalsWishlistWidgetProvider : AppWidgetProvider() {
  override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
    if (appWidgetIds.isEmpty()) return
    val pendingResult = goAsync()
    CoroutineScope(Dispatchers.IO).launch {
      try {
        val snapshot = FinanceWidgetDataLoader.loadSnapshot(context.applicationContext)
        appWidgetIds.forEach { id ->
          appWidgetManager.updateAppWidget(id, buildRemoteViews(context.applicationContext, snapshot))
        }
      } catch (_: Exception) {
      } finally {
        pendingResult.finish()
      }
    }
  }

  companion object {
    fun buildRemoteViews(context: Context, snapshot: FinanceWidgetSnapshot): RemoteViews {
      val views = RemoteViews(context.packageName, R.layout.widget_goals_wishlist)
      val hide = snapshot.hideBalances
      val cur = snapshot.currencyCode
      views.setTextViewText(R.id.widget_goals_pct_badge, "${snapshot.overallGoalFundedPercent}% funded")

      val rows = listOf(
        Triple(R.id.widget_goal_row_1, R.id.widget_goal_1_title, R.id.widget_goal_1_pct) to R.id.widget_goal_1_meta,
        Triple(R.id.widget_goal_row_2, R.id.widget_goal_2_title, R.id.widget_goal_2_pct) to R.id.widget_goal_2_meta
      )
      if (snapshot.topGoals.isEmpty()) {
        views.setViewVisibility(R.id.widget_goals_empty, View.VISIBLE)
        rows.forEach { (ids, _) -> views.setViewVisibility(ids.first, View.GONE) }
      } else {
        views.setViewVisibility(R.id.widget_goals_empty, View.GONE)
        rows.forEachIndexed { idx, (ids, metaId) ->
          val item = snapshot.topGoals.getOrNull(idx)
          if (item == null) {
            views.setViewVisibility(ids.first, View.GONE)
          } else {
            views.setViewVisibility(ids.first, View.VISIBLE)
            views.setTextViewText(ids.second, item.title)
            views.setTextViewText(ids.third, "${item.progressPercent}%")
            val savedStr = FinanceWidgetDataLoader.formatDisplayAmount(item.savedCents, cur, hide)
            val targetStr = FinanceWidgetDataLoader.formatDisplayAmount(item.targetCents, cur, hide)
            views.setTextViewText(metaId, "$savedStr / $targetStr")
          }
        }
      }
      val openGoals = financeDeepLinkPendingIntent(context, "familyos://finance_goals", 6401)
      views.setOnClickPendingIntent(R.id.widget_goals_header, openGoals)
      views.setOnClickPendingIntent(R.id.widget_goals_open_cta, openGoals)
      views.setOnClickPendingIntent(
        R.id.widget_goals_btn_refresh,
        financeActionBroadcastIntent(context, FinanceWidgetActionReceiver.ACTION_REFRESH_FINANCE_WIDGETS, 6402)
      )
      return views
    }
  }
}
