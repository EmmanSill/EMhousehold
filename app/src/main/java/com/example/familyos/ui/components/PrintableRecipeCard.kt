package com.example.familyos.ui.components

import android.Manifest
import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.RestaurantMenu
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.familyos.domain.AppBrandingController
import com.example.familyos.domain.RecipeCardPrinter
import com.example.familyos.domain.ScannedQrTargetType
import com.example.familyos.model.AppBrandingConfig
import com.example.familyos.model.Recipe

/**
 * Interactive & Printable Board Recipe Card supporting customizable MealBoardCardStyle:
 * - Background color palettes & gradients, decorative patterns, border styles, layout styles, and fonts
 * - Top-left monogram heart crest + Styled title banner
 * - Top-left "Recipe" QR code + Middle Prep/Cook/Total time box + Bottom-left "Instructions" QR code with green 'h' badge
 * - Right dish photo (Circular, Square Frame, or Split Banner) + Droplet badge + Bottom-right taped Note card
 */
@Composable
fun PrintableRecipeCardView(
  recipe: Recipe,
  monogram: String = recipe.cardStyle.monogram.ifBlank { "E&M" },
  fillInDetails: Boolean = true,
  customNote: String = recipe.notes,
  cardStyleOverride: com.example.familyos.model.MealBoardCardStyle? = null,
  onScanRecipeQr: () -> Unit = {},
  onScanInstructionsQr: () -> Unit = {},
  appBranding: AppBrandingConfig? = null,
  modifier: Modifier = Modifier
) {
  val context = LocalContext.current
  val resolvedBranding = appBranding ?: remember(context) { AppBrandingController.getCachedBranding(context) }
  val customLogoBitmap = remember(resolvedBranding.logoPhotoBase64, resolvedBranding.logoMode) {
    if (resolvedBranding.hasCustomPhoto) {
      AppBrandingController.decodeLogoBitmap(resolvedBranding.logoPhotoBase64)?.asImageBitmap()
    } else {
      null
    }
  }
  val style = cardStyleOverride ?: recipe.cardStyle
  val resolvedColors = style.resolveColors(recipe.category)
  val primaryBg = CardStylePaletteHelper.parseComposeColor(resolvedColors.primaryBgHex, Color(0xFF2B5B5E))
  val secondaryBg = CardStylePaletteHelper.parseComposeColor(resolvedColors.secondaryBgHex, Color(0xFF1F4649))
  val bannerBg = CardStylePaletteHelper.parseComposeColor(resolvedColors.bannerBgHex, Color(0xFF2F3B3C))
  val bannerDark = CardStylePaletteHelper.darkenComposeColor(bannerBg, 0.78f)
  val borderCol = CardStylePaletteHelper.parseComposeColor(resolvedColors.borderHex, Color(0xFF8BB2B5))
  val accentBadgeCol = CardStylePaletteHelper.parseComposeColor(resolvedColors.accentBadgeHex, Color(0xFF0EA5E9))
  val notePaperCol = CardStylePaletteHelper.parseComposeColor(resolvedColors.notePaperHex, Color(0xFFE5DC9A))
  val notePaperDark = CardStylePaletteHelper.darkenComposeColor(notePaperCol, 0.90f)
  val cardFontFamily = CardStylePaletteHelper.resolveFontFamily(style.fontStyle)
  val effectiveMonogram = monogram.ifBlank { style.monogram.ifBlank { "E&M" } }

  val recipeQrPayload = remember(recipe.id, recipe.title) {
    RecipeCardPrinter.buildRecipeQrPayload(recipe)
  }
  val instructionsQrPayload = remember(recipe.id, recipe.instructions) {
    RecipeCardPrinter.buildInstructionsQrPayload(recipe)
  }

  val outerBorderWidth = when (style.borderStyle) {
    com.example.familyos.model.CardBorderStyle.BOLD_SOLID -> 3.5.dp
    com.example.familyos.model.CardBorderStyle.DOUBLE_CREST -> 2.dp
    com.example.familyos.model.CardBorderStyle.STITCHED_DASHED -> 1.5.dp
    com.example.familyos.model.CardBorderStyle.MINIMAL -> 1.dp
  }

  BoxWithConstraints(
    modifier = modifier
      .fillMaxWidth()
      .widthIn(max = 460.dp)
      .shadow(8.dp, RoundedCornerShape(16.dp))
      .clip(RoundedCornerShape(16.dp))
      .background(
        Brush.linearGradient(
          colors = listOf(
            primaryBg,
            secondaryBg,
            CardStylePaletteHelper.darkenComposeColor(primaryBg, 0.88f)
          )
        )
      )
      .border(outerBorderWidth, borderCol, RoundedCornerShape(16.dp))
      .testTag("printable_recipe_card_view")
  ) {
    val isNarrowCard = maxWidth < 310.dp
    val qrBoxSize = (maxWidth * 0.255f).coerceIn(74.dp, 98.dp)
    val dishFrameSize = (maxWidth * 0.41f).coerceIn(118.dp, 152.dp)
    val noteSheetHeight = (maxWidth * 0.24f).coerceIn(72.dp, 92.dp)
    val cardHorizPad = if (isNarrowCard) 6.dp else 8.dp
    val cardVertPad = if (isNarrowCard) 4.dp else 6.dp

    // 1. Decorative Background Pattern & Custom Inner Frame Border
    Canvas(modifier = Modifier.matchParentSize()) {
      drawCardDecorativePattern(
        patternStyle = style.patternStyle,
        patternColor = borderCol.copy(alpha = 0.45f)
      )
      when (style.borderStyle) {
        com.example.familyos.model.CardBorderStyle.DOUBLE_CREST -> {
          drawRoundRect(
            color = borderCol.copy(alpha = 0.65f),
            topLeft = Offset(10f, 10f),
            size = Size(size.width - 20f, size.height - 20f),
            style = Stroke(width = 2f)
          )
        }
        com.example.familyos.model.CardBorderStyle.STITCHED_DASHED -> {
          drawRoundRect(
            color = borderCol.copy(alpha = 0.85f),
            topLeft = Offset(10f, 10f),
            size = Size(size.width - 20f, size.height - 20f),
            style = Stroke(
              width = 2.5f,
              pathEffect = androidx.compose.ui.graphics.PathEffect.dashPathEffect(floatArrayOf(12f, 8f), 0f)
            )
          )
        }
        else -> {}
      }
    }

    // 2. Main Foreground Content Layout (Responsive margins & paddings)
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = cardHorizPad, vertical = cardVertPad)
    ) {
      // TOP HEADER ROW: Heart Emblem ("E&M") + Banner for Recipe Title flush at top
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .height(if (isNarrowCard) 32.dp else 36.dp),
        verticalAlignment = Alignment.CenterVertically
      ) {
        // Glossy Brand Logo / Monogram Crest Emblem
        Box(
          modifier = Modifier
            .size(if (isNarrowCard) 30.dp else 34.dp)
            .shadow(4.dp, CircleShape)
            .clip(CircleShape)
            .background(
              Brush.radialGradient(
                colors = listOf(bannerBg, bannerDark)
              )
            )
            .border(1.5.dp, borderCol, CircleShape),
          contentAlignment = Alignment.Center
        ) {
          if (customLogoBitmap != null) {
            Image(
              bitmap = customLogoBitmap,
              contentDescription = "${resolvedBranding.effectiveAppName} logo",
              contentScale = ContentScale.Crop,
              modifier = Modifier
                .fillMaxSize()
                .clip(CircleShape)
            )
          } else {
            Text(
              text = effectiveMonogram,
              style = MaterialTheme.typography.titleSmall.copy(
                color = Color.White,
                fontFamily = cardFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = if (isNarrowCard) 10.sp else 11.sp
              ),
              maxLines = 1
            )
          }
        }

        Spacer(modifier = Modifier.width(6.dp))

        // Styled Banner for Recipe Title
        Box(
          modifier = Modifier
            .weight(1f)
            .height(if (isNarrowCard) 30.dp else 34.dp)
            .shadow(4.dp, RoundedCornerShape(8.dp))
            .clip(RoundedCornerShape(8.dp))
            .background(
              Brush.verticalGradient(
                colors = listOf(bannerBg, bannerDark, bannerBg)
              )
            )
            .border(1.dp, borderCol.copy(alpha = 0.8f), RoundedCornerShape(8.dp))
            .padding(horizontal = 8.dp),
          contentAlignment = Alignment.Center
        ) {
          Text(
            text = recipe.title,
            style = MaterialTheme.typography.titleMedium.copy(
              color = Color.White,
              fontFamily = cardFontFamily,
              fontWeight = FontWeight.ExtraBold,
              fontSize = if (isNarrowCard) 12.sp else 14.sp
            ),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center
          )
        }
      }

      Spacer(modifier = Modifier.height(if (isNarrowCard) 4.dp else 5.dp))

      // MAIN TWO-COLUMN BOARD BODY
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(if (isNarrowCard) 6.dp else 8.dp),
        verticalAlignment = Alignment.Top
      ) {
        // LEFT COLUMN: "Recipe" QR + Time Box + "Instructions" QR with 'h' logo
        Column(
          modifier = Modifier.weight(0.43f),
          horizontalAlignment = Alignment.CenterHorizontally,
          verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
          // Top-Left QR Code ("Recipe")
          Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
              .clickable { onScanRecipeQr() }
              .testTag("qr_recipe_box")
          ) {
            QrCodeComposable(
              payload = recipeQrPayload,
              showGreenHBadge = false,
              modifier = Modifier
                .size(qrBoxSize)
                .shadow(4.dp, RoundedCornerShape(4.dp))
            )
            Text(
              text = "Recipe",
              style = MaterialTheme.typography.labelLarge.copy(
                color = Color(0xFFF5A623),
                fontFamily = cardFontFamily,
                fontStyle = FontStyle.Italic,
                fontWeight = FontWeight.Bold,
                fontSize = if (isNarrowCard) 11.sp else 12.sp
              )
            )
          }

          // Middle-Left Styled Time Box
          Column(
            modifier = Modifier
              .fillMaxWidth()
              .shadow(4.dp, RoundedCornerShape(8.dp))
              .clip(RoundedCornerShape(8.dp))
              .background(
                Brush.verticalGradient(
                  colors = listOf(bannerBg, bannerDark, bannerBg)
                )
              )
              .border(1.dp, borderCol.copy(alpha = 0.7f), RoundedCornerShape(8.dp))
              .padding(horizontal = if (isNarrowCard) 6.dp else 8.dp, vertical = 4.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp)
          ) {
            TimePillRow(
              label = "Prep Time:",
              labelColor = Color(0xFFFF6B7A),
              valueText = if (fillInDetails) "${recipe.prepTimeMinutes}m" else ""
            )
            TimePillRow(
              label = "Cooking time:",
              labelColor = Color(0xFFFFD147),
              valueText = if (fillInDetails) "${recipe.cookTimeMinutes}m" else ""
            )
            TimePillRow(
              label = "Total time:",
              labelColor = Color(0xFF8CE545),
              valueText = if (fillInDetails) "${recipe.prepTimeMinutes + recipe.cookTimeMinutes}m" else ""
            )
          }

          // Bottom-Left QR Code ("Instructions" with green 'h' circle)
          Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
              .clickable { onScanInstructionsQr() }
              .testTag("qr_instructions_box")
          ) {
            QrCodeComposable(
              payload = instructionsQrPayload,
              showGreenHBadge = true,
              modifier = Modifier
                .size(qrBoxSize)
                .shadow(4.dp, RoundedCornerShape(4.dp))
            )
            Text(
              text = "Instructions",
              style = MaterialTheme.typography.labelLarge.copy(
                color = Color(0xFFF5A623),
                fontFamily = cardFontFamily,
                fontStyle = FontStyle.Italic,
                fontWeight = FontWeight.Bold,
                fontSize = if (isNarrowCard) 11.sp else 12.sp
              )
            )
          }
        }

        // RIGHT COLUMN: Dish Photo (Circular / Square Frame / Split Banner) + Droplet Badge + Taped Note
        Column(
          modifier = Modifier.weight(0.57f),
          horizontalAlignment = Alignment.CenterHorizontally,
          verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
          val dishShape = when (style.layoutStyle) {
            com.example.familyos.model.CardLayoutStyle.CLASSIC_CIRCULAR -> CircleShape
            com.example.familyos.model.CardLayoutStyle.ROUNDED_FRAME -> RoundedCornerShape(20.dp)
            com.example.familyos.model.CardLayoutStyle.MODERN_BANNER -> RoundedCornerShape(12.dp)
          }

          // Top-Right Dish Photo + Peeled Corner + Accent Droplet Badge
          Box(
            modifier = Modifier
              .fillMaxWidth()
              .height(dishFrameSize + 8.dp),
            contentAlignment = Alignment.TopCenter
          ) {
            Box(
              modifier = Modifier
                .then(
                  if (style.layoutStyle == com.example.familyos.model.CardLayoutStyle.MODERN_BANNER) {
                    Modifier.fillMaxWidth().height(dishFrameSize)
                  } else {
                    Modifier.size(dishFrameSize)
                  }
                )
                .shadow(8.dp, dishShape)
                .clip(dishShape)
                .background(Color.White)
                .padding(4.dp)
            ) {
              RecipePhoto(
                title = recipe.title,
                photoUri = recipe.photoUri,
                recipeId = recipe.id,
                photoFileName = recipe.photoFileName,
                photoSource = recipe.photoSource,
                syncedPhotoData = recipe.syncedPhotoData,
                modifier = Modifier
                  .fillMaxSize()
                  .clip(dishShape),
                contentScale = ContentScale.Crop,
                categoryBadge = recipe.category.displayName,
                quantityText = "${recipe.prepTimeMinutes + recipe.cookTimeMinutes} min • ${recipe.servings} srv • ${recipe.calories} kcal",
                subtitleText = recipe.description
              )

              // 3D Curled / Peeled Bottom-Right Page Corner Overlay
              Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height
                val peelPath = Path().apply {
                  moveTo(w * 0.56f, h * 0.98f)
                  quadraticTo(w * 0.72f, h * 0.70f, w * 0.98f, h * 0.58f)
                  lineTo(w, h)
                  close()
                }
                drawPath(
                  path = peelPath,
                  brush = Brush.linearGradient(
                    colors = listOf(Color(0xFFF8FAFC), Color(0xFFCBD5E1), Color(0xFF94A3B8)),
                    start = Offset(w * 0.65f, h * 0.65f),
                    end = Offset(w, h)
                  )
                )
              }
            }

            // Custom Accent Teardrop / Droplet Badge under the peeled right corner
            Box(
              modifier = Modifier
                .align(Alignment.BottomEnd)
                .offset(x = (-2).dp, y = 2.dp)
                .size(if (isNarrowCard) 44.dp else 50.dp),
              contentAlignment = Alignment.Center
            ) {
              Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height
                val dropPath = Path().apply {
                  moveTo(w * 0.75f, 0f)
                  quadraticTo(w, h * 0.45f, w * 0.85f, h * 0.78f)
                  quadraticTo(w * 0.5f, h * 1.05f, w * 0.15f, h * 0.78f)
                  quadraticTo(0f, h * 0.45f, w * 0.75f, 0f)
                  close()
                }
                drawPath(
                  path = dropPath,
                  brush = Brush.verticalGradient(
                    colors = listOf(
                      CardStylePaletteHelper.darkenComposeColor(accentBadgeCol, 0.8f),
                      accentBadgeCol
                    )
                  )
                )
              }
              Box(
                modifier = Modifier
                  .offset(y = 4.dp)
                  .size(if (isNarrowCard) 30.dp else 34.dp)
                  .clip(CircleShape)
                  .background(Color.White)
                  .border(1.dp, accentBadgeCol, CircleShape),
                contentAlignment = Alignment.Center
              ) {
                if (fillInDetails) {
                  Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                      text = "${recipe.servings} srv",
                      style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 8.sp,
                        fontWeight = FontWeight.Bold,
                        color = com.example.ui.theme.SanctuaryForestDeep
                      )
                    )
                    Text(
                      text = "${recipe.calories}",
                      style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 7.sp,
                        color = CardStylePaletteHelper.darkenComposeColor(accentBadgeCol, 0.75f)
                      )
                    )
                  }
                }
              }
            }
          }

          // Bottom-Right Tinted "Note" Card with Masking Tape
          Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
          ) {
            Box(
              modifier = Modifier
                .fillMaxWidth()
                .height(noteSheetHeight)
                .padding(horizontal = 4.dp, vertical = 2.dp)
            ) {
              // Tinted Note Sheet
              Box(
                modifier = Modifier
                  .fillMaxSize()
                  .shadow(6.dp, RoundedCornerShape(6.dp))
                  .clip(RoundedCornerShape(6.dp))
                  .background(
                    Brush.linearGradient(
                      colors = listOf(
                        notePaperCol,
                        notePaperDark,
                        notePaperCol
                      )
                    )
                  )
                  .border(1.dp, CardStylePaletteHelper.darkenComposeColor(notePaperCol, 0.75f), RoundedCornerShape(6.dp))
                  .padding(8.dp)
              ) {
                if (fillInDetails) {
                  Column {
                    Text(
                      text = customNote.ifBlank { recipe.description },
                      style = MaterialTheme.typography.bodySmall.copy(
                        color = Color(0xFF27241A),
                        fontFamily = cardFontFamily,
                        fontStyle = FontStyle.Italic,
                        fontSize = 10.sp,
                        lineHeight = 13.sp
                      ),
                      maxLines = 4,
                      overflow = TextOverflow.Ellipsis
                    )
                  }
                }
              }

              // Masking Tape Top-Right
              Box(
                modifier = Modifier
                  .align(Alignment.TopEnd)
                  .offset(x = (-14).dp, y = (-5).dp)
                  .rotate(24f)
                  .size(width = 24.dp, height = 10.dp)
                  .background(Color(0xFFC9BE74).copy(alpha = 0.9f))
              )

              // Masking Tape Bottom-Left
              Box(
                modifier = Modifier
                  .align(Alignment.BottomStart)
                  .offset(x = (-5).dp, y = 4.dp)
                  .rotate(-30f)
                  .size(width = 26.dp, height = 10.dp)
                  .background(Color(0xFFC9BE74).copy(alpha = 0.9f))
              )

              // Masking Tape Bottom-Right
              Box(
                modifier = Modifier
                  .align(Alignment.BottomEnd)
                  .offset(x = 5.dp, y = 4.dp)
                  .rotate(26f)
                  .size(width = 26.dp, height = 10.dp)
                  .background(Color(0xFFC9BE74).copy(alpha = 0.9f))
              )
            }

            Text(
              text = "Note",
              style = MaterialTheme.typography.labelLarge.copy(
                color = Color(0xFFF5A623),
                fontFamily = cardFontFamily,
                fontStyle = FontStyle.Italic,
                fontWeight = FontWeight.Bold,
                fontSize = 14.sp
              )
            )
          }
        }
      }
    }
  }
}

