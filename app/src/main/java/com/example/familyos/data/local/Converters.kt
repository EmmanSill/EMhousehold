package com.example.familyos.data.local

import com.example.familyos.model.BodyCareAttachment
import com.example.familyos.model.BodyCareSkinFeel
import com.example.familyos.model.BodyCareStepItem
import com.example.familyos.model.ChoreAttachmentFile
import com.example.familyos.model.ChoreChecklistItem
import com.example.familyos.model.OutfitCanvasMode
import com.example.familyos.model.OutfitCanvasPlacement
import com.example.familyos.model.RecipeIngredient
import com.example.familyos.model.WardrobeSeason
import com.squareup.moshi.Moshi
import com.squareup.moshi.Types
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory

data class BodyCareRoutineRichPayload(
  val notes: String = "",
  val steps: List<String> = emptyList(),
  val stepItems: List<BodyCareStepItem> = emptyList(),
  val attachments: List<BodyCareAttachment> = emptyList(),
  val referencePhotoUri: String = "",
  val estimatedDurationMinutes: Int = 8,
  val skinCyclingTag: String = ""
)

data class BodyCareProductRichPayload(
  val notes: String = "",
  val referencePhotoUri: String = "",
  val activeIngredients: String = "",
  val conflictWarning: String = "",
  val attachments: List<BodyCareAttachment> = emptyList()
)

data class BodyCareLogRichPayload(
  val routineTitle: String = "",
  val beforePhotoUri: String = "",
  val afterPhotoUri: String = "",
  val skinFeel: String = BodyCareSkinFeel.CALM_HYDRATED.name,
  val diaryNotes: String = "",
  val completedStepsCount: Int = 0,
  val totalStepsCount: Int = 0
)

data class WardrobeItemRichPayload(
  val notes: String = "",
  val photoUri: String = "",
  val cutoutPhotoUri: String = "",
  val cutoutThreshold: Int = 36,
  val featherEdges: Boolean = true
)

data class OutfitPlanRichPayload(
  val notes: String = "",
  val season: String = WardrobeSeason.ALL_SEASON.name,
  val canvasMode: String = OutfitCanvasMode.HEAD_TO_TOE_SLOTS.name,
  val canvasPlacements: List<OutfitCanvasPlacement> = emptyList(),
  val colorHarmonyNote: String = "",
  val aiStylistRationale: String = ""
)

object JsonHelper {
  private const val RICH_ROUTINE_PREFIX = "__BC_ROUTINE_V2__:"
  private const val RICH_PRODUCT_PREFIX = "__BC_PRODUCT_V2__:"
  private const val RICH_LOG_PREFIX = "__BC_LOG_V2__:"
  private const val RICH_WARDROBE_ITEM_PREFIX = "__WD_ITEM_V2__:"
  private const val RICH_OUTFIT_PLAN_PREFIX = "__WD_OUTFIT_V2__:"

  private val moshi: Moshi = Moshi.Builder()
    .addLast(KotlinJsonAdapterFactory())
    .build()

  private val stringListAdapter = moshi.adapter<List<String>>(
    Types.newParameterizedType(List::class.java, String::class.java)
  )

  private val ingredientListAdapter = moshi.adapter<List<RecipeIngredient>>(
    Types.newParameterizedType(List::class.java, RecipeIngredient::class.java)
  )

  private val checklistAdapter = moshi.adapter<List<ChoreChecklistItem>>(
    Types.newParameterizedType(List::class.java, ChoreChecklistItem::class.java)
  )

  private val attachmentAdapter = moshi.adapter<List<ChoreAttachmentFile>>(
    Types.newParameterizedType(List::class.java, ChoreAttachmentFile::class.java)
  )

  private val routineRichAdapter = moshi.adapter(BodyCareRoutineRichPayload::class.java)
  private val productRichAdapter = moshi.adapter(BodyCareProductRichPayload::class.java)
  private val logRichAdapter = moshi.adapter(BodyCareLogRichPayload::class.java)
  private val wardrobeItemRichAdapter = moshi.adapter(WardrobeItemRichPayload::class.java)
  private val outfitPlanRichAdapter = moshi.adapter(OutfitPlanRichPayload::class.java)

