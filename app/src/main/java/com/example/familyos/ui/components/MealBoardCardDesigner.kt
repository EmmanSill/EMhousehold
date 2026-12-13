package com.example.familyos.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.familyos.model.CardBorderStyle
import com.example.familyos.model.CardFontStyle
import com.example.familyos.model.CardLayoutStyle
import com.example.familyos.model.CardPatternStyle
import com.example.familyos.model.CardThemePreset
import com.example.familyos.model.MealBoardCardStyle
import com.example.familyos.model.MealType
import com.example.familyos.model.PlannedMeal
import com.example.familyos.model.Recipe
import com.example.familyos.model.RecipeCategory

object CardStylePaletteHelper {
  val backgroundSwatches = listOf(
    "#2B5B5E" to "Botanical Teal",
    "#9A5B13" to "Saffron Amber",
    "#3B6247" to "Sage Forest",
    "#8C3B2B" to "Terracotta Red",
    "#6B3054" to "Berry Plum",
    "#1E4E79" to "Ocean Cobalt",
    "#273444" to "Midnight Slate",
    "#5C4033" to "Espresso Roast",
    "#4C1D95" to "Royal Violet",
    "#115E59" to "Deep Emerald"
  )

  val bannerSwatches = listOf(
    "#2F3B3C" to "Dark Stone",
    "#4A2C0A" to "Warm Umber",
    "#1E3526" to "Pine Shadow",
    "#431A12" to "Roasted Clay",
    "#38152A" to "Mulberry Ink",
    "#112A45" to "Navy Harbor",
    "#0F172A" to "Obsidian Slate",
    "#2C1D16" to "Dark Cocoa"
  )

  val accentBadgeSwatches = listOf(
    "#0EA5E9" to "Sky Droplet",
    "#F59E0B" to "Golden Honey",
    "#10B981" to "Fresh Mint",
    "#F97316" to "Tangerine",
    "#EC4899" to "Rose Berry",
    "#38BDF8" to "Aqua Blue",
    "#818CF8" to "Indigo Glow",
    "#EAB308" to "Lemon Zest"
  )

  val notePaperSwatches = listOf(
    "#E8D8B9" to "Vintage Parchment",
    "#FEF3C7" to "Warm Cream",
    "#FCE7F3" to "Rose Note",
    "#ECFDF5" to "Mint Note",
    "#E0F2FE" to "Sky Note",
    "#F8FAFC" to "Crisp White"
  )

  fun parseComposeColor(hex: String, fallback: Color = Color(0xFF2B5B5E)): Color {
    val clean = hex.trim().removePrefix("#")
    if (clean.length != 6 && clean.length != 8) return fallback
    return try {
      val colorLong = clean.toLong(16)
      if (clean.length == 6) {
        Color(0xFF000000 or colorLong)
      } else {
        Color(colorLong)
      }
    } catch (_: Exception) {
      fallback
    }
  }

  fun darkenComposeColor(color: Color, factor: Float = 0.78f): Color {
    return Color(
      red = (color.red * factor).coerceIn(0f, 1f),
      green = (color.green * factor).coerceIn(0f, 1f),
      blue = (color.blue * factor).coerceIn(0f, 1f),
      alpha = color.alpha
    )
  }

  fun lightenComposeColor(color: Color, factor: Float = 0.25f): Color {
    return Color(
      red = (color.red + (1f - color.red) * factor).coerceIn(0f, 1f),
      green = (color.green + (1f - color.green) * factor).coerceIn(0f, 1f),
      blue = (color.blue + (1f - color.blue) * factor).coerceIn(0f, 1f),
      alpha = color.alpha
    )
  }

  fun resolveFontFamily(fontStyle: CardFontStyle): FontFamily = when (fontStyle) {
    CardFontStyle.SERIF_EDITORIAL -> FontFamily.Serif
    CardFontStyle.CLEAN_SANS -> FontFamily.SansSerif
    CardFontStyle.SCRIPT_BISTRO -> FontFamily.Cursive
  }

  fun resolveEffectiveStyle(
    meal: PlannedMeal?,
    recipe: Recipe?
  ): MealBoardCardStyle {
    if (meal != null && meal.cardStyleOverride.isNotBlank()) {
      return MealBoardCardStyle.deserialize(meal.cardStyleOverride)
    }
    return recipe?.cardStyle ?: MealBoardCardStyle()
  }
}