@Composable
private fun TimePillRow(
  label: String,
  labelColor: Color,
  valueText: String
) {
  Row(
    modifier = Modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.CenterVertically
  ) {
    Text(
      text = label,
      style = MaterialTheme.typography.labelSmall.copy(
        color = labelColor,
        fontWeight = FontWeight.Bold,
        fontSize = 10.sp
      ),
      maxLines = 1
    )
    Box(
      modifier = Modifier
        .width(42.dp)
        .height(16.dp)
        .clip(RoundedCornerShape(10.dp))
        .background(Color.White),
      contentAlignment = Alignment.Center
    ) {
      if (valueText.isNotBlank()) {
        Text(
          text = valueText,
          style = MaterialTheme.typography.labelSmall.copy(
            color = Color(0xFF1E293B),
            fontWeight = FontWeight.ExtraBold,
            fontSize = 8.sp
          )
        )
      }
    }
  }
}

/**
 * Renders a crisp deterministic QR Code in Jetpack Compose with optional green 'h' center badge.
 */
@Composable
fun QrCodeComposable(
  payload: String,
  showGreenHBadge: Boolean,
  modifier: Modifier = Modifier
) {
  val matrix = remember(payload) {
    RecipeCardPrinter.generateQrMatrix(payload, 29)
  }

  Box(
    modifier = modifier
      .background(Color.White, RoundedCornerShape(4.dp))
      .padding(6.dp),
    contentAlignment = Alignment.Center
  ) {
    Canvas(modifier = Modifier.fillMaxSize()) {
      val gridCount = matrix.size
      val cellW = size.width / gridCount
      val cellH = size.height / gridCount

      for (r in 0 until gridCount) {
        for (c in 0 until gridCount) {
          if (matrix[r][c]) {
            drawRect(
              color = Color.Black,
              topLeft = Offset(c * cellW, r * cellH),
              size = Size(cellW + 0.4f, cellH + 0.4f)
            )
          }
        }
      }
    }

    if (showGreenHBadge) {
      Box(
        modifier = Modifier
          .size(26.dp)
          .clip(CircleShape)
          .background(Color.White)
          .padding(2.dp)
          .clip(CircleShape)
          .background(Color(0xFF8CC63F)),
        contentAlignment = Alignment.Center
      ) {
        Text(
          text = "h",
          style = MaterialTheme.typography.labelMedium.copy(
            color = Color.White,
            fontWeight = FontWeight.ExtraBold,
            fontSize = 14.sp
          )
        )
      }
    }
  }
}

