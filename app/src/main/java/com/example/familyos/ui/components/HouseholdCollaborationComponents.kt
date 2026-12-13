package com.example.familyos.ui.components

import android.app.Activity
import android.content.Context
import android.util.Log
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Login
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.layout.ContentScale
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import coil.compose.AsyncImage
import com.example.familyos.domain.FoodPhotoProvider
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import androidx.credentials.exceptions.NoCredentialException
import com.example.R
import com.example.familyos.domain.LocalAccountSummary
import com.example.familyos.model.AppBrandingConfig
import com.example.familyos.model.AuthSessionState
import com.example.familyos.model.FamilyMember
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.auth
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

/**
 * Reactive Flow wrapper for FirebaseAuth.AuthStateListener so UI and ViewModels
 * stay synchronized on sign-in, silent restoration, account switch, or sign-out.
 */
fun FirebaseAuth.authStateFlow(): Flow<FirebaseUser?> = callbackFlow {
  val listener = FirebaseAuth.AuthStateListener { firebaseAuth ->
    trySend(firebaseAuth.currentUser)
  }
  addAuthStateListener(listener)
  awaitClose { removeAuthStateListener(listener) }
}

/**
 * Jetpack CredentialManager + Firebase Auth helper following the official Google Sign-In pattern:
 * - Interactive button flow uses GetSignInWithGoogleOption (1 option per request)
 * - Silent auto sign-in uses GetGoogleIdOption (1 option per request)
 * - Uses R.string.default_web_client_id generated by google-services plugin
 * - Wraps credential clearing & sign-out inside NonCancellable and cancels Firestore listeners first
 */
object GoogleHouseholdAuthManager {

  suspend fun signInInteractive(
    context: Context,
    onSuccess: (FirebaseUser) -> Unit,
    onCancelled: () -> Unit = {},
    onError: (String) -> Unit
  ) {
    val credentialManager = CredentialManager.create(context)
    val webClientId = try {
      context.getString(R.string.default_web_client_id)
    } catch (e: Exception) {
      onError("Google Web Client ID resource not found.")
      return
    }

    val signInOption = GetSignInWithGoogleOption.Builder(serverClientId = webClientId).build()
    val request = GetCredentialRequest.Builder()
      .addCredentialOption(signInOption)
      .build()
    val credentialContext = (context as? Activity) ?: context

    try {
      val result = credentialManager.getCredential(request = request, context = credentialContext)
      val credential = result.credential
      if (credential is CustomCredential &&
        credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
      ) {
        val googleIdTokenCredential = GoogleIdTokenCredential.createFrom(credential.data)
        val firebaseCred = GoogleAuthProvider.getCredential(googleIdTokenCredential.idToken, null)
        val authResult = Firebase.auth.signInWithCredential(firebaseCred).await()
        authResult.user?.let { onSuccess(it) } ?: onError("Sign-in succeeded without user profile.")
      } else {
        onError("Unexpected credential type returned.")
      }
    } catch (e: GetCredentialCancellationException) {
      Log.w("Auth", "Google Sign-In cancelled or dismissed: ${e.message}", e)
      onCancelled()
    } catch (e: NoCredentialException) {
      Log.w("Auth", "No Google account on device", e)
      onError("No Google account is signed in on this device. Add a Google account in device Settings to sync across phones.")
    } catch (e: GetCredentialException) {
      Log.e("Auth", "CredentialManager failure", e)
      onError(e.localizedMessage ?: "Google Sign-In failed.")
    } catch (e: kotlinx.coroutines.CancellationException) {
      throw e
    } catch (e: Exception) {
      Log.e("Auth", "Firebase signInWithCredential failure", e)
      onError(e.localizedMessage ?: "Cloud authentication failed.")
    }
  }

  suspend fun trySilentAutoSignIn(
    context: Context,
    onUnauthenticated: () -> Unit = {},
    onSuccess: (FirebaseUser) -> Unit
  ) {
    val existing = Firebase.auth.currentUser
    if (existing != null) {
      onSuccess(existing)
      return
    }
    val credentialManager = CredentialManager.create(context)
    val webClientId = try {
      context.getString(R.string.default_web_client_id)
    } catch (_: Exception) {
      onUnauthenticated()
      return
    }

    val googleIdOption = GetGoogleIdOption.Builder()
      .setServerClientId(webClientId)
      .setFilterByAuthorizedAccounts(true)
      .setAutoSelectEnabled(true)
      .build()

    val request = GetCredentialRequest.Builder()
      .addCredentialOption(googleIdOption)
      .build()

    val credentialContext = (context as? Activity) ?: context
    try {
      val result = credentialManager.getCredential(request = request, context = credentialContext)
      val credential = result.credential
      if (credential is CustomCredential &&
        credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
      ) {
        val googleIdTokenCredential = GoogleIdTokenCredential.createFrom(credential.data)
        val firebaseCred = GoogleAuthProvider.getCredential(googleIdTokenCredential.idToken, null)
        val authResult = Firebase.auth.signInWithCredential(firebaseCred).await()
        val signedInUser = authResult.user
        if (signedInUser != null) {
          onSuccess(signedInUser)
        } else {
          onUnauthenticated()
        }
      } else {
        onUnauthenticated()
      }
    } catch (e: kotlinx.coroutines.CancellationException) {
      throw e
    } catch (_: Exception) {
      onUnauthenticated()
    }
  }

  suspend fun signOut(
    context: Context,
    onBeforeSignOut: () -> Unit = {},
    onSignedOut: () -> Unit = {}
  ) {
    withContext(NonCancellable) {
      runCatching { onBeforeSignOut() }
      try {
        val credentialManager = CredentialManager.create(context)
        credentialManager.clearCredentialState(ClearCredentialStateRequest())
      } catch (e: Exception) {
        Log.w("Auth", "Failed to clear credential state: ${e.message}")
      } finally {
        runCatching { Firebase.auth.signOut() }
        onSignedOut()
      }
    }
  }

  suspend fun switchGoogleAccountInteractive(
    context: Context,
    onBeforeSignOut: () -> Unit = {},
    onSuccess: (FirebaseUser) -> Unit,
    onCancelled: () -> Unit = {},
    onError: (String) -> Unit
  ) {
    withContext(NonCancellable) {
      runCatching { onBeforeSignOut() }
      try {
        val credentialManager = CredentialManager.create(context)
        credentialManager.clearCredentialState(ClearCredentialStateRequest())
      } catch (e: Exception) {
        Log.w("Auth", "Failed to clear credential state before account switch: ${e.message}")
      }
    }
    signInInteractive(
      context = context,
      onSuccess = onSuccess,
      onCancelled = onCancelled,
      onError = onError
    )
  }
}

/**
 * Full-screen Welcome & Optional Sign-In Gate shown on launch (unless Guest Local Mode is remembered)
 * or re-opened anytime from Top Bar Avatar, Side Drawer, or Settings.
 */
