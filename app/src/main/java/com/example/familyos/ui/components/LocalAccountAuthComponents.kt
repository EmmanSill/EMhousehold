package com.example.familyos.ui.components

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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Login
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.example.familyos.domain.FoodPhotoProvider
import com.example.familyos.domain.LocalAccountSummary

@Composable
fun LocalAccountAuthPanel(
  existingAccounts: List<LocalAccountSummary>,
  canCreateAdminAccount: Boolean,
  isDarkHeroSurface: Boolean = false,
  onSignInLocalAccount: (
    username: String,
    password: String,
    onDone: (Result<LocalAccountSummary>) -> Unit
  ) -> Unit,
  onCreateLocalAccount: (
    displayName: String,
    username: String,
    password: String,
    confirmPassword: String,
    role: String,
    requestedAdmin: Boolean,
    avatarPhotoUri: String,
    onDone: (Result<LocalAccountSummary>) -> Unit
  ) -> Unit,
  onAuthenticated: (LocalAccountSummary) -> Unit = {},
  modifier: Modifier = Modifier
) {
  val context = LocalContext.current
  var isCreateMode by remember(existingAccounts.isEmpty()) {
    mutableStateOf(existingAccounts.isEmpty())
  }
  var displayName by remember { mutableStateOf("") }
  var username by remember { mutableStateOf("") }
  var password by remember { mutableStateOf("") }
  var confirmPassword by remember { mutableStateOf("") }
  var selectedRole by remember { mutableStateOf("Member") }
  var avatarPhotoUri by remember { mutableStateOf("") }
  var requestAdminRole by remember(canCreateAdminAccount, existingAccounts.isEmpty()) {
    mutableStateOf(canCreateAdminAccount && existingAccounts.isEmpty())
  }
  var showPassword by remember { mutableStateOf(false) }
  var showConfirmPassword by remember { mutableStateOf(false) }
  var isSubmitting by remember { mutableStateOf(false) }
  var localError by remember { mutableStateOf<String?>(null) }

  val photoPickerLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.PickVisualMedia()
  ) { uri ->
    if (uri != null) {
      val internalUri = FoodPhotoProvider.copyProfileAvatarToInternalStorage(context, uri)
      if (internalUri.isNotBlank()) {
        avatarPhotoUri = internalUri
      }
    }
  }

  val roles = remember { listOf("Member", "Parent", "Teen", "Child") }
  val primaryInk = if (isDarkHeroSurface) com.example.ui.theme.moodHeroInk() else MaterialTheme.colorScheme.onSurface
  val secondaryInk = if (isDarkHeroSurface) {
    com.example.ui.theme.moodHeroInk().copy(alpha = 0.78f)
  } else {
    MaterialTheme.colorScheme.onSurfaceVariant
  }
  val accentColor = if (isDarkHeroSurface) com.example.ui.theme.moodHeroAccent() else MaterialTheme.colorScheme.primary
  val onAccentColor = if (isDarkHeroSurface) com.example.ui.theme.moodHeroOnAccent() else MaterialTheme.colorScheme.onPrimary
  val containerBg = if (isDarkHeroSurface) {
    com.example.ui.theme.moodHeroSurface().copy(alpha = 0.72f)
  } else {
    MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
  }
  val fieldColors = OutlinedTextFieldDefaults.colors(
    focusedTextColor = primaryInk,
    unfocusedTextColor = primaryInk,
    focusedLabelColor = accentColor,
    unfocusedLabelColor = secondaryInk,
    focusedBorderColor = accentColor,
    unfocusedBorderColor = secondaryInk.copy(alpha = 0.4f),
    cursorColor = accentColor
  )

  Column(
    modifier = modifier
      .fillMaxWidth()
      .clip(RoundedCornerShape(16.dp))
      .background(containerBg)
      .border(1.dp, accentColor.copy(alpha = 0.24f), RoundedCornerShape(16.dp))
      .padding(14.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp)
  ) {
    Text(
      text = "Create Account or Sign In",
      style = MaterialTheme.typography.titleSmall.copy(
        color = primaryInk,
        fontWeight = FontWeight.ExtraBold
      )
    )

    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
      if (!isCreateMode) {
        Button(
          onClick = { isCreateMode = false; localError = null },
          modifier = Modifier
            .weight(1f)
            .heightIn(min = 48.dp)
            .testTag("tab_local_sign_in"),
          shape = RoundedCornerShape(12.dp),
          colors = ButtonDefaults.buttonColors(containerColor = accentColor, contentColor = onAccentColor)
        ) {
          Text("Sign In", fontWeight = FontWeight.Bold)
        }
        OutlinedButton(
          onClick = { isCreateMode = true; localError = null },
          modifier = Modifier
            .weight(1f)
            .heightIn(min = 48.dp)
            .testTag("tab_local_create_account"),
          shape = RoundedCornerShape(12.dp),
          border = BorderStroke(1.dp, accentColor.copy(alpha = 0.45f)),
          colors = ButtonDefaults.outlinedButtonColors(contentColor = primaryInk)
        ) {
          Text("Create Account", fontWeight = FontWeight.Bold)
        }
      } else {
        OutlinedButton(
          onClick = { isCreateMode = false; localError = null },
          modifier = Modifier
            .weight(1f)
            .heightIn(min = 48.dp)
            .testTag("tab_local_sign_in"),
          shape = RoundedCornerShape(12.dp),
          border = BorderStroke(1.dp, accentColor.copy(alpha = 0.45f)),
          colors = ButtonDefaults.outlinedButtonColors(contentColor = primaryInk)
        ) {
          Text("Sign In", fontWeight = FontWeight.Bold)
        }
        Button(
          onClick = { isCreateMode = true; localError = null },
          modifier = Modifier
            .weight(1f)
            .heightIn(min = 48.dp)
            .testTag("tab_local_create_account"),
          shape = RoundedCornerShape(12.dp),
          colors = ButtonDefaults.buttonColors(containerColor = accentColor, contentColor = onAccentColor)
        ) {
          Text("Create Account", fontWeight = FontWeight.Bold)
        }
      }
    }

    if (!isCreateMode && existingAccounts.isNotEmpty()) {
      Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
          text = "Quick Select Account",
          style = MaterialTheme.typography.labelMedium,
          color = secondaryInk
        )
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          items(existingAccounts, key = { it.id }) { acct ->
            FilterChip(
              selected = username.equals(acct.username, ignoreCase = true),
              onClick = {
                username = acct.username
                localError = null
              },
              leadingIcon = {
                MemberAvatarDot(
                  name = acct.displayName,
                  colorHex = "#4A66F5",
                  size = 22.dp,
                  photoUri = acct.avatarPhotoUri
                )
              },
              label = {
                Text(
                  text = "${acct.displayName} (@${acct.username})",
                  fontWeight = FontWeight.SemiBold
                )
              },
              colors = FilterChipDefaults.filterChipColors(
                selectedContainerColor = accentColor.copy(alpha = 0.25f),
                selectedLabelColor = primaryInk,
                labelColor = primaryInk
              ),
              modifier = Modifier
                .heightIn(min = 48.dp)
                .testTag("chip_local_account_${acct.username}")
            )
          }
        }
      }
    }

    if (isCreateMode) {
      // Profile Picture Upload Section during Signup
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .clip(RoundedCornerShape(14.dp))
          .background(accentColor.copy(alpha = 0.10f))
          .border(1.dp, accentColor.copy(alpha = 0.28f), RoundedCornerShape(14.dp))
          .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
      ) {
        Box(
          modifier = Modifier
            .size(58.dp)
            .clickable {
              photoPickerLauncher.launch(
                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
              )
            }
            .testTag("btn_register_avatar_preview"),
          contentAlignment = Alignment.Center
        ) {
          MemberAvatarDot(
            name = displayName.ifBlank { username.ifBlank { "Me" } },
            colorHex = "#4A66F5",
            size = 56.dp,
            photoUri = avatarPhotoUri.ifBlank { null }
          )
          Box(
            modifier = Modifier
              .align(Alignment.BottomEnd)
              .size(20.dp)
              .clip(CircleShape)
              .background(accentColor)
              .border(1.dp, Color.White, CircleShape),
            contentAlignment = Alignment.Center
          ) {
            Icon(
              imageVector = Icons.Default.PhotoCamera,
              contentDescription = "Choose profile picture",
              tint = onAccentColor,
              modifier = Modifier.size(12.dp)
            )
          }
        }

        Column(
          modifier = Modifier.weight(1f),
          verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
          Text(
            text = if (avatarPhotoUri.isNotBlank()) "Custom Profile Picture Ready" else "Profile Picture (Optional)",
            style = MaterialTheme.typography.labelLarge.copy(
              color = primaryInk,
              fontWeight = FontWeight.Bold
            )
          )
          Text(
            text = if (avatarPhotoUri.isNotBlank()) {
              "Your photo will appear in the top bar, sidebar & member badges"
            } else {
              "Upload a photo from your device or change it anytime later"
            },
            style = MaterialTheme.typography.labelSmall,
            color = secondaryInk
          )
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
          ) {
            OutlinedButton(
              onClick = {
                photoPickerLauncher.launch(
                  PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                )
              },
              modifier = Modifier
                .heightIn(min = 48.dp)
                .testTag("btn_register_upload_photo"),
              shape = RoundedCornerShape(10.dp),
              border = BorderStroke(1.dp, accentColor.copy(alpha = 0.5f)),
              colors = ButtonDefaults.outlinedButtonColors(contentColor = primaryInk),
              contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
            ) {
              Icon(
                imageVector = Icons.Default.PhotoCamera,
                contentDescription = null,
                tint = accentColor,
                modifier = Modifier.size(16.dp)
              )
              Spacer(modifier = Modifier.width(6.dp))
              Text(
                text = if (avatarPhotoUri.isNotBlank()) "Change Photo" else "Upload Photo",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold
              )
            }
            if (avatarPhotoUri.isNotBlank()) {
              TextButton(
                onClick = { avatarPhotoUri = "" },
                modifier = Modifier
                  .heightIn(min = 48.dp)
                  .testTag("btn_register_remove_photo")
              ) {
                Icon(
                  imageVector = Icons.Default.DeleteOutline,
                  contentDescription = "Remove profile picture",
                  tint = secondaryInk,
                  modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                  text = "Remove",
                  style = MaterialTheme.typography.labelMedium,
                  color = secondaryInk,
                  fontWeight = FontWeight.SemiBold
                )
              }
            }
          }
        }
      }

      OutlinedTextField(
        value = displayName,
        onValueChange = { displayName = it; localError = null },
        label = { Text("Display Name") },
        placeholder = { Text("e.g. Maya") },
        singleLine = true,
        colors = fieldColors,
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
        modifier = Modifier
          .fillMaxWidth()
          .testTag("input_register_display_name")
      )
    }

    OutlinedTextField(
      value = username,
      onValueChange = { username = it; localError = null },
      label = { Text("Username") },
      placeholder = { Text("e.g. maya_kitchen") },
      singleLine = true,
      colors = fieldColors,
      keyboardOptions = KeyboardOptions(
        keyboardType = KeyboardType.Ascii,
        imeAction = ImeAction.Next
      ),
      modifier = Modifier
        .fillMaxWidth()
        .testTag(if (isCreateMode) "input_register_username" else "input_login_username")
    )

    OutlinedTextField(
      value = password,
      onValueChange = { password = it; localError = null },
      label = { Text("Password") },
      placeholder = { Text("Minimum 6 characters") },
      singleLine = true,
      colors = fieldColors,
      visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
      keyboardOptions = KeyboardOptions(
        keyboardType = KeyboardType.Password,
        imeAction = if (isCreateMode) ImeAction.Next else ImeAction.Done
      ),
      trailingIcon = {
        IconButton(
          onClick = { showPassword = !showPassword },
          modifier = Modifier.minimumInteractiveComponentSize()
        ) {
          Icon(
            imageVector = if (showPassword) Icons.Default.VisibilityOff else Icons.Default.Visibility,
            contentDescription = if (showPassword) "Hide password" else "Show password",
            tint = secondaryInk
          )
        }
      },
      modifier = Modifier
        .fillMaxWidth()
        .testTag(if (isCreateMode) "input_register_password" else "input_login_password")
    )

    if (isCreateMode) {
      OutlinedTextField(
        value = confirmPassword,
        onValueChange = { confirmPassword = it; localError = null },
        label = { Text("Confirm Password") },
        singleLine = true,
        colors = fieldColors,
        visualTransformation = if (showConfirmPassword) VisualTransformation.None else PasswordVisualTransformation(),
        keyboardOptions = KeyboardOptions(
          keyboardType = KeyboardType.Password,
          imeAction = ImeAction.Done
        ),
        trailingIcon = {
          IconButton(
            onClick = { showConfirmPassword = !showConfirmPassword },
            modifier = Modifier.minimumInteractiveComponentSize()
          ) {
            Icon(
              imageVector = if (showConfirmPassword) Icons.Default.VisibilityOff else Icons.Default.Visibility,
              contentDescription = if (showConfirmPassword) "Hide confirm password" else "Show confirm password",
              tint = secondaryInk
            )
          }
        },
        modifier = Modifier
          .fillMaxWidth()
          .testTag("input_register_confirm_password")
      )

      Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
          text = "Household Role",
          style = MaterialTheme.typography.labelMedium,
          color = secondaryInk
        )
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          items(roles) { role ->
            FilterChip(
              selected = selectedRole == role,
              onClick = { selectedRole = role },
              label = { Text(role) },
              colors = FilterChipDefaults.filterChipColors(
                selectedContainerColor = accentColor.copy(alpha = 0.25f),
                selectedLabelColor = primaryInk,
                labelColor = primaryInk
              ),
              modifier = Modifier.heightIn(min = 48.dp)
            )
          }
        }
      }

      if (canCreateAdminAccount) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.weight(1f)
          ) {
            Icon(
              imageVector = Icons.Default.AdminPanelSettings,
              contentDescription = null,
              tint = accentColor,
              modifier = Modifier.size(18.dp)
            )
            Column {
              Text(
                text = "Household Admin Privileges",
                style = MaterialTheme.typography.labelLarge.copy(
                  color = primaryInk,
                  fontWeight = FontWeight.Bold
                )
              )
              Text(
                text = "Allows clearing activity logs & managing access",
                style = MaterialTheme.typography.labelSmall,
                color = secondaryInk
              )
            }
          }
          Switch(
            checked = requestAdminRole,
            onCheckedChange = { requestAdminRole = it },
            modifier = Modifier.testTag("switch_register_admin_role")
          )
        }
      }
    }

    localError?.let { errorMsg ->
      Text(
        text = errorMsg,
        style = MaterialTheme.typography.bodySmall.copy(
          color = if (isDarkHeroSurface) Color(0xFFFCA5A5) else MaterialTheme.colorScheme.error,
          fontWeight = FontWeight.SemiBold
        ),
        modifier = Modifier.testTag("local_auth_error_text")
      )
    }

    Button(
      onClick = {
        if (isSubmitting) return@Button
        isSubmitting = true
        localError = null
        if (isCreateMode) {
          onCreateLocalAccount(
            displayName,
            username,
            password,
            confirmPassword,
            selectedRole,
            canCreateAdminAccount && requestAdminRole,
            avatarPhotoUri
          ) { res ->
            isSubmitting = false
            res.onSuccess { acct -> onAuthenticated(acct) }
              .onFailure { err -> localError = err.message ?: "Unable to create account." }
          }
        } else {
          onSignInLocalAccount(username, password) { res ->
            isSubmitting = false
            res.onSuccess { acct -> onAuthenticated(acct) }
              .onFailure { err -> localError = err.message ?: "Incorrect username or password." }
          }
        }
      },
      enabled = !isSubmitting,
      modifier = Modifier
        .fillMaxWidth()
        .heightIn(min = 50.dp)
        .testTag(if (isCreateMode) "btn_create_local_account" else "btn_sign_in_local_account"),
      shape = RoundedCornerShape(14.dp),
      colors = ButtonDefaults.buttonColors(containerColor = accentColor, contentColor = onAccentColor),
      contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp)
    ) {
      if (isSubmitting) {
        CircularProgressIndicator(
          modifier = Modifier.size(18.dp),
          color = onAccentColor,
          strokeWidth = 2.dp
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
          text = if (isCreateMode) "Creating Account..." else "Signing In...",
          fontWeight = FontWeight.Bold
        )
      } else {
        Icon(
          imageVector = if (isCreateMode) Icons.Default.PersonAdd else Icons.AutoMirrored.Filled.Login,
          contentDescription = null,
          modifier = Modifier.size(18.dp)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
          text = if (isCreateMode) "Create Account" else "Sign In to Account",
          fontWeight = FontWeight.Bold
        )
      }
    }
  }
}