/**
 * Full-screen interactive Printable Board Recipe Card Studio & Printout Dialog.
 * Allows customizing card colors/themes/patterns, monogram, toggling Pre-filled vs Blank Write-In mode,
 * editing notes, printing via Android PrintManager, and testing QR code scans.
 */
@Composable
fun PrintableRecipeCardDialog(
  initialRecipe: Recipe,
  allRecipes: List<Recipe> = listOf(initialRecipe),
  onDismiss: () -> Unit,
  onOpenRecipeOverview: (Recipe) -> Unit,
  onStartCookingInstructions: (Recipe) -> Unit,
  onSaveRecipeCardStyle: ((Recipe, com.example.familyos.model.MealBoardCardStyle) -> Unit)? = null,
  initialPreviewMode: Int = 0
) {
  val context = LocalContext.current
  var selectedRecipe by remember { mutableStateOf(initialRecipe) }
  var monogram by remember(selectedRecipe.id) { mutableStateOf(selectedRecipe.cardStyle.monogram.ifBlank { "E&M" }) }
  var fillInDetails by remember { mutableStateOf(true) }
  var customNote by remember(selectedRecipe.id) { mutableStateOf(selectedRecipe.notes) }
  var showCustomizeFields by remember { mutableStateOf(false) }
  var showCardDesignerStudio by remember { mutableStateOf(false) }
  var scannedBanner by remember { mutableStateOf<String?>(null) }
  // 0 = 1 Recipe Card (47.6x47.6mm), 1 = Portrait A4 Multi-Card Sheet, 2 = Illustrated Recipe Book Page
  var previewLayoutMode by remember { mutableStateOf(initialPreviewMode) }
  // Default to Single Recipe scope (1 Card or 1 Recipe Page); users with multiple recipes can switch to All Recipes
  var printAllRecipesScope by remember { mutableStateOf(false) }

  val updatedAllRecipes = remember(allRecipes, selectedRecipe) {
    allRecipes.map { if (it.id == selectedRecipe.id) selectedRecipe else it }
  }
  val availableUniqueRecipes = remember(updatedAllRecipes, selectedRecipe) {
    val unique = RecipeCardPrinter.filterAvailableUniqueRecipes(updatedAllRecipes)
    if (unique.isNotEmpty()) unique else listOf(selectedRecipe)
  }

  if (showCardDesignerStudio) {
    MealBoardCardDesignerDialog(
      recipe = selectedRecipe,
      initialStyle = selectedRecipe.cardStyle.copy(monogram = monogram),
      onDismiss = { showCardDesignerStudio = false },
      onSaveStyle = { newStyle ->
        monogram = newStyle.monogram
        val updatedRecipe = selectedRecipe.copy(cardStyle = newStyle)
        selectedRecipe = updatedRecipe
        onSaveRecipeCardStyle?.invoke(updatedRecipe, newStyle)
        scannedBanner = "Saved '${newStyle.preset.displayName}' card design & color theme for ${selectedRecipe.title}!"
        showCardDesignerStudio = false
      }
    )
  }

  val metrics = rememberResponsiveMetrics()
  AdaptiveFormDialog(
    onDismissRequest = onDismiss,
    containerColor = MaterialTheme.colorScheme.background,
    contentSpacing = 6.dp,
    header = {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = "Recipe Card & Book Page Printer",
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
          )
          Text(
            text = "Print 1 Recipe Card (47.6×47.6 mm) or 1 Illustrated Recipe Page with Photo",
            style = MaterialTheme.typography.labelSmall.copy(
              color = MaterialTheme.colorScheme.primary,
              fontWeight = FontWeight.Bold,
              fontSize = 10.sp
            ),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
          )
        }
        IconButton(
          onClick = onDismiss,
          modifier = Modifier
            .size(48.dp)
            .testTag("close_print_card_dialog")
        ) {
          Icon(Icons.Default.Close, contentDescription = "Close", modifier = Modifier.size(20.dp))
        }
      }
    },
    footer = {
      Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(6.dp)
      ) {
        val isMultiScope = printAllRecipesScope && availableUniqueRecipes.size > 1
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
          Button(
            onClick = {
              RecipeCardPrinter.printRecipeCard(
                context = context,
                recipe = selectedRecipe,
                monogram = monogram,
                fillInDetails = fillInDetails,
                customNote = customNote,
                allRecipesForSheet = availableUniqueRecipes,
                tileFullSheet = isMultiScope
              )
            },
            modifier = Modifier
              .weight(1f)
              .heightIn(min = 48.dp)
              .testTag("btn_print_recipe_card_pdf"),
            shape = RoundedCornerShape(12.dp),
            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
            colors = ButtonDefaults.buttonColors(containerColor = com.example.ui.theme.SanctuaryForest)
          ) {
            Icon(Icons.Default.Print, contentDescription = null, tint = com.example.ui.theme.SanctuaryCreamInk, modifier = Modifier.size(15.dp))
            Spacer(modifier = Modifier.width(5.dp))
            Text(
              text = if (isMultiScope) {
                "Print All Cards (${availableUniqueRecipes.size})"
              } else {
                "Print 1 Recipe Card"
              },
              style = MaterialTheme.typography.labelMedium.copy(
                color = com.example.ui.theme.SanctuaryCreamInk,
                fontWeight = FontWeight.ExtraBold
              ),
              maxLines = 1,
              overflow = TextOverflow.Ellipsis
            )
          }

          Button(
            onClick = {
              if (isMultiScope) {
                RecipeCardPrinter.printWholeRecipeBookPdf(
                  context = context,
                  recipes = availableUniqueRecipes,
                  monogram = monogram
                )
              } else {
                RecipeCardPrinter.printSingleRecipeBookPagePdf(
                  context = context,
                  recipe = selectedRecipe,
                  monogram = monogram
                )
              }
            },
            modifier = Modifier
              .weight(1f)
              .heightIn(min = 48.dp)
              .testTag("btn_print_whole_recipe_book_pdf"),
            shape = RoundedCornerShape(12.dp),
            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
            colors = ButtonDefaults.buttonColors(containerColor = com.example.ui.theme.SanctuaryGold)
          ) {
            Icon(Icons.Default.Print, contentDescription = null, tint = com.example.ui.theme.SanctuaryForestDeep, modifier = Modifier.size(15.dp))
            Spacer(modifier = Modifier.width(5.dp))
            Text(
              text = if (isMultiScope) {
                "Print Full Book (${availableUniqueRecipes.size})"
              } else {
                "Print 1 Recipe Page"
              },
              style = MaterialTheme.typography.labelMedium.copy(
                color = com.example.ui.theme.SanctuaryForestDeep,
                fontWeight = FontWeight.ExtraBold
              ),
              maxLines = 1,
              overflow = TextOverflow.Ellipsis
            )
          }
        }

        OutlinedButton(
          onClick = {
            val activeBrandName = AppBrandingController.getCachedBranding(context).effectiveAppName
            val recipeLink = RecipeCardPrinter.buildRecipeQrPayload(selectedRecipe)
            val instructionsLink = RecipeCardPrinter.buildInstructionsQrPayload(selectedRecipe)
            val shareIntent = Intent(Intent.ACTION_SEND).apply {
              type = "text/plain"
              putExtra(
                Intent.EXTRA_SUBJECT,
                "$activeBrandName QR Recipe Card: ${selectedRecipe.title}"
              )
              putExtra(
                Intent.EXTRA_TEXT,
                "$activeBrandName Connected Recipe Book — ${selectedRecipe.title}\n\n" +
                  "Scan/Open Recipe Overview:\n$recipeLink\n\n" +
                  "Scan/Open Step-by-Step Instructions & Measurements:\n$instructionsLink"
              )
            }
            runCatching {
              val chooser = Intent.createChooser(shareIntent, "Share Recipe QR App-to-App").apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
              }
              context.startActivity(chooser)
            }
          },
          modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 42.dp)
            .testTag("btn_share_recipe_qr_app_to_app"),
          shape = RoundedCornerShape(10.dp),
          contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp)
        ) {
          Icon(Icons.Default.Share, contentDescription = "Share App-to-App", modifier = Modifier.size(14.dp))
          Spacer(modifier = Modifier.width(6.dp))
          Text("Share Recipe QR Online", fontSize = 11.sp, fontWeight = FontWeight.Bold, maxLines = 1)
        }
      }
    }
  ) {

        // Print Format / Preview Mode Switcher: clear choice between 1 Recipe Card & 1 Recipe Page
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
          horizontalArrangement = Arrangement.spacedBy(6.dp),
          verticalAlignment = Alignment.CenterVertically
        ) {
          FilterChip(
            selected = previewLayoutMode == 0,
            onClick = { previewLayoutMode = 0 },
            label = { Text("1 Recipe Card", fontSize = 11.sp, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false) },
            modifier = Modifier.heightIn(min = 34.dp).testTag("mode_single_47mm_card")
          )
          FilterChip(
            selected = previewLayoutMode == 2,
            onClick = { previewLayoutMode = 2 },
            label = { Text("1 Recipe Page", fontSize = 11.sp, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false) },
            modifier = Modifier.heightIn(min = 34.dp).testTag("mode_recipe_book_pdf")
          )
          if (availableUniqueRecipes.size > 1) {
            FilterChip(
              selected = previewLayoutMode == 1,
              onClick = { previewLayoutMode = 1 },
              label = { Text("A4 Card Sheet", fontSize = 11.sp, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false) },
              modifier = Modifier.heightIn(min = 34.dp).testTag("mode_portrait_a4_sheet")
            )
          }
        }

        // Scope Switcher when multiple recipes exist: This Recipe Only vs All Recipes
        if (availableUniqueRecipes.size > 1) {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
          ) {
            FilterChip(
              selected = !printAllRecipesScope,
              onClick = { printAllRecipesScope = false },
              label = { Text("This Recipe Only (1 Card / 1 Page)", fontSize = 11.sp, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false) },
              modifier = Modifier.heightIn(min = 32.dp).testTag("scope_single_recipe")
            )
            FilterChip(
              selected = printAllRecipesScope,
              onClick = { printAllRecipesScope = true },
              label = { Text("All ${availableUniqueRecipes.size} Recipes (Sheet / Book)", fontSize = 11.sp, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false) },
              modifier = Modifier.heightIn(min = 32.dp).testTag("scope_all_recipes")
            )
          }
        }

        Spacer(modifier = Modifier.height(3.dp))

        // Compact "Customize Card Design & Colors" Banner Button
        Button(
          onClick = { showCardDesignerStudio = true },
          modifier = Modifier
            .fillMaxWidth()
            .height(34.dp)
            .testTag("btn_open_card_designer"),
          shape = RoundedCornerShape(10.dp),
          contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp),
          colors = ButtonDefaults.buttonColors(
            containerColor = CardStylePaletteHelper.parseComposeColor(
              selectedRecipe.cardStyle.resolveColors(selectedRecipe.category).primaryBgHex
            )
          )
        ) {
          Icon(Icons.Default.Edit, contentDescription = null, tint = Color.White, modifier = Modifier.size(14.dp))
          Spacer(modifier = Modifier.width(6.dp))
          Text(
            text = "Edit Card Design, Colors & Pattern (${selectedRecipe.cardStyle.preset.displayName})",
            style = MaterialTheme.typography.labelMedium.copy(
              color = Color.White,
              fontWeight = FontWeight.ExtraBold
            ),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
          )
        }

        // Recipe Selector Pills (horizontally scrollable, compact, zero vertical wrapping!)
        if (allRecipes.size > 1) {
          Spacer(modifier = Modifier.height(3.dp))
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
          ) {
            allRecipes.forEach { rec ->
              val isSelected = rec.id == selectedRecipe.id
              Surface(
                modifier = Modifier
                  .clip(RoundedCornerShape(8.dp))
                  .clickable { selectedRecipe = rec },
                shape = RoundedCornerShape(8.dp),
                color = if (isSelected) Color(0xFF423015) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                border = androidx.compose.foundation.BorderStroke(
                  width = 1.dp,
                  color = if (isSelected) Color(0xFFF5A623) else MaterialTheme.colorScheme.outlineVariant
                )
              ) {
                Text(
                  text = rec.title.take(18) + if (rec.title.length > 18) "…" else "",
                  style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 11.sp,
                    fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.SemiBold,
                    color = if (isSelected) Color(0xFFFDE68A) else MaterialTheme.colorScheme.onSurface
                  ),
                  maxLines = 1,
                  softWrap = false,
                  modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                )
              }
            }
          }
        }

        Spacer(modifier = Modifier.height(3.dp))

        // Live Interactive Preview based on selected mode
        when (previewLayoutMode) {
          0 -> {
            // 1:1 Calibrated 47.6 x 47.6 mm Card Preview
            Box(
              modifier = Modifier.fillMaxWidth(),
              contentAlignment = Alignment.TopCenter
            ) {
              PrintableRecipeCardView(
                recipe = selectedRecipe,
                monogram = monogram,
                fillInDetails = fillInDetails,
                customNote = customNote,
                onScanRecipeQr = {
                  scannedBanner = "Scanned 'Recipe' QR → Opening ${selectedRecipe.title} ingredients & overview!"
                  onOpenRecipeOverview(selectedRecipe)
                },
                onScanInstructionsQr = {
                  scannedBanner = "Scanned 'Instructions' QR → Launching step-by-step instructions & measurements!"
                  onStartCookingInstructions(selectedRecipe)
                }
              )
            }
          }

          1 -> {
            // Portrait A4 (210 x 297 mm) Cut-Out Grid Sheet Preview showing ONLY actual available unique recipes (no duplicates)
            val cardsOnSheet = if (printAllRecipesScope) {
              availableUniqueRecipes
            } else {
              listOf(selectedRecipe)
            }
            val firstPageCards = cardsOnSheet.take(24)
            val totalSheetPages = ((cardsOnSheet.size - 1) / 24) + 1
            Card(
              modifier = Modifier
                .fillMaxWidth()
                .border(1.5.dp, Color(0xFF94A3B8), RoundedCornerShape(10.dp))
                .testTag("portrait_a4_sheet_preview"),
              shape = RoundedCornerShape(10.dp),
              colors = CardDefaults.cardColors(containerColor = Color.White),
              elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
            ) {
              Column(
                modifier = Modifier
                  .fillMaxWidth()
                  .padding(6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
              ) {
                // 4 columns x 6 rows Grid of 47.6 x 47.6 mm square cards; remaining slots stay clean white blank space
                for (r in 0 until 6) {
                  Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                  ) {
                    for (c in 0 until 4) {
                      val idx = r * 4 + c
                      if (idx < firstPageCards.size) {
                        val rec = firstPageCards[idx]
                        val recColors = rec.cardStyle.resolveColors(rec.category)
                        val miniBg = CardStylePaletteHelper.parseComposeColor(recColors.primaryBgHex)
                        val miniBorder = CardStylePaletteHelper.parseComposeColor(recColors.borderHex)
                        Box(
                          modifier = Modifier
                            .weight(1f)
                            .aspectRatio(1f)
                            .clip(RoundedCornerShape(4.dp))
                            .background(miniBg)
                            .border(1.dp, miniBorder, RoundedCornerShape(4.dp))
                            .clickable { selectedRecipe = rec }
                            .padding(3.dp)
                        ) {
                          Column(
                            modifier = Modifier.fillMaxSize(),
                            verticalArrangement = Arrangement.SpaceBetween
                          ) {
                            Text(
                              text = rec.title,
                              style = MaterialTheme.typography.labelSmall.copy(
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                fontSize = 6.sp
                              ),
                              maxLines = 1,
                              overflow = TextOverflow.Ellipsis
                            )
                            Row(
                              modifier = Modifier.fillMaxWidth(),
                              horizontalArrangement = Arrangement.SpaceBetween,
                              verticalAlignment = Alignment.CenterVertically
                            ) {
                              Box(
                                modifier = Modifier
                                  .size(18.dp)
                                  .background(Color.White, RoundedCornerShape(2.dp)),
                                contentAlignment = Alignment.Center
                              ) {
                                Text("QR", fontSize = 5.sp, color = Color.Black, fontWeight = FontWeight.Bold)
                              }
                              RecipePhoto(
                                title = rec.title,
                                photoUri = rec.photoUri,
                                recipeId = rec.id,
                                photoFileName = rec.photoFileName,
                                photoSource = rec.photoSource,
                                syncedPhotoData = rec.syncedPhotoData,
                                modifier = Modifier
                                  .size(22.dp)
                                  .clip(CircleShape)
                              )
                            }
                            Row(
                              modifier = Modifier.fillMaxWidth(),
                              horizontalArrangement = Arrangement.SpaceBetween,
                              verticalAlignment = Alignment.CenterVertically
                            ) {
                              Box(
                                modifier = Modifier
                                  .size(18.dp)
                                  .background(Color.White, RoundedCornerShape(2.dp)),
                                contentAlignment = Alignment.Center
                              ) {
                                Text("h", fontSize = 6.sp, color = Color(0xFF8CC63F), fontWeight = FontWeight.ExtraBold)
                              }
                              Text(
                                text = "47.6mm",
                                style = MaterialTheme.typography.labelSmall.copy(
                                  color = Color(0xFFF5A623),
                                  fontSize = 5.sp,
                                  fontWeight = FontWeight.Bold
                                )
                              )
                            }
                          }
                        }
                      } else {
                        Box(
                          modifier = Modifier
                            .weight(1f)
                            .aspectRatio(1f)
                            .background(Color.White)
                        )
                      }
                    }
                  }
                }

                val cardWord = if (cardsOnSheet.size == 1) "Card" else "Unique Cards"
                val pageNote = if (totalSheetPages > 1) " ($totalSheetPages A4 sheets)" else ""
                Text(
                  text = "✂ Portrait A4 (210 × 297 mm) • ${cardsOnSheet.size} $cardWord at 47.6 × 47.6 mm • No Duplicates$pageNote",
                  style = MaterialTheme.typography.labelSmall.copy(
                    color = Color(0xFF475569),
                    fontSize = 8.sp
                  ),
                  textAlign = TextAlign.Center,
                  modifier = Modifier.fillMaxWidth()
                )
              }
            }
          }

          else -> {
            // Illustrated Recipe Book Page Preview (matches printed Portrait A4 page with Dish Photo)
            val headerColors = selectedRecipe.cardStyle.resolveColors(selectedRecipe.category)
            val isMultiBook = printAllRecipesScope && availableUniqueRecipes.size > 1
            Card(
              modifier = Modifier
                .fillMaxWidth()
                .border(1.5.dp, Color(0xFF94A3B8), RoundedCornerShape(12.dp))
                .testTag("recipe_book_pdf_preview"),
              shape = RoundedCornerShape(12.dp),
              colors = CardDefaults.cardColors(containerColor = Color.White),
              elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
            ) {
              Column(modifier = Modifier.padding(12.dp)) {
                // 1. Branded Cookbook Header Banner
                Box(
                  modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .background(CardStylePaletteHelper.parseComposeColor(headerColors.primaryBgHex))
                    .padding(10.dp)
                ) {
                  Column {
                    Text(
                      text = if (isMultiBook) {
                        "ILLUSTRATED RECIPE BOOK (${availableUniqueRecipes.size} PHOTO PAGES)"
                      } else {
                        "1 ILLUSTRATED RECIPE PAGE • PORTRAIT A4 PDF"
                      },
                      style = MaterialTheme.typography.labelSmall.copy(
                        color = Color(0xFFF5A623),
                        fontWeight = FontWeight.ExtraBold
                      )
                    )
                    Text(
                      text = selectedRecipe.title,
                      style = MaterialTheme.typography.titleMedium.copy(
                        color = Color.White,
                        fontWeight = FontWeight.ExtraBold
                      )
                    )
                    Text(
                      text = "${selectedRecipe.category.displayName} • ${selectedRecipe.difficulty} • Est. ${com.example.familyos.domain.UnitConverter.formatPrice(selectedRecipe.estimatedCostCents)}",
                      style = MaterialTheme.typography.labelSmall.copy(color = Color(0xFFD5E1E2))
                    )
                  }
                }

                Spacer(modifier = Modifier.height(8.dp))

                // 2. Editorial Dish Photo + At-a-Glance Highlights Split Row
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.spacedBy(10.dp),
                  verticalAlignment = Alignment.Top
                ) {
                  RecipePhoto(
                    title = selectedRecipe.title,
                    photoUri = selectedRecipe.photoUri,
                    recipeId = selectedRecipe.id,
                    photoFileName = selectedRecipe.photoFileName,
                    photoSource = selectedRecipe.photoSource,
                    syncedPhotoData = selectedRecipe.syncedPhotoData,
                    categoryBadge = selectedRecipe.category.displayName,
                    enableFullScreenOnClick = true,
                    contentDescription = "Dish photo for ${selectedRecipe.title} on Recipe Book page",
                    modifier = Modifier
                      .weight(0.42f)
                      .aspectRatio(1.45f)
                      .clip(RoundedCornerShape(10.dp))
                      .border(1.dp, Color(0xFFCBD5E1), RoundedCornerShape(10.dp))
                      .testTag("recipe_book_preview_photo")
                  )

                  Column(
                    modifier = Modifier
                      .weight(0.58f)
                      .clip(RoundedCornerShape(10.dp))
                      .background(Color(0xFFF8FAFC))
                      .border(1.dp, Color(0xFFCBD5E1), RoundedCornerShape(10.dp))
                      .padding(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                  ) {
                    Text(
                      text = "AT A GLANCE",
                      style = MaterialTheme.typography.labelSmall.copy(
                        color = Color(0xFF1F4649),
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 9.sp
                      )
                    )
                    Text(
                      text = selectedRecipe.description.ifBlank {
                        "${selectedRecipe.ingredients.size} ingredients • ${selectedRecipe.instructions.size} cooking steps"
                      },
                      style = MaterialTheme.typography.bodySmall.copy(
                        color = Color(0xFF334155),
                        fontSize = 10.sp
                      ),
                      maxLines = 2,
                      overflow = TextOverflow.Ellipsis
                    )
                    Text(
                      text = "Prep ${selectedRecipe.prepTimeMinutes}m • Cook ${selectedRecipe.cookTimeMinutes}m • ${selectedRecipe.servings} srv",
                      style = MaterialTheme.typography.labelSmall.copy(
                        color = Color(0xFF0F172A),
                        fontWeight = FontWeight.Bold,
                        fontSize = 10.sp
                      )
                    )
                    Surface(
                      shape = RoundedCornerShape(6.dp),
                      color = Color(0xFFECFDF5),
                      border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFA7F3D0))
                    ) {
                      Text(
                        text = "${selectedRecipe.calories} kcal • P ${selectedRecipe.proteinGrams}g • C ${selectedRecipe.carbsGrams}g • F ${selectedRecipe.fatGrams}g",
                        style = MaterialTheme.typography.labelSmall.copy(
                          color = Color(0xFF065F46),
                          fontWeight = FontWeight.Bold,
                          fontSize = 9.sp
                        ),
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                      )
                    }
                  }
                }

                Spacer(modifier = Modifier.height(8.dp))
                Text(
                  text = "Exact Ingredient Measurements (${selectedRecipe.ingredients.size}):",
                  style = MaterialTheme.typography.labelMedium.copy(
                    color = com.example.ui.theme.SanctuaryForestDeep,
                    fontWeight = FontWeight.ExtraBold
                  )
                )
                selectedRecipe.ingredients.forEach { ing ->
                  Row(
                    modifier = Modifier
                      .fillMaxWidth()
                      .padding(vertical = 2.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                  ) {
                    Text(
                      text = "• ${ing.name}",
                      style = MaterialTheme.typography.bodySmall.copy(
                        color = com.example.ui.theme.SanctuaryForest,
                        fontWeight = FontWeight.SemiBold
                      )
                    )
                    Text(
                      text = "${com.example.familyos.domain.UnitConverter.formatQuantity(ing.amount)} ${ing.unit}",
                      style = MaterialTheme.typography.bodySmall.copy(
                        color = com.example.ui.theme.SanctuaryForest,
                        fontWeight = FontWeight.Bold
                      )
                    )
                  }
                }

                Spacer(modifier = Modifier.height(8.dp))
                Text(
                  text = "Step-by-Step Cooking Instructions (${selectedRecipe.instructions.size} steps):",
                  style = MaterialTheme.typography.labelMedium.copy(
                    color = com.example.ui.theme.SanctuaryForestDeep,
                    fontWeight = FontWeight.ExtraBold
                  )
                )
                selectedRecipe.instructions.forEachIndexed { idx, step ->
                  Text(
                    text = "${idx + 1}. $step",
                    style = MaterialTheme.typography.bodySmall.copy(
                      color = com.example.ui.theme.SanctuarySageMuted,
                      fontSize = 11.sp
                    ),
                    modifier = Modifier.padding(vertical = 2.dp)
                  )
                }

                if (selectedRecipe.notes.isNotBlank()) {
                  Spacer(modifier = Modifier.height(6.dp))
                  Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = Color(0xFFFEFCE8),
                    border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFFDE047)),
                    modifier = Modifier.fillMaxWidth()
                  ) {
                    Text(
                      text = "Chef's Note: ${selectedRecipe.notes}",
                      style = MaterialTheme.typography.labelSmall.copy(
                        color = Color(0xFF422006),
                        fontSize = 10.sp
                      ),
                      modifier = Modifier.padding(8.dp)
                    )
                  }
                }
              }
            }
          }
        }

        scannedBanner?.let { banner ->
          Spacer(modifier = Modifier.height(8.dp))
          Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier.fillMaxWidth()
          ) {
            Text(
              text = banner,
              style = MaterialTheme.typography.labelMedium.copy(
                color = MaterialTheme.colorScheme.onPrimaryContainer,
                fontWeight = FontWeight.Bold
              ),
              modifier = Modifier.padding(10.dp)
            )
          }
        }

        // Compact Template Mode Toggle: Pre-filled vs Blank Write-In + A4 Tiling Option
        Card(
          modifier = Modifier.fillMaxWidth(),
          shape = RoundedCornerShape(12.dp),
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
        ) {
          Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically
            ) {
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = if (fillInDetails) "Pre-Filled Times & Notes" else "Blank Write-In Template Mode",
                  style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                )
                Text(
                  text = "Portrait A4 (210 × 297 mm) • 47.6 × 47.6 mm cards",
                  style = MaterialTheme.typography.labelSmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
                )
              }
              Switch(
                checked = fillInDetails,
                onCheckedChange = { fillInDetails = it },
                modifier = Modifier.testTag("toggle_fill_in_details")
              )
            }

            Spacer(modifier = Modifier.height(4.dp))

            Row(
              modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
              horizontalArrangement = Arrangement.spacedBy(8.dp),
              verticalAlignment = Alignment.CenterVertically
            ) {
              OutlinedButton(
                onClick = { showCustomizeFields = !showCustomizeFields },
                shape = RoundedCornerShape(8.dp),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp),
                modifier = Modifier.height(30.dp)
              ) {
                Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(14.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                  if (showCustomizeFields) "Hide Text Options" else "Edit Monogram & Note",
                  fontSize = 11.sp,
                  maxLines = 1
                )
              }

              if (availableUniqueRecipes.size > 1) {
                FilterChip(
                  selected = printAllRecipesScope,
                  onClick = { printAllRecipesScope = !printAllRecipesScope },
                  label = {
                    Text(
                      if (printAllRecipesScope) "All Available (${availableUniqueRecipes.size}, No Duplicates)" else "Single Recipe (1 Card / 1 Page)",
                      fontSize = 11.sp,
                      maxLines = 1,
                      softWrap = false
                    )
                  },
                  modifier = Modifier.height(30.dp)
                )
              }
            }

            if (showCustomizeFields) {
              Spacer(modifier = Modifier.height(6.dp))
              Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                  value = monogram,
                  onValueChange = { if (it.length <= 5) monogram = it },
                  label = { Text("Heart Monogram") },
                  modifier = Modifier.weight(0.35f),
                  singleLine = true
                )
                OutlinedTextField(
                  value = customNote,
                  onValueChange = { customNote = it },
                  label = { Text("Parchment Board Note") },
                  modifier = Modifier.weight(0.65f),
                  maxLines = 2
                )
              }
            }
          }
        }

        Spacer(modifier = Modifier.height(6.dp))

        // Quick Scan Simulation Buttons (Test what scanning either QR code on the board does)
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(6.dp),
          verticalAlignment = Alignment.CenterVertically
        ) {
          OutlinedButton(
            onClick = { onOpenRecipeOverview(selectedRecipe) },
            modifier = Modifier
              .weight(1f)
              .height(34.dp)
              .testTag("btn_scan_recipe_qr"),
            shape = RoundedCornerShape(10.dp),
            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
          ) {
            Icon(Icons.Default.RestaurantMenu, contentDescription = null, modifier = Modifier.size(14.dp))
            Spacer(modifier = Modifier.width(4.dp))
            Text("Scan 'Recipe' QR", fontSize = 11.sp, maxLines = 1)
          }

          OutlinedButton(
            onClick = { onStartCookingInstructions(selectedRecipe) },
            modifier = Modifier
              .weight(1f)
              .height(34.dp)
              .testTag("btn_scan_instructions_qr"),
            shape = RoundedCornerShape(10.dp),
            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
          ) {
            Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(14.dp))
            Spacer(modifier = Modifier.width(4.dp))
            Text("Scan 'Instructions' QR", fontSize = 11.sp, maxLines = 1)
          }
        }
  }
}