  fun stringListToJson(list: List<String>): String {
    return runCatching { stringListAdapter.toJson(list) }.getOrDefault("[]")
  }

  fun jsonToStringList(json: String?): List<String> {
    if (json.isNullOrBlank()) return emptyList()
    return runCatching { stringListAdapter.fromJson(json).orEmpty() }.getOrDefault(emptyList())
  }

  fun ingredientsToJson(list: List<RecipeIngredient>): String {
    return runCatching { ingredientListAdapter.toJson(list) }.getOrDefault("[]")
  }

  fun jsonToIngredients(json: String?): List<RecipeIngredient> {
    if (json.isNullOrBlank()) return emptyList()
    return runCatching { ingredientListAdapter.fromJson(json).orEmpty() }.getOrDefault(emptyList())
  }

  fun choreChecklistToJson(list: List<ChoreChecklistItem>): String {
    return runCatching { checklistAdapter.toJson(list) }.getOrDefault("[]")
  }

  fun jsonToChoreChecklist(json: String?): List<ChoreChecklistItem> {
    if (json.isNullOrBlank()) return emptyList()
    return runCatching { checklistAdapter.fromJson(json).orEmpty() }.getOrDefault(emptyList())
  }

  fun choreAttachmentsToJson(list: List<ChoreAttachmentFile>): String {
    return runCatching { attachmentAdapter.toJson(list) }.getOrDefault("[]")
  }

  fun jsonToChoreAttachments(json: String?): List<ChoreAttachmentFile> {
    if (json.isNullOrBlank()) return emptyList()
    return runCatching { attachmentAdapter.fromJson(json).orEmpty() }.getOrDefault(emptyList())
  }

  fun encodeBodyCareRoutineRich(payload: BodyCareRoutineRichPayload): String {
    return runCatching { RICH_ROUTINE_PREFIX + routineRichAdapter.toJson(payload) }
      .getOrDefault(stringListToJson(payload.steps))
  }

  fun decodeBodyCareRoutineRich(rawStepsJson: String?): BodyCareRoutineRichPayload {
    if (rawStepsJson.isNullOrBlank()) return BodyCareRoutineRichPayload()
    if (rawStepsJson.startsWith(RICH_ROUTINE_PREFIX)) {
      val jsonBody = rawStepsJson.removePrefix(RICH_ROUTINE_PREFIX)
      val decoded = runCatching { routineRichAdapter.fromJson(jsonBody) }.getOrNull()
      if (decoded != null) return decoded
    }
    val legacySteps = jsonToStringList(rawStepsJson)
    return BodyCareRoutineRichPayload(
      steps = legacySteps,
      stepItems = legacySteps.mapIndexed { idx, title ->
        BodyCareStepItem(id = "step_${idx + 1}", title = title)
      }
    )
  }

  fun decodeBodyCareRoutineNotesRich(
    rawNotes: String?,
    fallbackSteps: List<String>
  ): BodyCareRoutineRichPayload {
    if (!rawNotes.isNullOrBlank() && rawNotes.startsWith(RICH_ROUTINE_PREFIX)) {
      val jsonBody = rawNotes.removePrefix(RICH_ROUTINE_PREFIX)
      val decoded = runCatching { routineRichAdapter.fromJson(jsonBody) }.getOrNull()
      if (decoded != null) return decoded
    }
    return BodyCareRoutineRichPayload(
      notes = rawNotes.orEmpty(),
      steps = fallbackSteps,
      stepItems = fallbackSteps.mapIndexed { idx, title ->
        BodyCareStepItem(id = "step_${idx + 1}", title = title)
      }
    )
  }

  fun encodeBodyCareProductRich(payload: BodyCareProductRichPayload): String {
    if (
      payload.referencePhotoUri.isBlank() &&
      payload.activeIngredients.isBlank() &&
      payload.conflictWarning.isBlank() &&
      payload.attachments.isEmpty()
    ) {
      return payload.notes
    }
    return runCatching { RICH_PRODUCT_PREFIX + productRichAdapter.toJson(payload) }
      .getOrDefault(payload.notes)
  }