fun DrawScope.drawCardDecorativePattern(
  patternStyle: CardPatternStyle,
  patternColor: Color
) {
  when (patternStyle) {
    CardPatternStyle.BOTANICAL -> {
      val stroke = Stroke(width = 2f)
      val sprigPositions = listOf(
        Offset(size.width * 0.04f, size.height * 0.25f),
        Offset(size.width * 0.03f, size.height * 0.55f),
        Offset(size.width * 0.04f, size.height * 0.82f),
        Offset(size.width * 0.45f, size.height * 0.16f),
        Offset(size.width * 0.44f, size.height * 0.52f),
        Offset(size.width * 0.52f, size.height * 0.65f),
        Offset(size.width * 0.94f, size.height * 0.14f),
        Offset(size.width * 0.95f, size.height * 0.48f),
        Offset(size.width * 0.94f, size.height * 0.78f),
        Offset(size.width * 0.62f, size.height * 0.96f),
        Offset(size.width * 0.25f, size.height * 0.96f)
      )
      sprigPositions.forEachIndexed { idx, pos ->
        val dir = if (idx % 2 == 0) 1f else -1f
        drawLine(
          color = patternColor,
          start = pos,
          end = Offset(pos.x + 28f * dir, pos.y - 36f),
          strokeWidth = 2f
        )
        for (step in 1..3) {
          val lx = pos.x + (step * 8f * dir)
          val ly = pos.y - (step * 10f)
          drawOval(
            color = patternColor,
            topLeft = Offset(lx - 8f, ly - 5f),
            size = Size(16f, 9f),
            style = stroke
          )
        }
      }
    }

    CardPatternStyle.GEOMETRIC -> {
      val step = 36f
      var x = 0f
      while (x < size.width) {
        drawLine(
          color = patternColor.copy(alpha = 0.22f),
          start = Offset(x, 0f),
          end = Offset(x, size.height),
          strokeWidth = 1.2f
        )
        x += step
      }
      var y = 0f
      while (y < size.height) {
        drawLine(
          color = patternColor.copy(alpha = 0.22f),
          start = Offset(0f, y),
          end = Offset(size.width, y),
          strokeWidth = 1.2f
        )
        y += step
      }
    }

    CardPatternStyle.POLKA_DOTS -> {
      val spacing = 34f
      var row = 0
      var y = 16f
      while (y < size.height) {
        var x = if (row % 2 == 0) 16f else 33f
        while (x < size.width) {
          drawCircle(
            color = patternColor.copy(alpha = 0.28f),
            radius = 3.5f,
            center = Offset(x, y)
          )
          x += spacing
        }
        y += spacing
        row++
      }
    }

    CardPatternStyle.DIAGONAL_STRIPES -> {
      val step = 32f
      var offset = -size.height
      while (offset < size.width + size.height) {
        drawLine(
          color = patternColor.copy(alpha = 0.2f),
          start = Offset(offset, 0f),
          end = Offset(offset + size.height, size.height),
          strokeWidth = 3f
        )
        offset += step
      }
    }

    CardPatternStyle.MINIMAL -> {
      // Clean minimal background with no pattern overlay
    }
  }
}

/**
 * Preview of how a Meal Calendar Card renders with the customized MealBoardCardStyle.
 */
