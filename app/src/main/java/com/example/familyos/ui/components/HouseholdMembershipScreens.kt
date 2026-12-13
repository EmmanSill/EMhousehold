package com.example.familyos.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.GroupAdd
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.HourglassTop
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.familyos.data.remote.CloudHouseholdMembership
import com.example.familyos.data.remote.MembershipStatus
import com.example.familyos.domain.FamilyCodeGenerator

@Composable
fun HouseholdMembershipCheckingScreen(
  userDisplayName: String,
  userEmail: String?
) {
  val bgBrush = Brush.verticalGradient(
    colors = listOf(
      MaterialTheme.colorScheme.surface,
      MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.22f),
      MaterialTheme.colorScheme.surface
    )
  )
  Box(
    modifier = Modifier
      .fillMaxSize()
      .background(bgBrush)
      .windowInsetsPadding(WindowInsets.safeDrawing)
      .padding(24.dp),
    contentAlignment = Alignment.Center
  ) {
    Column(
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(16.dp),
      modifier = Modifier.widthIn(max = 420.dp)
    ) {
      CircularProgressIndicator(
        color = MaterialTheme.colorScheme.primary,
        strokeWidth = 3.dp,
        modifier = Modifier.size(44.dp)
      )
      Text(
        text = "Welcome back, ${userDisplayName.substringBefore(" ").ifBlank { userDisplayName }}",
        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
        textAlign = TextAlign.Center
      )
      Text(
        text = "Checking your household membership and syncing your family kitchen...",
        style = MaterialTheme.typography.bodyMedium.copy(
          color = MaterialTheme.colorScheme.onSurfaceVariant
        ),
        textAlign = TextAlign.Center
      )
      if (!userEmail.isNullOrBlank()) {
        Surface(
          shape = RoundedCornerShape(999.dp),
          color = MaterialTheme.colorScheme.surfaceVariant
        ) {
          Text(
            text = userEmail,
            style = MaterialTheme.typography.labelSmall.copy(
              color = MaterialTheme.colorScheme.onSurfaceVariant
            ),
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
          )
        }
      }
    }
  }
}

