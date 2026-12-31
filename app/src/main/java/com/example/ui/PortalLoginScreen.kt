package com.example.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Login
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material.icons.rounded.SoupKitchen
import androidx.compose.material.icons.rounded.TableRestaurant
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.credentials.CredentialManager
import com.example.R
import com.example.auth.PortalAuthResult
import com.example.auth.RolePortalAuth
import com.example.auth.onGoogleSignInClicked
import com.example.data.DiningTable
import com.example.data.RestaurantBranch
import com.example.data.TableStatus
import com.example.data.UserRole
import com.example.ui.theme.AntiqueGoldSoft
import com.example.ui.theme.CardamomContainer
import com.example.ui.theme.CardamomTertiary
import com.example.ui.theme.DarkSaffronPrimary
import com.example.ui.theme.DarkSpiceOutline
import com.example.ui.theme.DeepSpiceSecondary
import com.example.ui.theme.EspressoOnBackground
import com.example.ui.theme.GeethaBrandBlueBright
import com.example.ui.theme.GeethaBrandYellow
import com.example.ui.theme.SaffronPrimary
import com.example.ui.theme.SignboardBronze
import com.example.ui.theme.TurmericGold
import com.example.ui.theme.WarmCreamText
import com.example.ui.theme.WarmMutedText
import com.google.firebase.Firebase
import com.google.firebase.auth.auth

