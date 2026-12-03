package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.db.HouseEntity
import com.example.data.db.SocietyProfileEntity
import com.example.data.db.UserAccountEntity
import com.example.data.model.UserRole
import com.example.ui.components.CivicCard
import com.example.ui.components.StatusPill
import com.example.ui.theme.*

private enum class AuthMode(val label: String) {
    EMAIL("Email"),
    OTP("Mobile OTP"),
    REGISTER("Register")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AuthScreen(
    societyProfile: SocietyProfileEntity?,
    seededUsers: List<UserAccountEntity>,
    houses: List<HouseEntity>,
    pendingOtpCode: String?,
    pendingOtpUser: UserAccountEntity?,
    onEmailLogin: (String, String) -> Unit,
    onRequestOtp: (String) -> Unit,
    onVerifyOtp: (String) -> Unit,
    onClearOtp: () -> Unit,
    onRegister: (String, String, String, String, UserRole, Long?) -> Unit,
    onQuickLogin: (UserAccountEntity) -> Unit,
    onStartFreshSetup: (String, Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val isFreshMode = seededUsers.isEmpty()
    var mode by remember(isFreshMode) { mutableStateOf(if (isFreshMode) AuthMode.REGISTER else AuthMode.EMAIL) }
    var email by remember { mutableStateOf("admin@civicnest.org") }
    var password by remember { mutableStateOf("civic1234") }
    var showPassword by remember { mutableStateOf(false) }

    var phone by remember { mutableStateOf("9820330204") }
    var otpInput by remember { mutableStateOf("") }

    var regName by remember { mutableStateOf("") }
    var regEmail by remember { mutableStateOf("") }
    var regPhone by remember { mutableStateOf("") }
    var regPassword by remember { mutableStateOf("") }
    var regRole by remember(isFreshMode) {
        mutableStateOf(if (isFreshMode) UserRole.SUPER_ADMIN else UserRole.HOUSE_OWNER)
    }
    var selectedHouseId by remember { mutableStateOf<Long?>(houses.firstOrNull { !it.isArchived }?.id) }
    var showRolePicker by remember { mutableStateOf(false) }
    var showFreshDialog by remember { mutableStateOf(false) }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 600.dp)
                .align(Alignment.TopCenter),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                // Editorial Hero Banner
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(196.dp)
                        .clip(RoundedCornerShape(24.dp))
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.img_society_hero_1796300805545),
                        contentDescription = "Residential community illustration",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(
                                        Color.Black.copy(alpha = 0.12f),
                                        ForestTeal.copy(alpha = 0.90f)
                                    )
                                )
                            )
                    )
                    Column(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(20.dp)
                    ) {
                        StatusPill(
                            label = "SQLite Offline-Ready • Role-Based",
                            containerColor = Color.White.copy(alpha = 0.22f),
                            contentColor = Color.White
                        )
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = "CivicNest",
                            style = MaterialTheme.typography.headlineMedium,
                            color = Color.White,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = societyProfile?.name ?: "Residential Society Management",
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color.White.copy(alpha = 0.9f)
                        )
                    }
                }
            }

            item {
                CivicCard {
                    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                        AuthMode.entries.forEachIndexed { idx, item ->
                            SegmentedButton(
                                selected = mode == item,
                                onClick = { mode = item },
                                shape = SegmentedButtonDefaults.itemShape(idx, AuthMode.entries.size),
                                modifier = Modifier.testTag("auth_mode_${item.name}")
                            ) {
                                Text(item.label, maxLines = 1)
                            }
                        }
                    }

                    Spacer(Modifier.height(16.dp))

                    when (mode) {
                        AuthMode.EMAIL -> {
                            OutlinedTextField(
                                value = email,
                                onValueChange = { email = it },
                                label = { Text("Email address") },
                                leadingIcon = { Icon(Icons.Outlined.Email, contentDescription = null) },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("login_email_input")
                            )
                            Spacer(Modifier.height(10.dp))
                            OutlinedTextField(
                                value = password,
                                onValueChange = { password = it },
                                label = { Text("Password") },
                                leadingIcon = { Icon(Icons.Outlined.Lock, contentDescription = null) },
                                trailingIcon = {
                                    IconButton(onClick = { showPassword = !showPassword }) {
                                        Icon(
                                            if (showPassword) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                                            contentDescription = "Toggle password visibility"
                                        )
                                    }
                                },
                                visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("login_password_input")
                            )
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = "Demo password for seeded roles: civic1234",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(Modifier.height(14.dp))
                            Button(
                                onClick = { onEmailLogin(email, password) },
                                enabled = email.isNotBlank() && password.isNotBlank(),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(50.dp)
                                    .testTag("login_submit_button")
                            ) {
                                Icon(Icons.Filled.Login, contentDescription = null)
                                Spacer(Modifier.width(8.dp))
                                Text("Sign In")
                            }
                        }

                        AuthMode.OTP -> {
                            OutlinedTextField(
                                value = phone,
                                onValueChange = { phone = it },
                                label = { Text("Registered Mobile Number") },
                                placeholder = { Text("e.g. 9820330204") },
                                leadingIcon = { Icon(Icons.Outlined.PhoneAndroid, contentDescription = null) },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("otp_phone_input")
                            )
                            Spacer(Modifier.height(10.dp))
                            AnimatedVisibility(visible = pendingOtpCode != null && pendingOtpUser != null) {
                                Column {
                                    Surface(
                                        color = StatusInfoBg,
                                        contentColor = StatusInfo,
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(12.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Icon(Icons.Filled.Sms, contentDescription = null)
                                            Spacer(Modifier.width(10.dp))
                                            Column(Modifier.weight(1f)) {
                                                Text(
                                                    "Local OTP for ${pendingOtpUser?.fullName}",
                                                    style = MaterialTheme.typography.labelMedium
                                                )
                                                Text(
                                                    "Code: $pendingOtpCode",
                                                    style = MaterialTheme.typography.titleMedium.copy(fontFamily = JetBrainsMonoFamily),
                                                    fontWeight = FontWeight.Bold
                                                )
                                            }
                                            TextButton(onClick = { otpInput = pendingOtpCode.orEmpty() }) {
                                                Text("Auto-fill")
                                            }
                                        }
                                    }
                                    Spacer(Modifier.height(10.dp))
                                    OutlinedTextField(
                                        value = otpInput,
                                        onValueChange = { otpInput = it },
                                        label = { Text("Enter 6-digit OTP") },
                                        singleLine = true,
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("otp_code_input")
                                    )
                                    Spacer(Modifier.height(12.dp))
                                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                        OutlinedButton(
                                            onClick = {
                                                otpInput = ""
                                                onClearOtp()
                                            },
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(48.dp)
                                        ) {
                                            Text("Reset")
                                        }
                                        Button(
                                            onClick = { onVerifyOtp(otpInput) },
                                            enabled = otpInput.length == 6,
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(48.dp)
                                                .testTag("otp_verify_button")
                                        ) {
                                            Text("Verify OTP")
                                        }
                                    }
                                }
                            }
                            if (pendingOtpCode == null) {
                                Button(
                                    onClick = { onRequestOtp(phone) },
                                    enabled = phone.filter { it.isDigit() }.length >= 8,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(50.dp)
                                        .testTag("otp_request_button")
                                ) {
                                    Icon(Icons.Filled.PhonelinkLock, contentDescription = null)
                                    Spacer(Modifier.width(8.dp))
                                    Text("Generate & Send OTP")
                                }
                            }
                        }

                        AuthMode.REGISTER -> {
                            if (isFreshMode) {
                                Surface(
                                    color = MintContainer,
                                    contentColor = OnMintContainer,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        "Fresh Society Setup: Register your Super Admin first. Once signed in, register Chairman, Secretary, Committee, and Residents in Hub → Admin → Users & Passwords (or here).",
                                        style = MaterialTheme.typography.bodySmall,
                                        modifier = Modifier.padding(12.dp)
                                    )
                                }
                                Spacer(Modifier.height(10.dp))
                            }
                            OutlinedTextField(
                                value = regName,
                                onValueChange = { regName = it },
                                label = { Text("Full Name") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            Spacer(Modifier.height(8.dp))
                            OutlinedTextField(
                                value = regEmail,
                                onValueChange = { regEmail = it },
                                label = { Text("Email") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                                modifier = Modifier.fillMaxWidth()
                            )
                            Spacer(Modifier.height(8.dp))
                            OutlinedTextField(
                                value = regPhone,
                                onValueChange = { regPhone = it },
                                label = { Text("Mobile Number") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                                modifier = Modifier.fillMaxWidth()
                            )
                            Spacer(Modifier.height(8.dp))
                            OutlinedTextField(
                                value = regPassword,
                                onValueChange = { regPassword = it },
                                label = { Text("Password (min 6 chars)") },
                                visualTransformation = PasswordVisualTransformation(),
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            Spacer(Modifier.height(10.dp))
                            ExposedDropdownMenuBox(
                                expanded = showRolePicker,
                                onExpandedChange = { showRolePicker = !showRolePicker }
                            ) {
                                OutlinedTextField(
                                    value = regRole.displayName,
                                    onValueChange = {},
                                    readOnly = true,
                                    label = { Text("Account Role") },
                                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = showRolePicker) },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .menuAnchor()
                                )
                                ExposedDropdownMenu(
                                    expanded = showRolePicker,
                                    onDismissRequest = { showRolePicker = false }
                                ) {
                                    UserRole.entries.forEach { r ->
                                        DropdownMenuItem(
                                            text = { Text(r.displayName) },
                                            onClick = {
                                                regRole = r
                                                showRolePicker = false
                                            }
                                        )
                                    }
                                }
                            }
                            if (regRole == UserRole.HOUSE_OWNER || regRole == UserRole.TENANT) {
                                Spacer(Modifier.height(8.dp))
                                Text("Link Flat/Unit:", style = MaterialTheme.typography.labelMedium)
                                Spacer(Modifier.height(4.dp))
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    houses.filter { !it.isArchived }.take(4).forEach { h ->
                                        FilterChip(
                                            selected = selectedHouseId == h.id,
                                            onClick = { selectedHouseId = h.id },
                                            label = { Text(h.flatNumber) }
                                        )
                                    }
                                }
                            }
                            Spacer(Modifier.height(12.dp))
                            Button(
                                onClick = {
                                    onRegister(regName, regEmail, regPhone, regPassword, regRole, selectedHouseId)
                                },
                                enabled = regName.isNotBlank() && regEmail.contains("@") && regPassword.length >= 6,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(50.dp)
                                    .testTag("register_submit_button")
                            ) {
                                Text("Create Account")
                            }
                        }
                    }
                }
            }

            if (seededUsers.isNotEmpty()) {
                item {
                    Text(
                        text = "Quick Role Explorer (One App, 8 Roles)",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 4.dp)
                    )
                    Text(
                        text = "Tap any role profile to inspect its configurable permissions, dashboard, and workflows.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 4.dp)
                    )
                }

                item {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        seededUsers.chunked(2).forEach { pair ->
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                pair.forEach { user ->
                                    val roleEnum = UserRole.fromString(user.role)
                                    CivicCard(
                                        onClick = { onQuickLogin(user) },
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("role_demo_card_${roleEnum.name}")
                                    ) {
                                        StatusPill(
                                            label = roleEnum.shortLabel,
                                            containerColor = if (roleEnum.isCommitteeOrAdmin) MintContainer else TerracottaContainer,
                                            contentColor = if (roleEnum.isCommitteeOrAdmin) OnMintContainer else OnTerracottaContainer
                                        )
                                        Spacer(Modifier.height(8.dp))
                                        Text(
                                            text = user.fullName,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1
                                        )
                                        Text(
                                            text = user.email,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1
                                        )
                                    }
                                }
                                if (pair.size == 1) {
                                    Spacer(Modifier.weight(1f))
                                }
                            }
                        }
                    }
                }
            }

            item {
                CivicCard(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)) {
                    Text("Setting Up a Real Society?", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "Clear the pre-loaded demo accounts and register your own Super Admin, Chairman, Secretary, Committee Members, and Residents from scratch.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(10.dp))
                    OutlinedButton(
                        onClick = { showFreshDialog = true },
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("start_fresh_setup_button")
                    ) {
                        Icon(Icons.Outlined.RestartAlt, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text("Start Fresh & Register Roles")
                    }
                }
            }

            item { Spacer(Modifier.height(24.dp)) }
        }
    }

    if (showFreshDialog) {
        var newSocietyName by remember { mutableStateOf(societyProfile?.name ?: "My Residential Society") }
        var clearOperational by remember { mutableStateOf(true) }
        AlertDialog(
            onDismissRequest = { showFreshDialog = false },
            title = { Text("Start Fresh Society Setup") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        "This removes the demo accounts (Super Admin, Chairman, etc.) so you can register your own roles and passwords from scratch.",
                        style = MaterialTheme.typography.bodySmall
                    )
                    OutlinedTextField(
                        value = newSocietyName,
                        onValueChange = { newSocietyName = it },
                        label = { Text("Your Society Name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = clearOperational, onCheckedChange = { clearOperational = it })
                        Text("Also clear sample houses, bills & tickets", style = MaterialTheme.typography.bodySmall)
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onStartFreshSetup(newSocietyName.trim(), clearOperational)
                        showFreshDialog = false
                    },
                    enabled = newSocietyName.isNotBlank()
                ) { Text("Reset & Register") }
            },
            dismissButton = {
                TextButton(onClick = { showFreshDialog = false }) { Text("Cancel") }
            }
        )
    }
}