/**
 * First-time signed-in gateway: lets a new Google user either create a brand-new family
 * household (generating a unique Family Code) or enter an existing family's unique code
 * to submit a join request awaiting creator approval.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HouseholdOnboardingGatewayScreen(
  userDisplayName: String,
  userEmail: String?,
  defaultHouseholdName: String,
  isSubmitting: Boolean,
  errorMessage: String?,
  onCreateHousehold: (householdName: String) -> Unit,
  onRequestJoinByCode: (code: String, role: String) -> Unit,
  onRequestSignOut: () -> Unit
) {
  // 0 = Join with Family Code, 1 = Create New Family (user can freely switch between both cards)
  var selectedMode by rememberSaveable { mutableIntStateOf(0) }
  var householdNameInput by rememberSaveable(defaultHouseholdName) {
    mutableStateOf(defaultHouseholdName)
  }
  var familyCodeInput by rememberSaveable { mutableStateOf("") }
  var selectedRole by rememberSaveable { mutableStateOf("Family Member") }
  var localValidationError by remember { mutableStateOf<String?>(null) }

  val firstName = userDisplayName.trim().substringBefore(" ").ifBlank { "there" }
  val roleOptions = listOf("Partner", "Parent", "Teen", "Family Member")

  val bgBrush = Brush.verticalGradient(
    colors = listOf(
      MaterialTheme.colorScheme.surface,
      MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.25f),
      MaterialTheme.colorScheme.surface
    )
  )

  Box(
    modifier = Modifier
      .fillMaxSize()
      .background(bgBrush)
      .windowInsetsPadding(WindowInsets.safeDrawing)
      .imePadding(),
    contentAlignment = Alignment.TopCenter
  ) {
    Column(
      modifier = Modifier
        .fillMaxSize()
        .widthIn(max = 560.dp)
        .verticalScroll(rememberScrollState())
        .padding(horizontal = 20.dp, vertical = 20.dp),
      verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
      // Signed-in Header
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Surface(
          shape = RoundedCornerShape(999.dp),
          color = MaterialTheme.colorScheme.primaryContainer,
          modifier = Modifier.weight(1f, fill = false)
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
          ) {
            Icon(
              Icons.Default.VerifiedUser,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.onPrimaryContainer,
              modifier = Modifier.size(16.dp)
            )
            Text(
              text = userEmail ?: userDisplayName,
              style = MaterialTheme.typography.labelMedium.copy(
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onPrimaryContainer
              ),
              maxLines = 1,
              overflow = TextOverflow.Ellipsis
            )
          }
        }

        TextButton(
          onClick = onRequestSignOut,
          enabled = !isSubmitting,
          modifier = Modifier
            .heightIn(min = 48.dp)
            .testTag("onboarding_sign_out_btn")
        ) {
          Icon(
            Icons.AutoMirrored.Filled.Logout,
            contentDescription = "Sign out",
            modifier = Modifier.size(16.dp)
          )
          Spacer(modifier = Modifier.width(6.dp))
          Text("Sign Out")
        }
      }

      Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
          text = "Welcome, $firstName",
          style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.ExtraBold)
        )
        Text(
          text = "Join your family with their unique code, or create a brand-new household and invite your family to join.",
          style = MaterialTheme.typography.bodyMedium.copy(
            color = MaterialTheme.colorScheme.onSurfaceVariant
          )
        )
      }

      // Two-Card Choice Selector
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
      ) {
        GatewayChoiceCard(
          title = "Join with Code",
          subtitle = "Enter your family's unique code",
          icon = Icons.Default.Key,
          selected = selectedMode == 0,
          onClick = {
            selectedMode = 0
            localValidationError = null
          },
          modifier = Modifier
            .weight(1f)
            .testTag("onboarding_mode_join")
        )
        GatewayChoiceCard(
          title = "Create Family",
          subtitle = "Start a new household",
          icon = Icons.Default.Home,
          selected = selectedMode == 1,
          onClick = {
            selectedMode = 1
            localValidationError = null
          },
          modifier = Modifier
            .weight(1f)
            .testTag("onboarding_mode_create")
        )
      }

      // Active Error Callout (including server-enforced Invite Lock notice)
      val shownError = localValidationError ?: errorMessage
      if (!shownError.isNullOrBlank()) {
        val isPausedNotice = shownError.contains("paused", ignoreCase = true) ||
          shownError.contains("locked", ignoreCase = true)
        Surface(
          shape = RoundedCornerShape(14.dp),
          color = if (isPausedNotice) {
            MaterialTheme.colorScheme.secondaryContainer
          } else {
            MaterialTheme.colorScheme.errorContainer
          },
          modifier = Modifier
            .fillMaxWidth()
            .testTag("onboarding_error_callout")
        ) {
          Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
          ) {
            Icon(
              imageVector = if (isPausedNotice) Icons.Default.Key else Icons.Default.ErrorOutline,
              contentDescription = null,
              tint = if (isPausedNotice) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onErrorContainer,
              modifier = Modifier.size(20.dp)
            )
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
              if (isPausedNotice) {
                Text(
                  text = "New Joins Temporarily Paused",
                  style = MaterialTheme.typography.labelMedium.copy(
                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                    fontWeight = FontWeight.ExtraBold
                  )
                )
              }
              Text(
                text = shownError,
                style = MaterialTheme.typography.bodySmall.copy(
                  color = if (isPausedNotice) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onErrorContainer,
                  fontWeight = FontWeight.Medium
                )
              )
            }
          }
        }
      }

      if (selectedMode == 0) {
        // JOIN EXISTING FAMILY BY UNIQUE CODE
        Card(
          shape = RoundedCornerShape(20.dp),
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
          elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
          modifier = Modifier.fillMaxWidth()
        ) {
          Column(
            modifier = Modifier
              .fillMaxWidth()
              .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
              Box(
                modifier = Modifier
                  .size(40.dp)
                  .clip(CircleShape)
                  .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center
              ) {
                Icon(
                  Icons.Default.GroupAdd,
                  contentDescription = null,
                  tint = MaterialTheme.colorScheme.onPrimaryContainer
                )
              }
              Column {
                Text(
                  text = "Enter Unique Family Code",
                  style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                )
                Text(
                  text = "Your Google name ($userDisplayName) will be sent to the creator for approval.",
                  style = MaterialTheme.typography.bodySmall.copy(
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                  )
                )
              }
            }

            OutlinedTextField(
              value = familyCodeInput,
              onValueChange = { raw ->
                familyCodeInput = raw.uppercase().take(20)
                localValidationError = null
              },
              label = { Text("Family Code (e.g. FAM-8K4P2W)") },
              placeholder = { Text("FAM-XXXXXX") },
              singleLine = true,
              enabled = !isSubmitting,
              keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters),
              textStyle = MaterialTheme.typography.titleMedium.copy(
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                letterSpacing = 2.sp
              ),
              modifier = Modifier
                .fillMaxWidth()
                .testTag("onboarding_family_code_input")
            )

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
              Text(
                text = "Your Role in the Family",
                style = MaterialTheme.typography.labelMedium.copy(
                  fontWeight = FontWeight.SemiBold,
                  color = MaterialTheme.colorScheme.onSurfaceVariant
                )
              )
              FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
              ) {
                roleOptions.forEach { role ->
                  FilterChip(
                    selected = selectedRole == role,
                    onClick = { selectedRole = role },
                    enabled = !isSubmitting,
                    label = { Text(role) }
                  )
                }
              }
            }

            Button(
              onClick = {
                val normalized = FamilyCodeGenerator.normalizeCode(familyCodeInput)
                if (!FamilyCodeGenerator.isValidCodeFormat(normalized)) {
                  localValidationError = "Please enter a valid family code (such as FAM-8K4P2W)."
                } else {
                  localValidationError = null
                  onRequestJoinByCode(normalized, selectedRole)
                }
              },
              enabled = !isSubmitting && familyCodeInput.isNotBlank(),
              modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
                .testTag("onboarding_request_join_btn"),
              shape = RoundedCornerShape(14.dp)
            ) {
              if (isSubmitting) {
                CircularProgressIndicator(
                  color = MaterialTheme.colorScheme.onPrimary,
                  strokeWidth = 2.dp,
                  modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text("Sending Join Request...")
              } else {
                Text("Request to Join Family", fontWeight = FontWeight.Bold)
                Spacer(modifier = Modifier.width(8.dp))
                Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, modifier = Modifier.size(18.dp))
              }
            }

            Text(
              text = "Once the household creator approves your request, you will enter automatically and sign straight into the household next time.",
              style = MaterialTheme.typography.labelSmall.copy(
                color = MaterialTheme.colorScheme.onSurfaceVariant
              )
            )
          }
        }
      } else {
        // CREATE A BRAND-NEW FAMILY HOUSEHOLD
        Card(
          shape = RoundedCornerShape(20.dp),
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
          elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
          modifier = Modifier.fillMaxWidth()
        ) {
          Column(
            modifier = Modifier
              .fillMaxWidth()
              .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
              Box(
                modifier = Modifier
                  .size(40.dp)
                  .clip(CircleShape)
                  .background(MaterialTheme.colorScheme.tertiaryContainer),
                contentAlignment = Alignment.Center
              ) {
                Icon(
                  Icons.Default.Home,
                  contentDescription = null,
                  tint = MaterialTheme.colorScheme.onTertiaryContainer
                )
              }
              Column {
                Text(
                  text = "Create Your Family Household",
                  style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                )
                Text(
                  text = "You will be the household creator and receive a unique code to share.",
                  style = MaterialTheme.typography.bodySmall.copy(
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                  )
                )
              }
            }

            OutlinedTextField(
              value = householdNameInput,
              onValueChange = {
                householdNameInput = it.take(80)
                localValidationError = null
              },
              label = { Text("Household Name") },
              placeholder = { Text("e.g. The Rivera Household") },
              singleLine = true,
              enabled = !isSubmitting,
              modifier = Modifier
                .fillMaxWidth()
                .testTag("onboarding_household_name_input")
            )

            Surface(
              shape = RoundedCornerShape(12.dp),
              color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
            ) {
              Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
              ) {
                Text(
                  text = "How family members join:",
                  style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold)
                )
                Text(
                  text = "1. We generate a unique family code (e.g. FAM-8K4P2W) for you.\n2. Family members sign in with Google and enter your code.\n3. You tap Approve in your Requests inbox — no manual name typing needed.",
                  style = MaterialTheme.typography.bodySmall.copy(
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                  )
                )
              }
            }

            Button(
              onClick = {
                val clean = householdNameInput.trim()
                if (clean.isBlank()) {
                  localValidationError = "Please enter a name for your family household."
                } else {
                  localValidationError = null
                  onCreateHousehold(clean)
                }
              },
              enabled = !isSubmitting && householdNameInput.isNotBlank(),
              modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
                .testTag("onboarding_create_family_btn"),
              shape = RoundedCornerShape(14.dp)
            ) {
              if (isSubmitting) {
                CircularProgressIndicator(
                  color = MaterialTheme.colorScheme.onPrimary,
                  strokeWidth = 2.dp,
                  modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text("Creating Family & Generating Code...")
              } else {
                Text("Create Family & Generate Code", fontWeight = FontWeight.Bold)
                Spacer(modifier = Modifier.width(8.dp))
                Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, modifier = Modifier.size(18.dp))
              }
            }
          }
        }
      }
    }
  }
}

@Composable
private fun GatewayChoiceCard(
  title: String,
  subtitle: String,
  icon: androidx.compose.ui.graphics.vector.ImageVector,
  selected: Boolean,
  onClick: () -> Unit,
  modifier: Modifier = Modifier
) {
  Card(
    onClick = onClick,
    shape = RoundedCornerShape(16.dp),
    colors = CardDefaults.cardColors(
      containerColor = if (selected) {
        MaterialTheme.colorScheme.primaryContainer
      } else {
        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
      }
    ),
    border = if (selected) {
      BorderStroke(2.dp, MaterialTheme.colorScheme.primary)
    } else {
      BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    },
    modifier = modifier
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(14.dp),
      verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
      Icon(
        imageVector = icon,
        contentDescription = null,
        tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.size(24.dp)
      )
      Text(
        text = title,
        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold)
      )
      Text(
        text = subtitle,
        style = MaterialTheme.typography.labelSmall.copy(
          color = MaterialTheme.colorScheme.onSurfaceVariant
        )
      )
    }
  }
}

/**
 * Shown while a family member's join request is `'pending'` (or `'declined'`).
 * Listens in real time to Firestore and unlocks directly into the household the moment
 * the creator taps Approve.
 */