@Composable
fun StyledMealCalendarPreviewCard(
  recipe: Recipe,
  style: MealBoardCardStyle,
  mealType: MealType = MealType.DINNER,
  servingTime: String = "18:30",
  modifier: Modifier = Modifier
) {
  val colors = style.resolveColors(recipe.category, mealType)
  val primaryBg = CardStylePaletteHelper.parseComposeColor(colors.primaryBgHex)
  val secondaryBg = CardStylePaletteHelper.parseComposeColor(colors.secondaryBgHex)
  val bannerBg = CardStylePaletteHelper.parseComposeColor(colors.bannerBgHex)
  val borderCol = CardStylePaletteHelper.parseComposeColor(colors.borderHex)
  val accentCol = CardStylePaletteHelper.parseComposeColor(colors.accentBadgeHex)
  val noteCol = CardStylePaletteHelper.parseComposeColor(colors.notePaperHex)
  val fontFamily = CardStylePaletteHelper.resolveFontFamily(style.fontStyle)

  Box(
    modifier = modifier
      .fillMaxWidth()
      .clip(RoundedCornerShape(16.dp))
      .background(Brush.linearGradient(listOf(primaryBg, secondaryBg)))
      .border(
        width = when (style.borderStyle) {
          CardBorderStyle.BOLD_SOLID -> 3.dp
          CardBorderStyle.DOUBLE_CREST -> 2.dp
          else -> 1.dp
        },
        color = borderCol,
        shape = RoundedCornerShape(16.dp)
      )
  ) {
    Canvas(modifier = Modifier.matchParentSize()) {
      drawCardDecorativePattern(
        patternStyle = style.patternStyle,
        patternColor = borderCol.copy(alpha = 0.4f)
      )
      if (style.borderStyle == CardBorderStyle.STITCHED_DASHED) {
        drawRoundRect(
          color = borderCol,
          topLeft = Offset(8f, 8f),
          size = Size(size.width - 16f, size.height - 16f),
          style = Stroke(
            width = 2.5f,
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 8f), 0f)
          )
        )
      }
    }

    Column(modifier = Modifier.padding(14.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
          Box(
            modifier = Modifier
              .size(30.dp)
              .clip(CircleShape)
              .background(bannerBg)
              .border(1.dp, borderCol, CircleShape),
            contentAlignment = Alignment.Center
          ) {
            Text(
              text = style.monogram.ifBlank { "E&M" },
              style = MaterialTheme.typography.labelSmall.copy(
                color = Color.White,
                fontFamily = fontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 9.sp
              )
            )
          }
          Surface(
            color = bannerBg,
            shape = RoundedCornerShape(8.dp)
          ) {
            Text(
              text = "${mealType.displayName.uppercase()} • $servingTime",
              style = MaterialTheme.typography.labelSmall.copy(
                color = Color.White,
                fontWeight = FontWeight.ExtraBold
              ),
              modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
            )
          }
        }

        Surface(
          color = accentCol,
          shape = RoundedCornerShape(8.dp)
        ) {
          Text(
            text = "${recipe.prepTimeMinutes + recipe.cookTimeMinutes}m • ${recipe.servings} srv",
            style = MaterialTheme.typography.labelSmall.copy(
              color = Color.White,
              fontWeight = FontWeight.Bold
            ),
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
          )
        }
      }

      Spacer(modifier = Modifier.height(10.dp))

      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
      ) {
        RecipePhoto(
          title = recipe.title,
          photoUri = recipe.photoUri,
          recipeId = recipe.id,
          photoFileName = recipe.photoFileName,
          photoSource = recipe.photoSource,
          syncedPhotoData = recipe.syncedPhotoData,
          modifier = Modifier
            .size(62.dp)
            .clip(
              if (style.layoutStyle == CardLayoutStyle.CLASSIC_CIRCULAR) CircleShape
              else RoundedCornerShape(12.dp)
            )
            .border(
              2.dp,
              Color.White,
              if (style.layoutStyle == CardLayoutStyle.CLASSIC_CIRCULAR) CircleShape
              else RoundedCornerShape(12.dp)
            ),
          contentScale = ContentScale.Crop
        )

        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = recipe.title,
            style = MaterialTheme.typography.titleMedium.copy(
              color = Color.White,
              fontFamily = fontFamily,
              fontWeight = FontWeight.ExtraBold
            ),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
          )
          Spacer(modifier = Modifier.height(4.dp))
          Surface(
            color = noteCol.copy(alpha = 0.92f),
            shape = RoundedCornerShape(6.dp)
          ) {
            Text(
              text = recipe.notes.ifBlank { recipe.description }.take(75),
              style = MaterialTheme.typography.bodySmall.copy(
                color = com.example.ui.theme.SanctuaryForestDeep,
                fontFamily = fontFamily,
                fontStyle = FontStyle.Italic,
                fontSize = 11.sp
              ),
              maxLines = 2,
              overflow = TextOverflow.Ellipsis,
              modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
            )
          }
        }
      }
    }
  }
}

