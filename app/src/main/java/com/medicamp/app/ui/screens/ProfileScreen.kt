package com.medicamp.app.ui.screens

import com.medicamp.app.ui.components.RarePandaLoader
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.medicamp.app.data.model.StaffRole
import com.medicamp.app.data.model.StaffUser
import com.medicamp.app.ui.components.AnimatedGoBackButton
import com.medicamp.app.ui.components.StatusPill
import com.medicamp.app.ui.components.UiverseLogoutButton
import com.medicamp.app.ui.theme.MedicalAmber
import com.medicamp.app.ui.theme.MedicalBlue
import com.medicamp.app.ui.theme.MedicalGreen
import com.medicamp.app.ui.theme.MedicalRed
import com.medicamp.app.util.QrBitmapGenerator
import com.medicamp.app.util.TotpHelper
import kotlinx.coroutines.delay

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileScreen(
    staff: StaffUser,
    isBusy: Boolean,
    statusMessage: String?,
    onBack: (() -> Unit)? = null,
    onChangePassword: (String, String) -> Unit,
    onDeleteAccount: (String) -> Unit,
    onEnableTotp: (String, String) -> Unit,
    onDisableTotp: (String) -> Unit,
    onSignOut: () -> Unit,
    onClearMessage: () -> Unit,
    onOpenAbout: () -> Unit = {}
) {
    val context = LocalContext.current
    var showSetup2fa by remember { mutableStateOf(false) }
    var pendingSecret by remember { mutableStateOf("") }
    var totpCodeInput by remember { mutableStateOf("") }
    var disableCodeInput by remember { mutableStateOf("") }
    var showDisable2faDialog by remember { mutableStateOf(false) }

    var currentPassword by remember { mutableStateOf("") }
    var newPassword by remember { mutableStateOf("") }
    var confirmPassword by remember { mutableStateOf("") }
    var showDeleteDialog by remember { mutableStateOf(false) }
    var deletePassword by remember { mutableStateOf("") }

    var remainingSec by remember { mutableIntStateOf(TotpHelper.remainingSeconds()) }
    LaunchedEffect(staff.totpEnabled) {
        if (staff.totpEnabled) {
            showSetup2fa = false
            totpCodeInput = ""
        }
    }
    LaunchedEffect(showSetup2fa) {
        while (showSetup2fa) {
            remainingSec = TotpHelper.remainingSeconds()
            delay(1000L)
        }
    }

    Scaffold(
        topBar = {
            if (onBack != null) {
                TopAppBar(
                    title = { Text("Profile & Security", fontWeight = FontWeight.Bold) },
                    navigationIcon = {
                        IconButton(onClick = onBack) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                        }
                    }
                )
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            OutlinedButton(onClick = onOpenAbout, modifier = Modifier.fillMaxWidth()) { Text("About, Terms & Privacy") }
            if (onBack != null) {
            }

            // Identity Card
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(56.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primaryContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = staff.name.firstOrNull()?.uppercase() ?: "S",
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    Spacer(Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(staff.name.ifBlank { "Staff Member" }, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text(staff.email, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(Modifier.height(6.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            StatusPill(
                                text = if (staff.role == StaffRole.ADMIN) "ADMIN" else "VOLUNTEER",
                                color = MedicalBlue
                            )
                            StatusPill(
                                text = if (staff.totpEnabled) "2FA ON" else "2FA OFF",
                                color = if (staff.totpEnabled) MedicalGreen else MedicalAmber
                            )
                        }
                    }
                }
            }

            AnimatedVisibility(visible = !statusMessage.isNullOrBlank()) {
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = statusMessage.orEmpty(),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.weight(1f)
                        )
                        TextButton(onClick = onClearMessage) { Text("OK") }
                    }
                }
            }

            // TOTP 2FA Card
            Card(shape = RoundedCornerShape(20.dp)) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Security, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.width(8.dp))
                        Text("Two-Factor Authentication (TOTP 2FA)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    }
                    Text(
                        "Protect your staff account with Google Authenticator, Authy, or any RFC 6238 TOTP app.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    if (staff.totpEnabled) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Default.VerifiedUser, contentDescription = null, tint = MedicalGreen)
                            Text("2FA Authenticator is active", color = MedicalGreen, fontWeight = FontWeight.SemiBold)
                        }
                        OutlinedButton(
                            onClick = { showDisable2faDialog = true },
                            enabled = !isBusy,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Disable 2FA")
                        }
                    } else {
                        if (!showSetup2fa) {
                            Button(
                                onClick = {
                                    pendingSecret = TotpHelper.generateSecret()
                                    totpCodeInput = ""
                                    showSetup2fa = true
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("Set Up TOTP 2FA")
                            }
                        } else {
                            val uri = remember(pendingSecret, staff.email) {
                                TotpHelper.buildOtpAuthUri(staff.email, pendingSecret)
                            }
                            val qrBitmap = remember(uri) {
                                QrBitmapGenerator.generate(uri, 340)
                            }
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Image(
                                    bitmap = qrBitmap.asImageBitmap(),
                                    contentDescription = "2FA QR Code",
                                    modifier = Modifier.size(180.dp)
                                )
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = pendingSecret,
                                        fontFamily = FontFamily.Monospace,
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                    IconButton(onClick = {
                                        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                        val clip = ClipData.newPlainText("2FA Secret", pendingSecret)
                                        clip.description.extras = android.os.PersistableBundle().apply {
                                            putBoolean("android.content.extra.IS_SENSITIVE", true)
                                        }
                                        cm.setPrimaryClip(clip)
                                        Toast.makeText(context, "Secret copied", Toast.LENGTH_SHORT).show()
                                    }) {
                                        Icon(Icons.Default.ContentCopy, contentDescription = "Copy secret", modifier = Modifier.size(18.dp))
                                    }
                                }
                                Text(
                                    "Code refreshes in ${remainingSec}s",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                OutlinedTextField(
                                    value = totpCodeInput,
                                    onValueChange = { if (it.length <= 6) totpCodeInput = it.filter(Char::isDigit) },
                                    label = { Text("Enter 6-digit code to verify") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                    OutlinedButton(
                                        onClick = { showSetup2fa = false },
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Text("Cancel")
                                    }
                                    Button(
                                        onClick = {
                                            onEnableTotp(pendingSecret, totpCodeInput)
                                        },
                                        enabled = !isBusy && totpCodeInput.length == 6,
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Text("Verify & Enable")
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Change Password Card
            Card(shape = RoundedCornerShape(20.dp)) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Lock, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.width(8.dp))
                        Text("Change Password", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    }
                    OutlinedTextField(
                        value = currentPassword,
                        onValueChange = { currentPassword = it },
                        label = { Text("Current Password") },
                        visualTransformation = PasswordVisualTransformation(),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = newPassword,
                        onValueChange = { newPassword = it },
                        label = { Text("New Password (min 6 chars)") },
                        visualTransformation = PasswordVisualTransformation(),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = confirmPassword,
                        onValueChange = { confirmPassword = it },
                        label = { Text("Confirm New Password") },
                        visualTransformation = PasswordVisualTransformation(),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Button(
                        onClick = {
                            onChangePassword(currentPassword, newPassword)
                            currentPassword = ""
                            newPassword = ""
                            confirmPassword = ""
                        },
                        enabled = !isBusy && currentPassword.isNotBlank() && newPassword.length >= 6 && newPassword == confirmPassword,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        if (isBusy) {
                            RarePandaLoader(size = 18.dp)
                        } else {
                            Text("Update Password")
                        }
                    }
                }
            }

            // Danger Zone: Delete Account & Sign Out
            Card(shape = RoundedCornerShape(20.dp)) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Sign Out of Session", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                        UiverseLogoutButton(onClick = onSignOut)
                    }
                    HorizontalDivider()
                    Button(
                        onClick = { showDeleteDialog = true },
                        colors = ButtonDefaults.buttonColors(containerColor = MedicalRed),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Default.DeleteForever, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("Delete Staff Account")
                    }
                }
            }
        }
    }

    if (showDisable2faDialog) {
        AlertDialog(
            onDismissRequest = { showDisable2faDialog = false },
            title = { Text("Disable 2FA Authenticator") },
            text = {
                OutlinedTextField(
                    value = disableCodeInput,
                    onValueChange = { if (it.length <= 6) disableCodeInput = it.filter(Char::isDigit) },
                    label = { Text("Current 6-digit TOTP Code") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onDisableTotp(disableCodeInput)
                        disableCodeInput = ""
                        showDisable2faDialog = false
                    },
                    enabled = disableCodeInput.length == 6
                ) { Text("Disable") }
            },
            dismissButton = {
                TextButton(onClick = { showDisable2faDialog = false }) { Text("Cancel") }
            }
        )
    }

    if (showDeleteDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            title = { Text("Delete Account Permanently?") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("This removes your Firebase Auth user and staff access permanently.")
                    OutlinedTextField(
                        value = deletePassword,
                        onValueChange = { deletePassword = it },
                        label = { Text("Confirm Current Password") },
                        visualTransformation = PasswordVisualTransformation(),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteAccount(deletePassword)
                        deletePassword = ""
                        showDeleteDialog = false
                    },
                    enabled = deletePassword.isNotBlank(),
                    colors = ButtonDefaults.buttonColors(containerColor = MedicalRed)
                ) { Text("Delete Forever") }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteDialog = false }) { Text("Cancel") }
            }
        )
    }
}
