package com.example.familyos.domain

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import com.example.familyos.model.CareChannel
import com.example.familyos.model.InteractionChannel
import com.example.familyos.model.MilestoneType
import java.net.URLEncoder
import java.util.Locale

data class CareMessageDraft(
  val subject: String,
  val body: String
)

object CareOutreachHelper {

  fun formatGiftAmount(cents: Int, currencySymbol: String = "$"): String {
    val clean = cents.coerceAtLeast(0)
    val sym = currencySymbol.ifBlank { "$" }
    val whole = clean / 100
    val rem = clean % 100
    return if (rem == 0) {
      String.format(Locale.US, "%s%,d", sym, whole)
    } else {
      String.format(Locale.US, "%s%,d.%02d", sym, whole, rem)
    }
  }

  fun formatPercentLabel(percent: Double): String {
    val roundedTenths = kotlin.math.round(percent * 10.0) / 10.0
    return if (kotlin.math.abs(roundedTenths - roundedTenths.toInt()) < 0.05) {
      "${roundedTenths.toInt()}%"
    } else {
      String.format(Locale.US, "%.1f%%", roundedTenths)
    }
  }

  fun normalizePhoneDigits(raw: String): String {
    val digits = raw.filter { it.isDigit() }
    return if (digits.length == 10 && !raw.trim().startsWith("+")) {
      "1$digits"
    } else {
      digits
    }
  }

  fun normalizeInstagramHandle(raw: String): String {
    return raw.trim().removePrefix("@").replace(" ", "")
  }

  fun toInteractionChannel(channel: CareChannel): InteractionChannel = when (channel) {
    CareChannel.CALL -> InteractionChannel.PHONE_CALL
    CareChannel.GIFT, CareChannel.GIFT_AND_MESSAGE -> InteractionChannel.GIFT_OR_CARD
    CareChannel.WHATSAPP, CareChannel.EMAIL, CareChannel.INSTAGRAM, CareChannel.NONE -> InteractionChannel.MESSAGE
  }

  fun formatOrdinal(n: Int): String {
    val mod100 = n % 100
    val suffix = if (mod100 in 11..13) {
      "th"
    } else {
      when (n % 10) {
        1 -> "st"
        2 -> "nd"
        3 -> "rd"
        else -> "th"
      }
    }
    return "$n$suffix"
  }

  fun buildCareMessage(
    personName: String,
    occasionTitle: String = "",
    milestoneType: MilestoneType? = null,
    yearsCount: Int? = null,
    channel: CareChannel = CareChannel.WHATSAPP,
    preferencesNotes: String = "",
    giftIdeas: String = "",
    daysUntil: Int = 0
  ): CareMessageDraft {
    val firstName = personName.trim().split(" ").firstOrNull().orEmpty().ifBlank { "there" }
    val yearsNote = when {
      milestoneType == MilestoneType.BIRTHDAY && yearsCount != null && yearsCount > 0 ->
        " Wishing you an incredible ${formatOrdinal(yearsCount)} year ahead!"
      milestoneType == MilestoneType.ANNIVERSARY && yearsCount != null && yearsCount > 0 ->
        " Happy ${yearsCount} years together!"
      else -> ""
    }
    val personalHint = when {
      preferencesNotes.isNotBlank() ->
        " Thought of you and hope you get to enjoy ${preferencesNotes.trim().take(70).trimEnd('.')}."
      giftIdeas.isNotBlank() ->
        " Can't wait to celebrate with you soon."
      else -> ""
    }

    val subject = when (milestoneType) {
      MilestoneType.BIRTHDAY -> "Happy Birthday, $firstName!"
      MilestoneType.ANNIVERSARY -> "Happy Anniversary — $occasionTitle"
      MilestoneType.GRADUATION -> "Congratulations on $occasionTitle!"
      MilestoneType.FAMILY_TRADITION -> "Thinking of you for $occasionTitle"
      MilestoneType.MEMORIAL -> "Remembering & honoring $occasionTitle"
      else -> if (occasionTitle.isNotBlank()) occasionTitle else "Thinking of you, $firstName"
    }

    val timingPrefix = when {
      daysUntil <= 0 -> "Today is the day — "
      daysUntil == 1 -> "Ahead of tomorrow — "
      else -> ""
    }

    val baseBody = when (milestoneType) {
      MilestoneType.BIRTHDAY ->
        "Hi $firstName! ${timingPrefix}Happy Birthday!$yearsNote$personalHint Sending lots of warmth from all of us."
      MilestoneType.ANNIVERSARY ->
        "Hi $firstName! ${timingPrefix}Wishing you a joyful Anniversary!$yearsNote$personalHint"
      MilestoneType.GRADUATION ->
        "Hi $firstName! So proud of you on your graduation ($occasionTitle)!$personalHint"
      MilestoneType.FAMILY_TRADITION ->
        "Hi $firstName! Looking forward to $occasionTitle!$personalHint"
      MilestoneType.MEMORIAL ->
        "Hi $firstName, holding you close today as we remember $occasionTitle. Always here for you."
      MilestoneType.HEALTH_CHECKUP ->
        "Hi $firstName, just checking in on how you're feeling ahead of $occasionTitle. Let us know if we can help with anything!"
      else ->
        if (occasionTitle.isNotBlank()) {
          "Hi $firstName! Wanted to reach out for $occasionTitle and let you know we're thinking of you.$personalHint"
        } else {
          "Hi $firstName! Just checking in to say hello and see how your week is going. Would love to catch up soon!"
        }
    }

    val body = when (channel) {
      CareChannel.CALL ->
        "Call Talking Points for $personName ($occasionTitle):\n• $baseBody"
      CareChannel.EMAIL ->
        "$baseBody\n\nWarmly,\nOur Family"
      else -> baseBody
    }

    return CareMessageDraft(subject = subject, body = body)
  }