@Composable
fun WaitingForApprovalScreen(
  membership: CloudHouseholdMembership,
  isActionLoading: Boolean,
  onCancelRequest: () -> Unit,
  onTryAnotherCode: () -> Unit,
  onRequestSignOut: () -> Unit
) {
  val isDeclined = membership.status == MembershipStatus.DECLINED
  val infiniteTransition = rememberInfiniteTransition(label = "approval_pulse")
  val pulseAlpha by infiniteTransition.animateFloat(
    initialValue = 0.45f,
    targetValue = 1.0f,
    animationSpec = infiniteRepeatable(
      animation = tween(1100),
      repeatMode = RepeatMode.Reverse
    ),
    label = "pulse_alpha"
  )

  val bgBrush = Brush.verticalGradient(
    colors = listOf(
      MaterialTheme.colorScheme.surface,
      if (isDeclined) MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.22f)
      else MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.26f),
      MaterialTheme.colorScheme.surface
    )
  )

  Box(
    modifier = Modifier
      .fillMaxSize()
      .background(bgBrush)
      .windowInsetsPadding(WindowInsets.safeDrawing)
      .padding(20.dp),
    contentAlignment = Alignment.Center
  ) {
    Card(
      shape = RoundedCornerShape(24.dp),
      colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
      elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
      modifier = Modifier
        .fillMaxWidth()
        .widthIn(max = 500.dp)
    ) {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .verticalScroll(rememberScrollState())
          .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp)
      ) {
        Box(
          modifier = Modifier
            .size(68.dp)
            .clip(CircleShape)
            .background(
              if (isDeclined) MaterialTheme.colorScheme.errorContainer
              else MaterialTheme.colorScheme.primaryContainer
            ),
          contentAlignment = Alignment.Center
        ) {
          Icon(
            imageVector = if (isDeclined) Icons.Default.ErrorOutline else Icons.Default.HourglassTop,
            contentDescription = null,
            tint = if (isDeclined) MaterialTheme.colorScheme.onErrorContainer else MaterialTheme.colorScheme.primary,
            modifier = Modifier
              .size(34.dp)
              .alpha(if (isDeclined) 1f else pulseAlpha)
          )
        }

        Text(
          text = if (isDeclined) "Request Not Approved" else "Waiting for Approval",
          style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
          textAlign = TextAlign.Center
        )

        Text(
          text = if (isDeclined) {
            "Your request to join ${membership.householdName} was declined by the household creator. You can try another family code or create your own household."
          } else {
            "Your request to join ${membership.householdName} has been sent! Ask the household creator to approve you in Family Profiles."
          },
          style = MaterialTheme.typography.bodyMedium.copy(
            color = MaterialTheme.colorScheme.onSurfaceVariant
          ),
          textAlign = TextAlign.Center
        )

        // Request summary pill
        Surface(
          shape = RoundedCornerShape(14.dp),
          color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
          modifier = Modifier.fillMaxWidth()
        ) {
          Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
          ) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(12.dp),
              verticalAlignment = Alignment.CenterVertically
            ) {
              Text("Household", style = MaterialTheme.typography.labelMedium.copy(color = MaterialTheme.colorScheme.onSurfaceVariant))
              Text(
                membership.householdName,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                textAlign = TextAlign.End,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
              )
            }
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(12.dp),
              verticalAlignment = Alignment.CenterVertically
            ) {
              Text("Family Code", style = MaterialTheme.typography.labelMedium.copy(color = MaterialTheme.colorScheme.onSurfaceVariant))
              Text(
                membership.inviteCode,
                style = MaterialTheme.typography.labelMedium.copy(
                  fontFamily = FontFamily.Monospace,
                  fontWeight = FontWeight.ExtraBold,
                  color = MaterialTheme.colorScheme.primary
                ),
                textAlign = TextAlign.End,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
              )
            }
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(12.dp),
              verticalAlignment = Alignment.CenterVertically
            ) {
              Text("Joining As", style = MaterialTheme.typography.labelMedium.copy(color = MaterialTheme.colorScheme.onSurfaceVariant))
              Text(
                "${membership.displayName} (${membership.role})",
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                textAlign = TextAlign.End,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
              )
            }
          }
        }

        if (!isDeclined) {
          Surface(
            shape = RoundedCornerShape(999.dp),
            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f)
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
              Box(
                modifier = Modifier
                  .size(10.dp)
                  .clip(CircleShape)
                  .background(MaterialTheme.colorScheme.primary)
                  .alpha(pulseAlpha)
              )
              Text(
                text = "Auto-unlocks the moment you're approved",
                style = MaterialTheme.typography.labelSmall.copy(
                  fontWeight = FontWeight.Bold,
                  color = MaterialTheme.colorScheme.onPrimaryContainer
                )
              )
            }
          }

          OutlinedButton(
            onClick = onCancelRequest,
            enabled = !isActionLoading,
            modifier = Modifier
              .fillMaxWidth()
              .height(48.dp)
              .testTag("waiting_cancel_request_btn"),
            shape = RoundedCornerShape(12.dp)
          ) {
            if (isActionLoading) {
              CircularProgressIndicator(strokeWidth = 2.dp, modifier = Modifier.size(18.dp))
              Spacer(modifier = Modifier.width(8.dp))
            }
            Text("Cancel Request & Choose Another Option", fontWeight = FontWeight.SemiBold)
          }
        } else {
          Button(
            onClick = onTryAnotherCode,
            enabled = !isActionLoading,
            modifier = Modifier
              .fillMaxWidth()
              .height(50.dp)
              .testTag("declined_try_another_btn"),
            shape = RoundedCornerShape(12.dp)
          ) {
            Text("Try Another Code or Create Family", fontWeight = FontWeight.Bold)
          }
        }

        TextButton(
          onClick = onRequestSignOut,
          enabled = !isActionLoading,
          modifier = Modifier.testTag("waiting_sign_out_btn")
        ) {
          Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null, modifier = Modifier.size(16.dp))
          Spacer(modifier = Modifier.width(6.dp))
          Text("Sign Out")
        }
      }
    }
  }
}

