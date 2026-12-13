package com.example.familyos.domain

import com.example.familyos.model.FamilyMember
import com.example.familyos.model.Recipe
import java.util.Locale

data class AllergyConflict(
  val hasConflict: Boolean,
  val conflictingMemberNames: List<String> = emptyList(),
  val allergensFound: List<String> = emptyList(),
  val details: String = ""
)

object AllergySentinel {
  private val allergenSynonyms = mapOf(
    "peanut" to listOf("peanut", "peanut butter", "peanuts", "groundnut", "arachis"),
    "tree nut" to listOf("almond", "walnut", "cashew", "pecan", "pistachio", "hazelnut", "macadamia", "nut"),
    "dairy" to listOf("milk", "cheese", "butter", "cream", "yogurt", "whey", "parmesan", "mozzarella", "cheddar", "ghee"),
    "gluten" to listOf("wheat", "flour", "bread", "pasta", "barley", "rye", "couscous", "soy sauce", "seitan"),
    "egg" to listOf("egg", "eggs", "mayonnaise", "albumen"),
    "shellfish" to listOf("shrimp", "prawn", "crab", "lobster", "mussel", "oyster", "clam", "scallop"),
    "soy" to listOf("soy", "soya", "tofu", "edamame", "soy sauce", "tempeh", "miso"),
    "fish" to listOf("salmon", "tuna", "cod", "anchovy", "halibut", "tilapia", "fish sauce")
  )

  fun checkRecipe(recipe: Recipe, members: List<FamilyMember>): AllergyConflict {
    val conflicts = mutableListOf<String>()
    val membersAffected = mutableSetOf<String>()
    val allergens = mutableSetOf<String>()

    for (member in members) {
      for (allergy in member.allergies) {
        val cleanAllergy = allergy.lowercase(Locale.ROOT).trim()
        val singular = cleanAllergy.removeSuffix("s")
        val synonyms = allergenSynonyms[cleanAllergy]
          ?: allergenSynonyms[singular]
          ?: listOf(cleanAllergy, singular)

        // Check ingredients
        for (ing in recipe.ingredients) {
          val ingName = ing.name.lowercase(Locale.ROOT)
          val matches = synonyms.any { keyword -> ingName.contains(keyword) || keyword.contains(ingName) }
          if (matches) {
            conflicts.add("${member.name} is allergic to $allergy (found in '${ing.name}')")
            membersAffected.add(member.name)
            allergens.add(allergy)
          }
        }

        // Check recipe tags
        for (tag in recipe.tags) {
          val cleanTag = tag.lowercase(Locale.ROOT)
          if (synonyms.any { cleanTag.contains(it) }) {
            conflicts.add("${member.name} allergy alert: $allergy matches tag '$tag'")
            membersAffected.add(member.name)
            allergens.add(allergy)
          }
        }
      }
    }

    return if (conflicts.isEmpty()) {
      AllergyConflict(hasConflict = false)
    } else {
      AllergyConflict(
        hasConflict = true,
        conflictingMemberNames = membersAffected.toList(),
        allergensFound = allergens.toList(),
        details = conflicts.distinct().joinToString(" • ")
      )
    }
  }
}
