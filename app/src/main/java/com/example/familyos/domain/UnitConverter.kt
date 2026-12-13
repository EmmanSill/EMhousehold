package com.example.familyos.domain

import com.example.familyos.model.MeasurementSystemPreference
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone
import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.roundToInt
import kotlin.math.roundToLong

data class ConvertedMeasurement(
  val amount: Double,
  val unit: String,
  val formatted: String,
  val isConverted: Boolean = false,
  val isEstimatedDensityConversion: Boolean = false
)

data class MeasurementSystemEquivalent(
  val system: MeasurementSystemPreference,
  val result: ConvertedMeasurement
)

/**
 * Deterministic unit conversion, multi-system culinary measurement formatting,
 * date horizon calculation, quantity formatting, and currency formatting utility
 * for recipe scaling, cooking mode, pantry stock deduction, budget rollups,
 * and grocery consolidation.
 */
object UnitConverter {

  // Exact US customary volume ratios anchored in milliliters (ml):
  // 1 US tsp = 4.92892159375 ml
  // 1 US tbsp = 3 tsp = 14.78676478125 ml
  // 1 US fl oz = 2 tbsp = 6 tsp = 29.5735295625 ml
  // 1 US cup = 16 tbsp = 48 tsp = 236.5882365 ml
  // 1 US pint = 2 cups = 96 tsp = 473.176473 ml
  // 1 US quart = 4 cups = 192 tsp = 946.352946 ml
  // 1 US gallon = 16 cups = 768 tsp = 3785.411784 ml
  private const val ML_PER_PINCH = 0.308057599609375 // 1/16 US tsp
  private const val ML_PER_DASH = 0.61611519921875 // 1/8 US tsp
  private const val ML_PER_TSP = 4.92892159375
  private const val ML_PER_TBSP = 3.0 * ML_PER_TSP
  private const val ML_PER_FL_OZ = 6.0 * ML_PER_TSP
  private const val ML_PER_CUP = 48.0 * ML_PER_TSP
  private const val ML_PER_PINT = 96.0 * ML_PER_TSP
  private const val ML_PER_QUART = 192.0 * ML_PER_TSP
  private const val ML_PER_GALLON = 768.0 * ML_PER_TSP

  // Exact UK Imperial volume ratios anchored in milliliters (ml):
  // 1 UK fl oz = 28.4130625 ml
  // 1 UK pint = 20 UK fl oz = 568.26125 ml
  // 1 UK quart = 2 UK pints = 1136.5225 ml
  // 1 UK gallon = 8 UK pints = 4546.09 ml
  private const val ML_PER_UK_FL_OZ = 28.4130625
  private const val ML_PER_UK_PINT = 568.26125
  private const val ML_PER_UK_QUART = 1136.5225
  private const val ML_PER_UK_GALLON = 4546.09
  private const val ML_PER_METRIC_TSP = 5.0
  private const val ML_PER_METRIC_TBSP = 15.0

  // Exact avoirdupois weight ratios anchored in grams (g):
  // 1 oz = 28.349523125 g
  // 1 lb = 16 oz = 453.59237 g
  private const val GRAMS_PER_OZ = 28.349523125
  private const val GRAMS_PER_LB = 16.0 * GRAMS_PER_OZ