@Composable
fun PortalLoginScreen(
    tables: List<DiningTable>,
    defaultBranch: RestaurantBranch = RestaurantBranch.VESU,
    defaultTableNumber: Int,
    googleDisplayName: String?,
    googleAccountEmail: String?,
    isGoogleSignedIn: Boolean,
    onPortalUnlocked: (
        role: UserRole,
        displayName: String,
        branch: RestaurantBranch?,
        customerEmail: String?,
        customerPhone: String?,
        tableNumber: Int
    ) -> Unit,
    onSignOutGoogle: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val focusManager = LocalFocusManager.current

    var identifier by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var phoneNumber by remember { mutableStateOf("") }
    var passwordVisible by remember { mutableStateOf(false) }
    var isGoogleLoading by remember { mutableStateOf(false) }
    var selectedBranch by remember(defaultBranch) { mutableStateOf(defaultBranch) }
    var selectedTable by remember(defaultTableNumber) {
        mutableIntStateOf(defaultTableNumber.takeIf { it in 1..12 } ?: 1)
    }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    val isStaffInput = remember(identifier) { RolePortalAuth.isStaffUsername(identifier) }
    val staffLabel = remember(identifier) { RolePortalAuth.staffRoleLabel(identifier) }

    fun authenticateWithGoogleAndUnlock(
        role: UserRole,
        fallbackName: String,
        branch: RestaurantBranch?,
        customerEmail: String?,
        safePhone: String?,
        requireSameUidForCallback: Boolean
    ) {
        val previousUid = Firebase.auth.currentUser?.uid
        errorMessage = null
        isGoogleLoading = true
        onGoogleSignInClicked(
            context = context,
            credentialManager = credentialManager,
            onAuthSuccess = {
                isGoogleLoading = false
                val user = Firebase.auth.currentUser
                if (!requireSameUidForCallback || (user != null && user.uid == previousUid)) {
                    val resolvedName = if (role == UserRole.CUSTOMER) {
                        fallbackName.ifBlank {
                            user?.displayName?.takeIf { it.isNotBlank() }
                                ?: user?.email?.substringBefore("@")
                                ?: "Guest"
                        }
                    } else {
                        fallbackName
                    }
                    onPortalUnlocked(
                        role,
                        resolvedName,
                        branch,
                        customerEmail ?: user?.email,
                        safePhone,
                        selectedTable
                    )
                }
            },
            onAuthError = { msg ->
                isGoogleLoading = false
                errorMessage = msg
            },
            scope = scope,
            onAuthCancelled = {
                isGoogleLoading = false
            }
        )
    }

    fun submitLogin() {
        focusManager.clearFocus()
        if (!isStaffInput) {
            val phoneError = RolePortalAuth.validateRequiredPhone(phoneNumber)
            if (phoneError != null) {
                errorMessage = phoneError
                return
            }
        }
        when (val result = RolePortalAuth.authenticate(identifier, password)) {
            is PortalAuthResult.Unlocked -> {
                errorMessage = null
                val resolvedBranch = if (result.role == UserRole.CUSTOMER) selectedBranch else result.branch
                val safePhone = if (result.role == UserRole.CUSTOMER) {
                    RolePortalAuth.sanitizePhone(phoneNumber)
                } else {
                    null
                }
                if (isGoogleSignedIn && Firebase.auth.currentUser != null) {
                    onPortalUnlocked(
                        result.role,
                        result.displayName,
                        resolvedBranch,
                        result.customerEmail,
                        safePhone,
                        selectedTable
                    )
                } else {
                    authenticateWithGoogleAndUnlock(
                        role = result.role,
                        fallbackName = result.displayName,
                        branch = resolvedBranch,
                        customerEmail = result.customerEmail,
                        safePhone = safePhone,
                        requireSameUidForCallback = false
                    )
                }
            }
            is PortalAuthResult.Failed -> {
                errorMessage = result.errorMessage
            }
        }
    }

    fun onContinueWithGoogleClicked() {
        focusManager.clearFocus()
        val phoneError = RolePortalAuth.validateRequiredPhone(phoneNumber)
        if (phoneError != null) {
            errorMessage = phoneError
            return
        }
        val safePhone = RolePortalAuth.sanitizePhone(phoneNumber)
        if (isGoogleSignedIn && Firebase.auth.currentUser != null) {
            errorMessage = null
            val activeUser = Firebase.auth.currentUser
            val resolvedName = activeUser?.displayName?.takeIf { it.isNotBlank() }
                ?: googleDisplayName?.takeIf { it.isNotBlank() }
                ?: "Guest"
            onPortalUnlocked(
                UserRole.CUSTOMER,
                resolvedName,
                selectedBranch,
                activeUser?.email ?: googleAccountEmail,
                safePhone,
                selectedTable
            )
        } else {
            authenticateWithGoogleAndUnlock(
                role = UserRole.CUSTOMER,
                fallbackName = "",
                branch = selectedBranch,
                customerEmail = null,
                safePhone = safePhone,
                requireSameUidForCallback = false
            )
        }
    }

    fun onSwitchGoogleAccountClicked() {
        focusManager.clearFocus()
        val phoneError = RolePortalAuth.validateRequiredPhone(phoneNumber)
        if (phoneError != null) {
            errorMessage = phoneError
            return
        }
        authenticateWithGoogleAndUnlock(
            role = UserRole.CUSTOMER,
            fallbackName = "",
            branch = selectedBranch,
            customerEmail = null,
            safePhone = RolePortalAuth.sanitizePhone(phoneNumber),
            requireSameUidForCallback = true
        )
    }

    val brandHeaderSection: @Composable (Modifier) -> Unit = { mod ->
        Column(
            modifier = mod,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Pure white curved logo mark with white outline, single golden G arc & blue bar
            GeethaStoreLogoMark(
                size = 94.dp,
                showPureVegLabel = true
            )

            Spacer(modifier = Modifier.height(14.dp))
            GeethaSignatureWordmark(
                letterHeight = 24.dp,
                secondaryText = "RESTAURANT",
                blueColor = Color(0xFF1956C6),
                yellowColor = Color(0xFFE09A00),
                stacked = true,
                onWhitePill = true
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "ગીથા રેસ્ટોરન્ટ",
                style = MaterialTheme.typography.labelLarge,
                color = AntiqueGoldSoft,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .width(26.dp)
                        .height(2.dp)
                        .clip(CircleShape)
                        .background(AntiqueGoldSoft.copy(alpha = 0.7f))
                )
                Text(
                    text = "ROYAL PURE VEG DINING",
                    style = MaterialTheme.typography.labelSmall,
                    color = AntiqueGoldSoft,
                    letterSpacing = 1.6.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Box(
                    modifier = Modifier
                        .width(26.dp)
                        .height(2.dp)
                        .clip(CircleShape)
                        .background(AntiqueGoldSoft.copy(alpha = 0.7f))
                )
            }
            Spacer(modifier = Modifier.height(4.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                VegIndicatorDot(color = Color(0xFF7BE093))
                Text(
                    text = "100% Pure Veg • North & South Indian",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color(0xFFFFF4E4),
                    textAlign = TextAlign.Center
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Role Portal Badges
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                PortalBadge(
                    icon = Icons.Rounded.MenuBook,
                    label = "Customer",
                    active = !isStaffInput
                )
                PortalBadge(
                    icon = Icons.Rounded.SoupKitchen,
                    label = "Kitchen",
                    active = identifier.trim().startsWith("kitchen", ignoreCase = true)
                )
                PortalBadge(
                    icon = Icons.Rounded.TableRestaurant,
                    label = "Host / Owner",
                    active = identifier.trim().startsWith("host", ignoreCase = true) ||
                        RolePortalAuth.isOwnerUsername(identifier)
                )
            }
        }
    }

    val loginCardSection: @Composable (Modifier) -> Unit = { mod ->
        val premiumFieldColors = OutlinedTextFieldDefaults.colors(
            focusedContainerColor = Color(0xFF3A2315),
            unfocusedContainerColor = Color(0xFF2D1B10),
            focusedBorderColor = DarkSaffronPrimary,
            unfocusedBorderColor = DarkSpiceOutline,
            focusedLabelColor = AntiqueGoldSoft,
            unfocusedLabelColor = WarmMutedText,
            focusedTextColor = WarmCreamText,
            unfocusedTextColor = WarmCreamText,
            focusedLeadingIconColor = DarkSaffronPrimary,
            unfocusedLeadingIconColor = AntiqueGoldSoft.copy(alpha = 0.78f),
            cursorColor = DarkSaffronPrimary
        )
        Card(
            shape = RoundedCornerShape(34.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
            border = BorderStroke(1.8.dp, Color(0xFFC8913E)),
            elevation = CardDefaults.cardElevation(defaultElevation = 12.dp),
            modifier = mod
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                // 7-star heritage rosewood-teak crown banner inside the Enter Your Portal folio
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(bottomStart = 26.dp, bottomEnd = 26.dp))
                        .background(
                            Brush.horizontalGradient(
                                colors = listOf(
                                    Color(0xFF5C2F14),
                                    Color(0xFF7D431E),
                                    Color(0xFF965324)
                                )
                            )
                        )
                        .padding(horizontal = 22.dp, vertical = 18.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = when {
                                RolePortalAuth.isOwnerUsername(identifier) -> "SUPREME OWNER ACCESS"
                                isStaffInput -> "BRANCH-LOCKED STAFF PORTAL"
                                else -> "FINE DINING CHECK-IN • VESU & BHATAR"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = AntiqueGoldSoft,
                            letterSpacing = 1.6.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = staffLabel ?: "Enter Your Portal",
                            style = MaterialTheme.typography.headlineMedium,
                            color = Color(0xFFFFFCF6),
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = when {
                                RolePortalAuth.isOwnerUsername(identifier) -> "Full live access to both Vesu & Bhatar profits, staff, and orders."
                                isStaffInput -> "Enter your branch staff password to unlock this branch only."
                                else -> "Select your branch (Vesu or Bhatar), table & 10-digit WhatsApp number."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFFFCE6C3)
                        )
                    }
                }
                // Gleaming curved gold accent pill dividing header from crisp bright form
                Box(
                    modifier = Modifier
                        .padding(horizontal = 24.dp, vertical = 2.dp)
                        .fillMaxWidth()
                        .height(3.dp)
                        .clip(RoundedCornerShape(50))
                        .background(
                            Brush.horizontalGradient(
                                colors = listOf(
                                    TurmericGold.copy(alpha = 0.7f),
                                    Color(0xFFF6C645),
                                    TurmericGold.copy(alpha = 0.7f)
                                )
                            )
                        )
                )
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {

                    // 1. Email or Username
                    OutlinedTextField(
                        value = identifier,
                        onValueChange = {
                            identifier = it
                            errorMessage = null
                        },
                        label = { Text("Email or Staff Username") },
                        placeholder = { Text("email, Kitchen.vesu, Host.bhatar, owner") },
                        leadingIcon = {
                            Icon(Icons.Rounded.Person, contentDescription = null)
                        },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Email,
                            imeAction = ImeAction.Next
                        ),
                        shape = RoundedCornerShape(24.dp),
                        colors = premiumFieldColors,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("portal_username_input")
                    )

                    // 2. Password
                    OutlinedTextField(
                        value = password,
                        onValueChange = {
                            password = it
                            errorMessage = null
                        },
                        label = { Text(if (isStaffInput) "Staff Password" else "Password") },
                        placeholder = {
                            Text(if (isStaffInput) "Enter staff password" else "Set your dining password (4+ chars)")
                        },
                        leadingIcon = {
                            Icon(Icons.Rounded.Lock, contentDescription = null)
                        },
                        trailingIcon = {
                            IconButton(onClick = { passwordVisible = !passwordVisible }) {
                                Icon(
                                    imageVector = if (passwordVisible) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                    contentDescription = if (passwordVisible) "Hide password" else "Show password"
                                )
                            }
                        },
                        singleLine = true,
                        visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Password,
                            imeAction = if (isStaffInput) ImeAction.Done else ImeAction.Next
                        ),
                        keyboardActions = KeyboardActions(onDone = { submitLogin() }),
                        shape = RoundedCornerShape(24.dp),
                        colors = premiumFieldColors,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("portal_password_input")
                    )

                    // 3. Compulsory Branch Selector (Vesu / Bhatar) + Exact 10-Digit Phone + Table Number for Customers
                    AnimatedVisibility(visible = !isStaffInput) {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            // Branch Picker (Vesu or Bhatar)
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(
                                    text = "Select Restaurant Branch *",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    RestaurantBranch.entries.forEach { branch ->
                                        val isSelected = selectedBranch == branch
                                        Button(
                                            onClick = { selectedBranch = branch },
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = if (isSelected) DeepSpiceSecondary else Color.White,
                                                contentColor = if (isSelected) AntiqueGoldSoft else DeepSpiceSecondary
                                            ),
                                            border = BorderStroke(
                                                width = if (isSelected) 1.5.dp else 1.2.dp,
                                                color = if (isSelected) TurmericGold else Color(0xFFB58554)
                                            ),
                                            shape = RoundedCornerShape(24.dp),
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(48.dp)
                                                .testTag("portal_branch_${branch.name.lowercase()}")
                                        ) {
                                            Text(
                                                text = if (isSelected) "✓ ${branch.label}" else branch.label,
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }
                                }
                            }

                            OutlinedTextField(
                                value = phoneNumber,
                                onValueChange = { raw ->
                                    phoneNumber = raw.filter { it.isDigit() }.take(10)
                                    errorMessage = null
                                },
                                label = { Text("10-Digit WhatsApp Number *") },
                                placeholder = { Text("9876543210") },
                                supportingText = {
                                    Text("Exact 10-digit mobile number required (${phoneNumber.length}/10)")
                                },
                                isError = errorMessage?.contains("10-digit", ignoreCase = true) == true ||
                                    errorMessage?.contains("Mobile", ignoreCase = true) == true ||
                                    errorMessage?.contains("WhatsApp", ignoreCase = true) == true,
                                leadingIcon = {
                                    Icon(Icons.Rounded.Phone, contentDescription = null)
                                },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(
                                    keyboardType = KeyboardType.Number,
                                    imeAction = ImeAction.Done
                                ),
                                keyboardActions = KeyboardActions(onDone = { submitLogin() }),
                                shape = RoundedCornerShape(24.dp),
                                colors = premiumFieldColors,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("portal_phone_input")
                            )

                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(
                                    text = "Select Table at ${selectedBranch.label} Branch",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    (1..12).forEach { num ->
                                        val status = TableStatus.safeValueOf(
                                            tables.firstOrNull { it.tableNumber.toInt() == num }?.status
                                        )
                                        val occupied = status == TableStatus.ACTIVE || status == TableStatus.BILL_REQUESTED
                                        FilterChip(
                                            selected = selectedTable == num,
                                            onClick = { selectedTable = num },
                                            label = {
                                                Text(if (occupied) "T$num • Live" else "T$num")
                                            },
                                            colors = FilterChipDefaults.filterChipColors(
                                                selectedContainerColor = if (occupied) SaffronPrimary else CardamomTertiary,
                                                selectedLabelColor = Color.White
                                            ),
                                            modifier = Modifier.testTag("portal_table_chip_$num")
                                        )
                                    }
                                }
                            }
                        }
                    }

                    if (errorMessage != null) {
                        Surface(
                            shape = RoundedCornerShape(22.dp),
                            color = MaterialTheme.colorScheme.errorContainer,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = errorMessage.orEmpty(),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    }

                    // 5. Primary Action Bar: Book Table & Open Menu (or Open Branch Kitchen / Host / Owner Console)
                    Button(
                        onClick = { submitLogin() },
                        enabled = !isGoogleLoading,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = when {
                                RolePortalAuth.isOwnerUsername(identifier) -> Color(0xFF4A2510)
                                identifier.trim().startsWith("host", ignoreCase = true) -> DeepSpiceSecondary
                                identifier.trim().startsWith("kitchen", ignoreCase = true) -> CardamomTertiary
                                else -> SaffronPrimary
                            },
                            contentColor = Color.White
                        ),
                        border = BorderStroke(1.2.dp, TurmericGold.copy(alpha = 0.75f)),
                        elevation = ButtonDefaults.buttonElevation(
                            defaultElevation = 4.dp,
                            pressedElevation = 1.dp
                        ),
                        shape = RoundedCornerShape(26.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("portal_login_submit_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.Login,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = when {
                                RolePortalAuth.isOwnerUsername(identifier) -> "Open Owner Console"
                                identifier.trim().equals("Kitchen.vesu", ignoreCase = true) -> "Open Vesu Kitchen"
                                identifier.trim().equals("Host.vesu", ignoreCase = true) -> "Open Vesu Host"
                                identifier.trim().equals("Kitchen.bhatar", ignoreCase = true) -> "Open Bhatar Kitchen"
                                identifier.trim().equals("Host.bhatar", ignoreCase = true) -> "Open Bhatar Host"
                                else -> "Book ${selectedBranch.label} T$selectedTable & Open Menu"
                            },
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    // 6. Solid White Bar: Continue with Google
                    AnimatedVisibility(visible = !isStaffInput) {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                HorizontalDivider(
                                    modifier = Modifier.weight(1f),
                                    color = MaterialTheme.colorScheme.outlineVariant
                                )
                                Text(
                                    text = "OR",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                HorizontalDivider(
                                    modifier = Modifier.weight(1f),
                                    color = MaterialTheme.colorScheme.outlineVariant
                                )
                            }

                            Button(
                                onClick = { onContinueWithGoogleClicked() },
                                enabled = !isGoogleLoading,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = Color.White,
                                    contentColor = Color(0xFF1F1F1F),
                                    disabledContainerColor = Color(0xFFF3F3F3),
                                    disabledContentColor = Color(0xFF6B6B6B)
                                ),
                                border = BorderStroke(1.4.dp, Color(0xFFC2A382)),
                                elevation = ButtonDefaults.buttonElevation(
                                    defaultElevation = 3.dp,
                                    pressedElevation = 0.dp
                                ),
                                shape = RoundedCornerShape(26.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(52.dp)
                                    .testTag("portal_continue_google_button")
                            ) {
                                if (isGoogleLoading) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(20.dp),
                                        color = Color(0xFF4285F4),
                                        strokeWidth = 2.5.dp
                                    )
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Text(
                                        text = "Signing in with Google...",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = Color(0xFF1F1F1F)
                                    )
                                } else {
                                    GoogleGLogo(modifier = Modifier.size(20.dp))
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Text(
                                        text = "Continue with Google",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFF1F1F1F),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }

                            if (isGoogleSignedIn) {
                                TextButton(
                                    onClick = { onSwitchGoogleAccountClicked() },
                                    enabled = !isGoogleLoading,
                                    modifier = Modifier.testTag("portal_switch_google_picker_button")
                                ) {
                                    Text(
                                        text = "Use a different Google account",
                                        color = MaterialTheme.colorScheme.secondary
                                    )
                                }
                            }
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = MaterialTheme.colorScheme.tertiaryContainer,
                        border = BorderStroke(1.dp, CardamomTertiary.copy(alpha = 0.35f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            VegIndicatorDot()
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "All 3 portals sync live via cloud. Seating at a table books it immediately on the Host floor view.",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onTertiaryContainer
                            )
                        }
                    }
                }
            }
        }
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFF3F200E),
                        Color(0xFF29160B),
                        Color(0xFF1E1008),
                        MaterialTheme.colorScheme.background
                    ),
                    startY = 0f,
                    endY = 1200f
                )
            )
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        val isWideLayout = maxWidth >= 700.dp

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            if (isGoogleSignedIn) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = if (isWideLayout) 980.dp else 520.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(50.dp),
                        color = Color.White.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, AntiqueGoldSoft.copy(alpha = 0.35f))
                    ) {
                        Text(
                            text = googleAccountEmail?.takeIf { it.isNotBlank() } ?: "Connected to Cloud",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xFFFFF4E4),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                    TextButton(
                        onClick = onSignOutGoogle,
                        modifier = Modifier.testTag("portal_switch_google_account")
                    ) {
                        Icon(
                            Icons.AutoMirrored.Rounded.Logout,
                            contentDescription = "Sign out",
                            tint = AntiqueGoldSoft,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Sign Out", color = AntiqueGoldSoft)
                    }
                }
            } else {
                Spacer(modifier = Modifier.height(10.dp))
            }

            if (isWideLayout) {
                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 980.dp),
                    horizontalArrangement = Arrangement.spacedBy(28.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    brandHeaderSection(Modifier.weight(0.95f))
                    loginCardSection(Modifier.weight(1.15f))
                }
            } else {
                Spacer(modifier = Modifier.height(8.dp))
                brandHeaderSection(Modifier.fillMaxWidth())
                Spacer(modifier = Modifier.height(16.dp))
                loginCardSection(
                    Modifier
                        .fillMaxWidth()
                        .widthIn(max = 520.dp)
                )
            }

            Spacer(modifier = Modifier.height(20.dp))
        }
    }
}

