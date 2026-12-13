package com.example.familyos.ui.screens

import android.app.Activity
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddAPhoto
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import androidx.credentials.exceptions.NoCredentialException
import coil.compose.AsyncImage
import com.example.R
import com.example.familyos.model.SupabaseCloudState
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

/**
 * Native Google Sign-In button using Jetpack Credential Manager -> Google ID Token -> Supabase Auth.
 */
@Composable
fun SupabaseGoogleSignInButton(
  enabled: Boolean,
  onGoogleIdToken: (String) -> Unit,
  onStatusBanner: (String) -> Unit,
  modifier: Modifier = Modifier
) {
  val context = LocalContext.current
  val scope = rememberCoroutineScope()

  FilledTonalButton(
    onClick = {
      scope.launch {
        val webClientId = runCatching { context.getString(R.string.default_web_client_id) }.getOrNull().orEmpty()
        if (webClientId.isBlank()) {
          onStatusBanner("Google Web Client ID not configured yet. Use Email & Password or configure Google OAuth.")
          return@launch
        }
        val credentialManager = CredentialManager.create(context)
        val option = GetSignInWithGoogleOption.Builder(serverClientId = webClientId).build()
        val request = GetCredentialRequest.Builder().addCredentialOption(option).build()
        val activityContext = (context as? Activity) ?: context
        try {
          val result = credentialManager.getCredential(request = request, context = activityContext)
          val cred = result.credential
          if (cred is CustomCredential &&
            cred.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
          ) {
            val googleCred = GoogleIdTokenCredential.createFrom(cred.data)
            onGoogleIdToken(googleCred.idToken)
          } else {
            onStatusBanner("Unexpected Google credential type returned.")
          }
        } catch (_: GetCredentialCancellationException) {
          // User dismissed Google picker
        } catch (_: NoCredentialException) {
          onStatusBanner("No Google account available on this device. Use Email & Password or add a Google account.")
        } catch (e: GetCredentialException) {
          onStatusBanner(e.localizedMessage ?: "Google Sign-In failed.")
        } catch (e: CancellationException) {
          throw e
        } catch (e: Exception) {
          onStatusBanner(e.localizedMessage ?: "Could not complete Google Sign-In.")
        }
      }
    },
    enabled = enabled,
    modifier = modifier
      .fillMaxWidth()
      .heightIn(min = 48.dp)
      .testTag("btn_supabase_google_sign_in")
  ) {
    Icon(Icons.Default.Person, contentDescription = null, modifier = Modifier.size(18.dp))
    Spacer(modifier = Modifier.width(8.dp))
    Text("Continue with Google (Supabase Auth)", fontWeight = FontWeight.Bold)
  }
}