  fun decodeBodyCareProductRich(rawNotes: String?): BodyCareProductRichPayload {
    if (rawNotes.isNullOrBlank()) return BodyCareProductRichPayload()
    if (rawNotes.startsWith(RICH_PRODUCT_PREFIX)) {
      val jsonBody = rawNotes.removePrefix(RICH_PRODUCT_PREFIX)
      val decoded = runCatching { productRichAdapter.fromJson(jsonBody) }.getOrNull()
      if (decoded != null) return decoded
    }
    return BodyCareProductRichPayload(notes = rawNotes)
  }

  fun encodeBodyCareLogRich(payload: BodyCareLogRichPayload): String {
    if (
      payload.beforePhotoUri.isBlank() &&
      payload.afterPhotoUri.isBlank() &&
      payload.diaryNotes.isBlank() &&
      payload.skinFeel == BodyCareSkinFeel.CALM_HYDRATED.name &&
      payload.completedStepsCount == 0 &&
      payload.totalStepsCount == 0
    ) {
      return payload.routineTitle
    }
    return runCatching { RICH_LOG_PREFIX + logRichAdapter.toJson(payload) }
      .getOrDefault(payload.routineTitle)
  }

  fun decodeBodyCareLogRich(rawTitle: String?): BodyCareLogRichPayload {
    if (rawTitle.isNullOrBlank()) return BodyCareLogRichPayload()
    if (rawTitle.startsWith(RICH_LOG_PREFIX)) {
      val jsonBody = rawTitle.removePrefix(RICH_LOG_PREFIX)
      val decoded = runCatching { logRichAdapter.fromJson(jsonBody) }.getOrNull()
      if (decoded != null) return decoded
    }
    return BodyCareLogRichPayload(routineTitle = rawTitle)
  }

  fun encodeWardrobeItemRich(payload: WardrobeItemRichPayload): String {
    if (
      payload.photoUri.isBlank() &&
      payload.cutoutPhotoUri.isBlank() &&
      payload.cutoutThreshold == 36 &&
      payload.featherEdges
    ) {
      return payload.notes
    }
    return runCatching { RICH_WARDROBE_ITEM_PREFIX + wardrobeItemRichAdapter.toJson(payload) }
      .getOrDefault(payload.notes)
  }

  fun decodeWardrobeItemRich(rawNotes: String?): WardrobeItemRichPayload {
    if (rawNotes.isNullOrBlank()) return WardrobeItemRichPayload()
    if (rawNotes.startsWith(RICH_WARDROBE_ITEM_PREFIX)) {
      val jsonBody = rawNotes.removePrefix(RICH_WARDROBE_ITEM_PREFIX)
      val decoded = runCatching { wardrobeItemRichAdapter.fromJson(jsonBody) }.getOrNull()
      if (decoded != null) return decoded
    }
    return WardrobeItemRichPayload(notes = rawNotes)
  }

  fun encodeOutfitPlanRich(payload: OutfitPlanRichPayload): String {
    if (
      payload.canvasPlacements.isEmpty() &&
      payload.colorHarmonyNote.isBlank() &&
      payload.aiStylistRationale.isBlank() &&
      payload.season == WardrobeSeason.ALL_SEASON.name &&
      payload.canvasMode == OutfitCanvasMode.HEAD_TO_TOE_SLOTS.name
    ) {
      return payload.notes
    }
    return runCatching { RICH_OUTFIT_PLAN_PREFIX + outfitPlanRichAdapter.toJson(payload) }
      .getOrDefault(payload.notes)
  }

  fun decodeOutfitPlanRich(rawNotes: String?): OutfitPlanRichPayload {
    if (rawNotes.isNullOrBlank()) return OutfitPlanRichPayload()
    if (rawNotes.startsWith(RICH_OUTFIT_PLAN_PREFIX)) {
      val jsonBody = rawNotes.removePrefix(RICH_OUTFIT_PLAN_PREFIX)
      val decoded = runCatching { outfitPlanRichAdapter.fromJson(jsonBody) }.getOrNull()
      if (decoded != null) return decoded
    }
    return OutfitPlanRichPayload(notes = rawNotes)
  }
}