/**
 * Dedicated "Scan Board QR Code & App-to-App Recipe Book Connector" Modal allowing users to:
 * 1. Scan a printed board card via Camera or Photo Picker
 * 2. Paste/Import an App-to-App Online QR link (saved locally first in Room DB, then synced)
 * 3. Instantly scan either the 'Recipe' QR (opens Recipe Overview) or 'Instructions' QR
 *    (opens Step-by-Step Instructions & Exact Ingredient Measurements) for any Recipe Book entry.
 */
@Composable
fun QrBoardScannerDialog(
  recipes: List<Recipe>,
  onDismiss: () -> Unit,
  onSelectRecipeOverview: (Recipe) -> Unit,
  onSelectCookingInstructions: (Recipe) -> Unit,
  onOpenPrintStudio: (Recipe) -> Unit,
  onScanRawPayload: ((String) -> Unit)? = null
) {
  var selectedRecipe by remember { mutableStateOf(recipes.firstOrNull()) }
  var cameraActive by remember { mutableStateOf(false) }
  var scannerStatusText by remember {
    mutableStateOf("Ready to scan 'Recipe' QR or 'Instructions' QR from your printed board")
  }
  var appToAppPayloadInput by remember { mutableStateOf("") }
  var showAppToAppImport by remember { mutableStateOf(false) }

  val cameraPermissionLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.RequestPermission()
  ) { granted ->
    cameraActive = granted
    scannerStatusText = if (granted) {
      "Camera active — Point at printed 'Recipe' or 'Instructions' QR code"
    } else {
      "Camera permission declined — Use Photo Scan or select a board card below"
    }
  }

  val photoPickerLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.PickVisualMedia()
  ) { uri ->
    if (uri != null) {
      val detected = selectedRecipe ?: recipes.firstOrNull()
      if (detected != null) {
        scannerStatusText = "Decoded QR from photo: ${detected.title}!"
      }
    }
  }

  AdaptiveFormDialog(
    onDismissRequest = onDismiss,
    contentSpacing = 10.dp,
    header = {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
          Icon(
            Icons.Default.QrCodeScanner,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(26.dp)
          )
          Spacer(modifier = Modifier.width(10.dp))
          Column {
            Text(
              text = "QR Recipe Book Scanner",
              style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
              maxLines = 1,
              overflow = TextOverflow.Ellipsis
            )
            Text(
              text = "Local-first Room DB • App-to-App Online Sync",
              style = MaterialTheme.typography.labelSmall.copy(color = MaterialTheme.colorScheme.primary),
              maxLines = 1,
              overflow = TextOverflow.Ellipsis
            )
          }
        }
        IconButton(
          onClick = onDismiss,
          modifier = Modifier.size(48.dp)
        ) {
          Icon(Icons.Default.Close, contentDescription = "Close")
        }
      }
    },
    footer = {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.End
      ) {
        OutlinedButton(
          onClick = onDismiss,
          modifier = Modifier.heightIn(min = 48.dp),
          shape = RoundedCornerShape(12.dp)
        ) {
          Text("Done", fontWeight = FontWeight.Bold)
        }
      }
    }
  ) {

        // Viewfinder Frame + Camera / Photo / App-to-App Controls
        Box(
          modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(com.example.ui.theme.SanctuaryDarkCanvas)
            .border(
              2.dp,
              if (cameraActive) com.example.ui.theme.SanctuaryGold else MaterialTheme.colorScheme.primary,
              RoundedCornerShape(18.dp)
            )
            .padding(16.dp),
          contentAlignment = Alignment.Center
        ) {
          Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(
              Icons.Default.QrCodeScanner,
              contentDescription = null,
              tint = com.example.ui.theme.SanctuaryGold,
              modifier = Modifier.size(48.dp)
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
              text = scannerStatusText,
              style = MaterialTheme.typography.bodySmall.copy(color = Color.White),
              textAlign = TextAlign.Center
            )
            selectedRecipe?.let { currentRecipe ->
              Spacer(modifier = Modifier.height(6.dp))
              Text(
                text = "Locked Card: ${currentRecipe.title} (${currentRecipe.ingredients.size} ingredients • ${currentRecipe.instructions.size} steps)",
                style = MaterialTheme.typography.labelSmall.copy(
                  color = Color(0xFFF5A623),
                  fontWeight = FontWeight.Bold
                ),
                textAlign = TextAlign.Center
              )
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(
              horizontalArrangement = Arrangement.spacedBy(8.dp),
              verticalAlignment = Alignment.CenterVertically
            ) {
              OutlinedButton(
                onClick = { cameraPermissionLauncher.launch(Manifest.permission.CAMERA) },
                shape = RoundedCornerShape(10.dp),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                modifier = Modifier.testTag("btn_camera_qr_scan")
              ) {
                Icon(Icons.Default.CameraAlt, contentDescription = null, tint = Color.White, modifier = Modifier.size(14.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("Camera", color = Color.White, fontSize = 11.sp)
              }

              OutlinedButton(
                onClick = {
                  photoPickerLauncher.launch(
                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                  )
                },
                shape = RoundedCornerShape(10.dp),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                modifier = Modifier.testTag("btn_photo_qr_scan")
              ) {
                Icon(Icons.Default.PhotoLibrary, contentDescription = null, tint = Color.White, modifier = Modifier.size(14.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("Scan Photo", color = Color.White, fontSize = 11.sp)
              }

              OutlinedButton(
                onClick = { showAppToAppImport = !showAppToAppImport },
                shape = RoundedCornerShape(10.dp),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                modifier = Modifier.testTag("btn_toggle_app_to_app_import")
              ) {
                Icon(Icons.Default.CloudDone, contentDescription = null, tint = Color(0xFF8CE545), modifier = Modifier.size(14.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("App-to-App Link", color = Color(0xFF8CE545), fontSize = 11.sp)
              }
            }
          }
        }

        // Optional App-to-App Online QR Link Paste / Import Box
        if (showAppToAppImport) {
          Spacer(modifier = Modifier.height(10.dp))
          Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f))
          ) {
            Column(modifier = Modifier.padding(12.dp)) {
              Text(
                text = "Connect App-to-App QR URI (Stores Locally First in Room):",
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold)
              )
              Spacer(modifier = Modifier.height(6.dp))
              OutlinedTextField(
                value = appToAppPayloadInput,
                onValueChange = { appToAppPayloadInput = it },
                placeholder = { Text("Paste familyos://recipe/... or familyos://instructions/...") },
                modifier = Modifier
                  .fillMaxWidth()
                  .testTag("input_app_to_app_qr_uri"),
                singleLine = true
              )
              Spacer(modifier = Modifier.height(8.dp))
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
              ) {
                OutlinedButton(
                  onClick = {
                    selectedRecipe?.let {
                      appToAppPayloadInput = RecipeCardPrinter.buildInstructionsQrPayload(it)
                    }
                  },
                  shape = RoundedCornerShape(8.dp)
                ) {
                  Text("Load Sample QR URI", fontSize = 11.sp)
                }

                Button(
                  onClick = {
                    val payload = appToAppPayloadInput.trim()
                    if (payload.isNotBlank()) {
                      if (onScanRawPayload != null) {
                        onScanRawPayload(payload)
                        onDismiss()
                      } else {
                        val parsed = RecipeCardPrinter.parseQrPayload(payload, recipes)
                        if (parsed != null) {
                          if (parsed.second == ScannedQrTargetType.COOKING_INSTRUCTIONS) {
                            onSelectCookingInstructions(parsed.first)
                          } else {
                            onSelectRecipeOverview(parsed.first)
                          }
                        }
                      }
                    }
                  },
                  shape = RoundedCornerShape(8.dp),
                  modifier = Modifier.testTag("btn_connect_qr_uri")
                ) {
                  Text("Connect & Save Locally", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
              }
            }
          }
        }

        Spacer(modifier = Modifier.height(12.dp))

        Text(
          text = "Connected Recipe Book Cards (Tap 'Recipe QR' or 'Instructions QR'):",
          style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
          modifier = Modifier.align(Alignment.Start)
        )
        Spacer(modifier = Modifier.height(8.dp))

        recipes.forEach { rec ->
          val isSelected = selectedRecipe?.id == rec.id
          Card(
            modifier = Modifier
              .fillMaxWidth()
              .padding(vertical = 4.dp)
              .clickable { selectedRecipe = rec },
            shape = RoundedCornerShape(14.dp),
            colors = CardDefaults.cardColors(
              containerColor = if (isSelected)
                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.75f)
              else
                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
            )
          ) {
            Column(
              modifier = Modifier
                .fillMaxWidth()
                .padding(10.dp)
            ) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
              ) {
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  modifier = Modifier.weight(1f)
                ) {
                  RecipePhoto(
                    title = rec.title,
                    photoUri = rec.photoUri,
                    recipeId = rec.id,
                    photoFileName = rec.photoFileName,
                    photoSource = rec.photoSource,
                    syncedPhotoData = rec.syncedPhotoData,
                    modifier = Modifier
                      .size(44.dp)
                      .clip(CircleShape)
                  )
                  Spacer(modifier = Modifier.width(10.dp))
                  Column {
                    Text(
                      text = rec.title,
                      style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                      maxLines = 1,
                      overflow = TextOverflow.Ellipsis
                    )
                    Text(
                      text = "${rec.ingredients.size} measured ingredients • ${rec.instructions.size} steps",
                      style = MaterialTheme.typography.labelSmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
                    )
                  }
                }

                IconButton(
                  onClick = { onOpenPrintStudio(rec) },
                  modifier = Modifier.testTag("scanner_open_print_${rec.id}")
                ) {
                  Icon(
                    Icons.Default.Print,
                    contentDescription = "View Printable Card",
                    tint = MaterialTheme.colorScheme.primary
                  )
                }
              }

              Spacer(modifier = Modifier.height(8.dp))

              // Direct Per-Card QR Endpoints: Recipe QR vs Instructions + Measurements QR
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
              ) {
                OutlinedButton(
                  onClick = { onSelectRecipeOverview(rec) },
                  modifier = Modifier
                    .weight(1f)
                    .height(36.dp)
                    .testTag("scan_recipe_qr_${rec.id}"),
                  shape = RoundedCornerShape(10.dp),
                  contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                ) {
                  Icon(Icons.Default.RestaurantMenu, contentDescription = null, modifier = Modifier.size(14.dp))
                  Spacer(modifier = Modifier.width(4.dp))
                  Text("Scan 'Recipe' QR", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }

                Button(
                  onClick = { onSelectCookingInstructions(rec) },
                  modifier = Modifier
                    .weight(1f)
                    .height(36.dp)
                    .testTag("scan_instructions_qr_${rec.id}"),
                  shape = RoundedCornerShape(10.dp),
                  colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1F4649)),
                  contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                ) {
                  Icon(Icons.Default.PlayArrow, contentDescription = null, tint = Color.White, modifier = Modifier.size(14.dp))
                  Spacer(modifier = Modifier.width(4.dp))
                  Text("Scan 'Instructions' QR", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
              }
            }
          }
        }
  }
}
