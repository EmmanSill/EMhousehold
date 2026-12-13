package com.example

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertHasClickAction
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertWidthIsAtLeast
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import com.example.familyos.ui.components.AdaptiveDialogActionFooter
import com.example.familyos.ui.components.AdaptiveFormDialog
import com.example.familyos.ui.components.FullScreenImageViewerDialog
import com.example.familyos.ui.screens.AddRecipeDialog
import com.example.familyos.ui.screens.RelationshipPersonEditorDialog
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w320dp-h540dp-xxhdpi")
class DialogFooterAndFullScreenViewerTest {

  @get:Rule
  val composeTestRule = createComposeRule()

  @Test
  fun addRecipeDialog_compactPortrait_cancelAndSaveFullyVisibleAndClickable() {
    var dismissed = false
    composeTestRule.setContent {
      MaterialTheme {
        AddRecipeDialog(
          onDismiss = { dismissed = true },
          onConfirm = {}
        )
      }
    }
    composeTestRule.waitForIdle()

    val cancelNode = composeTestRule.onNodeWithText("Cancel")
    val saveNode = composeTestRule.onNodeWithTag("btn_confirm_add_recipe")

    cancelNode
      .assertIsDisplayed()
      .assertHasClickAction()
      .assertHeightIsAtLeast(48.dp)
      .assertWidthIsAtLeast(80.dp)

    saveNode
      .assertIsDisplayed()
      .assertHasClickAction()
      .assertHeightIsAtLeast(48.dp)
      .assertWidthIsAtLeast(80.dp)

    val cancelBounds = cancelNode.getUnclippedBoundsInRoot()
    val saveBounds = saveNode.getUnclippedBoundsInRoot()
    assertTrue("Cancel button must sit inside viewport height", cancelBounds.bottom <= 540.dp)
    assertTrue("Save button must sit inside viewport height", saveBounds.bottom <= 540.dp)

    cancelNode.performClick()
    composeTestRule.waitForIdle()
    assertTrue("Clicking Cancel should dismiss AddRecipeDialog", dismissed)
  }

  @Test
  @Config(sdk = [36], qualifiers = "w640dp-h360dp-xxhdpi")
  fun addRecipeDialog_shortLandscape_cancelAndSavePinnedAndVisible() {
    var dismissed = false
    composeTestRule.setContent {
      MaterialTheme {
        AddRecipeDialog(
          onDismiss = { dismissed = true },
          onConfirm = {}
        )
      }
    }
    composeTestRule.waitForIdle()

    val cancelNode = composeTestRule.onNodeWithText("Cancel")
    val saveNode = composeTestRule.onNodeWithTag("btn_confirm_add_recipe")

    cancelNode
      .assertIsDisplayed()
      .assertHasClickAction()
      .assertHeightIsAtLeast(48.dp)

    saveNode
      .assertIsDisplayed()
      .assertHasClickAction()
      .assertHeightIsAtLeast(48.dp)

    val cancelBounds = cancelNode.getUnclippedBoundsInRoot()
    val saveBounds = saveNode.getUnclippedBoundsInRoot()
    assertTrue("Cancel button must sit inside short landscape viewport", cancelBounds.bottom <= 360.dp)
    assertTrue("Save button must sit inside short landscape viewport", saveBounds.bottom <= 360.dp)

    cancelNode.performClick()
    composeTestRule.waitForIdle()
    assertTrue("Clicking Cancel in landscape should dismiss dialog", dismissed)
  }

