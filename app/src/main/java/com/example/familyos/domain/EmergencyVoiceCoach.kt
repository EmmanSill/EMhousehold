package com.example.familyos.domain

import android.content.Context
import android.speech.tts.TextToSpeech
import android.util.Log
import java.util.Locale

/**
 * Offline on-device spoken drill coach powered by Android's built-in [TextToSpeech].
 * Requires zero permissions and works completely offline during power or cellular outages.
 */
class EmergencyVoiceCoach(context: Context) {

  private var tts: TextToSpeech? = null
  @Volatile
  private var isReady: Boolean = false
  @Volatile
  private var pendingUtterance: String? = null

  init {
    runCatching {
      tts = TextToSpeech(context.applicationContext) { status ->
        if (status == TextToSpeech.SUCCESS) {
          tts?.language = Locale.getDefault()
          tts?.setSpeechRate(0.96f)
          tts?.setPitch(1.02f)
          isReady = true
          pendingUtterance?.let { queued ->
            pendingUtterance = null
            speakNow(queued)
          }
        } else {
          Log.w(TAG, "TextToSpeech init failed with status=$status")
        }
      }
    }.onFailure { err ->
      Log.w(TAG, "TextToSpeech unavailable: ${err.message}")
    }
  }

  fun speak(text: String, calmKidPace: Boolean = false) {
    val clean = text.trim()
    if (clean.isBlank()) return
    if (!isReady) {
      pendingUtterance = clean
      return
    }
    tts?.setSpeechRate(if (calmKidPace) 0.88f else 0.96f)
    speakNow(clean)
  }

  private fun speakNow(text: String) {
    runCatching {
      tts?.speak(text, TextToSpeech.QUEUE_FLUSH, null, "emerg_drill_${System.currentTimeMillis()}")
    }
  }

  fun stop() {
    pendingUtterance = null
    runCatching { tts?.stop() }
  }

  fun release() {
    pendingUtterance = null
    isReady = false
    runCatching {
      tts?.stop()
      tts?.shutdown()
    }
    tts = null
  }

  companion object {
    private const val TAG = "EmergencyVoiceCoach"
  }
}