  private val volumeToMlMap = mapOf(
    "ml" to 1.0,
    "milliliter" to 1.0,
    "milliliters" to 1.0,
    "millilitre" to 1.0,
    "millilitres" to 1.0,
    "l" to 1000.0,
    "liter" to 1000.0,
    "liters" to 1000.0,
    "litre" to 1000.0,
    "litres" to 1000.0,
    "pinch" to ML_PER_PINCH,
    "pinches" to ML_PER_PINCH,
    "dash" to ML_PER_DASH,
    "dashes" to ML_PER_DASH,
    "tsp" to ML_PER_TSP,
    "teaspoon" to ML_PER_TSP,
    "teaspoons" to ML_PER_TSP,
    "tbsp" to ML_PER_TBSP,
    "tablespoon" to ML_PER_TBSP,
    "tablespoons" to ML_PER_TBSP,
    "fl oz" to ML_PER_FL_OZ,
    "floz" to ML_PER_FL_OZ,
    "fluid ounce" to ML_PER_FL_OZ,
    "fluid ounces" to ML_PER_FL_OZ,
    "cup" to ML_PER_CUP,
    "cups" to ML_PER_CUP,
    "pt" to ML_PER_PINT,
    "pint" to ML_PER_PINT,
    "pints" to ML_PER_PINT,
    "qt" to ML_PER_QUART,
    "quart" to ML_PER_QUART,
    "quarts" to ML_PER_QUART,
    "gal" to ML_PER_GALLON,
    "gallon" to ML_PER_GALLON,
    "gallons" to ML_PER_GALLON,
    "uk fl oz" to ML_PER_UK_FL_OZ,
    "uk pt" to ML_PER_UK_PINT,
    "uk pint" to ML_PER_UK_PINT,
    "uk pints" to ML_PER_UK_PINT,
    "uk qt" to ML_PER_UK_QUART,
    "uk gal" to ML_PER_UK_GALLON
  )

  private val weightToGramsMap = mapOf(
    "mg" to 0.001,
    "milligram" to 0.001,
    "milligrams" to 0.001,
    "g" to 1.0,
    "gram" to 1.0,
    "grams" to 1.0,
    "kg" to 1000.0,
    "kilogram" to 1000.0,
    "kilograms" to 1000.0,
    "oz" to GRAMS_PER_OZ,
    "ounce" to GRAMS_PER_OZ,
    "ounces" to GRAMS_PER_OZ,
    "lb" to GRAMS_PER_LB,
    "lbs" to GRAMS_PER_LB,
    "pound" to GRAMS_PER_LB,
    "pounds" to GRAMS_PER_LB
  )

  private val countUnitAliases = mapOf(
    "piece" to "piece",
    "pieces" to "piece",
    "pc" to "piece",
    "pcs" to "piece",
    "item" to "piece",
    "items" to "piece",
    "whole" to "piece",
    "clove" to "clove",
    "cloves" to "clove",
    "can" to "can",
    "cans" to "can",
    "bunch" to "bunch",
    "bunches" to "bunch",
    "head" to "head",
    "heads" to "head",
    "stalk" to "stalk",
    "stalks" to "stalk",
    "slice" to "slice",
    "slices" to "slice",
    "pack" to "pack",
    "packs" to "pack",
    "package" to "pack",
    "packages" to "pack",
    "box" to "box",
    "boxes" to "box",
    "bag" to "bag",
    "bags" to "bag",
    "tub" to "tub",
    "tubs" to "tub",
    "loaf" to "loaf",
    "loaves" to "loaf",
    "fillet" to "fillet",
    "fillets" to "fillet",
    "serving" to "serving",
    "servings" to "serving",
    "bottle" to "bottle",
    "bottles" to "bottle",
    "jar" to "jar",
    "jars" to "jar",
    "egg" to "egg",
    "eggs" to "egg",
    "sprig" to "sprig",
    "sprigs" to "sprig"
  )

  private fun normalizeUnitKey(unit: String): String {
    return unit.trim().lowercase(Locale.US).replace(Regex("\\s+"), " ")
  }

  fun isVolume(unit: String): Boolean = volumeToMlMap.containsKey(normalizeUnitKey(unit))

  fun isWeight(unit: String): Boolean = weightToGramsMap.containsKey(normalizeUnitKey(unit))

  fun areCompatible(unitA: String, unitB: String): Boolean {
    val normA = normalizeUnitKey(unitA)
    val normB = normalizeUnitKey(unitB)
    if (normA == normB) return true
    if (isVolume(normA) && isVolume(normB)) return true
    if (isWeight(normA) && isWeight(normB)) return true
    val countA = countUnitAliases[normA]
    val countB = countUnitAliases[normB]
    return countA != null && countA == countB
  }