  @Test
  @Config(sdk = [36], qualifiers = "w320dp-h540dp-xxhdpi")
  fun adaptiveFormDialog_withVeryTallBody_pinsSideBySideFooterVisible() {
    var confirmed = false
    composeTestRule.setContent {
      MaterialTheme {
        AdaptiveFormDialog(
          onDismissRequest = {},
          title = "Long Form Test",
          subtitle = "Verifies pinned footer stays unobstructed",
          footer = {
            AdaptiveDialogActionFooter(
              cancelLabel = "Cancel",
              confirmLabel = "Save",
              onCancel = {},
              onConfirm = { confirmed = true },
              cancelTestTag = "test_tall_cancel",
              confirmTestTag = "test_tall_save"
            )
          }
        ) {
          Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp)
          ) {
            repeat(30) { idx ->
              Text(
                text = "Form Field Row #$idx",
                modifier = Modifier
                  .fillMaxWidth()
                  .height(36.dp)
              )
            }
          }
        }
      }
    }
    composeTestRule.waitForIdle()

    val cancelNode = composeTestRule.onNodeWithTag("test_tall_cancel")
    val saveNode = composeTestRule.onNodeWithTag("test_tall_save")

    cancelNode.assertIsDisplayed().assertHasClickAction().assertHeightIsAtLeast(48.dp)
    saveNode.assertIsDisplayed().assertHasClickAction().assertHeightIsAtLeast(48.dp)

    val cancelBounds = cancelNode.getUnclippedBoundsInRoot()
    val saveBounds = saveNode.getUnclippedBoundsInRoot()
    assertTrue("Cancel and Save should sit side-by-side", saveBounds.left >= cancelBounds.right)
    assertTrue("Pinned footer should stay inside screen bottom", saveBounds.bottom <= 540.dp)

    saveNode.performClick()
    composeTestRule.waitForIdle()
    assertTrue("Pinned Save button should fire confirmation callback", confirmed)
  }

  @Test
  @Config(sdk = [36], qualifiers = "w640dp-h360dp-xxhdpi")
  fun migratedRelationshipPersonDialog_shortLandscape_footerVisible() {
    var dismissed = false
    composeTestRule.setContent {
      MaterialTheme {
        RelationshipPersonEditorDialog(
          existing = null,
          onDismiss = { dismissed = true },
          onSave = {}
        )
      }
    }
    composeTestRule.waitForIdle()

    val cancelNode = composeTestRule.onNodeWithText("Cancel")
    val saveNode = composeTestRule.onNodeWithTag("rel_person_save_button")

    cancelNode.assertIsDisplayed().assertHasClickAction().assertHeightIsAtLeast(48.dp)
    saveNode.assertIsDisplayed().assertHeightIsAtLeast(48.dp)

    cancelNode.performClick()
    composeTestRule.waitForIdle()
    assertTrue("Cancel button should dismiss migrated RelationshipPersonEditorDialog", dismissed)
  }

  @Test
  @Config(sdk = [36], qualifiers = "w320dp-h540dp-xxhdpi")
  fun fullScreenImageViewer_compactPortrait_allControlsAlwaysVisible() {
    var dismissed = false
    composeTestRule.setContent {
      MaterialTheme {
        FullScreenImageViewerDialog(
          title = "Grandma's Creamy Tuscan Salmon Pasta Bake",
          categoryLabel = "Dinner",
          quantityText = "4 servings",
          locationLabel = "creamy_tuscan_salmon.jpg • Imported",
          subtitleText = "Rich garlic parmesan cream sauce with spinach and sun-dried tomatoes",
          itemImageModel = R.drawable.img_lemon_chicken_1794371028085,
          shelfImageModel = null,
          onDismiss = { dismissed = true }
        )
      }
    }
    composeTestRule.waitForIdle()

    composeTestRule.onNodeWithTag("btn_close_fullscreen_image")
      .assertIsDisplayed()
      .assertHasClickAction()
      .assertHeightIsAtLeast(48.dp)

    composeTestRule.onNodeWithTag("btn_fullscreen_zoom_out")
      .assertIsDisplayed()
      .assertHasClickAction()

    composeTestRule.onNodeWithTag("btn_fullscreen_zoom_in")
      .assertIsDisplayed()
      .assertHasClickAction()

    val updatePhotoNode = composeTestRule.onNodeWithTag("btn_fullscreen_replace_photo")
    val doneNode = composeTestRule.onNodeWithTag("btn_fullscreen_done")

    updatePhotoNode
      .assertIsDisplayed()
      .assertHasClickAction()
      .assertHeightIsAtLeast(48.dp)

    doneNode
      .assertIsDisplayed()
      .assertHasClickAction()
      .assertHeightIsAtLeast(48.dp)

    val doneBounds = doneNode.getUnclippedBoundsInRoot()
    assertTrue("Full-screen Done button must remain within viewport height", doneBounds.bottom <= 540.dp)

    doneNode.performClick()
    composeTestRule.waitForIdle()
    assertTrue("Tapping Done should dismiss full-screen recipe image viewer", dismissed)
  }

  @Test
  @Config(sdk = [36], qualifiers = "w640dp-h360dp-xxhdpi")
  fun fullScreenImageViewer_shortLandscape_allControlsAlwaysVisible() {
    var dismissed = false
    composeTestRule.setContent {
      MaterialTheme {
        FullScreenImageViewerDialog(
          title = "Honey Garlic Glazed Salmon",
          categoryLabel = "Dinner",
          quantityText = "4 servings",
          locationLabel = "salmon.jpg",
          subtitleText = "Pan-seared salmon with honey soy glaze",
          itemImageModel = R.drawable.img_lemon_chicken_1794371028085,
          shelfImageModel = R.drawable.img_groceries_pantry_1794371087900,
          onDismiss = { dismissed = true }
        )
      }
    }
    composeTestRule.waitForIdle()

    composeTestRule.onNodeWithTag("btn_close_fullscreen_image")
      .assertIsDisplayed()
      .assertHasClickAction()

    composeTestRule.onNodeWithTag("btn_fullscreen_zoom_in")
      .assertIsDisplayed()
      .assertHasClickAction()

    val updatePhotoNode = composeTestRule.onNodeWithTag("btn_fullscreen_replace_photo")
    val doneNode = composeTestRule.onNodeWithTag("btn_fullscreen_done")

    updatePhotoNode.assertIsDisplayed().assertHasClickAction().assertHeightIsAtLeast(48.dp)
    doneNode.assertIsDisplayed().assertHasClickAction().assertHeightIsAtLeast(48.dp)

    val doneBounds = doneNode.getUnclippedBoundsInRoot()
    assertTrue("Full-screen Done button must stay within short landscape height", doneBounds.bottom <= 360.dp)

    doneNode.performClick()
    composeTestRule.waitForIdle()
    assertTrue("Tapping Done in landscape should dismiss viewer", dismissed)
  }
}
