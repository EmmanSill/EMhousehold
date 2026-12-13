package com.example.familyos.finance.ui

import android.graphics.Bitmap
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.Savings
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.familyos.domain.FinanceCalculationEngine
import com.example.familyos.domain.WealthPrintableRenderer
import com.example.familyos.domain.WealthSustainabilityEngine
import com.example.familyos.model.*
import com.example.ui.theme.FrauncesFontFamily
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

// =========================================================================
// 1. KID 4-JAR ALLOWANCE CHALLENGES & MONTHLY FAMILY MONEY COUNCIL
// =========================================================================

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun WealthKidsAndCouncilSectionContent(
  snapshot: WealthSustainabilitySnapshot,
  familyMembers: List<FamilyMember>,
  homeBankAccounts: List<HomeBankAccount>,
  currencyCode: String,
  netWorthReport: HouseholdNetWorthReport,
  ecoSummary: EcoSavingsSummary,
  onSaveKidProfile: (KidFourJarProfile) -> Unit,
  onToggleKidChallenge: (challengeId: String, memberId: String, memberName: String) -> Unit,
  onRecordMoneyCouncil: (
    gratitudeWins: String,
    nextMonthFocus: String,
    ecoCommitment: String,
    kidsHighlight: String,
    participants: List<String>
  ) -> Unit,
  onOpenPrintKidChart: () -> Unit
) {
  val kidProfiles = snapshot.kidJarProfiles.ifEmpty {
    listOf(KidFourJarProfile(memberId = familyMembers.firstOrNull()?.id ?: "kid_1", memberName = familyMembers.firstOrNull()?.name ?: "Family Explorer"))
  }
  var selectedKidId by remember(kidProfiles) { mutableStateOf(kidProfiles.first().memberId) }
  val activeKid = kidProfiles.firstOrNull { it.memberId == selectedKidId } ?: kidProfiles.first()
  var selectedJarFilter by remember { mutableStateOf<KidJarType?>(null) }
  var editingKidProfile by remember { mutableStateOf<KidFourJarProfile?>(null) }

  // Money Council Interactive Guided Session State
  val councilSteps = remember {
    listOf(
      "1. Celebrate Gratitude & Financial Wins",
      "2. Review Live Net Worth & Runway Pulse",
      "3. Check Sinking Funds & Debt Freedom Progress",
      "4. Celebrate Eco & Food-Waste Savings",
      "5. Kid 4-Jar Check-In & Parent Invest Match",
      "6. Pick Next Month's One Wealth & Eco Focus"
    )
  }
  var checkedCouncilSteps by remember { mutableStateOf(setOf<Int>()) }
  var gratitudeWins by remember { mutableStateOf("") }
  var nextMonthFocus by remember { mutableStateOf("") }
  var ecoCommitment by remember { mutableStateOf("") }
  var kidsHighlight by remember { mutableStateOf("") }

  val kidHomeBankCents = remember(homeBankAccounts, activeKid.memberId) {
    homeBankAccounts.filter { it.ownerMemberId == activeKid.memberId }.sumOf { it.balanceCents }
  }

  Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
    // ---- A. Kid 4-Jar Allowance Studio ----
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
              Text("Kid 4-Jar Allowance Studio", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
              Text("Connected to Home Bank • Earn, Save, Invest & Give", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
          }
          IconButton(onClick = { editingKidProfile = activeKid }, modifier = Modifier.minimumInteractiveComponentSize()) {
            Icon(Icons.Filled.Edit, contentDescription = "Customize 4-Jar splits")
          }
        }

        // Kid Selector Chips
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
          kidProfiles.forEach { kp ->
            FilterChip(
              selected = kp.memberId == activeKid.memberId,
              onClick = { selectedKidId = kp.memberId },
              label = { Text(kp.memberName) }
            )
          }
        }

        // Live Home Bank Summary Strip
        Surface(
          shape = RoundedCornerShape(14.dp),
          color = WealthEmeraldPrimary.copy(alpha = 0.10f),
          modifier = Modifier.fillMaxWidth()
        ) {
          Row(
            modifier = Modifier.padding(12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
          ) {
            Column {
              Text("${activeKid.memberName}'s Home Bank Total", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
              Text(
                FinanceCalculationEngine.formatCurrencyCents(kidHomeBankCents, currencyCode),
                style = MaterialTheme.typography.titleLarge,
                fontFamily = FrauncesFontFamily,
                fontWeight = FontWeight.Bold,
                color = WealthEmeraldPrimary
              )
            }
            Column(horizontalAlignment = Alignment.End) {
              Text("Parent Invest Match", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
              Text("+${activeKid.parentInvestMatchPercent}%", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = WealthIndigoAccent)
            }
          }
        }

        // 4 Visual Jar Gauges (2x2)
        val jarCards = listOf(
          Triple(KidJarType.EARN, activeKid.earnSpendPercent, (kidHomeBankCents * activeKid.earnSpendPercent) / 100L),
          Triple(KidJarType.SAVE, activeKid.savePercent, (kidHomeBankCents * activeKid.savePercent) / 100L),
          Triple(KidJarType.INVEST, activeKid.investPercent, (kidHomeBankCents * activeKid.investPercent) / 100L),
          Triple(KidJarType.GIVE, activeKid.givePercent, (kidHomeBankCents * activeKid.givePercent) / 100L)
        )
        jarCards.chunked(2).forEach { rowJars ->
          Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            rowJars.forEach { (jar, pct, estCents) ->
              val accent = runCatching { Color(android.graphics.Color.parseColor(jar.accentHex)) }.getOrDefault(WealthEmeraldPrimary)
              Surface(
                shape = RoundedCornerShape(16.dp),
                color = accent.copy(alpha = 0.10f),
                border = BorderStroke(1.dp, accent.copy(alpha = 0.3f)),
                modifier = Modifier.weight(1f).clickable {
                  selectedJarFilter = if (selectedJarFilter == jar) null else jar
                }
              ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                  Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(jar.label, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = accent)
                    Text("$pct%", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = accent)
                  }
                  Text(jar.tagline, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                  LinearProgressIndicator(
                    progress = { (pct / 60f).coerceIn(0.15f, 1f) },
                    modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp)),
                    color = accent
                  )
                  Text("Est. ${FinanceCalculationEngine.formatCurrencyCents(estCents, currencyCode)}", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold)
                }
              }
            }
          }
        }

        // Weekly Challenges Checklist
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
          Text("Weekly Money Challenges", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
          TextButton(onClick = onOpenPrintKidChart) {
            Icon(Icons.Filled.Print, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(4.dp))
            Text("Print Jar Chart")
          }
        }

        val visibleChallenges = snapshot.kidChallenges.filter { selectedJarFilter == null || it.jarType == selectedJarFilter }
        visibleChallenges.forEach { ch ->
          val done = activeKid.memberId in ch.completedMemberIds
          val accent = runCatching { Color(android.graphics.Color.parseColor(ch.jarType.accentHex)) }.getOrDefault(WealthEmeraldPrimary)
          Surface(
            shape = RoundedCornerShape(14.dp),
            color = if (done) WealthEmeraldPrimary.copy(alpha = 0.10f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
            modifier = Modifier
              .fillMaxWidth()
              .clickable { onToggleKidChallenge(ch.id, activeKid.memberId, activeKid.memberName) }
              .testTag("wealth_kid_challenge_${ch.id}")
          ) {
            Row(
              modifier = Modifier.padding(12.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
              Checkbox(
                checked = done,
                onCheckedChange = { onToggleKidChallenge(ch.id, activeKid.memberId, activeKid.memberName) }
              )
              Column(modifier = Modifier.weight(1f)) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                  Text(ch.jarType.label.uppercase(), style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = accent)
                  Text("• +${ch.rewardPoints} pts", style = MaterialTheme.typography.labelSmall, color = WealthGoldAccent, fontWeight = FontWeight.SemiBold)
                }
                Text(ch.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                Text(ch.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
              }
            }
          }
        }
      }
    }

    // ---- B. Monthly Family Money Council Guide ----
    Card(
      shape = RoundedCornerShape(22.dp),
      colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
      border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
      Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
          Icon(Icons.Filled.Groups, contentDescription = null, tint = WealthIndigoAccent)
          Column {
            Text("Monthly Family Money Council", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Text("20-minute guided ritual • ${snapshot.moneyCouncilLogs.size} completed", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
          }
        }

        Surface(shape = RoundedCornerShape(14.dp), color = WealthIndigoAccent.copy(alpha = 0.08f), modifier = Modifier.fillMaxWidth()) {
          Text(
            "Tonight's Live Snapshot: Net Worth ${WealthSustainabilityEngine.formatCompactCurrency(netWorthReport.netWorthCents, currencyCode)} • Runway ${String.format(Locale.US, "%.1f", netWorthReport.emergencyRunwayMonths)} mo • Eco-Savings ${WealthSustainabilityEngine.formatCompactCurrency(ecoSummary.annualizedEcoHabitSavingsCents, currencyCode)}/yr",
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.padding(12.dp)
          )
        }

        // Interactive 6-Step Agenda Checklist
        councilSteps.forEachIndexed { idx, stepText ->
          val checked = idx in checkedCouncilSteps
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .clip(RoundedCornerShape(12.dp))
              .clickable {
                checkedCouncilSteps = if (checked) checkedCouncilSteps - idx else checkedCouncilSteps + idx
              }
              .padding(vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
          ) {
            Checkbox(
              checked = checked,
              onCheckedChange = {
                checkedCouncilSteps = if (checked) checkedCouncilSteps - idx else checkedCouncilSteps + idx
              }
            )
            Text(stepText, style = MaterialTheme.typography.bodyMedium, fontWeight = if (checked) FontWeight.SemiBold else FontWeight.Normal)
          }
        }

        OutlinedTextField(
          value = gratitudeWins,
          onValueChange = { gratitudeWins = it },
          label = { Text("Gratitude & Money Wins This Month") },
          modifier = Modifier.fillMaxWidth(),
          minLines = 2
        )
        OutlinedTextField(
          value = nextMonthFocus,
          onValueChange = { nextMonthFocus = it },
          label = { Text("Next Month's One Wealth Focus") },
          modifier = Modifier.fillMaxWidth(),
          singleLine = true
        )
        OutlinedTextField(
          value = ecoCommitment,
          onValueChange = { ecoCommitment = it },
          label = { Text("One Eco / Waste-Saving Commitment") },
          modifier = Modifier.fillMaxWidth(),
          singleLine = true
        )
        OutlinedTextField(
          value = kidsHighlight,
          onValueChange = { kidsHighlight = it },
          label = { Text("Kids & Teens Highlight") },
          modifier = Modifier.fillMaxWidth(),
          singleLine = true
        )

        Button(
          onClick = {
            onRecordMoneyCouncil(
              gratitudeWins.ifBlank { "Reviewed our family wealth roadmap together!" },
              nextMonthFocus.ifBlank { "Stay consistent on sinking funds and savings rate" },
              ecoCommitment.ifBlank { "Keep zero-waste meal planning active" },
              kidsHighlight.ifBlank { "${activeKid.memberName} practiced 4-Jar habits" },
              familyMembers.map { it.name }
            )
            gratitudeWins = ""
            nextMonthFocus = ""
            ecoCommitment = ""
            kidsHighlight = ""
            checkedCouncilSteps = emptySet()
          },
          modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("wealth_log_council_btn"),
          colors = ButtonDefaults.buttonColors(containerColor = WealthEmeraldPrimary)
        ) {
          Icon(Icons.Filled.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(Modifier.width(6.dp))
          Text("Log Monthly Money Council (+100 Family XP)")
        }

        if (snapshot.moneyCouncilLogs.isNotEmpty()) {
          HorizontalDivider()
          val fmt = remember { SimpleDateFormat("MMM d, yyyy", Locale.US) }
          Text("Past Family Money Councils", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
          snapshot.moneyCouncilLogs.take(4).forEach { log ->
            Surface(shape = RoundedCornerShape(14.dp), color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f), modifier = Modifier.fillMaxWidth()) {
              Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                  Text("${log.monthKey} Council", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                  Text(fmt.format(Date(log.completedAtMillis)), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Text("Win: ${log.gratitudeWins}", style = MaterialTheme.typography.bodySmall)
                Text("Focus: ${log.nextMonthFocus} • Eco: ${log.ecoCommitment}", style = MaterialTheme.typography.labelSmall, color = WealthEmeraldPrimary)
              }
            }
          }
        }
      }
    }
  }

  editingKidProfile?.let { kp ->
    KidFourJarEditorDialog(
      profile = kp,
      onDismiss = { editingKidProfile = null },
      onSave = {
        onSaveKidProfile(it)
        editingKidProfile = null
      }
    )
  }
}