  /**
   * Converts [amount] from [fromUnit] to [toUnit].
   * Returns null if the units belong to incompatible measurement dimensions.
   */
  fun convert(amount: Double, fromUnit: String, toUnit: String): Double? {
    val normFrom = normalizeUnitKey(fromUnit)
    val normTo = normalizeUnitKey(toUnit)
    if (normFrom == normTo) return amount

    val countFrom = countUnitAliases[normFrom]
    val countTo = countUnitAliases[normTo]
    if (countFrom != null && countFrom == countTo) {
      return amount
    }

    if (isVolume(normFrom) && isVolume(normTo)) {
      val inMl = amount * (volumeToMlMap[normFrom] ?: return null)
      val targetFactor = volumeToMlMap[normTo] ?: return null
      val raw = inMl / targetFactor
      val nearestInt = raw.roundToLong().toDouble()
      return if (abs(raw - nearestInt) < 1e-9) nearestInt else raw
    }

    if (isWeight(normFrom) && isWeight(normTo)) {
      val inGrams = amount * (weightToGramsMap[normFrom] ?: return null)
      val targetFactor = weightToGramsMap[normTo] ?: return null
      val raw = inGrams / targetFactor
      val nearestInt = raw.roundToLong().toDouble()
      return if (abs(raw - nearestInt) < 1e-9) nearestInt else raw
    }

    return null
  }

  /**
   * Culinary density approximation (grams per milliliter) used ONLY when a user switches
   * between volume and weight modes (such as "Cups & Spoons" or "Baker's Grams").
   */
  fun gramsPerMlForIngredient(ingredientName: String): Double {
    val lower = ingredientName.lowercase(Locale.US)
    return when {
      lower.contains("powdered sugar") || lower.contains("icing sugar") || lower.contains("confectioner") -> 0.51
      lower.contains("brown sugar") -> 0.93
      lower.contains("sugar") -> 0.85
      lower.contains("flour") || lower.contains("cornstarch") || lower.contains("starch") -> 0.51
      lower.contains("cocoa") || lower.contains("baking powder") || lower.contains("paprika") ||
        lower.contains("cumin") || lower.contains("cinnamon") || lower.contains("oregano") ||
        lower.contains("spice") || lower.contains("herb") -> 0.50
      lower.contains("oat") || lower.contains("breadcrumb") || lower.contains("panko") -> 0.38
      lower.contains("butter") || lower.contains("margarine") || lower.contains("ghee") -> 0.96
      lower.contains("honey") || lower.contains("maple") || lower.contains("syrup") || lower.contains("molasses") -> 1.42
      lower.contains("peanut butter") || lower.contains("almond butter") || lower.contains("tahini") -> 1.08
      lower.contains("oil") -> 0.92
      lower.contains("rice") || lower.contains("quinoa") || lower.contains("lentil") || lower.contains("couscous") -> 0.82
      lower.contains("salt") -> 1.22
      lower.contains("milk") || lower.contains("cream") || lower.contains("yogurt") || lower.contains("buttermilk") -> 1.03
      lower.contains("cheese") || lower.contains("parmesan") || lower.contains("cheddar") || lower.contains("mozzarella") -> 0.45
      lower.contains("nut") || lower.contains("almond") || lower.contains("walnut") || lower.contains("pecan") || lower.contains("seed") -> 0.60
      lower.contains("pasta") || lower.contains("noodle") || lower.contains("macaroni") -> 0.45
      lower.contains("spinach") || lower.contains("lettuce") || lower.contains("kale") || lower.contains("arugula") -> 0.15
      else -> 1.0 // Water, broth, soy sauce, vinegar, sauces, meats/produce fallback
    }
  }