  fun launchCareOutreach(
    context: Context,
    channel: CareChannel,
    recipient: String,
    subject: String,
    message: String
  ): Result<String> {
    val cleanRecipient = recipient.trim()
    return when (channel) {
      CareChannel.WHATSAPP -> launchWhatsApp(context, cleanRecipient, message)
      CareChannel.EMAIL -> launchEmail(context, cleanRecipient, subject, message)
      CareChannel.INSTAGRAM -> launchInstagram(context, cleanRecipient, message)
      CareChannel.CALL -> launchDialer(context, cleanRecipient)
      CareChannel.GIFT, CareChannel.GIFT_AND_MESSAGE, CareChannel.NONE ->
        Result.success("Prepared care plan for $cleanRecipient")
    }
  }

  fun launchWhatsApp(context: Context, phoneOrNumber: String, message: String): Result<String> {
    return runCatching {
      val digits = normalizePhoneDigits(phoneOrNumber)
      val encoded = URLEncoder.encode(message, "UTF-8")
      val uri = if (digits.isNotBlank()) {
        Uri.parse("https://wa.me/$digits?text=$encoded")
      } else {
        Uri.parse("https://wa.me/?text=$encoded")
      }
      val intent = Intent(Intent.ACTION_VIEW, uri).apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
      }
      context.startActivity(intent)
      if (digits.isNotBlank()) "Opened WhatsApp for +$digits" else "Opened WhatsApp composer"
    }
  }

  fun launchEmail(context: Context, email: String, subject: String, body: String): Result<String> {
    return runCatching {
      val mailtoUri = Uri.parse(
        "mailto:${Uri.encode(email)}?subject=${Uri.encode(subject)}&body=${Uri.encode(body)}"
      )
      val intent = Intent(Intent.ACTION_SENDTO, mailtoUri).apply {
        putExtra(Intent.EXTRA_SUBJECT, subject)
        putExtra(Intent.EXTRA_TEXT, body)
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
      }
      context.startActivity(intent)
      if (email.isNotBlank()) "Opened Email to $email" else "Opened Email composer"
    }
  }

  fun launchInstagram(context: Context, rawHandle: String, message: String): Result<String> {
    return runCatching {
      val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
      if (message.isNotBlank() && clipboard != null) {
        clipboard.setPrimaryClip(ClipData.newPlainText("FamilyOS Care Message", message))
      }
      val handle = normalizeInstagramHandle(rawHandle)
      val webUrl = if (handle.isNotBlank()) {
        "https://www.instagram.com/$handle/"
      } else {
        "https://www.instagram.com/direct/inbox/"
      }
      val appIntent = if (handle.isNotBlank()) {
        Intent(Intent.ACTION_VIEW, Uri.parse("http://instagram.com/_u/$handle")).apply {
          setPackage("com.instagram.android")
          addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
      } else null

      val launchedApp = if (appIntent != null) {
        runCatching { context.startActivity(appIntent) }.isSuccess
      } else false

      if (!launchedApp) {
        val fallback = Intent(Intent.ACTION_VIEW, Uri.parse(webUrl)).apply {
          addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(fallback)
      }
      val targetLabel = if (handle.isNotBlank()) "@$handle" else "Instagram"
      "Message copied — opened $targetLabel"
    }
  }

  fun launchDialer(context: Context, phone: String): Result<String> {
    return runCatching {
      val clean = phone.trim()
      val uri = if (clean.isNotBlank()) Uri.parse("tel:$clean") else Uri.parse("tel:")
      val intent = Intent(Intent.ACTION_DIAL, uri).apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
      }
      context.startActivity(intent)
      if (clean.isNotBlank()) "Opened dialer for $clean" else "Opened phone dialer"
    }
  }
}