@Composable
fun GoogleAuthGateScreen(
  initialRememberGuestOnLaunch: Boolean = false,
  isCurrentlySignedIn: Boolean = false,
  currentUserEmail: String? = null,
  currentUserPhotoUrl: String? = null,
  appBranding: AppBrandingConfig = AppBrandingConfig(),
  localAccounts: List<LocalAccountSummary> = emptyList(),
  activeLocalAccount: LocalAccountSummary? = null,
  canCreateAdminAccount: Boolean = localAccounts.isEmpty(),
  onSignedIn: (FirebaseUser) -> Unit,
  onContinueLocalGuestHousehold: (Boolean) -> Unit,
  onReturnToSignedInWorkspace: () -> Unit = {},
  onSignInLocalAccount: (
    username: String,
    password: String,
    onDone: (Result<LocalAccountSummary>) -> Unit
  ) -> Unit = { _, _, cb -> cb(Result.failure(IllegalStateException("Account service unavailable"))) },
  onCreateLocalAccount: (
    displayName: String,
    username: String,
    password: String,
    confirmPassword: String,
    role: String,
    requestedAdmin: Boolean,
    avatarPhotoUri: String,
    onDone: (Result<LocalAccountSummary>) -> Unit
  ) -> Unit = { _, _, _, _, _, _, _, cb -> cb(Result.failure(IllegalStateException("Account service unavailable"))) },
  onSignOutLocalAccount: () -> Unit = {},
  onShowMessage: (String) -> Unit
) {
  val context = LocalContext.current
  val scope = rememberCoroutineScope()
  val metrics = rememberResponsiveMetrics()
  var isSigningIn by remember { mutableStateOf(false) }
  var errorText by remember { mutableStateOf<String?>(null) }
  var rememberGuestChoice by remember(initialRememberGuestOnLaunch) {
    mutableStateOf(initialRememberGuestOnLaunch)
  }

  Box(
    modifier = Modifier
      .fillMaxSize()
      .background(
        Brush.verticalGradient(
          colors = listOf(
            com.example.ui.theme.moodHeroDeepSurface(),
            com.example.ui.theme.moodHeroSurface(),
            com.example.ui.theme.moodHeroSoftSurface()
          )
        )
      )
      .windowInsetsPadding(WindowInsets.safeDrawing)
      .imePadding()
      .padding(horizontal = metrics.horizontalPadding, vertical = 16.dp),
    contentAlignment = Alignment.Center
  ) {
    Card(
      modifier = Modifier
        .widthIn(max = 520.dp)
        .fillMaxWidth()
        .verticalScroll(rememberScrollState()),
      shape = RoundedCornerShape(26.dp),
      colors = CardDefaults.cardColors(containerColor = com.example.ui.theme.moodHeroDeepSurface()),
      border = BorderStroke(1.dp, com.example.ui.theme.moodHeroAccent().copy(alpha = 0.28f)),
      elevation = CardDefaults.cardElevation(defaultElevation = 8.dp)
    ) {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = metrics.dialogInnerPadding + 8.dp, vertical = 26.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp)
      ) {
        AppBrandLogo(
          branding = appBranding,
          size = 68.dp,
          containerColor = com.example.ui.theme.moodHeroSurface(),
          accentColor = com.example.ui.theme.moodHeroAccent(),
          borderColor = com.example.ui.theme.moodHeroAccent(),
          contentDescription = appBranding.effectiveAppName,
          modifier = Modifier.testTag("auth_gate_brand_logo")
        )

        Column(
          horizontalAlignment = Alignment.CenterHorizontally,
          verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
          Text(
            text = "Welcome to ${appBranding.effectiveAppName}",
            style = MaterialTheme.typography.headlineMedium.copy(
              color = com.example.ui.theme.moodHeroInk()
            ),
            textAlign = TextAlign.Center
          )
          Text(
            text = "${appBranding.effectiveTagline} — plan weekly family meals, chores, wardrobe & shelf care together across devices.",
            style = MaterialTheme.typography.bodyMedium.copy(
              color = com.example.ui.theme.moodHeroInk().copy(alpha = 0.78f),
              lineHeight = 21.sp
            ),
            textAlign = TextAlign.Center
          )
        }

        // Key Benefit Highlights
        Column(
          modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(com.example.ui.theme.moodHeroSurface().copy(alpha = 0.72f))
            .border(1.dp, com.example.ui.theme.moodHeroAccent().copy(alpha = 0.22f), RoundedCornerShape(16.dp))
            .padding(14.dp),
          verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
          AuthBenefitRow(
            icon = Icons.Default.CloudDone,
            tint = com.example.ui.theme.moodHeroAccent(),
            title = "Live Family Kitchen Sync",
            subtitle = "Sign in with Google to create or join a family with a unique code"
          )
          AuthBenefitRow(
            icon = Icons.Default.PhoneAndroid,
            tint = com.example.ui.theme.moodHeroAccentSoft(),
            title = "Private Guest Kitchen Mode",
            subtitle = "Keep recipes, meal calendar & pantry 100% on-device without sign-in"
          )
          AuthBenefitRow(
            icon = Icons.Default.Lock,
            tint = com.example.ui.theme.moodHeroAccentSoft(),
            title = "Switch or Sign Out Anytime",
            subtitle = "Keep or clear local device data cleanly whenever you sign out"
          )
        }

        if (activeLocalAccount != null) {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .clip(RoundedCornerShape(12.dp))
              .background(com.example.ui.theme.moodHeroSoftSurface().copy(alpha = 0.75f))
              .border(1.dp, com.example.ui.theme.moodHeroAccent().copy(alpha = 0.6f), RoundedCornerShape(12.dp))
              .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
          ) {
            MemberAvatarDot(
              name = activeLocalAccount.displayName,
              colorHex = "#4A66F5",
              size = 36.dp,
              photoUri = activeLocalAccount.avatarPhotoUri
            )
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = "Signed in: ${activeLocalAccount.displayName} (@${activeLocalAccount.username})",
                style = MaterialTheme.typography.labelMedium.copy(
                  color = com.example.ui.theme.moodHeroInk(),
                  fontWeight = FontWeight.Bold
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
              )
              Text(
                text = if (activeLocalAccount.isAdmin) "${activeLocalAccount.role} • Household Admin" else activeLocalAccount.role,
                style = MaterialTheme.typography.labelSmall.copy(
                  color = com.example.ui.theme.moodHeroAccentSoft()
                )
              )
            }
            TextButton(
              onClick = onReturnToSignedInWorkspace,
              modifier = Modifier
                .heightIn(min = 48.dp)
                .testTag("btn_return_local_workspace")
            ) {
              Text("Open", color = com.example.ui.theme.moodHeroAccentSoft(), fontWeight = FontWeight.ExtraBold)
            }
            TextButton(
              onClick = onSignOutLocalAccount,
              modifier = Modifier
                .heightIn(min = 48.dp)
                .testTag("btn_gate_local_sign_out")
            ) {
              Text("Sign Out", color = Color(0xFFFCA5A5), fontWeight = FontWeight.Bold)
            }
          }
        }

        if (isCurrentlySignedIn && !currentUserEmail.isNullOrBlank()) {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .clip(RoundedCornerShape(12.dp))
              .background(com.example.ui.theme.moodHeroSoftSurface().copy(alpha = 0.75f))
              .border(1.dp, com.example.ui.theme.moodHeroAccent().copy(alpha = 0.6f), RoundedCornerShape(12.dp))
              .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
          ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
              MemberAvatarDot(
                name = currentUserEmail,
                colorHex = "#10B981",
                size = 34.dp,
                photoUri = currentUserPhotoUrl
              )
              Spacer(modifier = Modifier.width(8.dp))
              Text(
                text = "Active Google session: $currentUserEmail",
                style = MaterialTheme.typography.labelMedium.copy(
                  color = com.example.ui.theme.moodHeroInk(),
                  fontWeight = FontWeight.Bold
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
              )
            }
            TextButton(
              onClick = onReturnToSignedInWorkspace,
              modifier = Modifier.testTag("btn_return_to_signed_in_workspace")
            ) {
              Text("Open App", color = com.example.ui.theme.moodHeroAccentSoft(), fontWeight = FontWeight.ExtraBold)
            }
          }
        }

        // Local Account Sign In & Create Account Panel
        LocalAccountAuthPanel(
          existingAccounts = localAccounts,
          canCreateAdminAccount = canCreateAdminAccount,
          isDarkHeroSurface = true,
          onSignInLocalAccount = onSignInLocalAccount,
          onCreateLocalAccount = onCreateLocalAccount
        )

        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
          HorizontalDivider(
            modifier = Modifier.weight(1f),
            color = com.example.ui.theme.moodHeroInk().copy(alpha = 0.2f)
          )
          Text(
            text = "OR CLOUD SYNC",
            style = MaterialTheme.typography.labelSmall.copy(
              color = com.example.ui.theme.moodHeroInk().copy(alpha = 0.65f),
              fontWeight = FontWeight.Bold,
              letterSpacing = 0.8.sp
            )
          )
          HorizontalDivider(
            modifier = Modifier.weight(1f),
            color = com.example.ui.theme.moodHeroInk().copy(alpha = 0.2f)
          )
        }

        errorText?.let { err ->
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .clip(RoundedCornerShape(12.dp))
              .background(Color(0xFF7F1D1D).copy(alpha = 0.45f))
              .border(1.dp, Color(0xFFFCA5A5), RoundedCornerShape(12.dp))
              .padding(10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
          ) {
            Text(
              text = err,
              style = MaterialTheme.typography.labelSmall.copy(
                color = Color(0xFFFECACA),
                fontWeight = FontWeight.Bold
              ),
              modifier = Modifier.weight(1f)
            )
            TextButton(onClick = { errorText = null }) {
              Text("Dismiss", color = Color.White, fontSize = 11.sp)
            }
          }
        }

        // Primary Google Sign-In CTA
        Button(
          onClick = {
            if (!isSigningIn) {
              isSigningIn = true
              errorText = null
              scope.launch {
                GoogleHouseholdAuthManager.signInInteractive(
                  context = context,
                  onSuccess = { user ->
                    isSigningIn = false
                    onSignedIn(user)
                  },
                  onCancelled = {
                    isSigningIn = false
                  },
                  onError = { err ->
                    isSigningIn = false
                    errorText = err
                    onShowMessage(err)
                  }
                )
              }
            }
          },
          enabled = !isSigningIn,
          modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 50.dp)
            .testTag("btn_google_sign_in"),
          shape = RoundedCornerShape(16.dp),
          colors = ButtonDefaults.buttonColors(
            containerColor = com.example.ui.theme.moodHeroAccent(),
            contentColor = com.example.ui.theme.moodHeroOnAccent()
          )
        ) {
          if (isSigningIn) {
            CircularProgressIndicator(
              modifier = Modifier.size(20.dp),
              color = com.example.ui.theme.moodHeroOnAccent(),
              strokeWidth = 2.5.dp
            )
            Spacer(modifier = Modifier.width(10.dp))
            Text(
              text = "Connecting Google Account...",
              style = MaterialTheme.typography.titleSmall.copy(
                color = com.example.ui.theme.moodHeroOnAccent(),
                fontWeight = FontWeight.Bold
              )
            )
          } else {
            Icon(
              Icons.AutoMirrored.Filled.Login,
              contentDescription = null,
              tint = com.example.ui.theme.moodHeroOnAccent(),
              modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
              text = if (isCurrentlySignedIn) "Switch Google Account" else "Sign in with Google",
              style = MaterialTheme.typography.titleSmall.copy(
                color = com.example.ui.theme.moodHeroOnAccent(),
                fontWeight = FontWeight.Bold
              )
            )
          }
        }

        // Secondary Guest Local Mode CTA
        if (!isCurrentlySignedIn && activeLocalAccount == null) {
          OutlinedButton(
            onClick = { onContinueLocalGuestHousehold(rememberGuestChoice) },
            modifier = Modifier
              .fillMaxWidth()
              .heightIn(min = 48.dp)
              .testTag("btn_continue_household_workspace"),
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.dp, com.example.ui.theme.moodHeroAccent().copy(alpha = 0.35f)),
            colors = ButtonDefaults.outlinedButtonColors(contentColor = com.example.ui.theme.moodHeroInk())
          ) {
            Icon(
              Icons.Default.PhoneAndroid,
              contentDescription = null,
              tint = com.example.ui.theme.moodHeroAccentSoft(),
              modifier = Modifier.size(17.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
              text = "Continue in Guest Local Mode",
              style = MaterialTheme.typography.titleSmall.copy(
                color = com.example.ui.theme.moodHeroInk(),
                fontWeight = FontWeight.Bold
              )
            )
          }

          Row(
            modifier = Modifier
              .fillMaxWidth()
              .clip(RoundedCornerShape(10.dp))
              .clickable { rememberGuestChoice = !rememberGuestChoice }
              .padding(horizontal = 4.dp, vertical = 2.dp)
              .testTag("toggle_remember_guest_mode"),
            verticalAlignment = Alignment.CenterVertically
          ) {
            Checkbox(
              checked = rememberGuestChoice,
              onCheckedChange = { rememberGuestChoice = it },
              colors = CheckboxDefaults.colors(
                checkedColor = com.example.ui.theme.moodHeroAccent(),
                uncheckedColor = com.example.ui.theme.moodHeroInk().copy(alpha = 0.65f),
                checkmarkColor = com.example.ui.theme.moodHeroOnAccent()
              )
            )
            Text(
              text = "Remember Guest Local Mode on launch (sign in anytime from top bar, menu, or Settings)",
              style = MaterialTheme.typography.labelSmall.copy(
                color = com.example.ui.theme.moodHeroInk().copy(alpha = 0.72f),
                fontSize = 11.sp
              )
            )
          }
        }
      }
    }
  }
}