  /**
   * Formats a positive kitchen amount using readable fractions (⅛, ¼, ⅓, ½, ⅔, ¾)
   * for cups/spoons while keeping clean decimals otherwise.
   */
  fun formatKitchenFraction(amount: Double): String {
    if (amount.isNaN() || amount.isInfinite() || amount <= 0.0) return "0"
    val whole = floor(amount).toInt()
    val frac = amount - whole
    if (frac < 0.06) return if (whole == 0) formatQuantity(amount) else whole.toString()
    if (frac > 0.94) return (whole + 1).toString()

    val fractions = listOf(
      0.125 to "⅛",
      0.25 to "¼",
      1.0 / 3.0 to "⅓",
      0.5 to "½",
      2.0 / 3.0 to "⅔",
      0.75 to "¾",
      0.875 to "⅞"
    )
    val closest = fractions.minByOrNull { abs(it.first - frac) }
    if (closest != null && abs(closest.first - frac) <= 0.045) {
      return if (whole > 0) "$whole ${closest.second}" else closest.second
    }
    return formatQuantity(amount)
  }

  /**
   * Converts any ingredient or pantry quantity/unit into the user's selected
   * [MeasurementSystemPreference], automatically scaling units up/down for easy kitchen reading
   * (e.g., 1500 ml -> 1.5 L, 0.25 lb -> 4 oz, 1 cup flour -> ~120 g in Baker's Grams).
   * Non-convertible count units (cloves, pieces, slices, cans, fillets) stay untouched.
   */
  fun convertForMeasurementSystem(
    amount: Double,
    unit: String,
    targetSystem: MeasurementSystemPreference,
    ingredientName: String = ""
  ): ConvertedMeasurement {
    val cleanUnit = unit.trim()
    val norm = normalizeUnitKey(cleanUnit)
    val origFormatted = "${formatQuantity(amount)} $cleanUnit".trim()

    if (amount <= 0.0 || cleanUnit.isBlank()) {
      return ConvertedMeasurement(amount, cleanUnit, origFormatted, isConverted = false)
    }

    val isVol = isVolume(norm)
    val isWt = isWeight(norm)
    if (!isVol && !isWt) {
      // Count units (cloves, slices, cans, fillets, bunches, pieces, etc.) remain unchanged
      return ConvertedMeasurement(amount, cleanUnit, origFormatted, isConverted = false)
    }

    val ml = if (isVol) amount * (volumeToMlMap[norm] ?: 1.0) else null
    val grams = if (isWt) amount * (weightToGramsMap[norm] ?: 1.0) else null
    val density = gramsPerMlForIngredient(ingredientName)

    return when (targetSystem) {
      MeasurementSystemPreference.METRIC -> {
        if (grams != null) {
          formatMetricWeight(grams, isOriginalMetric = norm in setOf("g", "gram", "grams", "kg", "kilogram", "kilograms", "mg"))
        } else {
          formatMetricVolume(ml ?: 0.0, isOriginalMetric = norm in setOf("ml", "milliliter", "milliliters", "l", "liter", "liters"))
        }
      }

      MeasurementSystemPreference.IMPERIAL -> {
        if (grams != null) {
          formatAvoirdupoisWeight(grams, isOriginalAvoirdupois = norm in setOf("oz", "ounce", "ounces", "lb", "lbs", "pound", "pounds"))
        } else {
          formatUsVolume(ml ?: 0.0, isOriginalUs = norm in setOf("tsp", "teaspoon", "teaspoons", "tbsp", "tablespoon", "tablespoons", "cup", "cups", "fl oz", "floz", "pt", "pint", "pints", "qt", "quart", "quarts", "gal", "gallon", "gallons"))
        }
      }

      MeasurementSystemPreference.UK_IMPERIAL -> {
        if (grams != null) {
          formatAvoirdupoisWeight(grams, isOriginalAvoirdupois = norm in setOf("oz", "ounce", "ounces", "lb", "lbs", "pound", "pounds"))
        } else {
          formatUkVolume(ml ?: 0.0, isOriginalUk = norm in setOf("uk fl oz", "uk pt", "uk pint", "uk pints", "uk qt", "uk gal"))
        }
      }

      MeasurementSystemPreference.KITCHEN_SPOONS -> {
        val effectiveMl = ml ?: ((grams ?: 0.0) / density)
        val estimated = ml == null
        formatKitchenSpoonsVolume(effectiveMl, isEstimatedDensity = estimated)
      }

      MeasurementSystemPreference.BAKERS_GRAMS -> {
        val effectiveGrams = grams ?: ((ml ?: 0.0) * density)
        val estimated = grams == null
        formatBakersGrams(effectiveGrams, isEstimatedDensity = estimated, wasAlreadyGrams = norm in setOf("g", "gram", "grams", "kg", "kilogram", "kilograms"))
      }
    }
  }

