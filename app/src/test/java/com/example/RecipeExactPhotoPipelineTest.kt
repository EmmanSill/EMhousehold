package com.example

import com.example.familyos.domain.PdfPhotoRegion
import com.example.familyos.domain.RecipeImportEngine
import com.example.familyos.domain.RecipeMediaPipeline
import com.example.familyos.model.RecipeImportSource
import com.example.familyos.model.RecipePhotoSource
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class RecipeExactPhotoPipelineTest {

  @Test
  fun testRecipePhotoFileName_derivedCleanlyFromExactRecipeName() {
    assertEquals(
      "creamy_tuscan_salmon.jpg",
      RecipeMediaPipeline.buildRecipePhotoFileName("Creamy Tuscan Salmon")
    )
    assertEquals(
      "grandmas_spicy_garlic_ramen.jpg",
      RecipeMediaPipeline.buildRecipePhotoFileName("Grandma's Spicy Garlic Ramen!")
    )
    assertEquals(
      "creme_brulee_tart.jpg",
      RecipeMediaPipeline.buildRecipePhotoFileName("Crème Brûlée Tart")
    )
    assertEquals(
      "recipe_rec_42.jpg",
      RecipeMediaPipeline.buildRecipePhotoFileName("   ", fallbackId = "rec_42")
    )
  }

  @Test
  fun testPdfExtractionJson_parsesPhotoPageAndBoundingBox() {
    val json = """
      {
        "documentSummary": "Two-recipe weeknight dinner PDF",
        "recipes": [
          {
            "title": "Honey Garlic Glazed Salmon",
            "description": "Pan-seared salmon in a glossy honey garlic soy glaze.",
            "category": "DINNER",
            "prepTimeMinutes": 10,
            "cookTimeMinutes": 15,
            "servings": 4,
            "difficulty": "Easy",
            "estimatedCostCents": 1850,
            "caloriesPerServing": 490,
            "proteinGrams": 38,
            "carbsGrams": 24,
            "fatGrams": 22,
            "ingredients": [
              {"name": "Salmon Fillets", "amount": 1.5, "unit": "lbs"}
            ],
            "instructions": ["Sear salmon skin-side down.", "Brush with honey garlic glaze."],
            "photoPageNumber": 1,
            "photoBox": {"ymin": 120, "xmin": 500, "ymax": 640, "xmax": 940}
          },
          {
            "title": "Text Only Tomato Soup",
            "description": "Classic velvety tomato basil soup.",
            "category": "LUNCH",
            "prepTimeMinutes": 10,
            "cookTimeMinutes": 25,
            "servings": 4,
            "caloriesPerServing": 260,
            "proteinGrams": 7,
            "carbsGrams": 32,
            "fatGrams": 11,
            "ingredients": [
              {"name": "Crushed Tomatoes", "amount": 28.0, "unit": "oz"}
            ],
            "instructions": ["Simmer tomatoes with garlic and basil.", "Blend until smooth."]
          }
        ]
      }
    """.trimIndent()

    val (summary, pairs) = RecipeImportEngine.parseGeminiPdfRecipesWithRegions(json, "weeknight.pdf")
    assertEquals("Two-recipe weeknight dinner PDF", summary)
    assertEquals(2, pairs.size)

    val (salmon, salmonRegion) = pairs[0]
    assertEquals("Honey Garlic Glazed Salmon", salmon.title)
    assertNotNull(salmonRegion)
    assertEquals(1, salmonRegion!!.pageNumber)
    assertEquals(120, salmonRegion.ymin)
    assertEquals(500, salmonRegion.xmin)
    assertEquals(640, salmonRegion.ymax)
    assertEquals(940, salmonRegion.xmax)
    assertTrue(salmonRegion.isValid())

    val (soup, soupRegion) = pairs[1]
    assertEquals("Text Only Tomato Soup", soup.title)
    assertNull(soupRegion)
  }

  @Test
  fun testPdfPhotoRegion_rejectsDegenerateOrTinyBoxes() {
    assertFalse(PdfPhotoRegion(0, 100, 100, 400, 400).isValid())
    assertFalse(PdfPhotoRegion(1, 100, 100, 120, 130).isValid())
    assertFalse(PdfPhotoRegion(1, 500, 500, 200, 200).isValid())
    assertTrue(PdfPhotoRegion(2, 100, 150, 450, 700).isValid())
  }

  @Test
  fun testStructuredRecipeJson_preservesExactImageUrlAndRecipeNamedFile() {
    val json = """
      {
        "title": "Crispy Thai Basil Chicken",
        "description": "Savory stir-fried chicken with holy basil and chilies.",
        "category": "DINNER",
        "prepTimeMinutes": 10,
        "cookTimeMinutes": 12,
        "servings": 4,
        "caloriesPerServing": 440,
        "proteinGrams": 34,
        "carbsGrams": 28,
        "fatGrams": 18,
        "ingredients": [{"name": "Ground Chicken", "amount": 1.0, "unit": "lb"}],
        "instructions": ["Stir-fry chicken with garlic and basil."]
      }
    """.trimIndent()

    val recipe = RecipeImportEngine.parseGeminiStructuredRecipeJson(
      jsonString = json,
      sourceType = RecipeImportSource.SAMSUNG_FOOD,
      sourceReference = "https://app.samsungfood.com/recipes/123",
      imageUrlOverride = "https://cdn.samsungfood.com/dishes/thai-basil-chicken.jpg"
    )

    assertEquals("https://cdn.samsungfood.com/dishes/thai-basil-chicken.jpg", recipe.photoUri)
    assertEquals("crispy_thai_basil_chicken.jpg", recipe.photoFileName)
    assertEquals(RecipePhotoSource.SAMSUNG_FOOD, recipe.photoSource)
  }

  @Test
  fun testSchemaOrgImageExtractor_handlesStringArrayAndImageObject() {
    val strObj = JSONObject().put("image", "https://example.com/pasta.jpg")
    assertEquals("https://example.com/pasta.jpg", RecipeImportEngine.extractSchemaOrgImageUrl(strObj))

    val imgObject = JSONObject().put(
      "image",
      JSONObject().put("@type", "ImageObject").put("url", "https://example.com/tacos.jpg")
    )
    assertEquals("https://example.com/tacos.jpg", RecipeImportEngine.extractSchemaOrgImageUrl(imgObject))

    val arrObject = JSONObject().put(
      "image",
      JSONArray()
        .put(JSONObject().put("url", "https://example.com/curry_hi_res.jpg"))
        .put("https://example.com/curry_thumb.jpg")
    )
    assertEquals("https://example.com/curry_hi_res.jpg", RecipeImportEngine.extractSchemaOrgImageUrl(arrObject))
  }
}