@Composable
private fun PortalBadge(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    active: Boolean
) {
    Surface(
        shape = RoundedCornerShape(50.dp),
        color = if (active) TurmericGold else Color.White.copy(alpha = 0.14f),
        border = if (active) null else BorderStroke(1.dp, Color.White.copy(alpha = 0.2f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (active) EspressoOnBackground else Color.White,
                modifier = Modifier.size(15.dp)
            )
            Spacer(modifier = Modifier.width(5.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = if (active) EspressoOnBackground else Color.White,
                fontWeight = if (active) FontWeight.Bold else FontWeight.Medium
            )
        }
    }
}

@Composable
private fun GoogleGLogo(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val stroke = size.minDimension * 0.20f
        val pad = stroke / 2f
        val arcSize = Size(size.width - stroke, size.height - stroke)
        val topLeft = Offset(pad, pad)

        // Red top arc
        drawArc(
            color = Color(0xFFEA4335),
            startAngle = -140f,
            sweepAngle = 100f,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = Stroke(width = stroke, cap = StrokeCap.Butt)
        )
        // Yellow left arc
        drawArc(
            color = Color(0xFFFBBC05),
            startAngle = 140f,
            sweepAngle = 80f,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = Stroke(width = stroke, cap = StrokeCap.Butt)
        )
        // Green bottom arc
        drawArc(
            color = Color(0xFF34A853),
            startAngle = 45f,
            sweepAngle = 95f,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = Stroke(width = stroke, cap = StrokeCap.Butt)
        )
        // Blue right arc
        drawArc(
            color = Color(0xFF4285F4),
            startAngle = -10f,
            sweepAngle = 55f,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = Stroke(width = stroke, cap = StrokeCap.Butt)
        )
        // Blue crossbar
        drawLine(
            color = Color(0xFF4285F4),
            start = Offset(size.width * 0.50f, size.height * 0.50f),
            end = Offset(size.width - pad, size.height * 0.50f),
            strokeWidth = stroke,
            cap = StrokeCap.Butt
        )
    }
}