@Composable
private fun AuthBenefitRow(
  icon: androidx.compose.ui.graphics.vector.ImageVector,
  tint: Color,
  title: String,
  subtitle: String
) {
  Row(
    modifier = Modifier.fillMaxWidth(),
    verticalAlignment = Alignment.CenterVertically
  ) {
    Box(
      modifier = Modifier
        .size(32.dp)
        .clip(RoundedCornerShape(9.dp))
        .background(tint.copy(alpha = 0.16f)),
      contentAlignment = Alignment.Center
    ) {
      Icon(
        imageVector = icon,
        contentDescription = null,
        tint = tint,
        modifier = Modifier.size(17.dp)
      )
    }
    Spacer(modifier = Modifier.width(10.dp))
    Column(modifier = Modifier.weight(1f)) {
      Text(
        text = title,
        style = MaterialTheme.typography.labelMedium.copy(
          color = Color.White,
          fontWeight = FontWeight.ExtraBold
        )
      )
      Text(
        text = subtitle,
        style = MaterialTheme.typography.labelSmall.copy(
          color = Color(0xFF94A3B8),
          fontSize = 10.5.sp
        )
      )
    }
  }
}

/**
 * Account & Session Quick Sheet opened from the Top Bar Account Avatar button.
 * Lets users inspect their current account or Guest Local state, sign in/switch Google accounts,
 * open the Household Collaboration Hub, open the Welcome Sign-In screen, or trigger Sign Out.
 */
