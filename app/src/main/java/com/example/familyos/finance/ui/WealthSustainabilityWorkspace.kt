package com.example.familyos.finance.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Eco
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Savings
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.automirrored.filled.ShowChart
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.familyos.domain.CashFlowSummary
import com.example.familyos.domain.FinanceCalculationEngine
import com.example.familyos.domain.WealthSustainabilityEngine
import com.example.familyos.model.*
import com.example.familyos.ui.*
import com.example.ui.theme.FrauncesFontFamily
import java.util.Locale
import kotlin.math.roundToLong

// Warm Generational Prosperity Editorial Palette Accents
internal val WealthEmeraldDeep = Color(0xFF134E3A)
internal val WealthEmeraldPrimary = Color(0xFF1B6B50)
internal val WealthGoldAccent = Color(0xFFB7791F)
internal val WealthIndigoAccent = Color(0xFF3949AB)
internal val WealthRoseAlert = Color(0xFFC64B4B)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun WealthSustainabilityTabHost(
  viewModel: MainViewModel,
  familyMembers: List<FamilyMember>,
  currencyCode: String,
  hideBalances: Boolean,
  cashFlowSummary: CashFlowSummary,
  creditCards: List<CreditCardAccount>,
  homeBankAccounts: List<HomeBankAccount>,
  householdName: String
) {
  LaunchedEffect(familyMembers) {
    viewModel.syncWealthHouseholdRoster(familyMembers)
  }

  val snapshot by viewModel.wealthSnapshot.collectAsStateWithLifecycle()
  val activeSection by viewModel.wealthActiveSection.collectAsStateWithLifecycle()
  val selectedAgeTier by viewModel.wealthSelectedAgeTier.collectAsStateWithLifecycle()
  val netWorthReport by viewModel.wealthNetWorthReport.collectAsStateWithLifecycle()
  val ecoSummary by viewModel.wealthEcoSavingsSummary.collectAsStateWithLifecycle()
  val masteryOverview by viewModel.wealthMasteryOverview.collectAsStateWithLifecycle()
  val allLessons by viewModel.wealthAllLessons.collectAsStateWithLifecycle()
  val aiCoachState by viewModel.wealthAiCoachState.collectAsStateWithLifecycle()
  val printUiState by viewModel.wealthPrintUiState.collectAsStateWithLifecycle()

  var showAssetDialog by remember { mutableStateOf(false) }
  var editingAsset by remember { mutableStateOf<WealthAssetItem?>(null) }
  var showLiabilityDialog by remember { mutableStateOf(false) }
  var editingLiability by remember { mutableStateOf<WealthLiabilityItem?>(null) }
  var showSinkingFundDialog by remember { mutableStateOf(false) }
  var editingSinkingFund by remember { mutableStateOf<WealthSinkingFund?>(null) }
  var showEcoDialog by remember { mutableStateOf(false) }
  var editingEco by remember { mutableStateOf<EcoSavingsEntry?>(null) }
  var showLegacyDialog by remember { mutableStateOf(false) }
  var activeLesson by remember { mutableStateOf<WealthLessonModule?>(null) }

  Column(
    modifier = Modifier.fillMaxWidth().testTag("wealth_sustainability_workspace"),
    verticalArrangement = Arrangement.spacedBy(14.dp)
  ) {
    // 1. Generational Prosperity Editorial Hero Card
    GenerationalProsperityHeroCard(
      netWorthReport = netWorthReport,
      ecoSummary = ecoSummary,
      masteryOverview = masteryOverview,
      currencyCode = currencyCode,
      hideBalances = hideBalances
    )

    // 2. Subtle Educational Financial Literacy Notice
    Surface(
      shape = RoundedCornerShape(14.dp),
      color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
      modifier = Modifier.fillMaxWidth()
    ) {
      Row(
        modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
      ) {
        Icon(
          Icons.Filled.Info,
          contentDescription = null,
          tint = MaterialTheme.colorScheme.onSurfaceVariant,
          modifier = Modifier.size(16.dp)
        )
        Text(
          text = "Educational family literacy & household planning tools — not licensed financial, tax, or investment advice.",
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant
        )
      }
    }

    // 3. Age-Tier Selector Chips
    Row(
      modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
      horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
      WealthAgeTier.entries.forEach { tier ->
        FilterChip(
          selected = selectedAgeTier == tier,
          onClick = { viewModel.selectWealthAgeTier(tier) },
          label = { Text("${tier.label} (${tier.ageHint})") },
          modifier = Modifier.testTag("wealth_age_tier_${tier.name.lowercase(Locale.US)}")
        )
      }
    }

    // 4. 5-Section Workspace Switcher
    Row(
      modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
      horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
      WealthWorkspaceSection.entries.forEach { sec ->
        val selected = activeSection == sec
        val icon = when (sec) {
          WealthWorkspaceSection.DASHBOARD -> Icons.Filled.AccountBalance
          WealthWorkspaceSection.ACADEMY -> Icons.Filled.School
          WealthWorkspaceSection.SIMULATORS -> Icons.AutoMirrored.Filled.ShowChart
          WealthWorkspaceSection.KIDS_COUNCIL -> Icons.Filled.Groups
          WealthWorkspaceSection.COACH_PRINT -> Icons.Filled.AutoAwesome
        }
        FilterChip(
          selected = selected,
          onClick = { viewModel.selectWealthWorkspaceSection(sec) },
          leadingIcon = { Icon(icon, contentDescription = null, modifier = Modifier.size(16.dp)) },
          label = { Text(sec.label, fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium) },
          modifier = Modifier.testTag("wealth_section_${sec.name.lowercase(Locale.US)}")
        )
      }
    }

    // 5. Active Sub-Workspace Content
    when (activeSection) {
      WealthWorkspaceSection.DASHBOARD -> {
        WealthDashboardSectionContent(
          snapshot = snapshot,
          netWorthReport = netWorthReport,
          ecoSummary = ecoSummary,
          currencyCode = currencyCode,
          hideBalances = hideBalances,
          onAddAsset = { editingAsset = null; showAssetDialog = true },
          onEditAsset = { editingAsset = it; showAssetDialog = true },
          onAddLiability = { editingLiability = null; showLiabilityDialog = true },
          onEditLiability = { editingLiability = it; showLiabilityDialog = true },
          onAddSinkingFund = { editingSinkingFund = null; showSinkingFundDialog = true },
          onEditSinkingFund = { editingSinkingFund = it; showSinkingFundDialog = true },
          onQuickFundSinkingFund = { id, amt -> viewModel.contributeToWealthSinkingFund(id, amt) },
          onAddEcoHabit = { editingEco = null; showEcoDialog = true },
          onEditEcoHabit = { editingEco = it; showEcoDialog = true },
          onToggleEcoHabit = { viewModel.toggleEcoSavingsEntryActive(it) },
          onEditLegacy = { showLegacyDialog = true },
          onOpenSimulators = { viewModel.selectWealthWorkspaceSection(WealthWorkspaceSection.SIMULATORS) }
        )
      }

      WealthWorkspaceSection.ACADEMY -> {
        WealthAcademySectionContent(
          lessons = allLessons,
          selectedAgeTier = selectedAgeTier,
          snapshot = snapshot,
          masteryOverview = masteryOverview,
          onOpenLesson = { activeLesson = it },
          onDeleteAiLesson = { viewModel.deleteCustomWealthAiLesson(it) },
          onOpenAiCoach = { viewModel.selectWealthWorkspaceSection(WealthWorkspaceSection.COACH_PRINT) }
        )
      }

      WealthWorkspaceSection.SIMULATORS -> {
        WealthSimulatorsSectionContent(
          currencyCode = currencyCode,
          cashFlowSummary = cashFlowSummary,
          netWorthReport = netWorthReport,
          ecoSummary = ecoSummary,
          creditCards = creditCards,
          liabilities = snapshot.liabilities
        )
      }

      WealthWorkspaceSection.KIDS_COUNCIL -> {
        WealthKidsAndCouncilSectionContent(
          snapshot = snapshot,
          familyMembers = familyMembers,
          homeBankAccounts = homeBankAccounts,
          currencyCode = currencyCode,
          netWorthReport = netWorthReport,
          ecoSummary = ecoSummary,
          onSaveKidProfile = { viewModel.saveKidFourJarProfile(it) },
          onToggleKidChallenge = { chId, mId, mName -> viewModel.toggleKidMoneyChallenge(chId, mId, mName) },
          onRecordMoneyCouncil = { wins, focus, ecoCommit, kidsHi, people ->
            viewModel.recordFamilyMoneyCouncil(wins, focus, ecoCommit, kidsHi, people)
          },
          onOpenPrintKidChart = { viewModel.selectWealthWorkspaceSection(WealthWorkspaceSection.COACH_PRINT) }
        )
      }

      WealthWorkspaceSection.COACH_PRINT -> {
        WealthCoachAndPrintSectionContent(
          householdName = householdName,
          currencyCode = currencyCode,
          selectedAgeTier = selectedAgeTier,
          snapshot = snapshot,
          netWorthReport = netWorthReport,
          ecoSummary = ecoSummary,
          masteryOverview = masteryOverview,
          homeBankAccounts = homeBankAccounts,
          aiCoachState = aiCoachState,
          printUiState = printUiState,
          onAskAiCoach = { prompt, tier -> viewModel.generateAiWealthCoachPlan(prompt, tier) },
          onSaveAiPlan = { includeTrackers -> viewModel.savePreviewedAiWealthCoachPlan(includeTrackers) },
          onClearAiCoach = { viewModel.clearAiWealthCoachState() },
          onGenerateArt = { sheetType -> viewModel.generateWealthPrintableArtwork(sheetType) }
        )
      }
    }
  }

  // ---- Interactive Modals ----
  activeLesson?.let { lesson ->
    WealthLessonRunnerDialog(
      lesson = lesson,
      onDismiss = { activeLesson = null },
      onCompleteQuiz = { correct, total ->
        viewModel.completeWealthLessonQuiz(lesson, correct, total)
        activeLesson = null
      },
      onJumpToSimulators = {
        activeLesson = null
        viewModel.selectWealthWorkspaceSection(WealthWorkspaceSection.SIMULATORS)
      }
    )
  }

  if (showAssetDialog) {
    WealthAssetEditorDialog(
      existing = editingAsset,
      onDismiss = { showAssetDialog = false },
      onSave = {
        viewModel.saveWealthAsset(it)
        showAssetDialog = false
      },
      onDelete = editingAsset?.let { a ->
        {
          viewModel.deleteWealthAsset(a.id)
          showAssetDialog = false
        }
      }
    )
  }

  if (showLiabilityDialog) {
    WealthLiabilityEditorDialog(
      existing = editingLiability,
      onDismiss = { showLiabilityDialog = false },
      onSave = {
        viewModel.saveWealthLiability(it)
        showLiabilityDialog = false
      },
      onDelete = editingLiability?.let { l ->
        {
          viewModel.deleteWealthLiability(l.id)
          showLiabilityDialog = false
        }
      }
    )
  }

  if (showSinkingFundDialog) {
    WealthSinkingFundEditorDialog(
      existing = editingSinkingFund,
      onDismiss = { showSinkingFundDialog = false },
      onSave = {
        viewModel.saveWealthSinkingFund(it)
        showSinkingFundDialog = false
      },
      onDelete = editingSinkingFund?.let { sf ->
        {
          viewModel.deleteWealthSinkingFund(sf.id)
          showSinkingFundDialog = false
        }
      }
    )
  }

  if (showEcoDialog) {
    EcoSavingsHabitEditorDialog(
      existing = editingEco,
      onDismiss = { showEcoDialog = false },
      onSave = {
        viewModel.saveEcoSavingsEntry(it)
        showEcoDialog = false
      },
      onDelete = editingEco?.let { e ->
        {
          viewModel.deleteEcoSavingsEntry(e.id)
          showEcoDialog = false
        }
      }
    )
  }

  if (showLegacyDialog) {
    FamilyLegacyEditorDialog(
      currentStatement = snapshot.familyLegacyStatement,
      currentGivingGoal = snapshot.givingPercentGoal,
      onDismiss = { showLegacyDialog = false },
      onSave = { stmt, pct ->
        viewModel.updateFamilyLegacy(stmt, pct)
        showLegacyDialog = false
      }
    )
  }
}

