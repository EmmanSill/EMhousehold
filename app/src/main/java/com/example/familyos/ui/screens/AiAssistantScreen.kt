package com.example.familyos.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.BookmarkAdded
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.familyos.domain.AiMealEngine
import com.example.familyos.domain.AiMealRecommendation
import com.example.familyos.domain.UnitConverter
import com.example.familyos.model.ActorGovernanceContext
import com.example.familyos.model.FamilyMember
import com.example.familyos.model.FoodBudget
import com.example.familyos.model.GovernanceSpace
import com.example.familyos.model.InventoryItem
import com.example.familyos.model.Recipe
import com.example.familyos.ui.components.GovernanceActionBanner
import com.example.ui.theme.AmberAlert
import com.example.ui.theme.MintPrimary

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AiAssistantScreen(
  recipes: List<Recipe>,
  inventory: List<InventoryItem>,
  familyMembers: List<FamilyMember>,
  foodBudget: FoodBudget,
  onApproveRecommendation: (AiMealRecommendation) -> Unit,
  onBack: () -> Unit,
  actorGovernance: ActorGovernanceContext = ActorGovernanceContext(isFoundingCreator = true),
  onOpenPdfImporter: () -> Unit = {},
  onOpenSamsungFoodImporter: () -> Unit = {},
  onOpenFinanceAiAdvisor: (() -> Unit)? = null,
  financeAlertsCount: Int = 0,
  modifier: Modifier = Modifier
) {
  val canCreateKitchen = actorGovernance.canCreate(GovernanceSpace.KITCHEN)

  val recommendations = remember(recipes, inventory, familyMembers) {
    AiMealEngine.generateSmartMealPlan(
      recipes = recipes,
      inventory = inventory,
      members = familyMembers,
      budgetRemainingCents = foodBudget.weeklyBudgetCents
    )
  }

  val metrics = com.example.familyos.ui.components.rememberResponsiveMetrics()
  Scaffold(
    contentWindowInsets = WindowInsets(0, 0, 0, 0),
    topBar = {
      com.example.familyos.ui.components.SanctuarySubScreenTopBar(
        title = "AI Assistant Hub",
        subtitle = "Finance Advisor, receipt OCR, PDF recipes & meal ideas",
        onBack = onBack,
        backTestTag = "ai_assistant_back_button"
      )
    }
  ) { innerPadding ->
    Box(
      modifier = modifier
        .fillMaxSize()
        .padding(innerPadding),
      contentAlignment = Alignment.TopCenter
    ) {
      LazyColumn(
        modifier = Modifier
          .fillMaxSize()
          .then(com.example.familyos.ui.components.responsiveScreenContainerModifier()),
        verticalArrangement = Arrangement.spacedBy(metrics.sectionSpacing),
        contentPadding = PaddingValues(top = metrics.verticalPadding, bottom = metrics.bottomStandardSafePadding)
      ) {
        if (!canCreateKitchen) {
          item(key = "ai_governance_banner") {
            GovernanceActionBanner(
              message = "View-only Kitchen access. Importing recipes or approving meal proposals is disabled.",
              isWarning = true
            )
          }
        }

        // 1. Allergy-Safe Verification Shield
        item(key = "ai_allergy_shield") {
          Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
          ) {
            Row(
              modifier = Modifier.padding(14.dp),
              verticalAlignment = Alignment.CenterVertically
            ) {
              Icon(
                Icons.Default.VerifiedUser,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                modifier = Modifier.size(24.dp)
              )
              Spacer(modifier = Modifier.width(12.dp))
              Column {
                Text(
                  text = "Deterministic Allergy Guard Active",
                  style = MaterialTheme.typography.titleSmall.copy(
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                  )
                )
                val allergenSummary = remember(familyMembers) {
                  val list = familyMembers.flatMap { it.allergies }.distinct()
                  if (list.isEmpty()) "your household preferences" else list.joinToString(", ")
                }
                Text(
                  text = "Imported recipes and meal proposals are screened against your household allergen profiles ($allergenSummary).",
                  style = MaterialTheme.typography.bodySmall.copy(color = MaterialTheme.colorScheme.onPrimaryContainer)
                )
              }
            }
          }
        }

        // 1b. Finance AI Advisor & Receipt Scanner Bridge Card
        if (onOpenFinanceAiAdvisor != null) {
          item(key = "ai_finance_advisor_shortcut") {
            Card(
              modifier = Modifier
                .fillMaxWidth()
                .testTag("ai_finance_advisor_card"),
              shape = RoundedCornerShape(16.dp),
              colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
              elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
              Column(
                modifier = Modifier
                  .fillMaxWidth()
                  .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
              ) {
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.SpaceBetween,
                  verticalAlignment = Alignment.CenterVertically
                ) {
                  Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                  ) {
                    Icon(
                      imageVector = Icons.Default.AutoAwesome,
                      contentDescription = null,
                      tint = MaterialTheme.colorScheme.onSecondaryContainer,
                      modifier = Modifier.size(22.dp)
                    )
                    Text(
                      text = "Finance AI Advisor & Receipt OCR",
                      style = MaterialTheme.typography.titleSmall.copy(
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSecondaryContainer
                      )
                    )
                  }
                  if (financeAlertsCount > 0) {
                    Surface(
                      shape = RoundedCornerShape(999.dp),
                      color = AmberAlert.copy(alpha = 0.22f)
                    ) {
                      Text(
                        text = "$financeAlertsCount alert${if (financeAlertsCount == 1) "" else "s"}",
                        style = MaterialTheme.typography.labelSmall.copy(
                          fontWeight = FontWeight.Bold,
                          color = MaterialTheme.colorScheme.onSecondaryContainer
                        ),
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                      )
                    }
                  }
                }
                Text(
                  text = "Ask Gemini for cash-flow check-ins, scan paper receipts into expenses, and review Buy-vs-Save household guardrails.",
                  style = MaterialTheme.typography.bodySmall.copy(
                    color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.9f)
                  )
                )
                Button(
                  onClick = onOpenFinanceAiAdvisor,
                  modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("btn_ai_shortcut_finance_advisor"),
                  shape = RoundedCornerShape(12.dp)
                ) {
                  Icon(Icons.Default.AccountBalanceWallet, contentDescription = null, modifier = Modifier.size(18.dp))
                  Spacer(modifier = Modifier.width(8.dp))
                  Text("Open Finance AI & Receipt Scanner", fontWeight = FontWeight.Bold)
                }
              }
            }
          }
        }

        // 2. Smart Recipe Import Shortcuts (PDF via Gemini AI & Samsung Food)
        item(key = "ai_import_shortcuts") {
          Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
              text = "Import Recipes into Cookbook",
              style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
            )

            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
              Card(
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
              ) {
                Column(
                  modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                  verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                  Icon(
                    imageVector = Icons.Default.PictureAsPdf,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(24.dp)
                  )
                  Text(
                    text = "PDF Recipe AI",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                  )
                  Text(
                    text = "Detect recipes & steps from single or multi-recipe PDFs.",
                    style = MaterialTheme.typography.bodySmall.copy(
                      color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                  )
                  FilledTonalButton(
                    onClick = onOpenPdfImporter,
                    enabled = canCreateKitchen,
                    modifier = Modifier
                      .fillMaxWidth()
                      .heightIn(min = 48.dp)
                      .testTag("btn_ai_shortcut_pdf_import"),
                    shape = RoundedCornerShape(12.dp)
                  ) {
                    Text("Import PDF", fontWeight = FontWeight.Bold)
                  }
                }
              }

              Card(
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
              ) {
                Column(
                  modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                  verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                  Icon(
                    imageVector = Icons.Default.BookmarkAdded,
                    contentDescription = null,
                    tint = MintPrimary,
                    modifier = Modifier.size(24.dp)
                  )
                  Text(
                    text = "Samsung Food",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                  )
                  Text(
                    text = "Import via Samsung Food link, Share Sheet, or copied text.",
                    style = MaterialTheme.typography.bodySmall.copy(
                      color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                  )
                  FilledTonalButton(
                    onClick = onOpenSamsungFoodImporter,
                    enabled = canCreateKitchen,
                    modifier = Modifier
                      .fillMaxWidth()
                      .heightIn(min = 48.dp)
                      .testTag("btn_ai_shortcut_samsung_food"),
                    shape = RoundedCornerShape(12.dp)
                  ) {
                    Text("Samsung Food", fontWeight = FontWeight.Bold)
                  }
                }
              }
            }
          }
        }

        // 3. Recommended Meal Plan Section
        item(key = "ai_recommendations_header") {
          Text(
            text = "Suggested Meal Proposals (Awaiting Approval)",
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
          )
          Text(
            text = "Optimized for expiring inventory & remaining weekly budget",
            style = MaterialTheme.typography.bodySmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
          )
        }

        if (recommendations.isEmpty()) {
          item(key = "ai_no_recommendations") {
            Card(
              modifier = Modifier.fillMaxWidth(),
              shape = RoundedCornerShape(12.dp),
              colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
              Text(
                text = "No proposals ready. Add more recipes or ingredients to your pantry.",
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.padding(16.dp)
              )
            }
          }
        } else {
          items(recommendations, key = { "${it.recipe.id}_${it.dayOffset}_${it.mealType.name}" }) { rec ->
            val dayLabel = when (rec.dayOffset) {
              0 -> "Tonight (${rec.mealType.displayName})"
              1 -> "Tomorrow (${rec.mealType.displayName})"
              else -> "In ${rec.dayOffset} days (${rec.mealType.displayName})"
            }

            Card(
              modifier = Modifier.fillMaxWidth(),
              shape = RoundedCornerShape(14.dp),
              colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
              elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
              Column(modifier = Modifier.padding(16.dp)) {
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.SpaceBetween,
                  verticalAlignment = Alignment.CenterVertically
                ) {
                  Box(
                    modifier = Modifier
                      .clip(RoundedCornerShape(8.dp))
                      .background(MaterialTheme.colorScheme.surfaceVariant)
                      .padding(horizontal = 8.dp, vertical = 4.dp)
                  ) {
                    Text(
                      text = dayLabel,
                      style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                      )
                    )
                  }

                  Text(
                    text = "Save ~${UnitConverter.formatPrice(rec.estimatedSavingsCents)}",
                    style = MaterialTheme.typography.labelSmall.copy(
                      fontWeight = FontWeight.Bold,
                      color = MintPrimary
                    )
                  )
                }

                Spacer(modifier = Modifier.height(10.dp))
                com.example.familyos.ui.components.RecipePhoto(
                  title = rec.recipe.title,
                  photoUri = rec.recipe.photoUri,
                  recipeId = rec.recipe.id,
                  photoFileName = rec.recipe.photoFileName,
                  photoSource = rec.recipe.photoSource,
                  syncedPhotoData = rec.recipe.syncedPhotoData,
                  modifier = Modifier
                    .fillMaxWidth()
                    .height(metrics.compactMediaBannerHeight)
                    .clip(RoundedCornerShape(10.dp)),
                  contentScale = androidx.compose.ui.layout.ContentScale.Crop
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                  text = rec.recipe.title,
                  style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                )

                Spacer(modifier = Modifier.height(4.dp))
                Text(
                  text = rec.reasoning,
                  style = MaterialTheme.typography.bodySmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
                )

                Spacer(modifier = Modifier.height(12.dp))
                FlowRow(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.SpaceBetween,
                  verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                  Text(
                    text = "${rec.recipe.cookTimeMinutes}m cook • ${UnitConverter.formatPrice(rec.recipe.estimatedCostCents)}",
                    style = MaterialTheme.typography.labelSmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
                  )

                  Button(
                    onClick = { onApproveRecommendation(rec) },
                    enabled = canCreateKitchen,
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = MintPrimary)
                  ) {
                    Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Approve to Calendar", style = MaterialTheme.typography.labelMedium)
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