@Composable
fun AccountSessionDialog(
  authSessionState: AuthSessionState,
  householdName: String,
  householdInviteCode: String,
  syncStatus: String,
  activePersonName: String,
  activeLocalAccount: LocalAccountSummary? = null,
  localAccounts: List<LocalAccountSummary> = emptyList(),
  canCreateAdminAccount: Boolean = localAccounts.isEmpty(),
  customAccountAvatarUri: String = "",
  onUpdateProfilePhoto: (String) -> Unit = {},
  onGoogleSignedIn: (FirebaseUser) -> Unit,
  onOpenSignInScreen: () -> Unit,
  onOpenCollaborationHub: () -> Unit,
  onSyncNow: () -> Unit,
  onRequestSignOut: () -> Unit,
  onBeforeAccountSwitch: () -> Unit,
  onSignInLocalAccount: (
    username: String,
    password: String,
    onDone: (Result<LocalAccountSummary>) -> Unit
  ) -> Unit = { _, _, cb -> cb(Result.failure(IllegalStateException("Unavailable"))) },
  onCreateLocalAccount: (
    displayName: String,
    username: String,
    password: String,
    confirmPassword: String,
    role: String,
    requestedAdmin: Boolean,
    avatarPhotoUri: String,
    onDone: (Result<LocalAccountSummary>) -> Unit
  ) -> Unit = { _, _, _, _, _, _, _, cb -> cb(Result.failure(IllegalStateException("Unavailable"))) },
  onSignOutLocalAccount: () -> Unit = {},
  onShowMessage: (String) -> Unit,
  onDismiss: () -> Unit
) {
  val context = LocalContext.current
  val scope = rememberCoroutineScope()
  val metrics = rememberResponsiveMetrics()
  var isAuthBusy by remember { mutableStateOf(false) }
  var showLocalAuthForm by remember { mutableStateOf(false) }

  val profilePhotoPickerLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.PickVisualMedia()
  ) { uri ->
    if (uri != null) {
      val internalUri = FoodPhotoProvider.copyProfileAvatarToInternalStorage(context, uri)
      if (internalUri.isNotBlank()) {
        onUpdateProfilePhoto(internalUri)
      }
    }
  }

  val signedIn = authSessionState as? AuthSessionState.SignedIn
  val localAuth = authSessionState as? AuthSessionState.LocalAccountSignedIn
  val resolvedLocalDisplayName = activeLocalAccount?.displayName ?: localAuth?.displayName
  val resolvedLocalUsername = activeLocalAccount?.username ?: localAuth?.username
  val resolvedLocalRole = activeLocalAccount?.role ?: localAuth?.role
  val resolvedLocalIsAdmin = activeLocalAccount?.isAdmin ?: localAuth?.isAdmin ?: false
  val isSignedIn = signedIn != null
  val hasAnyAccount = isSignedIn || resolvedLocalDisplayName != null
  val googlePhotoUrl = signedIn?.photoUrl?.takeIf { it.isNotBlank() }
  val localPhotoUri = (activeLocalAccount?.avatarPhotoUri ?: localAuth?.avatarPhotoUri)?.takeIf { it.isNotBlank() }
  val customOverrideUri = customAccountAvatarUri.takeIf { it.isNotBlank() }
  val resolvedAvatarPhotoUri = when {
    isSignedIn -> customOverrideUri ?: googlePhotoUrl
    resolvedLocalUsername != null -> localPhotoUri
    else -> customOverrideUri
  }
  val headerTitle = signedIn?.displayName ?: resolvedLocalDisplayName ?: "Account & Cloud Sync"
  val headerSubtitle = when {
    isSignedIn -> "Cloud Synced • $householdInviteCode"
    resolvedLocalUsername != null -> "@$resolvedLocalUsername • ${if (resolvedLocalIsAdmin) "Admin" else resolvedLocalRole ?: "Member"}"
    else -> "Guest Local Mode"
  }

  AdaptiveFormDialog(
    onDismissRequest = onDismiss,
    title = headerTitle,
    subtitle = headerSubtitle,
    footer = {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        TextButton(
          onClick = {
            onDismiss()
            onOpenCollaborationHub()
          },
          modifier = Modifier
            .heightIn(min = 48.dp)
            .testTag("account_sheet_open_collab_btn")
        ) {
          Text("Manage Household Hub", fontWeight = FontWeight.Bold)
        }
        TextButton(
          onClick = onDismiss,
          modifier = Modifier.heightIn(min = 48.dp)
        ) {
          Text("Close", fontWeight = FontWeight.Bold)
        }
      }
    }
  ) {
        // Profile Header Card with interactive Profile Picture Upload / Override
        Column(
          modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(if (hasAnyAccount) com.example.ui.theme.moodHeroSurface() else MaterialTheme.colorScheme.surfaceVariant)
            .padding(14.dp),
          verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
          ) {
            val initialChar = (signedIn?.displayName?.firstOrNull()
              ?: resolvedLocalDisplayName?.firstOrNull()
              ?: signedIn?.email?.firstOrNull()
              ?: activePersonName.firstOrNull()
              ?: 'G').uppercaseChar().toString()
            Box(
              modifier = Modifier
                .size(56.dp)
                .clickable {
                  profilePhotoPickerLauncher.launch(
                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                  )
                }
                .testTag("account_sheet_avatar_box"),
              contentAlignment = Alignment.Center
            ) {
              Box(
                modifier = Modifier
                  .size(54.dp)
                  .clip(CircleShape)
                  .background(if (hasAnyAccount) com.example.ui.theme.moodHeroSoftSurface() else MaterialTheme.colorScheme.primaryContainer)
                  .border(
                    width = 1.5.dp,
                    color = com.example.ui.theme.moodHeroAccent(),
                    shape = CircleShape
                  ),
                contentAlignment = Alignment.Center
              ) {
                if (hasAnyAccount) {
                  Text(
                    text = initialChar,
                    style = MaterialTheme.typography.titleLarge.copy(
                      color = Color.White,
                      fontWeight = FontWeight.ExtraBold
                    )
                  )
                } else {
                  Icon(
                    Icons.Default.AccountCircle,
                    contentDescription = "Guest Local Mode",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(32.dp)
                  )
                }
                if (!resolvedAvatarPhotoUri.isNullOrBlank()) {
                  AsyncImage(
                    model = resolvedAvatarPhotoUri,
                    contentDescription = "Account profile picture",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                      .fillMaxSize()
                      .clip(CircleShape)
                  )
                }
              }
              Box(
                modifier = Modifier
                  .align(Alignment.BottomEnd)
                  .size(20.dp)
                  .clip(CircleShape)
                  .background(com.example.ui.theme.moodHeroAccent())
                  .border(1.dp, Color.White, CircleShape),
                contentAlignment = Alignment.Center
              ) {
                Icon(
                  imageVector = Icons.Default.PhotoCamera,
                  contentDescription = "Change profile picture",
                  tint = com.example.ui.theme.moodHeroOnAccent(),
                  modifier = Modifier.size(12.dp)
                )
              }
            }

            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = signedIn?.displayName ?: resolvedLocalDisplayName ?: "Guest Local Mode",
                style = MaterialTheme.typography.titleMedium.copy(
                  color = if (hasAnyAccount) Color.White else MaterialTheme.colorScheme.onSurface,
                  fontWeight = FontWeight.ExtraBold
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
              )
              Text(
                text = signedIn?.email
                  ?: resolvedLocalUsername?.let { "@$it • ${if (resolvedLocalIsAdmin) "Household Admin" else resolvedLocalRole ?: "Member"}" }
                  ?: "On-device kitchen storage (no account linked)",
                style = MaterialTheme.typography.labelSmall.copy(
                  color = if (hasAnyAccount) Color(0xFFCBD5E1) else MaterialTheme.colorScheme.onSurfaceVariant
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
              )
              Spacer(modifier = Modifier.height(4.dp))
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
              ) {
                Icon(
                  imageVector = if (isSignedIn) Icons.Default.CloudDone else Icons.Default.CloudOff,
                  contentDescription = null,
                  tint = if (isSignedIn) Color(0xFF34D399) else Color(0xFFF59E0B),
                  modifier = Modifier.size(13.dp)
                )
                Text(
                  text = when {
                    isSignedIn -> "Cloud Synced • $householdInviteCode"
                    resolvedLocalUsername != null -> "Personal Account • Link Google for Cloud Sync"
                    else -> "Local Only • Create Account or Sign In"
                  },
                  style = MaterialTheme.typography.labelSmall.copy(
                    color = if (isSignedIn) Color(0xFF6EE7B7) else if (hasAnyAccount) Color(0xFFFDE68A) else MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold,
                    fontSize = 10.5.sp
                  )
                )
              }
            }
          }

          // Profile Picture Upload / Override / Reset Bar
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
          ) {
            OutlinedButton(
              onClick = {
                profilePhotoPickerLauncher.launch(
                  PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                )
              },
              modifier = Modifier
                .weight(1f)
                .heightIn(min = 48.dp)
                .testTag("account_sheet_change_photo_btn"),
              shape = RoundedCornerShape(10.dp),
              border = BorderStroke(
                1.dp,
                if (hasAnyAccount) com.example.ui.theme.moodHeroAccent().copy(alpha = 0.55f)
                else MaterialTheme.colorScheme.outline
              ),
              colors = ButtonDefaults.outlinedButtonColors(
                contentColor = if (hasAnyAccount) Color.White else MaterialTheme.colorScheme.onSurface
              )
            ) {
              Icon(
                imageVector = Icons.Default.PhotoCamera,
                contentDescription = null,
                modifier = Modifier.size(16.dp)
              )
              Spacer(modifier = Modifier.width(6.dp))
              Text(
                text = if (!resolvedAvatarPhotoUri.isNullOrBlank()) "Change Profile Photo" else "Upload Profile Photo",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold
              )
            }

            if (isSignedIn && customOverrideUri != null && googlePhotoUrl != null) {
              TextButton(
                onClick = { onUpdateProfilePhoto("") },
                modifier = Modifier
                  .heightIn(min = 48.dp)
                  .testTag("account_sheet_use_google_photo_btn")
              ) {
                Icon(
                  imageVector = Icons.Default.Restore,
                  contentDescription = null,
                  tint = Color(0xFF93C5FD),
                  modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                  text = "Use Google Photo",
                  style = MaterialTheme.typography.labelMedium,
                  color = Color(0xFF93C5FD),
                  fontWeight = FontWeight.Bold
                )
              }
            } else if (!resolvedAvatarPhotoUri.isNullOrBlank() && (!isSignedIn || customOverrideUri != null)) {
              TextButton(
                onClick = { onUpdateProfilePhoto("") },
                modifier = Modifier
                  .heightIn(min = 48.dp)
                  .testTag("account_sheet_remove_photo_btn")
              ) {
                Text(
                  text = "Remove Photo",
                  style = MaterialTheme.typography.labelMedium,
                  color = if (hasAnyAccount) Color(0xFFFCA5A5) else MaterialTheme.colorScheme.error,
                  fontWeight = FontWeight.SemiBold
                )
              }
            }
          }
        }

        // Household & Active Person Summary
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f))
            .padding(horizontal = 12.dp, vertical = 10.dp),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = "$householdName ($householdInviteCode)",
              style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
              maxLines = 1,
              overflow = TextOverflow.Ellipsis
            )
            Text(
              text = "Active User: $activePersonName • $syncStatus",
              style = MaterialTheme.typography.labelSmall.copy(
                color = MaterialTheme.colorScheme.onSurfaceVariant
              ),
              maxLines = 1,
              overflow = TextOverflow.Ellipsis
            )
          }
        }

        if (!isSignedIn) {
          OutlinedButton(
            onClick = { showLocalAuthForm = !showLocalAuthForm },
            modifier = Modifier
              .fillMaxWidth()
              .heightIn(min = 48.dp)
              .testTag("account_sheet_toggle_local_auth"),
            shape = RoundedCornerShape(12.dp)
          ) {
            Icon(Icons.Default.PersonAdd, contentDescription = null, modifier = Modifier.size(17.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text(
              text = if (showLocalAuthForm) "Hide Local Account Form" else "Create / Switch Personal Account",
              fontWeight = FontWeight.Bold
            )
          }

          if (showLocalAuthForm) {
            LocalAccountAuthPanel(
              existingAccounts = localAccounts,
              canCreateAdminAccount = canCreateAdminAccount,
              isDarkHeroSurface = false,
              onSignInLocalAccount = onSignInLocalAccount,
              onCreateLocalAccount = onCreateLocalAccount,
              onAuthenticated = { showLocalAuthForm = false }
            )
          }

          if (resolvedLocalUsername != null) {
            OutlinedButton(
              onClick = {
                onSignOutLocalAccount()
                onDismiss()
              },
              modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .testTag("account_sheet_local_sign_out_btn"),
              shape = RoundedCornerShape(12.dp),
              border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.65f))
            ) {
              Icon(
                Icons.AutoMirrored.Filled.Logout,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.error,
                modifier = Modifier.size(17.dp)
              )
              Spacer(modifier = Modifier.width(8.dp))
              Text(
                text = "Sign Out Personal Account",
                color = MaterialTheme.colorScheme.error,
                fontWeight = FontWeight.ExtraBold
              )
            }
          }

          Button(
            onClick = {
              if (!isAuthBusy) {
                isAuthBusy = true
                scope.launch {
                  GoogleHouseholdAuthManager.signInInteractive(
                    context = context,
                    onSuccess = { user ->
                      isAuthBusy = false
                      onGoogleSignedIn(user)
                      onDismiss()
                    },
                    onCancelled = {
                      isAuthBusy = false
                    },
                    onError = { err ->
                      isAuthBusy = false
                      onShowMessage(err)
                    }
                  )
                }
              }
            },
            enabled = !isAuthBusy,
            modifier = Modifier
              .fillMaxWidth()
              .heightIn(min = 48.dp)
              .testTag("account_sheet_google_sign_in_btn"),
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.buttonColors(
              containerColor = com.example.ui.theme.moodHeroSurface(),
              contentColor = com.example.ui.theme.moodHeroInk()
            )
          ) {
            if (isAuthBusy) {
              CircularProgressIndicator(
                modifier = Modifier.size(18.dp),
                color = com.example.ui.theme.moodHeroInk(),
                strokeWidth = 2.dp
              )
              Spacer(modifier = Modifier.width(8.dp))
            } else {
              Icon(Icons.AutoMirrored.Filled.Login, contentDescription = null, modifier = Modifier.size(18.dp))
              Spacer(modifier = Modifier.width(8.dp))
            }
            Text(
              text = if (isAuthBusy) "Connecting Google Account..." else "Sign in with Google",
              fontWeight = FontWeight.ExtraBold
            )
          }

          OutlinedButton(
            onClick = {
              onDismiss()
              onOpenSignInScreen()
            },
            modifier = Modifier
              .fillMaxWidth()
              .heightIn(min = 48.dp)
              .testTag("account_sheet_open_welcome_btn"),
            shape = RoundedCornerShape(12.dp)
          ) {
            Icon(Icons.Default.Group, contentDescription = null, modifier = Modifier.size(17.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text("Open Sign-In Welcome Screen", fontWeight = FontWeight.Bold)
          }
        } else {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
          ) {
            Button(
              onClick = {
                onSyncNow()
                onDismiss()
              },
              modifier = Modifier
                .weight(1f)
                .heightIn(min = 48.dp)
                .testTag("account_sheet_sync_now_btn"),
              shape = RoundedCornerShape(12.dp),
              colors = ButtonDefaults.buttonColors(
                containerColor = com.example.ui.theme.moodHeroSurface(),
                contentColor = com.example.ui.theme.moodHeroInk()
              )
            ) {
              Icon(Icons.Default.Sync, contentDescription = null, modifier = Modifier.size(16.dp))
              Spacer(modifier = Modifier.width(6.dp))
              Text("Sync Now", fontWeight = FontWeight.Bold)
            }

            OutlinedButton(
              onClick = {
                if (!isAuthBusy) {
                  isAuthBusy = true
                  scope.launch {
                    GoogleHouseholdAuthManager.switchGoogleAccountInteractive(
                      context = context,
                      onBeforeSignOut = onBeforeAccountSwitch,
                      onSuccess = { user ->
                        isAuthBusy = false
                        onGoogleSignedIn(user)
                        onDismiss()
                      },
                      onCancelled = {
                        isAuthBusy = false
                      },
                      onError = { err ->
                        isAuthBusy = false
                        onShowMessage(err)
                      }
                    )
                  }
                }
              },
              enabled = !isAuthBusy,
              modifier = Modifier
                .weight(1f)
                .heightIn(min = 48.dp)
                .testTag("account_sheet_switch_account_btn"),
              shape = RoundedCornerShape(12.dp)
            ) {
              Icon(Icons.Default.SwapHoriz, contentDescription = null, modifier = Modifier.size(16.dp))
              Spacer(modifier = Modifier.width(6.dp))
              Text("Switch", fontWeight = FontWeight.Bold)
            }
          }

          OutlinedButton(
            onClick = {
              onDismiss()
              onRequestSignOut()
            },
            modifier = Modifier
              .fillMaxWidth()
              .heightIn(min = 48.dp)
              .testTag("account_sheet_sign_out_btn"),
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.65f))
          ) {
            Icon(
              Icons.AutoMirrored.Filled.Logout,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.error,
              modifier = Modifier.size(17.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
              text = "Sign Out",
              color = MaterialTheme.colorScheme.error,
              fontWeight = FontWeight.ExtraBold
            )
          }
        }
  }
}