@Composable
private fun GenerationalProsperityHeroCard(
  netWorthReport: HouseholdNetWorthReport,
  ecoSummary: EcoSavingsSummary,
  masteryOverview: WealthMasteryOverview,
  currencyCode: String,
  hideBalances: Boolean
) {
  Surface(
    modifier = Modifier.fillMaxWidth().testTag("wealth_prosperity_hero"),
    shape = RoundedCornerShape(24.dp),
    color = Color.Transparent,
    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.2f))
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .background(Brush.linearGradient(listOf(WealthEmeraldDeep, WealthEmeraldPrimary, Color(0xFF1F5D4E))))
        .padding(18.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = "FAMILY WEALTH & SUSTAINABILITY",
            style = MaterialTheme.typography.labelSmall,
            color = Color(0xFFD1FAE5),
            fontWeight = FontWeight.SemiBold
          )
          Text(
            text = if (hideBalances) "••••" else WealthSustainabilityEngine.formatCompactCurrency(netWorthReport.netWorthCents, currencyCode),
            style = MaterialTheme.typography.headlineMedium,
            fontFamily = FrauncesFontFamily,
            fontWeight = FontWeight.Bold,
            color = Color.White
          )
          Text(
            text = "Live Household Net Worth",
            style = MaterialTheme.typography.labelSmall,
            color = Color.White.copy(alpha = 0.8f)
          )
        }
        Surface(
          shape = RoundedCornerShape(999.dp),
          color = Color(0xFFFEF3C7).copy(alpha = 0.2f),
          border = BorderStroke(1.dp, Color(0xFFFDE68A).copy(alpha = 0.5f))
        ) {
          Text(
            text = "${masteryOverview.tierLabel} • ${masteryOverview.householdMasteryPercent}%",
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = Color(0xFFFEF3C7),
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
          )
        }
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
      ) {
        HeroStatPill(
          label = "Runway",
          value = "${String.format(Locale.US, "%.1f", netWorthReport.emergencyRunwayMonths)} mo",
          modifier = Modifier.weight(1f)
        )
        HeroStatPill(
          label = "Savings Rate",
          value = "${netWorthReport.monthlySavingsRatePercent}%",
          modifier = Modifier.weight(1f)
        )
        HeroStatPill(
          label = "Eco-Savings/Yr",
          value = if (hideBalances) "•••" else WealthSustainabilityEngine.formatCompactCurrency(ecoSummary.annualizedEcoHabitSavingsCents, currencyCode),
          modifier = Modifier.weight(1f)
        )
      }
    }
  }
}