/**
 * Live Database Deployment Verifier calling `public.verify_familyos_deployment()`.
 * Checks all 34 normalized tables, Row Level Security coverage, Realtime publications,
 * and private `household-media` storage bucket readiness.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SupabaseLiveVerifierCard(
  supabaseState: SupabaseCloudState,
  onRunVerification: () -> Unit,
  modifier: Modifier = Modifier
) {
  val report = supabaseState.verification
  Card(
    modifier = modifier.fillMaxWidth(),
    shape = RoundedCornerShape(18.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
  ) {
    Column(
      modifier = Modifier.padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
      ) {
        Icon(
          imageVector = if (report?.isFullyHealthy == true) Icons.Default.CheckCircle else Icons.Default.VerifiedUser,
          contentDescription = null,
          tint = if (report?.isFullyHealthy == true) Color(0xFF059669) else MaterialTheme.colorScheme.primary
        )
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = "LIVE SUPABASE DEPLOYMENT VERIFIER",
            style = MaterialTheme.typography.labelSmall.copy(
              color = MaterialTheme.colorScheme.primary,
              fontWeight = FontWeight.ExtraBold
            )
          )
          Text(
            text = "Schema, RLS, Storage & Realtime Health",
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold)
          )
        }
      }

      if (report != null) {
        if (!report.errorMessage.isNullOrBlank()) {
          Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.errorContainer
          ) {
            Row(
              modifier = Modifier.padding(10.dp),
              horizontalArrangement = Arrangement.spacedBy(8.dp),
              verticalAlignment = Alignment.CenterVertically
            ) {
              Icon(
                Icons.Default.ErrorOutline,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onErrorContainer,
                modifier = Modifier.size(18.dp)
              )
              Text(
                text = report.errorMessage,
                style = MaterialTheme.typography.bodySmall.copy(color = MaterialTheme.colorScheme.onErrorContainer)
              )
            }
          }
        } else {
          Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp),
            color = if (report.isFullyHealthy) {
              Color(0xFF059669).copy(alpha = 0.10f)
            } else {
              MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f)
            }
          ) {
            Column(
              modifier = Modifier.padding(12.dp),
              verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
              Text(
                text = if (report.isFullyHealthy) {
                  "All 34 Tables, RLS, Realtime & Storage Verified (${report.latencyMs} ms)"
                } else {
                  "Partial Deployment Detected (${report.presentTables}/${report.expectedTables} tables)"
                },
                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.ExtraBold)
              )
              FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
              ) {
                VerifierMetricChip("Tables: ${report.presentTables}/${report.expectedTables}")
                VerifierMetricChip("RLS: ${report.rlsEnabledTables}/${report.expectedTables}")
                VerifierMetricChip("Realtime: ${report.realtimeTablesCount}")
                VerifierMetricChip(if (report.storageBucketReady) "Storage: Ready" else "Storage: Missing")
                VerifierMetricChip("v${report.schemaVersion}")
              }
              if (report.missingTables.isNotEmpty()) {
                Text(
                  text = "Missing: ${report.missingTables.joinToString(", ")}",
                  style = MaterialTheme.typography.labelSmall.copy(
                    fontFamily = FontFamily.Monospace,
                    color = MaterialTheme.colorScheme.error
                  )
                )
              }
              Text(
                text = "Last verified at ${report.verifiedAtLabel}",
                style = MaterialTheme.typography.labelSmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
              )
            }
          }
        }
      } else {
        Text(
          text = "Run live verification after pushing `supabase/migrations/0001..0004` via CLI or GitHub Actions to confirm zero-trust RLS, all 34 tables, Realtime, and the private photo bucket.",
          style = MaterialTheme.typography.bodySmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
        )
      }

      Button(
        onClick = onRunVerification,
        enabled = supabaseState.isSignedIn && !supabaseState.isVerifying,
        modifier = Modifier
          .fillMaxWidth()
          .heightIn(min = 48.dp)
          .testTag("btn_verify_supabase_deployment")
      ) {
        if (supabaseState.isVerifying) {
          CircularProgressIndicator(
            modifier = Modifier.size(18.dp),
            strokeWidth = 2.dp,
            color = MaterialTheme.colorScheme.onPrimary
          )
        } else {
          Icon(Icons.Default.VerifiedUser, contentDescription = null, modifier = Modifier.size(18.dp))
        }
        Spacer(modifier = Modifier.width(8.dp))
        Text(if (supabaseState.isVerifying) "Verifying Live Database..." else "Run Live Database Verification")
      }
    }
  }
}

@Composable
private fun VerifierMetricChip(text: String) {
  Surface(
    shape = RoundedCornerShape(999.dp),
    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
  ) {
    Text(
      text = text,
      style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
      modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
    )
  }
}

/**
 * Zero-permission Android Photo Picker -> Private Supabase Storage (`household-media`) uploader & gallery.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SupabasePrivatePhotoStorageCard(
  supabaseState: SupabaseCloudState,
  onUploadPhoto: (Uri, String) -> Unit,
  modifier: Modifier = Modifier
) {
  var selectedSpace by rememberSaveable { mutableStateOf("kitchen") }
  val spaces = listOf(
    "kitchen" to "Kitchen",
    "chores" to "Chores Proof",
    "finance" to "Receipts",
    "wardrobe" to "Wardrobe",
    "general" to "Family"
  )

  val photoPickerLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.PickVisualMedia()
  ) { uri ->
    if (uri != null) {
      onUploadPhoto(uri, selectedSpace)
    }
  }

  Card(
    modifier = modifier.fillMaxWidth(),
    shape = RoundedCornerShape(18.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
  ) {
    Column(
      modifier = Modifier.padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
      ) {
        Icon(Icons.Default.Lock, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = "PRIVATE STORAGE • HOUSEHOLD-MEDIA BUCKET",
            style = MaterialTheme.typography.labelSmall.copy(
              color = MaterialTheme.colorScheme.primary,
              fontWeight = FontWeight.ExtraBold
            )
          )
          Text(
            text = "Household Photo Storage (Signed URLs)",
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold)
          )
        }
      }

      Text(
        text = "Upload recipe photos, chore proofs, receipts, or wardrobe photos directly to your household's private Supabase Storage folder using Android's zero-permission Photo Picker (max 5 MB).",
        style = MaterialTheme.typography.bodySmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
      )

      FlowRow(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
      ) {
        spaces.forEach { (key, label) ->
          FilterChip(
            selected = selectedSpace == key,
            onClick = { selectedSpace = key },
            label = { Text(label) }
          )
        }
      }

      OutlinedButton(
        onClick = {
          photoPickerLauncher.launch(
            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
          )
        },
        enabled = supabaseState.isSignedIn && supabaseState.householdId.isNotBlank() && !supabaseState.isUploadingMedia,
        modifier = Modifier
          .fillMaxWidth()
          .heightIn(min = 48.dp)
          .testTag("btn_upload_supabase_household_photo")
      ) {
        if (supabaseState.isUploadingMedia) {
          CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
        } else {
          Icon(Icons.Default.AddAPhoto, contentDescription = null, modifier = Modifier.size(18.dp))
        }
        Spacer(modifier = Modifier.width(8.dp))
        Text(if (supabaseState.isUploadingMedia) "Uploading to household-media..." else "Upload Photo to Supabase Storage")
      }

      if (supabaseState.recentMediaUploads.isNotEmpty()) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Text(
            text = "Recent Private Uploads",
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold)
          )
          supabaseState.recentMediaUploads.take(4).forEach { media ->
            Surface(
              modifier = Modifier.fillMaxWidth(),
              shape = RoundedCornerShape(12.dp),
              color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
            ) {
              Row(
                modifier = Modifier.padding(8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
              ) {
                Box(
                  modifier = Modifier
                    .size(52.dp)
                    .clip(RoundedCornerShape(10.dp))
                ) {
                  AsyncImage(
                    model = media.signedUrl,
                    contentDescription = "Uploaded household photo (${media.spaceTag})",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.size(52.dp)
                  )
                }
                Column(modifier = Modifier.weight(1f)) {
                  Text(
                    text = media.spaceTag.uppercase(),
                    style = MaterialTheme.typography.labelSmall.copy(
                      color = MaterialTheme.colorScheme.primary,
                      fontWeight = FontWeight.ExtraBold
                    )
                  )
                  Text(
                    text = media.storagePath,
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                  )
                  Text(
                    text = "Private Signed URL • ${media.uploadedAtLabel}",
                    style = MaterialTheme.typography.labelSmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
                  )
                }
              }
            }
          }
        }
      }
    }
  }
}