@Composable
private fun KidFourJarEditorDialog(
  profile: KidFourJarProfile,
  onDismiss: () -> Unit,
  onSave: (KidFourJarProfile) -> Unit
) {
  var spend by remember { mutableFloatStateOf(profile.earnSpendPercent.toFloat()) }
  var save by remember { mutableFloatStateOf(profile.savePercent.toFloat()) }
  var invest by remember { mutableFloatStateOf(profile.investPercent.toFloat()) }
  var give by remember { mutableFloatStateOf(profile.givePercent.toFloat()) }
  var match by remember { mutableFloatStateOf(profile.parentInvestMatchPercent.toFloat()) }
  var goalTitle by remember { mutableStateOf(profile.savingsGoalTitle) }

  val totalPct = spend.toInt() + save.toInt() + invest.toInt() + give.toInt()

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text("${profile.memberName}'s 4-Jar Split") },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
          "Total: $totalPct% ${if (totalPct == 100) "✓ Balanced" else "(Aim for 100%)"}",
          style = MaterialTheme.typography.labelLarge,
          fontWeight = FontWeight.Bold,
          color = if (totalPct == 100) WealthEmeraldPrimary else WealthGoldAccent
        )
        Text("Spend Jar: ${spend.toInt()}%", style = MaterialTheme.typography.labelSmall)
        Slider(value = spend, onValueChange = { spend = it }, valueRange = 10f..70f)
        Text("Save Jar: ${save.toInt()}%", style = MaterialTheme.typography.labelSmall)
        Slider(value = save, onValueChange = { save = it }, valueRange = 10f..60f)
        Text("Invest Jar: ${invest.toInt()}%", style = MaterialTheme.typography.labelSmall)
        Slider(value = invest, onValueChange = { invest = it }, valueRange = 5f..50f)
        Text("Give Jar: ${give.toInt()}%", style = MaterialTheme.typography.labelSmall)
        Slider(value = give, onValueChange = { give = it }, valueRange = 5f..30f)
        Text("Parent Invest Match: +${match.toInt()}%", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
        Slider(value = match, onValueChange = { match = it }, valueRange = 0f..100f)
        OutlinedTextField(value = goalTitle, onValueChange = { goalTitle = it }, label = { Text("Save Jar Dream Goal") }, singleLine = true, modifier = Modifier.fillMaxWidth())
      }
    },
    confirmButton = {
      Button(
        onClick = {
          onSave(
            profile.copy(
              earnSpendPercent = spend.toInt(),
              savePercent = save.toInt(),
              investPercent = invest.toInt(),
              givePercent = give.toInt(),
              parentInvestMatchPercent = match.toInt(),
              savingsGoalTitle = goalTitle.ifBlank { "Milestone Goal" }
            )
          )
        }
      ) { Text("Save Split") }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) { Text("Cancel") }
    }
  )
}