@Composable
private fun HeroStatPill(label: String, value: String, modifier: Modifier = Modifier) {
  Surface(
    shape = RoundedCornerShape(14.dp),
    color = Color.White.copy(alpha = 0.13f),
    modifier = modifier
  ) {
    Column(
      modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
      verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
      Text(label, style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.78f), maxLines = 1)
      Text(value, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = Color.White, maxLines = 1)
    }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun WealthDashboardSectionContent(
  snapshot: WealthSustainabilitySnapshot,
  netWorthReport: HouseholdNetWorthReport,
  ecoSummary: EcoSavingsSummary,
  currencyCode: String,
  hideBalances: Boolean,
  onAddAsset: () -> Unit,
  onEditAsset: (WealthAssetItem) -> Unit,
  onAddLiability: () -> Unit,
  onEditLiability: (WealthLiabilityItem) -> Unit,
  onAddSinkingFund: () -> Unit,
  onEditSinkingFund: (WealthSinkingFund) -> Unit,
  onQuickFundSinkingFund: (String, Long) -> Unit,
  onAddEcoHabit: () -> Unit,
  onEditEcoHabit: (EcoSavingsEntry) -> Unit,
  onToggleEcoHabit: (String) -> Unit,
  onEditLegacy: () -> Unit,
  onOpenSimulators: () -> Unit
) {
  Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
    // 1. Live Net Worth, Assets & Debt Breakdown Card
    Card(
      shape = RoundedCornerShape(22.dp),
      colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
      border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
      Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically
        ) {
          Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Filled.AccountBalance, contentDescription = null, tint = WealthEmeraldPrimary)
            Column {
              Text("Assets, Debt & Runway", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
              Text("Live Finance Hub cash & cards + long-term wealth", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
          }
        }

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
          MetricSummaryTile(
            title = "Total Assets",
            value = if (hideBalances) "••••" else WealthSustainabilityEngine.formatCompactCurrency(netWorthReport.totalAssetsCents, currencyCode),
            subtitle = "Cash ${WealthSustainabilityEngine.formatCompactCurrency(netWorthReport.liquidCashCents, currencyCode)}",
            accent = WealthEmeraldPrimary,
            modifier = Modifier.weight(1f)
          )
          MetricSummaryTile(
            title = "Total Debt",
            value = if (hideBalances) "••••" else WealthSustainabilityEngine.formatCompactCurrency(netWorthReport.totalLiabilitiesCents, currencyCode),
            subtitle = "Debt/Asset ${netWorthReport.debtToAssetPercent}%",
            accent = WealthRoseAlert,
            modifier = Modifier.weight(1f)
          )
        }

        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
          FilledTonalButton(
            onClick = onAddAsset,
            modifier = Modifier.heightIn(min = 48.dp).testTag("wealth_add_asset_btn")
          ) {
            Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(4.dp))
            Text("Long-Term Asset")
          }
          OutlinedButton(
            onClick = onAddLiability,
            modifier = Modifier.heightIn(min = 48.dp).testTag("wealth_add_liability_btn")
          ) {
            Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(4.dp))
            Text("Loan / Liability")
          }
          TextButton(
            onClick = onOpenSimulators,
            modifier = Modifier.heightIn(min = 48.dp)
          ) {
            Icon(Icons.AutoMirrored.Filled.TrendingUp, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(4.dp))
            Text("Run Debt & FI Lab")
          }
        }

        if (snapshot.assets.isNotEmpty()) {
          HorizontalDivider()
          Text("Long-Term Assets (${snapshot.assets.size})", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
          snapshot.assets.forEach { asset ->
            Surface(
              shape = RoundedCornerShape(14.dp),
              color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.42f),
              modifier = Modifier.fillMaxWidth().clickable { onEditAsset(asset) }
            ) {
              Row(
                modifier = Modifier.padding(12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
              ) {
                Column(modifier = Modifier.weight(1f)) {
                  Text(asset.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                  Text("${asset.category.label} • Est. ${asset.annualReturnEstimatePercent}%/yr", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Text(
                  text = if (hideBalances) "••••" else FinanceCalculationEngine.formatCurrencyCents(asset.currentValueCents, currencyCode),
                  style = MaterialTheme.typography.titleSmall,
                  fontWeight = FontWeight.Bold,
                  color = WealthEmeraldPrimary
                )
              }
            }
          }
        }

        if (snapshot.liabilities.isNotEmpty()) {
          HorizontalDivider()
          Text("Long-Term Liabilities (${snapshot.liabilities.size})", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
          snapshot.liabilities.forEach { liab ->
            Surface(
              shape = RoundedCornerShape(14.dp),
              color = WealthRoseAlert.copy(alpha = 0.08f),
              modifier = Modifier.fillMaxWidth().clickable { onEditLiability(liab) }
            ) {
              Row(
                modifier = Modifier.padding(12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
              ) {
                Column(modifier = Modifier.weight(1f)) {
                  Text(liab.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                  Text("${liab.category.label} • ${liab.aprPercent}% APR", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Text(
                  text = if (hideBalances) "••••" else FinanceCalculationEngine.formatCurrencyCents(liab.balanceCents, currencyCode),
                  style = MaterialTheme.typography.titleSmall,
                  fontWeight = FontWeight.Bold,
                  color = WealthRoseAlert
                )
              }
            }
          }
        }
      }
    }

    // 2. Milestone Wealth Goals & Sinking Funds Tracker
    Card(
      shape = RoundedCornerShape(22.dp),
      colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
      border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
      Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically
        ) {
          Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
            Icon(Icons.Filled.Savings, contentDescription = null, tint = WealthGoldAccent)
            Column {
              Text("Wealth Milestones & Sinking Funds", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
              Text("Pre-fund safety, home efficiency & generational goals", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
          }
          FilledTonalButton(
            onClick = onAddSinkingFund,
            modifier = Modifier.heightIn(min = 48.dp).testTag("wealth_add_sinking_fund_btn")
          ) {
            Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(4.dp))
            Text("Fund")
          }
        }

        snapshot.sinkingFunds.forEach { sf ->
          val pct = if (sf.targetAmountCents > 0L) {
            (sf.savedAmountCents.toFloat() / sf.targetAmountCents.toFloat()).coerceIn(0f, 1f)
          } else 0f
          Surface(
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.42f),
            modifier = Modifier.fillMaxWidth()
          ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
              ) {
                Column(modifier = Modifier.weight(1f)) {
                  Text(sf.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                  Text("${sf.pillar.shortLabel} • ${sf.targetDateLabel}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                IconButton(onClick = { onEditSinkingFund(sf) }, modifier = Modifier.minimumInteractiveComponentSize()) {
                  Icon(Icons.Filled.Edit, contentDescription = "Edit sinking fund", modifier = Modifier.size(18.dp))
                }
              }
              LinearProgressIndicator(
                progress = { pct },
                modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp)),
                color = WealthEmeraldPrimary
              )
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
              ) {
                Text(
                  text = if (hideBalances) "${(pct * 100).toInt()}% funded" else "${FinanceCalculationEngine.formatCurrencyCents(sf.savedAmountCents, currencyCode)} / ${FinanceCalculationEngine.formatCurrencyCents(sf.targetAmountCents, currencyCode)}",
                  style = MaterialTheme.typography.labelMedium,
                  fontWeight = FontWeight.SemiBold
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                  AssistChip(
                    onClick = { onQuickFundSinkingFund(sf.id, 5_000L) },
                    label = { Text("+$50") }
                  )
                  AssistChip(
                    onClick = { onQuickFundSinkingFund(sf.id, 10_000L) },
                    label = { Text("+$100") }
                  )
                }
              }
            }
          }
        }
      }
    }

    // 3. Utility, Food Waste & Sustainable Savings Tracker (Live Connected to Kitchen Waste)
    Card(
      shape = RoundedCornerShape(22.dp),
      colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
      border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
      Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically
        ) {
          Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
            Icon(Icons.Filled.Eco, contentDescription = null, tint = Color(0xFF0F766E))
            Column {
              Text("Eco-Living & Waste Savings Tracker", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
              Text("Live Food Waste bridge + monthly home efficiency habits", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
          }
          FilledTonalButton(
            onClick = onAddEcoHabit,
            modifier = Modifier.heightIn(min = 48.dp).testTag("wealth_add_eco_btn")
          ) {
            Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(4.dp))
            Text("Habit")
          }
        }

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          MetricSummaryTile(
            title = "Annual Eco-Savings",
            value = WealthSustainabilityEngine.formatCompactCurrency(ecoSummary.annualizedEcoHabitSavingsCents, currencyCode),
            subtitle = "${ecoSummary.estimatedAnnualCo2ReducedKg.toInt()} kg CO₂e/yr",
            accent = Color(0xFF0F766E),
            modifier = Modifier.weight(1f)
          )
          MetricSummaryTile(
            title = "10-Yr Invested Value",
            value = WealthSustainabilityEngine.formatCompactCurrency(ecoSummary.tenYearInvestedEcoValueCents, currencyCode),
            subtitle = "If eco-savings grow @ 7%",
            accent = WealthIndigoAccent,
            modifier = Modifier.weight(1f)
          )
        }

        // Live Kitchen Food Waste Bridge Banner
        Surface(
          shape = RoundedCornerShape(14.dp),
          color = if (ecoSummary.recentFoodWasteLossCents > 0L) WealthGoldAccent.copy(alpha = 0.12f) else WealthEmeraldPrimary.copy(alpha = 0.1f),
          modifier = Modifier.fillMaxWidth()
        ) {
          Text(
            text = if (ecoSummary.recentFoodWasteLossCents > 0L) {
              "Live Kitchen Bridge (30d): ${FinanceCalculationEngine.formatCurrencyCents(ecoSummary.recentFoodWasteLossCents, currencyCode)} logged across ${ecoSummary.foodWasteEventsCount} food waste item(s). Cutting this in half adds ${FinanceCalculationEngine.formatCurrencyCents(ecoSummary.recentFoodWasteLossCents * 6L, currencyCode)}/yr to family wealth!"
            } else {
              "Live Kitchen Bridge (30d): Zero logged food waste — awesome zero-waste stewardship!"
            },
            style = MaterialTheme.typography.bodySmall,
            modifier = Modifier.padding(12.dp)
          )
        }

        snapshot.ecoEntries.forEach { entry ->
          Surface(
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.38f),
            modifier = Modifier.fillMaxWidth().clickable { onEditEcoHabit(entry) }
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween
            ) {
              Column(modifier = Modifier.weight(1f)) {
                Text(entry.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                Text(
                  "${entry.category.label} • Saves ${FinanceCalculationEngine.formatCurrencyCents(entry.estimatedMonthlySavingsCents, currencyCode)}/mo • ${entry.estimatedMonthlyCo2Kg.toInt()} kg CO₂e",
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant
                )
              }
              Switch(
                checked = entry.isActiveHabit,
                onCheckedChange = { onToggleEcoHabit(entry.id) }
              )
            }
          }
        }
      }
    }

    // 4. Family Legacy Statement & Giving Commitment Card
    Card(
      shape = RoundedCornerShape(22.dp),
      colors = CardDefaults.cardColors(containerColor = WealthGoldAccent.copy(alpha = 0.10f)),
      border = BorderStroke(1.dp, WealthGoldAccent.copy(alpha = 0.35f))
    ) {
      Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically
        ) {
          Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Filled.Favorite, contentDescription = null, tint = WealthGoldAccent)
            Text("Family Legacy & Giving (${snapshot.givingPercentGoal}%)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
          }
          TextButton(onClick = onEditLegacy, modifier = Modifier.heightIn(min = 48.dp)) {
            Text("Edit")
          }
        }
        Text(
          text = "\"${snapshot.familyLegacyStatement}\"",
          style = MaterialTheme.typography.bodyMedium,
          fontFamily = FrauncesFontFamily,
          color = MaterialTheme.colorScheme.onSurface
        )
      }
    }
  }
}