/**
 * Streamlined confirmation prompt shown whenever the user taps Sign Out from Top Bar, Side Drawer,
 * Settings, or Household Collaboration Hub. Local device data is always kept automatically by
 * default; users who wish to clear their own local device storage can do so in General Settings.
 */
@Composable
fun SignOutConfirmationDialog(
  currentUserEmail: String?,
  isSigningOut: Boolean = false,
  onConfirmSignOut: () -> Unit,
  onDismiss: () -> Unit
) {
  SafeAreaDialogHost(
    onDismissRequest = { if (!isSigningOut) onDismiss() },
    dismissOnBackPress = !isSigningOut,
    dismissOnClickOutside = !isSigningOut,
    backdropColor = Color.Black.copy(alpha = 0.56f),
    contentAlignment = Alignment.Center
  ) {
    Surface(
      shape = RoundedCornerShape(24.dp),
      color = MaterialTheme.colorScheme.surface,
      tonalElevation = 6.dp,
      modifier = Modifier
        .padding(horizontal = 16.dp, vertical = 12.dp)
        .widthIn(max = 440.dp)
        .fillMaxWidth()
        .heightIn(max = (maxHeight - 24.dp).coerceAtLeast(240.dp))
    ) {
      Column(modifier = Modifier.fillMaxWidth()) {
        Column(
          modifier = Modifier
            .fillMaxWidth()
            .weight(1f, fill = false)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 20.dp),
          verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
          ) {
            Icon(
              imageVector = Icons.AutoMirrored.Filled.Logout,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.primary
            )
            Text(
              text = "Sign Out of Google Cloud Sync?",
              style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold)
            )
          }

          Text(
            text = if (!currentUserEmail.isNullOrBlank()) {
              "You will disconnect $currentUserEmail from Cloud Sync on this device. Your local data stays saved automatically on this device and can be cleared anytime in General Settings."
            } else {
              "You will disconnect Cloud Sync on this device. Your local data stays saved automatically on this device and can be cleared anytime in General Settings."
            },
            style = MaterialTheme.typography.bodyMedium.copy(
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              lineHeight = 20.sp
            )
          )
        }

        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 12.dp),
          horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.End),
          verticalAlignment = Alignment.CenterVertically
        ) {
          TextButton(
            onClick = onDismiss,
            enabled = !isSigningOut,
            modifier = Modifier
              .heightIn(min = 48.dp)
              .testTag("btn_sign_out_cancel")
          ) {
            Text("Cancel", fontWeight = FontWeight.Bold)
          }

          Button(
            onClick = onConfirmSignOut,
            enabled = !isSigningOut,
            modifier = Modifier
              .heightIn(min = 48.dp)
              .testTag("btn_confirm_sign_out"),
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.buttonColors(
              containerColor = MaterialTheme.colorScheme.primary,
              contentColor = MaterialTheme.colorScheme.onPrimary
            )
          ) {
            Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null, modifier = Modifier.size(17.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text(
              text = if (isSigningOut) "Signing Out…" else "Sign Out",
              fontWeight = FontWeight.ExtraBold
            )
          }
        }
      }
    }
  }
}