  /**
   * Produces a side-by-side breakdown across all 5 measurement systems for quick kitchen lookup.
   */
  fun buildEquivalentBreakdown(
    amount: Double,
    unit: String,
    ingredientName: String = ""
  ): List<MeasurementSystemEquivalent> {
    return MeasurementSystemPreference.entries.map { system ->
      MeasurementSystemEquivalent(
        system = system,
        result = convertForMeasurementSystem(amount, unit, system, ingredientName)
      )
    }
  }

  private fun formatMetricWeight(grams: Double, isOriginalMetric: Boolean): ConvertedMeasurement {
    return when {
      grams >= 1000.0 -> {
        val kg = grams / 1000.0
        ConvertedMeasurement(kg, "kg", "${formatQuantity(kg)} kg", isConverted = !isOriginalMetric)
      }
      grams < 1.0 -> {
        val mg = grams * 1000.0
        ConvertedMeasurement(mg, "mg", "${formatQuantity(mg)} mg", isConverted = !isOriginalMetric)
      }
      else -> {
        val rounded = if (grams >= 10.0) grams.roundToInt().toDouble() else (grams * 10.0).roundToInt() / 10.0
        ConvertedMeasurement(rounded, "g", "${formatQuantity(rounded)} g", isConverted = !isOriginalMetric)
      }
    }
  }

  private fun formatMetricVolume(ml: Double, isOriginalMetric: Boolean): ConvertedMeasurement {
    return when {
      ml >= 1000.0 -> {
        val liters = ml / 1000.0
        ConvertedMeasurement(liters, "L", "${formatQuantity(liters)} L", isConverted = !isOriginalMetric)
      }
      else -> {
        val rounded = if (ml >= 10.0) ml.roundToInt().toDouble() else (ml * 10.0).roundToInt() / 10.0
        ConvertedMeasurement(rounded, "ml", "${formatQuantity(rounded)} ml", isConverted = !isOriginalMetric)
      }
    }
  }

  private fun formatAvoirdupoisWeight(grams: Double, isOriginalAvoirdupois: Boolean): ConvertedMeasurement {
    val oz = grams / GRAMS_PER_OZ
    return if (oz >= 16.0) {
      val lb = grams / GRAMS_PER_LB
      val label = if (abs(lb - 1.0) < 0.01) "lb" else "lbs"
      ConvertedMeasurement(lb, label, "${formatQuantity(lb)} $label", isConverted = !isOriginalAvoirdupois)
    } else {
      ConvertedMeasurement(oz, "oz", "${formatQuantity(oz)} oz", isConverted = !isOriginalAvoirdupois)
    }
  }

