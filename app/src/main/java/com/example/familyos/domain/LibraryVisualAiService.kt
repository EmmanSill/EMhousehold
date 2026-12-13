package com.example.familyos.domain

import android.content.Context
import android.graphics.Bitmap
import android.util.Log
import com.example.familyos.model.VisualDiagramStyle
import com.example.familyos.model.VisualStudyCard
import com.google.firebase.Firebase
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.ImagePart
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.ResponseModality
import com.google.firebase.ai.type.generationConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import java.io.File
import java.io.FileOutputStream
import java.util.UUID

/**
 * Runtime AI Visual Study Card & Concept Diagram generator using Firebase AI Logic
 * (`gemini-nano-banana-2.1` with `ResponseModality.IMAGE` and realistic 60-second timeout).
 *
 * Strictly reports real backend/timeout/quota errors without fake Canvas mock fallbacks.
 */
object LibraryVisualAiService {

  private const val TAG = "LibraryVisualAiService"
  private const val MODEL_NAME = "gemini-nano-banana-2.1"
  private const val TIMEOUT_MS = 60_000L

  private val imageModel by lazy {
    Firebase.ai.generativeModel(
      modelName = MODEL_NAME,
      generationConfig = generationConfig {
        responseModalities = listOf(ResponseModality.IMAGE)
      }
    )
  }

  private fun visualsDir(context: Context): File {
    val dir = File(context.applicationContext.filesDir, "library_visuals")
    if (!dir.exists()) dir.mkdirs()
    return dir
  }

  suspend fun generateVisualStudyCard(
    context: Context,
    topic: String,
    keyTakeaway: String,
    style: VisualDiagramStyle,
    linkedBookId: String = "",
    linkedBookTitle: String = "",
    linkedNoteId: String = ""
  ): Result<VisualStudyCard> = withContext(Dispatchers.IO) {
    val cleanTopic = topic.trim()
    if (cleanTopic.isBlank()) {
      return@withContext Result.failure(IllegalArgumentException("Enter a study topic or concept first."))
    }

    try {
      val bookContext = if (linkedBookTitle.isNotBlank()) "Inspired by the book \"$linkedBookTitle\"." else ""
      val takeawayContext = if (keyTakeaway.isNotBlank()) "Core takeaway to visualize: $keyTakeaway." else ""

      val prompt = """
        Create an educational, high-clarity study illustration in the style of a ${style.displayName} (${style.promptHint}).
        Topic: "$cleanTopic".
        $bookContext
        $takeawayContext
        Visual design rules:
        - Warm ivory paper background with refined indigo, sage green, warm terracotta, and golden ochre accents.
        - Crisp, legible visual hierarchy suitable for students and lifelong learners.
        - Keep visual composition balanced, clean, and uncluttered so it prints crisply on a study flashcard.
        - Use minimal, clean visual iconography and clear spatial structure (avoid dense paragraphs of tiny text).
      """.trimIndent()

      val response = withTimeout(TIMEOUT_MS) {
        imageModel.generateContent(prompt)
      }

      val imagePart = response.candidates
        .firstOrNull()
        ?.content
        ?.parts
        ?.filterIsInstance<ImagePart>()
        ?.firstOrNull()
        ?: return@withContext Result.failure(IllegalStateException("AI did not return a visual study image."))

      val bitmap = imagePart.image
      val cardId = "vcard_${UUID.randomUUID().toString().take(10)}"
      val outFile = File(visualsDir(context), "${cardId}.jpg")
      FileOutputStream(outFile).use { fos ->
        bitmap.compress(Bitmap.CompressFormat.JPEG, 90, fos)
      }

      val card = VisualStudyCard(
        id = cardId,
        title = cleanTopic.take(64),
        topic = cleanTopic,
        diagramStyle = style,
        linkedBookId = linkedBookId,
        linkedNoteId = linkedNoteId,
        imagePath = outFile.absolutePath,
        keyTakeaway = keyTakeaway.trim().ifBlank { "Visual study card generated for $cleanTopic" },
        createdAtEpochMillis = System.currentTimeMillis()
      )
      Result.success(card)
    } catch (ce: CancellationException) {
      throw ce
    } catch (te: TimeoutCancellationException) {
      Result.failure(Exception("Visual diagram generation timed out after 60 seconds. Please try again."))
    } catch (qe: QuotaExceededException) {
      Result.failure(Exception("AI image generation quota reached temporarily. Please try again shortly."))
    } catch (e: Exception) {
      Log.e(TAG, "Visual study card generation failed", e)
      Result.failure(Exception(e.localizedMessage ?: "Unable to generate visual study diagram right now."))
    }
  }
}