// =========================================================================
// 2. AI FAMILY WEALTH COACH & PRINTABLE ROADMAP / KID 4-JAR CHART STUDIO
// =========================================================================

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun WealthCoachAndPrintSectionContent(
  householdName: String,
  currencyCode: String,
  selectedAgeTier: WealthAgeTier,
  snapshot: WealthSustainabilitySnapshot,
  netWorthReport: HouseholdNetWorthReport,
  ecoSummary: EcoSavingsSummary,
  masteryOverview: WealthMasteryOverview,
  homeBankAccounts: List<HomeBankAccount>,
  aiCoachState: WealthAiCoachUiState,
  printUiState: WealthPrintUiState,
  onAskAiCoach: (prompt: String, ageTier: WealthAgeTier) -> Unit,
  onSaveAiPlan: (includeTrackers: Boolean) -> Unit,
  onClearAiCoach: () -> Unit,
  onGenerateArt: (WealthPrintSheetType) -> Unit
) {
  val context = LocalContext.current
  var coachPrompt by remember { mutableStateOf("") }
  var selectedSheet by remember { mutableStateOf(WealthPrintSheetType.FAMILY_WEALTH_ROADMAP) }
  var inkSaver by remember { mutableStateOf(false) }
  val kidProfiles = snapshot.kidJarProfiles.ifEmpty { listOf(KidFourJarProfile(memberName = "Family Explorer")) }
  var selectedKidIdx by remember { mutableIntStateOf(0) }
  val activeKid = kidProfiles.getOrNull(selectedKidIdx) ?: kidProfiles.first()
  var printStatusMsg by remember { mutableStateOf<String?>(null) }

  val previewBitmap: Bitmap = remember(
    selectedSheet,
    householdName,
    currencyCode,
    snapshot,
    netWorthReport,
    ecoSummary,
    masteryOverview,
    activeKid,
    homeBankAccounts,
    inkSaver
  ) {
    WealthPrintableRenderer.renderWealthSheetBitmap(
      sheetType = selectedSheet,
      householdName = householdName.ifBlank { "FamilyOS Home" },
      currencyCode = currencyCode,
      snapshot = snapshot,
      netWorthReport = netWorthReport,
      ecoSummary = ecoSummary,
      masteryOverview = masteryOverview,
      selectedKidProfile = activeKid,
      homeBankAccounts = homeBankAccounts,
      inkSaver = inkSaver,
      widthPx = 930,
      heightPx = 1316
    )
  }

  Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
    // ---- A. AI Family Wealth Coach ----
    Card(
      shape = RoundedCornerShape(22.dp),
      colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
      border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
      Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
          Icon(Icons.Filled.AutoAwesome, contentDescription = null, tint = WealthIndigoAccent)
          Column {
            Text("AI Family Wealth & Eco Coach", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Text("Build custom age-based money lessons, quizzes & 90-day family plans", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
          }
        }

        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
          listOf(
            "Teach a 9-year-old compound interest with a lemonade stand story",
            "90-day family grocery & utility waste-reduction savings plan",
            "12-month emergency fund & high-APR debt payoff sprint",
            "Teen first summer job budget & 4-jar investing plan"
          ).forEach { chipPrompt ->
            AssistChip(
              onClick = {
                coachPrompt = chipPrompt
                onAskAiCoach(chipPrompt, selectedAgeTier)
              },
              label = { Text(chipPrompt, maxLines = 1, overflow = TextOverflow.Ellipsis) }
            )
          }
        }

        OutlinedTextField(
          value = coachPrompt,
          onValueChange = { coachPrompt = it },
          label = { Text("Ask for a custom family lesson or wealth/eco plan") },
          placeholder = { Text("e.g., How to explain inflation and smart grocery choices to our kids") },
          modifier = Modifier.fillMaxWidth().testTag("wealth_ai_prompt_input"),
          minLines = 2
        )

        Button(
          onClick = { onAskAiCoach(coachPrompt, selectedAgeTier) },
          enabled = coachPrompt.isNotBlank() && aiCoachState !is WealthAiCoachUiState.Loading,
          modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("wealth_ai_generate_btn"),
          colors = ButtonDefaults.buttonColors(containerColor = WealthIndigoAccent)
        ) {
          Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(Modifier.width(6.dp))
          Text("Generate Custom Family Plan (${selectedAgeTier.label})")
        }

        when (val st = aiCoachState) {
          is WealthAiCoachUiState.Idle -> Unit
          is WealthAiCoachUiState.Loading -> {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
              CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
              Text(st.statusMessage, style = MaterialTheme.typography.bodySmall)
            }
          }
          is WealthAiCoachUiState.Error -> {
            Surface(shape = RoundedCornerShape(14.dp), color = WealthRoseAlert.copy(alpha = 0.12f), modifier = Modifier.fillMaxWidth()) {
              Text(st.message, style = MaterialTheme.typography.bodySmall, color = WealthRoseAlert, modifier = Modifier.padding(12.dp))
            }
          }
          is WealthAiCoachUiState.Preview -> {
            Surface(
              shape = RoundedCornerShape(18.dp),
              color = WealthEmeraldPrimary.copy(alpha = 0.08f),
              border = BorderStroke(1.dp, WealthEmeraldPrimary.copy(alpha = 0.35f)),
              modifier = Modifier.fillMaxWidth()
            ) {
              Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(st.lesson.title, style = MaterialTheme.typography.titleMedium, fontFamily = FrauncesFontFamily, fontWeight = FontWeight.Bold)
                Text(st.coachAdviceSummary, style = MaterialTheme.typography.bodySmall, color = WealthEmeraldPrimary, fontWeight = FontWeight.Medium)
                Text(st.lesson.storySummary, style = MaterialTheme.typography.bodySmall)
                st.lesson.keyTakeaways.forEach { t ->
                  Text("• $t", style = MaterialTheme.typography.bodySmall)
                }
                if (st.suggestedSinkingFund != null) {
                  Text("Suggested Sinking Fund: ${st.suggestedSinkingFund.title} (${FinanceCalculationEngine.formatCurrencyCents(st.suggestedSinkingFund.targetAmountCents, currencyCode)})", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = WealthGoldAccent)
                }
                if (st.suggestedEcoHabit != null) {
                  Text("Suggested Eco-Habit: ${st.suggestedEcoHabit.title} (${FinanceCalculationEngine.formatCurrencyCents(st.suggestedEcoHabit.estimatedMonthlySavingsCents, currencyCode)}/mo)", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = Color(0xFF0F766E))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                  Button(
                    onClick = { onSaveAiPlan(true) },
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = WealthEmeraldPrimary)
                  ) { Text("Save to Academy") }
                  OutlinedButton(onClick = onClearAiCoach, modifier = Modifier.heightIn(min = 48.dp)) { Text("Dismiss") }
                }
              }
            }
          }
        }
      }
    }

    // ---- B. Printable Family Wealth Roadmap & Kid 4-Jar Wall Chart Studio ----
    Card(
      shape = RoundedCornerShape(22.dp),
      colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
      border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
      Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
          Icon(Icons.Filled.Print, contentDescription = null, tint = WealthEmeraldPrimary)
          Column {
            Text("Printable Roadmaps & Kid Jar Charts", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Text("Fridge & study wall sheets with optional AI editorial artwork", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
          }
        }

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          WealthPrintSheetType.entries.forEach { sheet ->
            FilterChip(
              selected = selectedSheet == sheet,
              onClick = { selectedSheet = sheet },
              label = { Text(if (sheet == WealthPrintSheetType.FAMILY_WEALTH_ROADMAP) "Family Roadmap" else "Kid 4-Jar Chart") },
              modifier = Modifier.weight(1f)
            )
          }
        }

        if (selectedSheet == WealthPrintSheetType.KID_FOUR_JAR_CHART && kidProfiles.size > 1) {
          FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            kidProfiles.forEachIndexed { idx, kp ->
              FilterChip(selected = selectedKidIdx == idx, onClick = { selectedKidIdx = idx }, label = { Text(kp.memberName) })
            }
          }
        }

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
          Text("Ink-Saver B&W Mode", style = MaterialTheme.typography.labelLarge)
          Switch(checked = inkSaver, onCheckedChange = { inkSaver = it })
        }

        // High-Contrast Live Sheet Preview
        Surface(
          shape = RoundedCornerShape(16.dp),
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
          modifier = Modifier.fillMaxWidth()
        ) {
          Image(
            bitmap = previewBitmap.asImageBitmap(),
            contentDescription = selectedSheet.title,
            contentScale = ContentScale.FillWidth,
            modifier = Modifier.fillMaxWidth()
          )
        }

        if (printUiState is WealthPrintUiState.GeneratingArt) {
          Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
            Text("Painting warm editorial header artwork...", style = MaterialTheme.typography.bodySmall)
          }
        } else if (printUiState is WealthPrintUiState.Error) {
          Text(printUiState.message, style = MaterialTheme.typography.bodySmall, color = WealthRoseAlert)
        }

        printStatusMsg?.let { msg ->
          Text(msg, style = MaterialTheme.typography.labelSmall, color = WealthEmeraldPrimary)
        }

        OutlinedButton(
          onClick = { onGenerateArt(selectedSheet) },
          enabled = printUiState !is WealthPrintUiState.GeneratingArt,
          modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("wealth_generate_art_btn")
        ) {
          Icon(Icons.Filled.Palette, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(Modifier.width(6.dp))
          Text("Generate AI Editorial Header Artwork")
        }

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
          Button(
            onClick = {
              val hiRes = WealthPrintableRenderer.renderWealthSheetBitmap(
                sheetType = selectedSheet,
                householdName = householdName.ifBlank { "FamilyOS Home" },
                currencyCode = currencyCode,
                snapshot = snapshot,
                netWorthReport = netWorthReport,
                ecoSummary = ecoSummary,
                masteryOverview = masteryOverview,
                selectedKidProfile = activeKid,
                homeBankAccounts = homeBankAccounts,
                inkSaver = inkSaver
              )
              val res = WealthPrintableRenderer.printSheetWithAndroidPrintManager(context, hiRes, selectedSheet.title)
              printStatusMsg = if (res.isSuccess) "Opened Android Print dialog." else res.exceptionOrNull()?.message
            },
            modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("wealth_print_sheet_btn"),
            colors = ButtonDefaults.buttonColors(containerColor = WealthEmeraldPrimary)
          ) {
            Icon(Icons.Filled.Print, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text("Print Sheet")
          }
          FilledTonalButton(
            onClick = {
              val hiRes = WealthPrintableRenderer.renderWealthSheetBitmap(
                sheetType = selectedSheet,
                householdName = householdName.ifBlank { "FamilyOS Home" },
                currencyCode = currencyCode,
                snapshot = snapshot,
                netWorthReport = netWorthReport,
                ecoSummary = ecoSummary,
                masteryOverview = masteryOverview,
                selectedKidProfile = activeKid,
                homeBankAccounts = homeBankAccounts,
                inkSaver = inkSaver
              )
              val res = WealthPrintableRenderer.exportSheetPdfAndShare(context, hiRes, selectedSheet.name.lowercase(Locale.US))
              printStatusMsg = if (res.isSuccess) "Ready to share or save PDF." else res.exceptionOrNull()?.message
            },
            modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("wealth_share_pdf_btn")
          ) {
            Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text("Share PDF")
          }
        }
      }
    }
  }
}