  private fun formatUsVolume(ml: Double, isOriginalUs: Boolean): ConvertedMeasurement {
    return when {
      ml >= ML_PER_GALLON * 0.95 -> {
        val gal = ml / ML_PER_GALLON
        val unit = if (abs(gal - 1.0) < 0.05) "gal" else "gal"
        ConvertedMeasurement(gal, unit, "${formatQuantity(gal)} $unit", isConverted = !isOriginalUs)
      }
      ml >= ML_PER_QUART * 0.95 && ml >= ML_PER_CUP * 4.0 -> {
        val qt = ml / ML_PER_QUART
        val unit = if (abs(qt - 1.0) < 0.05) "qt" else "qt"
        ConvertedMeasurement(qt, unit, "${formatQuantity(qt)} $unit", isConverted = !isOriginalUs)
      }
      ml >= ML_PER_CUP * 0.24 -> {
        val cups = ml / ML_PER_CUP
        val unit = if (cups <= 1.05) "cup" else "cups"
        ConvertedMeasurement(cups, unit, "${formatKitchenFraction(cups)} $unit", isConverted = !isOriginalUs)
      }
      ml >= ML_PER_TBSP * 0.9 -> {
        val tbsp = ml / ML_PER_TBSP
        ConvertedMeasurement(tbsp, "tbsp", "${formatKitchenFraction(tbsp)} tbsp", isConverted = !isOriginalUs)
      }
      else -> {
        val tsp = ml / ML_PER_TSP
        ConvertedMeasurement(tsp, "tsp", "${formatKitchenFraction(tsp)} tsp", isConverted = !isOriginalUs)
      }
    }
  }

  private fun formatUkVolume(ml: Double, isOriginalUk: Boolean): ConvertedMeasurement {
    return when {
      ml >= ML_PER_UK_PINT * 0.95 -> {
        val pints = ml / ML_PER_UK_PINT
        val unit = if (pints <= 1.05) "UK pt" else "UK pts"
        ConvertedMeasurement(pints, unit, "${formatQuantity(pints)} $unit", isConverted = !isOriginalUk)
      }
      ml >= ML_PER_UK_FL_OZ * 1.5 -> {
        val flOz = ml / ML_PER_UK_FL_OZ
        ConvertedMeasurement(flOz, "UK fl oz", "${formatQuantity(flOz)} UK fl oz", isConverted = !isOriginalUk)
      }
      ml >= ML_PER_METRIC_TBSP * 0.9 -> {
        val tbsp = ml / ML_PER_METRIC_TBSP
        ConvertedMeasurement(tbsp, "tbsp", "${formatKitchenFraction(tbsp)} tbsp", isConverted = !isOriginalUk)
      }
      else -> {
        val tsp = ml / ML_PER_METRIC_TSP
        ConvertedMeasurement(tsp, "tsp", "${formatKitchenFraction(tsp)} tsp", isConverted = !isOriginalUk)
      }
    }
  }

  private fun formatKitchenSpoonsVolume(ml: Double, isEstimatedDensity: Boolean): ConvertedMeasurement {
    val prefix = if (isEstimatedDensity) "~" else ""
    return when {
      ml >= ML_PER_CUP * 0.24 -> {
        val cups = ml / ML_PER_CUP
        val unit = if (cups <= 1.05) "cup" else "cups"
        ConvertedMeasurement(
          amount = cups,
          unit = unit,
          formatted = "$prefix${formatKitchenFraction(cups)} $unit",
          isConverted = true,
          isEstimatedDensityConversion = isEstimatedDensity
        )
      }
      ml >= ML_PER_TBSP * 0.9 -> {
        val tbsp = ml / ML_PER_TBSP
        ConvertedMeasurement(
          amount = tbsp,
          unit = "tbsp",
          formatted = "$prefix${formatKitchenFraction(tbsp)} tbsp",
          isConverted = true,
          isEstimatedDensityConversion = isEstimatedDensity
        )
      }
      ml >= ML_PER_TSP * 0.22 -> {
        val tsp = ml / ML_PER_TSP
        ConvertedMeasurement(
          amount = tsp,
          unit = "tsp",
          formatted = "$prefix${formatKitchenFraction(tsp)} tsp",
          isConverted = true,
          isEstimatedDensityConversion = isEstimatedDensity
        )
      }
      else -> {
        val pinches = (ml / ML_PER_PINCH).coerceAtLeast(1.0).roundToInt().toDouble()
        val unit = if (pinches <= 1.0) "pinch" else "pinches"
        ConvertedMeasurement(
          amount = pinches,
          unit = unit,
          formatted = "$prefix${formatQuantity(pinches)} $unit",
          isConverted = true,
          isEstimatedDensityConversion = isEstimatedDensity
        )
      }
    }
  }