/**
 * Live Creator Alert Banner displayed at the top of the workspace whenever 1+ family members
 * are waiting for approval to join the household.
 */
@Composable
fun PendingJoinRequestsAlertBanner(
  pendingRequests: List<CloudHouseholdMembership>,
  onReviewRequests: () -> Unit,
  modifier: Modifier = Modifier
) {
  AnimatedVisibility(
    visible = pendingRequests.isNotEmpty(),
    enter = expandVertically(animationSpec = spring()) + fadeIn(),
    exit = shrinkVertically() + fadeOut(),
    modifier = modifier
  ) {
    val count = pendingRequests.size
    val firstApplicant = pendingRequests.firstOrNull()?.displayName ?: "A family member"
    val headline = if (count == 1) {
      "$firstApplicant requested to join your family"
    } else {
      "$count family members are waiting for approval"
    }

    Box(
      modifier = Modifier
        .fillMaxWidth()
        .padding(vertical = 6.dp),
      contentAlignment = Alignment.Center
    ) {
      Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.tertiaryContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.tertiary.copy(alpha = 0.4f)),
        tonalElevation = 2.dp,
        modifier = Modifier
          .responsiveScreenContainer()
          .testTag("pending_requests_live_banner")
      ) {
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 10.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
          Box(
            modifier = Modifier
              .size(36.dp)
              .clip(CircleShape)
              .background(MaterialTheme.colorScheme.tertiary),
            contentAlignment = Alignment.Center
          ) {
            Icon(
              imageVector = Icons.Default.NotificationsActive,
              contentDescription = "Pending join requests",
              tint = MaterialTheme.colorScheme.onTertiary,
              modifier = Modifier.size(18.dp)
            )
          }
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = headline,
              style = MaterialTheme.typography.labelLarge.copy(
                fontWeight = FontWeight.ExtraBold,
                color = MaterialTheme.colorScheme.onTertiaryContainer
              ),
              maxLines = 1,
              overflow = TextOverflow.Ellipsis
            )
            Text(
              text = "Tap Review to approve or decline in Family Profiles",
              style = MaterialTheme.typography.labelSmall.copy(
                color = MaterialTheme.colorScheme.onTertiaryContainer.copy(alpha = 0.85f)
              ),
              maxLines = 1,
              overflow = TextOverflow.Ellipsis
            )
          }
          Button(
            onClick = onReviewRequests,
            colors = ButtonDefaults.buttonColors(
              containerColor = MaterialTheme.colorScheme.tertiary,
              contentColor = MaterialTheme.colorScheme.onTertiary
            ),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 12.dp, vertical = 6.dp),
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier
              .height(40.dp)
              .testTag("pending_requests_review_btn")
          ) {
            Text(
              text = "Review ($count)",
              fontWeight = FontWeight.Bold,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis
            )
          }
        }
      }
    }
  }
}