/**
 * Multi-User Household Collaboration & Cloud Sync Dialog:
 * - Sign in / Sign out with Google via Jetpack CredentialManager
 * - View or copy the 6-character Household Invite Code so 2+ people on separate phones can join the same household
 * - Enter a partner's or family member's Invite Code to join their live Firestore household
 * - Switch which Household Person (e.g., Sarah, Mark, Leo, Maya) is currently active on this phone for "Added by / Bought by / Cooked by" attribution
 */
@Composable
fun HouseholdCollaborationDialog(
  currentUserEmail: String?,
  currentUserName: String?,
  householdInviteCode: String,
  householdName: String,
  syncStatus: String,
  familyMembers: List<FamilyMember>,
  activePerson: FamilyMember?,
  creatorMemberName: String = "Household Member",
  isHouseholdCreator: Boolean = true,
  actorGovernance: com.example.familyos.model.ActorGovernanceContext =
    com.example.familyos.model.ActorGovernanceContext(isFoundingCreator = isHouseholdCreator),
  creatorRestrictionReason: String = "",
  pendingJoinRequestCount: Int = 0,
  onSelectActivePerson: (FamilyMember) -> Unit,
  onOpenFamilyProfiles: () -> Unit = {},
  onOpenPermissionsStudio: () -> Unit = {},
  onOpenAdminResetDialog: (() -> Unit)? = null,
  onRegenerateFamilyCode: () -> Unit = {},
  onGoogleSignedIn: (FirebaseUser) -> Unit,
  onRequestSignOut: () -> Unit,
  onDeleteCloudAccountAndData: () -> Unit = {},
  onResetAllFamilyDataByCreator: () -> Unit = {},
  onPushLocalToCloudNow: () -> Unit,
  onDismiss: () -> Unit
) {
  val context = LocalContext.current
  val clipboard = LocalClipboardManager.current
  val scope = rememberCoroutineScope()

  var statusFeedback by remember { mutableStateOf<String?>(null) }
  var isSigningIn by remember { mutableStateOf(false) }
  var showDeleteCloudConfirm by remember { mutableStateOf(false) }
  var showResetAllDataConfirm by remember { mutableStateOf(false) }

  val metrics = rememberResponsiveMetrics()
  AdaptiveFormDialog(
    onDismissRequest = onDismiss,
    contentSpacing = metrics.sectionSpacing,
    header = {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          modifier = Modifier.weight(1f)
        ) {
          Box(
            modifier = Modifier
              .size(40.dp)
              .clip(CircleShape)
              .background(com.example.ui.theme.moodHeroSurface()),
            contentAlignment = Alignment.Center
          ) {
            Icon(
              Icons.Default.Group,
              contentDescription = null,
              tint = com.example.ui.theme.moodHeroAccent(),
              modifier = Modifier.size(22.dp)
            )
          }
          Spacer(modifier = Modifier.width(10.dp))
          Column {
            Text(
              text = "Household Sync & Members",
              style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
              maxLines = 1,
              overflow = TextOverflow.Ellipsis
            )
            Text(
              text = "Share Shopping List, Kitchen Pantry & Meals together",
              style = MaterialTheme.typography.labelSmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant),
              maxLines = 1,
              overflow = TextOverflow.Ellipsis
            )
          }
        }
      }
    },
    footer = {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.End
      ) {
        Button(
          onClick = onDismiss,
          modifier = Modifier.heightIn(min = 48.dp)
        ) {
          Text("Done", fontWeight = FontWeight.Bold)
        }
      }
    }
  ) {

        // 1. Active Person on This Phone
        Card(
          modifier = Modifier.fillMaxWidth(),
          shape = RoundedCornerShape(16.dp),
          colors = CardDefaults.cardColors(containerColor = com.example.ui.theme.moodHeroSurface())
        ) {
          Column(
            modifier = Modifier
              .fillMaxWidth()
              .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
          ) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically
            ) {
              Text(
                text = "1. Active Person Using This Phone",
                style = MaterialTheme.typography.labelMedium.copy(
                  color = com.example.ui.theme.moodHeroAccent(),
                  fontWeight = FontWeight.Bold
                )
              )
              Text(
                text = "Active: ${activePerson?.name ?: currentUserName ?: "Household Member"}${if (isHouseholdCreator) " (Creator)" else ""}",
                style = MaterialTheme.typography.labelSmall.copy(
                  color = com.example.ui.theme.moodHeroAccentSoft(),
                  fontWeight = FontWeight.Bold
                )
              )
            }

            Text(
              text = "Every grocery item you add, buy, or cook is stamped with your name so everyone in the household stays in sync.",
              style = MaterialTheme.typography.labelSmall.copy(color = com.example.ui.theme.moodHeroInk().copy(alpha = 0.8f))
            )

            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              items(familyMembers, key = { it.id }) { member ->
                val isSelected = activePerson?.id == member.id
                val fallbackSage = com.example.ui.theme.adaptiveSageAccent()
                val badgeColor = try {
                  Color(android.graphics.Color.parseColor(member.avatarColorHex))
                } catch (_: Exception) {
                  fallbackSage
                }
                Row(
                  modifier = Modifier
                    .clip(RoundedCornerShape(16.dp))
                    .background(if (isSelected) badgeColor else com.example.ui.theme.moodHeroSoftSurface())
                    .border(
                      width = 1.5.dp,
                      color = if (isSelected) com.example.ui.theme.moodHeroAccent() else badgeColor.copy(alpha = 0.5f),
                      shape = RoundedCornerShape(16.dp)
                    )
                    .clickable {
                      onSelectActivePerson(member)
                      statusFeedback = "Switched active person to ${member.name} (${member.role})"
                    }
                    .padding(horizontal = 12.dp, vertical = 7.dp)
                    .testTag("switch_active_person_${member.name}"),
                  verticalAlignment = Alignment.CenterVertically
                ) {
                  Icon(
                    Icons.Default.AccountCircle,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(15.dp)
                  )
                  Spacer(modifier = Modifier.width(6.dp))
                  Text(
                    text = "${member.name} (${member.role})",
                    style = MaterialTheme.typography.labelSmall.copy(
                      color = Color.White,
                      fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.Medium
                    )
                  )
                }
              }
            }

            Text(
              text = "Family members appear here automatically after signing in with Google, entering your unique code, and receiving creator approval.",
              style = MaterialTheme.typography.labelSmall.copy(color = Color(0xFF94A3B8))
            )
          }
        }

        // 2. Google Sign-In & Cloud Firestore Sync Across Separate Phones
        Card(
          modifier = Modifier.fillMaxWidth(),
          shape = RoundedCornerShape(14.dp),
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
        ) {
          Column(
            modifier = Modifier
              .fillMaxWidth()
              .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
          ) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically
            ) {
              Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                  if (currentUserEmail != null) Icons.Default.CloudDone else Icons.Default.CloudSync,
                  contentDescription = null,
                  tint = if (currentUserEmail != null) Color(0xFF059669) else MaterialTheme.colorScheme.primary,
                  modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Column {
                  Text(
                    text = "2. Cloud Household Sync (Google Sign-In)",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold)
                  )
                  Text(
                    text = if (currentUserEmail != null)
                      "Signed in as ${currentUserName ?: currentUserEmail} ($currentUserEmail)"
                    else
                      "Sign in with Google to sync live across 2+ separate phones",
                    style = MaterialTheme.typography.labelSmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
                  )
                }
              }
            }

            if (currentUserEmail == null) {
              Button(
                onClick = {
                  if (!isSigningIn) {
                    isSigningIn = true
                    scope.launch {
                      GoogleHouseholdAuthManager.signInInteractive(
                        context = context,
                        onSuccess = { user ->
                          isSigningIn = false
                          onGoogleSignedIn(user)
                          statusFeedback = "Connected Google account: ${user.email ?: user.displayName}"
                        },
                        onCancelled = {
                          isSigningIn = false
                        },
                        onError = { err ->
                          isSigningIn = false
                          statusFeedback = err
                        }
                      )
                    }
                  }
                },
                modifier = Modifier
                  .fillMaxWidth()
                  .testTag("dialog_google_sign_in_btn"),
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.buttonColors(
                  containerColor = com.example.ui.theme.moodHeroSurface(),
                  contentColor = com.example.ui.theme.moodHeroInk()
                )
              ) {
                Icon(Icons.AutoMirrored.Filled.Login, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                  text = if (isSigningIn) "Signing in with Google..." else "Sign in with Google",
                  fontWeight = FontWeight.ExtraBold
                )
              }
            } else {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
              ) {
                Button(
                  onClick = {
                    onPushLocalToCloudNow()
                    statusFeedback = "Synced all shopping & low-stock items to Cloud Household!"
                  },
                  modifier = Modifier.weight(1f),
                  shape = RoundedCornerShape(10.dp),
                  colors = ButtonDefaults.buttonColors(
                    containerColor = com.example.ui.theme.moodHeroSurface(),
                    contentColor = com.example.ui.theme.moodHeroInk()
                  )
                ) {
                  Icon(Icons.Default.Sync, contentDescription = null, modifier = Modifier.size(15.dp))
                  Spacer(modifier = Modifier.width(6.dp))
                  Text("Sync Cloud Now", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }

                OutlinedButton(
                  onClick = { onRequestSignOut() },
                  shape = RoundedCornerShape(10.dp),
                  modifier = Modifier.testTag("dialog_google_sign_out_btn")
                ) {
                  Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null, modifier = Modifier.size(15.dp))
                  Spacer(modifier = Modifier.width(4.dp))
                  Text("Sign Out", fontSize = 12.sp)
                }
              }
            }

            // Cautious Danger Zone: Delete Account & Creator-Only Reset All Data side-by-side
            Column(
              modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .background(Color(0xFF7F1D1D).copy(alpha = 0.10f))
                .border(1.dp, Color(0xFFEF4444).copy(alpha = 0.45f), RoundedCornerShape(10.dp))
                .padding(10.dp),
              verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
              val canAdminReset = actorGovernance.canResetData()
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
              ) {
                Text(
                  text = "CAUTION: ACCOUNT DELETION & ADMIN DATA RESET",
                  style = MaterialTheme.typography.labelSmall.copy(
                    color = Color(0xFFB91C1C),
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 10.sp
                  )
                )
                Text(
                  text = actorGovernance.roleBadgeLabel,
                  style = MaterialTheme.typography.labelSmall.copy(
                    color = if (canAdminReset) Color(0xFF059669) else Color(0xFFB45309),
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 10.sp
                  )
                )
              }

              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
              ) {
                OutlinedButton(
                  onClick = {
                    showResetAllDataConfirm = false
                    showDeleteCloudConfirm = true
                  },
                  modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 42.dp)
                    .testTag("btn_request_delete_cloud_account"),
                  shape = RoundedCornerShape(10.dp),
                  border = BorderStroke(1.dp, Color(0xFFDC2626)),
                  contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp)
                ) {
                  Icon(
                    Icons.Default.DeleteSweep,
                    contentDescription = null,
                    tint = Color(0xFFDC2626),
                    modifier = Modifier.size(15.dp)
                  )
                  Spacer(modifier = Modifier.width(4.dp))
                  Text(
                    text = "Delete Account",
                    style = MaterialTheme.typography.labelSmall.copy(
                      color = Color(0xFFDC2626),
                      fontWeight = FontWeight.ExtraBold
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                  )
                }

                OutlinedButton(
                  onClick = {
                    if (canAdminReset) {
                      if (onOpenAdminResetDialog != null) {
                        onDismiss()
                        onOpenAdminResetDialog()
                      } else {
                        showDeleteCloudConfirm = false
                        showResetAllDataConfirm = true
                      }
                    } else {
                      statusFeedback = creatorRestrictionReason.ifBlank {
                        "Only the Founding Creator ($creatorMemberName) or a Co-Admin can reset household data."
                      }
                    }
                  },
                  enabled = canAdminReset,
                  modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 42.dp)
                    .testTag("btn_collab_reset_all_data"),
                  shape = RoundedCornerShape(10.dp),
                  border = BorderStroke(
                    1.dp,
                    if (canAdminReset) Color(0xFFD97706) else Color(0xFF94A3B8)
                  ),
                  contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp)
                ) {
                  Icon(
                    imageVector = if (canAdminReset) Icons.Default.Sync else Icons.Default.Lock,
                    contentDescription = null,
                    tint = if (canAdminReset) Color(0xFFB45309) else Color(0xFF64748B),
                    modifier = Modifier.size(15.dp)
                  )
                  Spacer(modifier = Modifier.width(4.dp))
                  Text(
                    text = if (canAdminReset) "Reset Data" else "Reset (Admin)",
                    style = MaterialTheme.typography.labelSmall.copy(
                      color = if (canAdminReset) Color(0xFFB45309) else Color(0xFF64748B),
                      fontWeight = FontWeight.ExtraBold
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                  )
                }
              }

              if (actorGovernance.canManageMemberPermissions()) {
                OutlinedButton(
                  onClick = {
                    onDismiss()
                    onOpenPermissionsStudio()
                  },
                  modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("btn_collab_open_permissions"),
                  shape = RoundedCornerShape(10.dp)
                ) {
                  Text("Manage Member Permissions & Co-Admins", fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                }
              }

              if (!canAdminReset && creatorRestrictionReason.isNotBlank()) {
                Text(
                  text = creatorRestrictionReason,
                  style = MaterialTheme.typography.labelSmall.copy(
                    color = Color(0xFF92400E),
                    fontSize = 10.sp
                  )
                )
              }

              if (showDeleteCloudConfirm) {
                Row(
                  modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color(0xFFFEF2F2))
                    .border(1.dp, Color(0xFFEF4444), RoundedCornerShape(10.dp))
                    .padding(10.dp),
                  horizontalArrangement = Arrangement.SpaceBetween,
                  verticalAlignment = Alignment.CenterVertically
                ) {
                  Text(
                    text = "Permanently delete your cloud household data & disconnect account?",
                    style = MaterialTheme.typography.labelSmall.copy(
                      color = Color(0xFF991B1B),
                      fontWeight = FontWeight.Bold
                    ),
                    modifier = Modifier.weight(1f)
                  )
                  Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    TextButton(onClick = { showDeleteCloudConfirm = false }) {
                      Text("Cancel", fontSize = 11.sp)
                    }
                    Button(
                      onClick = {
                        showDeleteCloudConfirm = false
                        onDeleteCloudAccountAndData()
                        statusFeedback = "Deleted Cloud Account & synced household data."
                      },
                      colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFDC2626)),
                      contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                      shape = RoundedCornerShape(8.dp),
                      modifier = Modifier.testTag("btn_confirm_delete_cloud_account")
                    ) {
                      Text("Delete", fontSize = 11.sp, fontWeight = FontWeight.ExtraBold)
                    }
                  }
                }
              }

              if (showResetAllDataConfirm && isHouseholdCreator) {
                Row(
                  modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color(0xFFFFFBEB))
                    .border(1.dp, Color(0xFFD97706), RoundedCornerShape(10.dp))
                    .padding(10.dp),
                  horizontalArrangement = Arrangement.SpaceBetween,
                  verticalAlignment = Alignment.CenterVertically
                ) {
                  Text(
                    text = "Caution ($creatorMemberName): Reset all family meals, inventory, waste logs, budget & shopping list back to clean starter defaults?",
                    style = MaterialTheme.typography.labelSmall.copy(
                      color = Color(0xFF92400E),
                      fontWeight = FontWeight.Bold
                    ),
                    modifier = Modifier.weight(1f)
                  )
                  Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    TextButton(onClick = { showResetAllDataConfirm = false }) {
                      Text("Cancel", fontSize = 11.sp)
                    }
                    Button(
                      onClick = {
                        showResetAllDataConfirm = false
                        onResetAllFamilyDataByCreator()
                        statusFeedback = "All family household data has been reset to clean defaults by $creatorMemberName."
                      },
                      colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFD97706)),
                      contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                      shape = RoundedCornerShape(8.dp),
                      modifier = Modifier.testTag("btn_confirm_collab_reset_all_data")
                    ) {
                      Text("Confirm Reset", fontSize = 11.sp, fontWeight = FontWeight.ExtraBold)
                    }
                  }
                }
              }
            }

            HorizontalDivider()

            // Shared Household Invite Code Box
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .background(MaterialTheme.colorScheme.surface)
                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(10.dp))
                .padding(12.dp),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically
            ) {
              Column {
                Text(
                  text = "HOUSEHOLD INVITE CODE ($householdName)",
                  style = MaterialTheme.typography.labelSmall.copy(
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontWeight = FontWeight.Bold
                  )
                )
                Text(
                  text = householdInviteCode,
                  style = MaterialTheme.typography.headlineSmall.copy(
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 3.sp
                  )
                )
                Text(
                  text = "Share this unique code so family members can request to join from their phone",
                  style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp)
                )
              }

              OutlinedButton(
                onClick = {
                  clipboard.setText(AnnotatedString(householdInviteCode))
                  statusFeedback = "Copied Unique Family Code '$householdInviteCode' to clipboard!"
                },
                shape = RoundedCornerShape(8.dp),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
              ) {
                Icon(Icons.Default.ContentCopy, contentDescription = "Copy Code", modifier = Modifier.size(14.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("Copy", fontSize = 11.sp, fontWeight = FontWeight.Bold)
              }
            }

            // Creator Requests Inbox & Code Management shortcut
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(8.dp),
              verticalAlignment = Alignment.CenterVertically
            ) {
              Button(
                onClick = {
                  onDismiss()
                  onOpenFamilyProfiles()
                },
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                  .weight(1f)
                  .testTag("btn_collab_open_requests_inbox")
              ) {
                Text(
                  text = if (isHouseholdCreator && pendingJoinRequestCount > 0) {
                    "Review Join Requests ($pendingJoinRequestCount)"
                  } else {
                    "Manage Family & Join Requests"
                  },
                  fontWeight = FontWeight.Bold
                )
              }
              if (isHouseholdCreator) {
                OutlinedButton(
                  onClick = {
                    onRegenerateFamilyCode()
                    statusFeedback = "Generating a fresh unique family code..."
                  },
                  shape = RoundedCornerShape(10.dp),
                  modifier = Modifier.testTag("btn_collab_regenerate_code")
                ) {
                  Text("New Code", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
              }
            }

            Text(
              text = "Sync Status: $syncStatus",
              style = MaterialTheme.typography.labelSmall.copy(
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.Bold
              )
            )
          }
        }

        statusFeedback?.let { feedback ->
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .clip(RoundedCornerShape(10.dp))
              .background(MaterialTheme.colorScheme.primaryContainer)
              .padding(10.dp),
            verticalAlignment = Alignment.CenterVertically
          ) {
            Icon(
              Icons.Default.CheckCircle,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.primary,
              modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
              text = feedback,
              style = MaterialTheme.typography.labelMedium.copy(
                color = MaterialTheme.colorScheme.onPrimaryContainer,
                fontWeight = FontWeight.Bold
              )
            )
          }
        }
  }
}