  private fun formatBakersGrams(
    grams: Double,
    isEstimatedDensity: Boolean,
    wasAlreadyGrams: Boolean
  ): ConvertedMeasurement {
    val prefix = if (isEstimatedDensity) "~" else ""
    return if (grams >= 1000.0) {
      val kg = grams / 1000.0
      ConvertedMeasurement(
        amount = kg,
        unit = "kg",
        formatted = "$prefix${formatQuantity(kg)} kg",
        isConverted = !wasAlreadyGrams || isEstimatedDensity,
        isEstimatedDensityConversion = isEstimatedDensity
      )
    } else {
      val rounded = if (grams >= 10.0) grams.roundToInt().toDouble() else (grams * 10.0).roundToInt() / 10.0
      ConvertedMeasurement(
        amount = rounded,
        unit = "g",
        formatted = "$prefix${formatQuantity(rounded)} g",
        isConverted = !wasAlreadyGrams || isEstimatedDensity,
        isEstimatedDensityConversion = isEstimatedDensity
      )
    }
  }

  /**
   * Formats quantities cleanly:
   * - Exact integers display without decimals (e.g., 2.0 -> "2")
   * - Clean tenths display 1 decimal place (e.g., 1.5 -> "1.5")
   * - Quarter/hundredth fractions display up to 2 decimal places (e.g., 1.25 -> "1.25", 0.75 -> "0.75")
   */
  fun formatQuantity(amount: Double): String {
    if (amount.isNaN() || amount.isInfinite()) return "0"
    val roundedHundredths = (amount * 100.0).roundToLong() / 100.0
    val nearestInt = roundedHundredths.roundToInt()
    if (abs(roundedHundredths - nearestInt) < 0.005) {
      return nearestInt.toString()
    }
    val roundedTenths = (amount * 10.0).roundToLong() / 10.0
    if (abs(roundedHundredths - roundedTenths) < 0.005) {
      return String.format(Locale.US, "%.1f", roundedTenths)
    }
    return String.format(Locale.US, "%.2f", roundedHundredths).trimEnd('0').trimEnd('.')
  }

  /**
   * Formats integer cents into currency string (e.g., 1350 -> "$13.50", -450 -> "-$4.50").
   */
  fun formatPrice(cents: Int, currencySymbol: String = "$"): String {
    val sign = if (cents < 0) "-" else ""
    val absDollars = abs(cents.toLong()) / 100.0
    return String.format(Locale.US, "%s%s%.2f", sign, currencySymbol, absDollars)
  }

  /**
   * Computes the exact calendar day difference (toDate - fromDate) for ISO "yyyy-MM-dd" strings.
   * Uses UTC midnight parsing to prevent Daylight Saving Time 23h/25h off-by-one errors.
   * Returns null if either string is blank or malformed.
   */
  fun daysBetweenDates(fromDateStr: String, toDateStr: String): Int? {
    if (fromDateStr.isBlank() || toDateStr.isBlank()) return null
    return try {
      val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
        timeZone = TimeZone.getTimeZone("UTC")
        isLenient = false
      }
      val fromTime = sdf.parse(fromDateStr.trim())?.time ?: return null
      val toTime = sdf.parse(toDateStr.trim())?.time ?: return null
      val diffMillis = toTime - fromTime
      (diffMillis / 86_400_000L).toInt()
    } catch (_: Exception) {
      null
    }
  }

  /**
   * Returns a human-friendly callout badge for an item's expiration date relative to [todayDateStr].
   */
  fun formatExpiryCallout(todayDateStr: String, expirationDateStr: String): String {
    val days = daysBetweenDates(todayDateStr, expirationDateStr) ?: return expirationDateStr
    return when {
      days < -1 -> "Expired ${abs(days)}d ago"
      days == -1 -> "Expired yesterday"
      days == 0 -> "Expires today"
      days == 1 -> "Expires tomorrow (1d)"
      days in 2..7 -> "Expires in ${days}d"
      else -> "Exp $expirationDateStr (${days}d)"
    }
  }
}