/**
 * Interactive Meal Board Card Design Studio Dialog for customizing and coloring
 * both 47.6x47.6mm Board Recipe Cards and Calendar Meal Cards.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MealBoardCardDesignerDialog(
  recipe: Recipe,
  initialStyle: MealBoardCardStyle = recipe.cardStyle,
  mealTypeContext: MealType? = null,
  titleLabel: String = "Meal Board Card Design Studio",
  onDismiss: () -> Unit,
  onSaveStyle: (MealBoardCardStyle) -> Unit,
  onApplyToAllCategoryRecipes: ((CardThemePreset) -> Unit)? = null
) {
  var currentStyle by remember { mutableStateOf(initialStyle) }
  var previewTab by remember { mutableIntStateOf(0) } // 0 = 47.6mm Board Card, 1 = Calendar Meal Card
  var controlTab by remember { mutableIntStateOf(0) } // 0 = Colors & Themes, 1 = Pattern & Layout, 2 = Border, Font & Crest

  val resolvedColors = currentStyle.resolveColors(recipe.category, mealTypeContext)

  AdaptiveFormDialog(
    onDismissRequest = onDismiss,
    modifier = Modifier.testTag("meal_board_card_designer_dialog"),
    containerColor = MaterialTheme.colorScheme.background,
    contentSpacing = 6.dp,
    header = {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(6.dp),
          modifier = Modifier.weight(1f)
        ) {
          Icon(
            Icons.Default.Palette,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(20.dp)
          )
          Column {
            Text(
              text = titleLabel,
              style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
              maxLines = 1,
              overflow = TextOverflow.Ellipsis
            )
            Text(
              text = "${recipe.title} • ${recipe.category.displayName} Card & Calendar Styling",
              style = MaterialTheme.typography.labelSmall.copy(
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.Bold,
                fontSize = 10.sp
              ),
              maxLines = 1,
              overflow = TextOverflow.Ellipsis
            )
          }
        }
        IconButton(
          onClick = onDismiss,
          modifier = Modifier
            .size(48.dp)
            .testTag("close_card_designer_button")
        ) {
          Icon(Icons.Default.Close, contentDescription = "Close Card Designer", modifier = Modifier.size(20.dp))
        }
      }
    },
    footer = {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
      ) {
        if (onApplyToAllCategoryRecipes != null && currentStyle.preset != CardThemePreset.CUSTOM) {
          OutlinedButton(
            onClick = {
              onApplyToAllCategoryRecipes(currentStyle.preset)
              onSaveStyle(currentStyle)
            },
            modifier = Modifier
              .weight(1f)
              .heightIn(min = 48.dp)
              .testTag("btn_apply_category_theme"),
            shape = RoundedCornerShape(14.dp)
          ) {
            Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text("Color All ${recipe.category.displayName}", fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
          }
        }

        Button(
          onClick = { onSaveStyle(currentStyle) },
          modifier = Modifier
            .weight(1.2f)
            .heightIn(min = 48.dp)
            .testTag("btn_save_card_design"),
          shape = RoundedCornerShape(14.dp),
          colors = ButtonDefaults.buttonColors(
            containerColor = CardStylePaletteHelper.parseComposeColor(resolvedColors.primaryBgHex)
          )
        ) {
          Icon(Icons.Default.Check, contentDescription = null, tint = Color.White)
          Spacer(modifier = Modifier.width(8.dp))
          Text(
            text = "Save Card Design & Colors",
            style = MaterialTheme.typography.titleSmall.copy(
              color = Color.White,
              fontWeight = FontWeight.ExtraBold
            ),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
          )
        }
      }
    }
  ) {

        // Live Preview Switcher (47.6mm Board Card vs Calendar Meal Card)
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
          horizontalArrangement = Arrangement.spacedBy(6.dp),
          verticalAlignment = Alignment.CenterVertically
        ) {
          FilterChip(
            selected = previewTab == 0,
            onClick = { previewTab = 0 },
            label = { Text("47.6 × 47.6 mm Board Card", fontWeight = FontWeight.Bold, fontSize = 11.sp, maxLines = 1, softWrap = false) },
            modifier = Modifier.height(30.dp).testTag("preview_tab_board_card")
          )
          FilterChip(
            selected = previewTab == 1,
            onClick = { previewTab = 1 },
            label = { Text("Calendar Meal Card", fontWeight = FontWeight.Bold, fontSize = 11.sp, maxLines = 1, softWrap = false) },
            modifier = Modifier.height(30.dp).testTag("preview_tab_calendar_card")
          )
          OutlinedButton(
            onClick = {
              currentStyle = MealBoardCardStyle(preset = CardThemePreset.AUTO_CATEGORY)
            },
            contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 8.dp, vertical = 2.dp),
            modifier = Modifier
              .height(30.dp)
              .testTag("btn_reset_card_style")
          ) {
            Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(13.dp))
            Spacer(modifier = Modifier.width(4.dp))
            Text("Auto Reset", fontSize = 11.sp, maxLines = 1, softWrap = false)
          }
        }

        Spacer(modifier = Modifier.height(3.dp))

        // Live Preview Box
        val previewRecipe = remember(recipe, currentStyle) {
          recipe.copy(cardStyle = currentStyle)
        }
        if (previewTab == 0) {
          PrintableRecipeCardView(
            recipe = previewRecipe,
            monogram = currentStyle.monogram,
            fillInDetails = true,
            customNote = recipe.notes,
            cardStyleOverride = currentStyle
          )
        } else {
          StyledMealCalendarPreviewCard(
            recipe = previewRecipe,
            style = currentStyle,
            mealType = mealTypeContext ?: MealType.DINNER
          )
        }

        Spacer(modifier = Modifier.height(6.dp))

        // Studio Control Tabs
        TabRow(
          selectedTabIndex = controlTab,
          containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
          modifier = Modifier.clip(RoundedCornerShape(12.dp))
        ) {
          Tab(
            selected = controlTab == 0,
            onClick = { controlTab = 0 },
            text = { Text("Colors & Themes", fontSize = 12.sp, fontWeight = FontWeight.Bold) },
            modifier = Modifier.testTag("studio_tab_colors")
          )
          Tab(
            selected = controlTab == 1,
            onClick = { controlTab = 1 },
            text = { Text("Patterns & Layout", fontSize = 12.sp, fontWeight = FontWeight.Bold) },
            modifier = Modifier.testTag("studio_tab_patterns")
          )
          Tab(
            selected = controlTab == 2,
            onClick = { controlTab = 2 },
            text = { Text("Border, Font & Crest", fontSize = 12.sp, fontWeight = FontWeight.Bold) },
            modifier = Modifier.testTag("studio_tab_typography")
          )
        }

        Spacer(modifier = Modifier.height(10.dp))

        when (controlTab) {
          0 -> {
            // TAB 0: Culinary Color Themes + Individual Color Swatches
            Card(
              modifier = Modifier.fillMaxWidth(),
              shape = RoundedCornerShape(14.dp),
              colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f))
            ) {
              Column(modifier = Modifier.padding(12.dp)) {
                Text(
                  text = "1. Culinary Theme Presets (or Auto Category Color):",
                  style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold)
                )
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                  modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                  horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                  CardThemePreset.entries.filter { it != CardThemePreset.CUSTOM }.forEach { preset ->
                    val isSelected = currentStyle.preset == preset
                    val swatchHex = if (preset == CardThemePreset.AUTO_CATEGORY) {
                      CardThemePreset.presetForCategory(recipe.category).primaryBgHex
                    } else {
                      preset.primaryBgHex
                    }
                    Surface(
                      modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .clickable {
                          currentStyle = currentStyle.copy(
                            preset = preset,
                            primaryBgHex = "",
                            secondaryBgHex = "",
                            bannerBgHex = "",
                            borderHex = "",
                            accentBadgeHex = "",
                            notePaperHex = ""
                          )
                        }
                        .border(
                          width = if (isSelected) 2.5.dp else 1.dp,
                          color = if (isSelected) MaterialTheme.colorScheme.primary else Color.LightGray,
                          shape = RoundedCornerShape(12.dp)
                        )
                        .testTag("preset_chip_${preset.name}"),
                      color = MaterialTheme.colorScheme.surface
                    ) {
                      Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                      ) {
                        Box(
                          modifier = Modifier
                            .size(18.dp)
                            .clip(CircleShape)
                            .background(CardStylePaletteHelper.parseComposeColor(swatchHex))
                            .border(1.dp, Color.White, CircleShape)
                        )
                        Text(
                          text = preset.displayName,
                          style = MaterialTheme.typography.labelMedium.copy(
                            fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.Medium
                          )
                        )
                      }
                    }
                  }
                }

                Spacer(modifier = Modifier.height(12.dp))
                HorizontalDivider()
                Spacer(modifier = Modifier.height(10.dp))

                // Custom Background Color Swatches
                Text(
                  text = "2. Card Background Color:",
                  style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                )
                Spacer(modifier = Modifier.height(6.dp))
                ColorSwatchSelectorRow(
                  swatches = CardStylePaletteHelper.backgroundSwatches,
                  selectedHex = resolvedColors.primaryBgHex,
                  onSelectHex = { hex ->
                    val parsed = CardStylePaletteHelper.parseComposeColor(hex)
                    val darker = CardStylePaletteHelper.darkenComposeColor(parsed, 0.72f)
                    val darkerHex = String.format(
                      "#%02X%02X%02X",
                      (darker.red * 255).toInt(),
                      (darker.green * 255).toInt(),
                      (darker.blue * 255).toInt()
                    )
                    currentStyle = currentStyle.copy(
                      preset = CardThemePreset.CUSTOM,
                      primaryBgHex = hex,
                      secondaryBgHex = darkerHex
                    )
                  }
                )

                Spacer(modifier = Modifier.height(10.dp))

                // Title Banner Color Swatches
                Text(
                  text = "3. Title Banner & Time Box Color:",
                  style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                )
                Spacer(modifier = Modifier.height(6.dp))
                ColorSwatchSelectorRow(
                  swatches = CardStylePaletteHelper.bannerSwatches,
                  selectedHex = resolvedColors.bannerBgHex,
                  onSelectHex = { hex ->
                    currentStyle = currentStyle.copy(
                      preset = CardThemePreset.CUSTOM,
                      bannerBgHex = hex
                    )
                  }
                )

                Spacer(modifier = Modifier.height(10.dp))

                // Badge Highlight Color Swatches
                Text(
                  text = "4. Droplet Badge & Accent Color:",
                  style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                )
                Spacer(modifier = Modifier.height(6.dp))
                ColorSwatchSelectorRow(
                  swatches = CardStylePaletteHelper.accentBadgeSwatches,
                  selectedHex = resolvedColors.accentBadgeHex,
                  onSelectHex = { hex ->
                    currentStyle = currentStyle.copy(
                      preset = CardThemePreset.CUSTOM,
                      accentBadgeHex = hex
                    )
                  }
                )

                Spacer(modifier = Modifier.height(10.dp))

                // Note Paper Tint Swatches
                Text(
                  text = "5. Taped Note Paper Tint:",
                  style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                )
                Spacer(modifier = Modifier.height(6.dp))
                ColorSwatchSelectorRow(
                  swatches = CardStylePaletteHelper.notePaperSwatches,
                  selectedHex = resolvedColors.notePaperHex,
                  onSelectHex = { hex ->
                    currentStyle = currentStyle.copy(
                      preset = CardThemePreset.CUSTOM,
                      notePaperHex = hex
                    )
                  }
                )
              }
            }
          }

          1 -> {
            // TAB 1: Decorative Background Patterns & Card Layout Styles
            Card(
              modifier = Modifier.fillMaxWidth(),
              shape = RoundedCornerShape(14.dp),
              colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f))
            ) {
              Column(modifier = Modifier.padding(12.dp)) {
                Text(
                  text = "Decorative Background Pattern:",
                  style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold)
                )
                Spacer(modifier = Modifier.height(8.dp))
                FlowRow(
                  horizontalArrangement = Arrangement.spacedBy(8.dp),
                  verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                  CardPatternStyle.entries.forEach { pat ->
                    FilterChip(
                      selected = currentStyle.patternStyle == pat,
                      onClick = { currentStyle = currentStyle.copy(patternStyle = pat) },
                      label = { Text(pat.displayName, fontWeight = FontWeight.Bold) },
                      modifier = Modifier.testTag("pattern_chip_${pat.name}")
                    )
                  }
                }

                Spacer(modifier = Modifier.height(14.dp))
                HorizontalDivider()
                Spacer(modifier = Modifier.height(12.dp))

                Text(
                  text = "Dish Photo & Card Layout Style:",
                  style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold)
                )
                Spacer(modifier = Modifier.height(8.dp))
                FlowRow(
                  horizontalArrangement = Arrangement.spacedBy(8.dp),
                  verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                  CardLayoutStyle.entries.forEach { lay ->
                    FilterChip(
                      selected = currentStyle.layoutStyle == lay,
                      onClick = { currentStyle = currentStyle.copy(layoutStyle = lay) },
                      label = { Text(lay.displayName, fontWeight = FontWeight.Bold) },
                      modifier = Modifier.testTag("layout_chip_${lay.name}")
                    )
                  }
                }
              }
            }
          }

          else -> {
            // TAB 2: Frame Borders, Typography Fonts & Custom Monogram Crest
            Card(
              modifier = Modifier.fillMaxWidth(),
              shape = RoundedCornerShape(14.dp),
              colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f))
            ) {
              Column(modifier = Modifier.padding(12.dp)) {
                Text(
                  text = "Frame Border Style:",
                  style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold)
                )
                Spacer(modifier = Modifier.height(8.dp))
                FlowRow(
                  horizontalArrangement = Arrangement.spacedBy(8.dp),
                  verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                  CardBorderStyle.entries.forEach { bst ->
                    FilterChip(
                      selected = currentStyle.borderStyle == bst,
                      onClick = { currentStyle = currentStyle.copy(borderStyle = bst) },
                      label = { Text(bst.displayName, fontWeight = FontWeight.Bold) },
                      modifier = Modifier.testTag("border_chip_${bst.name}")
                    )
                  }
                }

                Spacer(modifier = Modifier.height(12.dp))
                HorizontalDivider()
                Spacer(modifier = Modifier.height(10.dp))

                Text(
                  text = "Card Typography Font:",
                  style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold)
                )
                Spacer(modifier = Modifier.height(8.dp))
                FlowRow(
                  horizontalArrangement = Arrangement.spacedBy(8.dp),
                  verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                  CardFontStyle.entries.forEach { fnt ->
                    FilterChip(
                      selected = currentStyle.fontStyle == fnt,
                      onClick = { currentStyle = currentStyle.copy(fontStyle = fnt) },
                      label = { Text(fnt.displayName, fontWeight = FontWeight.Bold) },
                      modifier = Modifier.testTag("font_chip_${fnt.name}")
                    )
                  }
                }

                Spacer(modifier = Modifier.height(12.dp))
                HorizontalDivider()
                Spacer(modifier = Modifier.height(10.dp))

                Text(
                  text = "Custom Monogram Crest Text:",
                  style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold)
                )
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.spacedBy(8.dp),
                  verticalAlignment = Alignment.CenterVertically
                ) {
                  OutlinedTextField(
                    value = currentStyle.monogram,
                    onValueChange = { if (it.length <= 5) currentStyle = currentStyle.copy(monogram = it) },
                    label = { Text("Crest Text (max 5 chars)") },
                    singleLine = true,
                    modifier = Modifier
                      .weight(1f)
                      .testTag("input_card_monogram")
                  )
                }
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                  modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                  horizontalArrangement = Arrangement.spacedBy(6.dp),
                  verticalAlignment = Alignment.CenterVertically
                ) {
                  listOf("E&M", "FAM", "CHEF", "HOME").forEach { quickMono ->
                    FilterChip(
                      selected = currentStyle.monogram == quickMono,
                      onClick = { currentStyle = currentStyle.copy(monogram = quickMono) },
                      label = { Text(quickMono, fontSize = 11.sp, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false) }
                    )
                  }
                }
              }
            }
          }
        }
  }
}

@Composable
private fun ColorSwatchSelectorRow(
  swatches: List<Pair<String, String>>,
  selectedHex: String,
  onSelectHex: (String) -> Unit
) {
  Row(
    modifier = Modifier
      .fillMaxWidth()
      .horizontalScroll(rememberScrollState()),
    horizontalArrangement = Arrangement.spacedBy(10.dp),
    verticalAlignment = Alignment.CenterVertically
  ) {
    swatches.forEach { (hex, name) ->
      val isSelected = selectedHex.equals(hex, ignoreCase = true)
      val color = CardStylePaletteHelper.parseComposeColor(hex)
      Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
          .clickable { onSelectHex(hex) }
          .testTag("swatch_${hex.removePrefix("#")}")
      ) {
        Box(
          modifier = Modifier
            .size(36.dp)
            .clip(CircleShape)
            .background(color)
            .border(
              width = if (isSelected) 3.dp else 1.5.dp,
              color = if (isSelected) MaterialTheme.colorScheme.primary else Color.Gray.copy(alpha = 0.5f),
              shape = CircleShape
            ),
          contentAlignment = Alignment.Center
        ) {
          if (isSelected) {
            Icon(
              Icons.Default.Check,
              contentDescription = name,
              tint = if (hex == "#FEF3C7" || hex == "#FCE7F3" || hex == "#ECFDF5" || hex == "#E0F2FE" || hex == "#F8FAFC" || hex == "#E8D8B9") {
                Color.Black
              } else {
                Color.White
              },
              modifier = Modifier.size(18.dp)
            )
          }
        }
        Spacer(modifier = Modifier.height(2.dp))
        Text(
          text = name.substringBefore(" "),
          style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp)
        )
      }
    }
  }
}
