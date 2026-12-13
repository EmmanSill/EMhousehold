package com.example.familyos.ui.screens

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DocumentScanner
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.HealthAndSafety
import androidx.compose.material.icons.filled.Receipt
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.familyos.domain.FinanceCalculationEngine
import com.example.familyos.model.*
import com.example.ui.theme.AmberAlert
import com.example.ui.theme.MintPrimary
import com.example.ui.theme.RoseAllergy
import kotlin.math.roundToLong

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FinanceAiAndGuardrailsTabContent(
  currencyCode: String,
  aiState: FinanceAiUiState,
  locations: List<MoneyLocation>,
  governanceRules: FinanceGovernanceRules,
  accessMembers: List<FinanceAccessMember>,
  activeAccessMember: FinanceAccessMember,
  onAskAi: (String) -> Unit,
  onRunAudit: () -> Unit,
  onScanReceipt: (Bitmap, String) -> Unit,
  onPostScannedReceipt: (ReceiptScanResult, String, String) -> Unit,
  onResetAi: () -> Unit,
  onSaveGovernanceRules: (FinanceGovernanceRules) -> Unit,
  onAddMerchantRule: (String, AccountTxCategory, String) -> Unit,
  onRemoveMerchantRule: (String) -> Unit,
  onAddOrEditAccessMember: (FinanceAccessMember?) -> Unit
) {
  val context = LocalContext.current
  var questionInput by remember { mutableStateOf("") }
  var selectedPostAccountId by remember(locations) {
    mutableStateOf(locations.firstOrNull { it.type != MoneyLocationType.INVESTMENT }?.id.orEmpty())
  }
  var newKeyword by remember { mutableStateOf("") }
  var newRuleCategory by remember { mutableStateOf(AccountTxCategory.GROCERY) }
  var txAlertText by remember(governanceRules.singleTransactionAlertCents) {
    mutableStateOf((governanceRules.singleTransactionAlertCents / 100.0).toInt().toString())
  }
  var treasuryFloorText by remember(governanceRules.homeBankTreasuryFloorCents) {
    mutableStateOf((governanceRules.homeBankTreasuryFloorCents / 100.0).toInt().toString())
  }
  var interestCapText by remember(governanceRules.homeBankInterestMonthlyCapCents) {
    mutableStateOf((governanceRules.homeBankInterestMonthlyCapCents / 100.0).toInt().toString())
  }

  val receiptPicker = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.PickVisualMedia()
  ) { uri: Uri? ->
    if (uri != null) {
      runCatching {
        val bmp = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
          val src = ImageDecoder.createSource(context.contentResolver, uri)
          ImageDecoder.decodeBitmap(src) { decoder, info, _ ->
            val maxDim = 1280
            val w = info.size.width
            val h = info.size.height
            if (w > maxDim || h > maxDim) {
              val scale = maxDim.toFloat() / maxOf(w, h).toFloat()
              decoder.setTargetSize((w * scale).toInt().coerceAtLeast(1), (h * scale).toInt().coerceAtLeast(1))
            }
          }
        } else {
          context.contentResolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream)
          }
        }
        if (bmp != null) {
          onScanReceipt(bmp, uri.toString())
        }
      }
    }
  }

  Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
    // 1. Gemini AI Financial Advisor & Receipt Scanner
    Card(
      modifier = Modifier.fillMaxWidth().testTag("finance_ai_card"),
      shape = RoundedCornerShape(18.dp),
      colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
      Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          Icon(Icons.Filled.AutoAwesome, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
          Text("AI Financial Advisor & Receipt Scanner", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        }
        OutlinedTextField(
          value = questionInput,
          onValueChange = { questionInput = it.take(300) },
          label = { Text("Ask about cash flow, debt payoff, grocery burn, or Home Bank") },
          modifier = Modifier.fillMaxWidth().testTag("finance_ai_question_input"),
          trailingIcon = {
            IconButton(
              onClick = { onAskAi(questionInput) },
              enabled = questionInput.isNotBlank() && governanceRules.allowAiAdvisor && activeAccessMember.canUseAiAdvisor,
              modifier = Modifier.size(48.dp).testTag("finance_ai_ask_btn")
            ) {
              Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Ask AI advisor")
            }
          }
        )
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
          listOf(
            "Which credit card should we pay first?",
            "How strong is our emergency runway?",
            "How can we trim monthly bills & groceries?"
          ).forEach { prompt ->
            FilterChip(
              selected = false,
              onClick = {
                questionInput = prompt
                onAskAi(prompt)
              },
              label = { Text(prompt) }
            )
          }
        }
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
          FilledTonalButton(
            onClick = onRunAudit,
            enabled = governanceRules.allowAiAdvisor && activeAccessMember.canUseAiAdvisor,
            modifier = Modifier.heightIn(min = 48.dp).testTag("finance_ai_audit_btn")
          ) {
            Icon(Icons.Filled.HealthAndSafety, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text("Run Health Audit")
          }
          FilledTonalButton(
            onClick = { receiptPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
            enabled = governanceRules.allowAiAdvisor && activeAccessMember.canUseAiAdvisor,
            modifier = Modifier.heightIn(min = 48.dp).testTag("finance_scan_receipt_btn")
          ) {
            Icon(Icons.Filled.DocumentScanner, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text("Scan Receipt Photo")
          }
        }

        when (aiState) {
          is FinanceAiUiState.Loading -> {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
              CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.dp)
              Text(aiState.stepLabel, style = MaterialTheme.typography.bodySmall)
            }
          }
          is FinanceAiUiState.ChatSuccess -> {
            Surface(
              shape = RoundedCornerShape(14.dp),
              color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
              modifier = Modifier.fillMaxWidth()
            ) {
              Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(aiState.responseMarkdown, style = MaterialTheme.typography.bodySmall)
                OutlinedButton(onClick = onResetAi, modifier = Modifier.heightIn(min = 48.dp)) {
                  Text("Dismiss")
                }
              }
            }
          }
          is FinanceAiUiState.AuditSuccess -> {
            val r = aiState.report
            Surface(
              shape = RoundedCornerShape(14.dp),
              color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.5f),
              modifier = Modifier.fillMaxWidth()
            ) {
              Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("${r.headline} (Score ${r.healthScore}/100)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                if (r.runwaySummary.isNotBlank()) Text(r.runwaySummary, style = MaterialTheme.typography.bodySmall)
                if (r.keyRisks.isNotEmpty()) {
                  Text("Key Risks: ${r.keyRisks.joinToString(" • ")}", style = MaterialTheme.typography.labelSmall, color = RoseAllergy)
                }
                if (r.topRecommendations.isNotEmpty()) {
                  Text("Recommendations: ${r.topRecommendations.joinToString(" • ")}", style = MaterialTheme.typography.labelSmall, color = MintPrimary)
                }
                if (r.homeBankSummary.isNotBlank()) {
                  Text("Home Bank: ${r.homeBankSummary}", style = MaterialTheme.typography.labelSmall)
                }
                OutlinedButton(onClick = onResetAi, modifier = Modifier.heightIn(min = 48.dp)) {
                  Text("Close Audit")
                }
              }
            }
          }
          is FinanceAiUiState.ReceiptSuccess -> {
            val rec = aiState.receipt
            Surface(
              shape = RoundedCornerShape(14.dp),
              color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.45f),
              modifier = Modifier.fillMaxWidth()
            ) {
              Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                  Icon(Icons.Filled.Receipt, contentDescription = null)
                  Text(
                    "${rec.merchantName} • ${FinanceCalculationEngine.formatCurrencyCents(rec.totalCents, currencyCode)}",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                  )
                }
                Text("Category: ${rec.category.label} • ${rec.dateIso}", style = MaterialTheme.typography.labelSmall)
                if (rec.lineItemsSummary.isNotBlank()) {
                  Text(rec.lineItemsSummary, style = MaterialTheme.typography.bodySmall)
                }
                if (locations.isNotEmpty()) {
                  FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    locations.filter { it.type != MoneyLocationType.INVESTMENT }.forEach { loc ->
                      FilterChip(
                        selected = selectedPostAccountId == loc.id,
                        onClick = { selectedPostAccountId = loc.id },
                        label = { Text(loc.name) }
                      )
                    }
                  }
                  Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                      onClick = {
                        val acctId = selectedPostAccountId.ifBlank { locations.first().id }
                        onPostScannedReceipt(rec, acctId, aiState.previewUri)
                      },
                      modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                      Text("Post to Ledger")
                    }
                    OutlinedButton(onClick = onResetAi, modifier = Modifier.heightIn(min = 48.dp)) {
                      Text("Discard")
                    }
                  }
                }
              }
            }
          }
          is FinanceAiUiState.Error -> {
            Text(aiState.message, style = MaterialTheme.typography.bodySmall, color = AmberAlert)
          }
          FinanceAiUiState.Idle -> Unit
        }
      }
    }

    // 2. Governance Guardrails & Merchant Auto-Categorization Rules
    Card(
      modifier = Modifier.fillMaxWidth().testTag("finance_governance_card"),
      shape = RoundedCornerShape(18.dp),
      colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
      Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text("Governance Guardrails & Merchant Rules", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          OutlinedTextField(
            value = txAlertText,
            onValueChange = { v -> txAlertText = v.filter { it.isDigit() } },
            label = { Text("Large Tx Alert ($)") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            modifier = Modifier.weight(1f)
          )
          OutlinedTextField(
            value = treasuryFloorText,
            onValueChange = { v -> treasuryFloorText = v.filter { it.isDigit() } },
            label = { Text("Treasury Floor ($)") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            modifier = Modifier.weight(1f)
          )
          OutlinedTextField(
            value = interestCapText,
            onValueChange = { v -> interestCapText = v.filter { it.isDigit() } },
            label = { Text("APY Cap ($/mo)") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            modifier = Modifier.weight(1f)
          )
        }
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
          Text("Pause Home Bank Save Interest", style = MaterialTheme.typography.bodyMedium)
          Switch(
            checked = governanceRules.lockHomeBankInterest,
            enabled = activeAccessMember.canManageFamilyAndRoles,
            onCheckedChange = { onSaveGovernanceRules(governanceRules.copy(lockHomeBankInterest = it)) }
          )
        }
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
          Text("Enable AI Advisor & Receipt Scanner", style = MaterialTheme.typography.bodyMedium)
          Switch(
            checked = governanceRules.allowAiAdvisor,
            enabled = activeAccessMember.canManageFamilyAndRoles,
            onCheckedChange = { onSaveGovernanceRules(governanceRules.copy(allowAiAdvisor = it)) }
          )
        }
        if (activeAccessMember.canManageFamilyAndRoles) {
          FilledTonalButton(
            onClick = {
              onSaveGovernanceRules(
                governanceRules.copy(
                  singleTransactionAlertCents = ((txAlertText.toDoubleOrNull() ?: 250.0) * 100.0).roundToLong(),
                  homeBankTreasuryFloorCents = ((treasuryFloorText.toDoubleOrNull() ?: 100.0) * 100.0).roundToLong(),
                  homeBankInterestMonthlyCapCents = ((interestCapText.toDoubleOrNull() ?: 25.0) * 100.0).roundToLong()
                )
              )
            },
            modifier = Modifier.heightIn(min = 48.dp)
          ) {
            Text("Save Guardrail Caps")
          }
        }

        HorizontalDivider()
        Text("Merchant Auto-Tag Rules (${governanceRules.merchantRules.size})", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
        if (activeAccessMember.canManageFamilyAndRoles) {
          Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(
              value = newKeyword,
              onValueChange = { newKeyword = it.take(40) },
              label = { Text("Keyword (e.g. target)") },
              singleLine = true,
              modifier = Modifier.weight(1f)
            )
            FilledTonalButton(
              onClick = {
                if (newKeyword.isNotBlank()) {
                  onAddMerchantRule(newKeyword, newRuleCategory, newRuleCategory.label)
                  newKeyword = ""
                }
              },
              modifier = Modifier.heightIn(min = 48.dp)
            ) {
              Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
              Spacer(Modifier.width(4.dp))
              Text("Add")
            }
          }
          FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf(AccountTxCategory.GROCERY, AccountTxCategory.BILL, AccountTxCategory.SUBSCRIPTION, AccountTxCategory.OTHER).forEach { cat ->
              FilterChip(selected = newRuleCategory == cat, onClick = { newRuleCategory = cat }, label = { Text(cat.label) })
            }
          }
        }
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
          governanceRules.merchantRules.forEach { rule ->
            FilterChip(
              selected = true,
              onClick = { if (activeAccessMember.canManageFamilyAndRoles) onRemoveMerchantRule(rule.id) },
              label = { Text("\"${rule.merchantKeyword}\" -> ${rule.category.label}") },
              trailingIcon = if (activeAccessMember.canManageFamilyAndRoles) {
                { Icon(Icons.Filled.Close, contentDescription = "Remove rule", modifier = Modifier.size(14.dp)) }
              } else null
            )
          }
        }
      }
    }

    // 3. Family Finance Roles & Caps
    Card(
      modifier = Modifier.fillMaxWidth().testTag("finance_roles_card"),
      shape = RoundedCornerShape(18.dp),
      colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
      Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
          Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Icon(Icons.Filled.AdminPanelSettings, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Text("Family Finance Roles & Caps", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
          }
          if (activeAccessMember.canManageFamilyAndRoles) {
            FilledTonalButton(onClick = { onAddOrEditAccessMember(null) }, modifier = Modifier.heightIn(min = 48.dp)) {
              Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
              Spacer(Modifier.width(4.dp))
              Text("Member")
            }
          }
        }
        if (accessMembers.isEmpty()) {
          Text(
            "Currently using default Household Admin profile (${activeAccessMember.displayName}). Add Junior/Teen/Partner caps anytime.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
          )
        } else {
          accessMembers.forEach { mem ->
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
              Column(modifier = Modifier.weight(1f)) {
                Text("${mem.displayName} • ${mem.role.label}", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                Text(
                  "Cap ${FinanceCalculationEngine.formatCurrencyCents(mem.maxTransferRequestCents, currencyCode)}" +
                    (if (mem.hideHouseholdBankBalances) " • Balances Hidden" else "") +
                    (if (mem.lockSaveAndGiveJars) " • Save/Give Locked" else ""),
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant
                )
              }
              if (activeAccessMember.canManageFamilyAndRoles) {
                IconButton(onClick = { onAddOrEditAccessMember(mem) }, modifier = Modifier.size(48.dp)) {
                  Icon(Icons.Filled.Edit, contentDescription = "Edit finance member role")
                }
              }
            }
          }
        }
      }
    }
  }
}