@Composable
internal fun MetricSummaryTile(
  title: String,
  value: String,
  subtitle: String,
  accent: Color,
  modifier: Modifier = Modifier
) {
  Surface(
    shape = RoundedCornerShape(16.dp),
    color = accent.copy(alpha = 0.10f),
    border = BorderStroke(1.dp, accent.copy(alpha = 0.25f)),
    modifier = modifier
  ) {
    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
      Text(title, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
      Text(value, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = accent, maxLines = 1)
      Text(subtitle, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
  }
}

// =========================================================================
// EDITOR DIALOGS FOR ASSETS, LIABILITIES, SINKING FUNDS, ECO & LEGACY
// =========================================================================

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun WealthAssetEditorDialog(
  existing: WealthAssetItem?,
  onDismiss: () -> Unit,
  onSave: (WealthAssetItem) -> Unit,
  onDelete: (() -> Unit)?
) {
  var name by remember { mutableStateOf(existing?.name.orEmpty()) }
  var category by remember { mutableStateOf(existing?.category ?: WealthAssetCategory.RETIREMENT) }
  var valueDollars by remember { mutableStateOf(if (existing != null && existing.currentValueCents > 0L) (existing.currentValueCents / 100.0).toInt().toString() else "") }
  var returnPct by remember { mutableStateOf(existing?.annualReturnEstimatePercent?.toString() ?: "7.0") }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text(if (existing == null) "Add Long-Term Asset" else "Edit Asset") },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Asset Name (e.g., 401k, Home Equity)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
          WealthAssetCategory.entries.forEach { cat ->
            FilterChip(selected = category == cat, onClick = { category = cat }, label = { Text(cat.label) })
          }
        }
        OutlinedTextField(
          value = valueDollars,
          onValueChange = { valueDollars = it.filter { ch -> ch.isDigit() || ch == '.' } },
          label = { Text("Current Value ($)") },
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
          singleLine = true,
          modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
          value = returnPct,
          onValueChange = { returnPct = it.filter { ch -> ch.isDigit() || ch == '.' } },
          label = { Text("Est. Annual Growth (%)") },
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
          singleLine = true,
          modifier = Modifier.fillMaxWidth()
        )
      }
    },
    confirmButton = {
      Button(
        onClick = {
          val cents = ((valueDollars.toDoubleOrNull() ?: 0.0) * 100.0).roundToLong().coerceAtLeast(0L)
          onSave(
            (existing ?: WealthAssetItem()).copy(
              name = name.ifBlank { category.label },
              category = category,
              currentValueCents = cents,
              annualReturnEstimatePercent = (returnPct.toDoubleOrNull() ?: 7.0).coerceIn(0.0, 25.0)
            )
          )
        }
      ) { Text("Save") }
    },
    dismissButton = {
      Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        if (onDelete != null) {
          TextButton(onClick = onDelete) { Text("Delete", color = WealthRoseAlert) }
        }
        TextButton(onClick = onDismiss) { Text("Cancel") }
      }
    }
  )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun WealthLiabilityEditorDialog(
  existing: WealthLiabilityItem?,
  onDismiss: () -> Unit,
  onSave: (WealthLiabilityItem) -> Unit,
  onDelete: (() -> Unit)?
) {
  var name by remember { mutableStateOf(existing?.name.orEmpty()) }
  var category by remember { mutableStateOf(existing?.category ?: WealthLiabilityCategory.MORTGAGE) }
  var balanceDollars by remember { mutableStateOf(if (existing != null && existing.balanceCents > 0L) (existing.balanceCents / 100.0).toInt().toString() else "") }
  var apr by remember { mutableStateOf(existing?.aprPercent?.toString() ?: "6.5") }
  var minPayDollars by remember { mutableStateOf(if (existing != null && existing.minimumMonthlyPaymentCents > 0L) (existing.minimumMonthlyPaymentCents / 100.0).toInt().toString() else "") }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text(if (existing == null) "Add Loan or Liability" else "Edit Liability") },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Name (e.g., Home Mortgage, Auto Loan)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
          WealthLiabilityCategory.entries.forEach { cat ->
            FilterChip(selected = category == cat, onClick = { category = cat }, label = { Text(cat.label) })
          }
        }
        OutlinedTextField(
          value = balanceDollars,
          onValueChange = { balanceDollars = it.filter { ch -> ch.isDigit() || ch == '.' } },
          label = { Text("Remaining Balance ($)") },
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
          singleLine = true,
          modifier = Modifier.fillMaxWidth()
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          OutlinedTextField(
            value = apr,
            onValueChange = { apr = it.filter { ch -> ch.isDigit() || ch == '.' } },
            label = { Text("APR (%)") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            singleLine = true,
            modifier = Modifier.weight(1f)
          )
          OutlinedTextField(
            value = minPayDollars,
            onValueChange = { minPayDollars = it.filter { ch -> ch.isDigit() || ch == '.' } },
            label = { Text("Min/Mo ($)") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            singleLine = true,
            modifier = Modifier.weight(1f)
          )
        }
      }
    },
    confirmButton = {
      Button(
        onClick = {
          val bal = ((balanceDollars.toDoubleOrNull() ?: 0.0) * 100.0).roundToLong().coerceAtLeast(0L)
          val minP = ((minPayDollars.toDoubleOrNull() ?: 0.0) * 100.0).roundToLong().coerceAtLeast(0L)
          onSave(
            (existing ?: WealthLiabilityItem()).copy(
              name = name.ifBlank { category.label },
              category = category,
              balanceCents = bal,
              aprPercent = (apr.toDoubleOrNull() ?: 6.5).coerceIn(0.0, 45.0),
              minimumMonthlyPaymentCents = minP
            )
          )
        }
      ) { Text("Save") }
    },
    dismissButton = {
      Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        if (onDelete != null) {
          TextButton(onClick = onDelete) { Text("Delete", color = WealthRoseAlert) }
        }
        TextButton(onClick = onDismiss) { Text("Cancel") }
      }
    }
  )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun WealthSinkingFundEditorDialog(
  existing: WealthSinkingFund?,
  onDismiss: () -> Unit,
  onSave: (WealthSinkingFund) -> Unit,
  onDelete: (() -> Unit)?
) {
  var title by remember { mutableStateOf(existing?.title.orEmpty()) }
  var pillar by remember { mutableStateOf(existing?.pillar ?: WealthPillar.EMERGENCY_DEBT_CREDIT) }
  var targetDollars by remember { mutableStateOf(if (existing != null) (existing.targetAmountCents / 100.0).toInt().toString() else "2000") }
  var savedDollars by remember { mutableStateOf(if (existing != null) (existing.savedAmountCents / 100.0).toInt().toString() else "0") }
  var targetLabel by remember { mutableStateOf(existing?.targetDateLabel ?: "12 months") }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text(if (existing == null) "New Wealth Milestone / Sinking Fund" else "Edit Sinking Fund") },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Goal Name (e.g., Solar Fund, Car Repair)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
          WealthPillar.entries.forEach { p ->
            FilterChip(selected = pillar == p, onClick = { pillar = p }, label = { Text(p.shortLabel) })
          }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          OutlinedTextField(
            value = savedDollars,
            onValueChange = { savedDollars = it.filter { ch -> ch.isDigit() || ch == '.' } },
            label = { Text("Saved ($)") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            singleLine = true,
            modifier = Modifier.weight(1f)
          )
          OutlinedTextField(
            value = targetDollars,
            onValueChange = { targetDollars = it.filter { ch -> ch.isDigit() || ch == '.' } },
            label = { Text("Target ($)") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            singleLine = true,
            modifier = Modifier.weight(1f)
          )
        }
        OutlinedTextField(value = targetLabel, onValueChange = { targetLabel = it }, label = { Text("Target Horizon") }, singleLine = true, modifier = Modifier.fillMaxWidth())
      }
    },
    confirmButton = {
      Button(
        onClick = {
          onSave(
            (existing ?: WealthSinkingFund()).copy(
              title = title.ifBlank { "Family Sinking Fund" },
              pillar = pillar,
              savedAmountCents = ((savedDollars.toDoubleOrNull() ?: 0.0) * 100.0).roundToLong().coerceAtLeast(0L),
              targetAmountCents = ((targetDollars.toDoubleOrNull() ?: 1000.0) * 100.0).roundToLong().coerceAtLeast(100L),
              targetDateLabel = targetLabel.ifBlank { "12 months" }
            )
          )
        }
      ) { Text("Save") }
    },
    dismissButton = {
      Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        if (onDelete != null) {
          TextButton(onClick = onDelete) { Text("Delete", color = WealthRoseAlert) }
        }
        TextButton(onClick = onDismiss) { Text("Cancel") }
      }
    }
  )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun EcoSavingsHabitEditorDialog(
  existing: EcoSavingsEntry?,
  onDismiss: () -> Unit,
  onSave: (EcoSavingsEntry) -> Unit,
  onDelete: (() -> Unit)?
) {
  var title by remember { mutableStateOf(existing?.title.orEmpty()) }
  var category by remember { mutableStateOf(existing?.category ?: EcoHabitCategory.ELECTRICITY_SOLAR) }
  var monthlyDollars by remember { mutableStateOf(if (existing != null) (existing.estimatedMonthlySavingsCents / 100.0).toInt().toString() else "35") }
  var monthlyCo2 by remember { mutableStateOf(existing?.estimatedMonthlyCo2Kg?.toInt()?.toString() ?: "15") }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text(if (existing == null) "Add Sustainable Savings Habit" else "Edit Eco Habit") },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Eco Habit Title") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
          EcoHabitCategory.entries.forEach { c ->
            FilterChip(selected = category == c, onClick = { category = c }, label = { Text(c.label) })
          }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          OutlinedTextField(
            value = monthlyDollars,
            onValueChange = { monthlyDollars = it.filter { ch -> ch.isDigit() || ch == '.' } },
            label = { Text("Saves $/Mo") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            singleLine = true,
            modifier = Modifier.weight(1f)
          )
          OutlinedTextField(
            value = monthlyCo2,
            onValueChange = { monthlyCo2 = it.filter { ch -> ch.isDigit() || ch == '.' } },
            label = { Text("CO₂e kg/Mo") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            singleLine = true,
            modifier = Modifier.weight(1f)
          )
        }
      }
    },
    confirmButton = {
      Button(
        onClick = {
          onSave(
            (existing ?: EcoSavingsEntry()).copy(
              title = title.ifBlank { category.label },
              category = category,
              estimatedMonthlySavingsCents = ((monthlyDollars.toDoubleOrNull() ?: 20.0) * 100.0).roundToLong().coerceAtLeast(0L),
              estimatedMonthlyCo2Kg = (monthlyCo2.toDoubleOrNull() ?: 10.0).coerceAtLeast(0.0)
            )
          )
        }
      ) { Text("Save") }
    },
    dismissButton = {
      Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        if (onDelete != null) {
          TextButton(onClick = onDelete) { Text("Delete", color = WealthRoseAlert) }
        }
        TextButton(onClick = onDismiss) { Text("Cancel") }
      }
    }
  )
}

@Composable
private fun FamilyLegacyEditorDialog(
  currentStatement: String,
  currentGivingGoal: Int,
  onDismiss: () -> Unit,
  onSave: (String, Int) -> Unit
) {
  var statement by remember { mutableStateOf(currentStatement) }
  var givingPct by remember { mutableStateOf(currentGivingGoal.toFloat()) }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text("Family Legacy & Giving Values") },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        OutlinedTextField(
          value = statement,
          onValueChange = { statement = it },
          label = { Text("Our Family Wealth & Sustainability Motto") },
          minLines = 3,
          modifier = Modifier.fillMaxWidth()
        )
        Text("Generosity & Giving Goal: ${givingPct.toInt()}% of surplus", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
        Slider(value = givingPct, onValueChange = { givingPct = it }, valueRange = 0f..30f, steps = 29)
      }
    },
    confirmButton = {
      Button(onClick = { onSave(statement, givingPct.toInt()) }) { Text("Save") }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) { Text("Cancel") }
    }
  )
}
