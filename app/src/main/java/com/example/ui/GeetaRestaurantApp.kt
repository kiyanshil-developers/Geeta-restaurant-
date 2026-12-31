package com.example.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.QrCodeScanner
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.SupportAgent
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.PendingPortalUnlock
import com.example.auth.signOut
import com.example.data.Bill
import com.example.data.DiningTable
import com.example.data.GeetaAiRepository
import com.example.data.GeetaFirestoreRepository
import com.example.data.GeetaManagementRepository
import com.example.data.HelpRequestStatus
import com.example.data.Order
import com.example.data.OrderStatus
import com.example.data.PaymentStatus
import com.example.data.RestaurantBranch
import com.example.data.SeedMenuData
import com.example.data.UserRole
import com.example.ui.theme.AntiqueGoldSoft
import com.example.ui.theme.DeepSpiceSecondary
import com.example.ui.theme.GeethaBrandBlueBright
import com.example.ui.theme.GeethaBrandYellow
import com.example.ui.theme.TurmericGold
import com.example.util.WhatsAppInvoiceUtils
import com.example.viewmodel.AiViewModel
import com.example.viewmodel.DataUiState
import com.example.viewmodel.ManagementViewModel
import com.example.viewmodel.RestaurantViewModel
import kotlinx.coroutines.launch

private enum class CustomerTab(val label: String) {
    MENU("Menu"),
    TRACKER("Orders"),
    CONCIERGE("Assistant")
}

private enum class OwnerView(val label: String) {
    OVERVIEW("All Branches"),
    VESU("Vesu"),
    BHATAR("Bhatar")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GeetaRestaurantApp(
    currentUserId: String,
    userDisplayName: String,
    googleAccountEmail: String?,
    initialBranchFromDeepLink: RestaurantBranch? = null,
    initialTableFromDeepLink: Int?,
    initialPortalUnlock: PendingPortalUnlock? = null,
    onConsumeInitialPortalUnlock: () -> Unit = {},
    onSignedOut: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    // Session state determines which branch & portal the current signed-in user is allowed to see
    var activePortal by remember { mutableStateOf<UserRole?>(null) }
    var activeBranch by remember(initialBranchFromDeepLink) {
        mutableStateOf(initialBranchFromDeepLink ?: RestaurantBranch.VESU)
    }
    var ownerView by remember { mutableStateOf(OwnerView.OVERVIEW) }
    var pendingSessionUnlock by remember { mutableStateOf<PendingPortalUnlock?>(null) }

    val aiRepository = remember { GeetaAiRepository() }
    val aiVm: AiViewModel = viewModel(
        key = "ai_$currentUserId",
        factory = AiViewModel.provideFactory(aiRepository)
    )

    // Strictly branch-isolated Firestore repositories & ViewModels for Vesu and Bhatar
    val vesuRepo = remember(context) { GeetaFirestoreRepository(context, RestaurantBranch.VESU) }
    val vesuMgmtRepo = remember(context) { GeetaManagementRepository(context, RestaurantBranch.VESU) }
    val vesuVm: RestaurantViewModel = viewModel(
        key = "restaurant_${currentUserId}_${RestaurantBranch.VESU.workspaceId}",
        factory = RestaurantViewModel.provideFactory(
            repository = vesuRepo,
            currentUserId = currentUserId,
            userDisplayName = userDisplayName,
            initialTableNumber = initialTableFromDeepLink
        )
    )
    val vesuMgmtVm: ManagementViewModel = viewModel(
        key = "mgmt_${currentUserId}_${RestaurantBranch.VESU.workspaceId}",
        factory = ManagementViewModel.provideFactory(vesuMgmtRepo)
    )

    val bhatarRepo = remember(context) { GeetaFirestoreRepository(context, RestaurantBranch.BHATAR) }
    val bhatarMgmtRepo = remember(context) { GeetaManagementRepository(context, RestaurantBranch.BHATAR) }
    val bhatarVm: RestaurantViewModel = viewModel(
        key = "restaurant_${currentUserId}_${RestaurantBranch.BHATAR.workspaceId}",
        factory = RestaurantViewModel.provideFactory(
            repository = bhatarRepo,
            currentUserId = currentUserId,
            userDisplayName = userDisplayName,
            initialTableNumber = initialTableFromDeepLink
        )
    )
    val bhatarMgmtVm: ManagementViewModel = viewModel(
        key = "mgmt_${currentUserId}_${RestaurantBranch.BHATAR.workspaceId}",
        factory = ManagementViewModel.provideFactory(bhatarMgmtRepo)
    )

    // Active single-branch VM pointer (for Customer, Kitchen.vesu/bhatar, Host.vesu/bhatar, or Owner viewing one branch)
    val effectiveBranch: RestaurantBranch = when {
        activePortal == UserRole.OWNER && ownerView == OwnerView.BHATAR -> RestaurantBranch.BHATAR
        activePortal == UserRole.OWNER -> RestaurantBranch.VESU
        else -> activeBranch
    }
    val restaurantVm = if (effectiveBranch == RestaurantBranch.BHATAR) bhatarVm else vesuVm
    val mgmtVm = if (effectiveBranch == RestaurantBranch.BHATAR) bhatarMgmtVm else vesuMgmtVm

    // Consume initial portal unlock from MainActivity when user signs in directly from PortalLoginScreen
    LaunchedEffect(initialPortalUnlock) {
        val pending = initialPortalUnlock
        if (pending != null) {
            val targetBranch = pending.branch ?: initialBranchFromDeepLink ?: RestaurantBranch.VESU
            activeBranch = targetBranch
            activePortal = pending.role
            ownerView = OwnerView.OVERVIEW
            pendingSessionUnlock = pending
            onConsumeInitialPortalUnlock()
        }
    }

    LaunchedEffect(pendingSessionUnlock, activePortal, activeBranch) {
        val unlock = pendingSessionUnlock ?: return@LaunchedEffect
        when (unlock.role) {
            UserRole.OWNER -> {
                vesuVm.unlockPortal(UserRole.HOST, unlock.displayName, null, null, 1)
                bhatarVm.unlockPortal(UserRole.HOST, unlock.displayName, null, null, 1)
            }
            else -> {
                val targetVm = if (activeBranch == RestaurantBranch.BHATAR) bhatarVm else vesuVm
                targetVm.unlockPortal(
                    role = unlock.role,
                    displayName = unlock.displayName,
                    customerEmail = unlock.customerEmail,
                    customerPhone = unlock.customerPhone,
                    tableNumber = unlock.tableNumber
                )
            }
        }
        pendingSessionUnlock = null
    }

    // Collect active branch streams
    val activeGuestName by restaurantVm.activeGuestName.collectAsStateWithLifecycle()
    val activeCustomerPhone by restaurantVm.activeCustomerPhone.collectAsStateWithLifecycle()
    val activeTable by restaurantVm.activeTableNumber.collectAsStateWithLifecycle()
    val cartLines by restaurantVm.cartLines.collectAsStateWithLifecycle()
    val orderNote by restaurantVm.tableOrderNote.collectAsStateWithLifecycle()
    val isSubmitting by restaurantVm.isSubmittingOrder.collectAsStateWithLifecycle()
    val isSeeding by restaurantVm.isSeedingWorkspace.collectAsStateWithLifecycle()
    val statusBanner by restaurantVm.statusBanner.collectAsStateWithLifecycle()
    val errorBanner by restaurantVm.errorBanner.collectAsStateWithLifecycle()
    val activeBillDialog by restaurantVm.activeBillDialog.collectAsStateWithLifecycle()

    val menuState by restaurantVm.menuState.collectAsStateWithLifecycle()
    val tablesState by restaurantVm.tablesState.collectAsStateWithLifecycle()
    val ordersState by restaurantVm.ordersState.collectAsStateWithLifecycle()
    val billsState by restaurantVm.billsState.collectAsStateWithLifecycle()
    val expensesState by mgmtVm.expensesState.collectAsStateWithLifecycle()
    val employeesState by mgmtVm.employeesState.collectAsStateWithLifecycle()
    val leavesState by mgmtVm.leavesState.collectAsStateWithLifecycle()
    val helpRequestsState by mgmtVm.helpRequestsState.collectAsStateWithLifecycle()
    val mgmtMessage by mgmtVm.message.collectAsStateWithLifecycle()
    val generatedPhotos by aiVm.generatedDishPhotos.collectAsStateWithLifecycle()

    // Collect BOTH branches only for Supreme Owner overview
    val vesuTables by vesuVm.tablesState.collectAsStateWithLifecycle()
    val vesuOrders by vesuVm.ordersState.collectAsStateWithLifecycle()
    val vesuBills by vesuVm.billsState.collectAsStateWithLifecycle()
    val vesuExpenses by vesuMgmtVm.expensesState.collectAsStateWithLifecycle()
    val vesuEmployees by vesuMgmtVm.employeesState.collectAsStateWithLifecycle()
    val vesuHelp by vesuMgmtVm.helpRequestsState.collectAsStateWithLifecycle()

    val bhatarTables by bhatarVm.tablesState.collectAsStateWithLifecycle()
    val bhatarOrders by bhatarVm.ordersState.collectAsStateWithLifecycle()
    val bhatarBills by bhatarVm.billsState.collectAsStateWithLifecycle()
    val bhatarExpenses by bhatarMgmtVm.expensesState.collectAsStateWithLifecycle()
    val bhatarEmployees by bhatarMgmtVm.employeesState.collectAsStateWithLifecycle()
    val bhatarHelp by bhatarMgmtVm.helpRequestsState.collectAsStateWithLifecycle()

    var customerTab by remember { mutableStateOf(CustomerTab.MENU) }
    var showQrScanner by remember { mutableStateOf(false) }
    var showPhotoStudio by remember { mutableStateOf(false) }
    var showHelpDesk by remember { mutableStateOf(false) }
    var showOverflow by remember { mutableStateOf(false) }

    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(initialTableFromDeepLink, initialBranchFromDeepLink) {
        if (initialBranchFromDeepLink != null && activePortal == UserRole.CUSTOMER) {
            activeBranch = initialBranchFromDeepLink
        }
        if (initialTableFromDeepLink != null && initialTableFromDeepLink in 1..12) {
            restaurantVm.selectTable(
                tableNumber = initialTableFromDeepLink,
                bookLiveForCustomer = activePortal == UserRole.CUSTOMER
            )
            customerTab = CustomerTab.MENU
        }
    }

    LaunchedEffect(statusBanner) {
        val msg = statusBanner
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            restaurantVm.clearStatusBanner()
        }
    }

    LaunchedEffect(errorBanner) {
        val msg = errorBanner
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            restaurantVm.clearErrorBanner()
        }
    }

    LaunchedEffect(mgmtMessage) {
        val msg = mgmtMessage
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            mgmtVm.clearMessage()
        }
    }

    val menuItems = (menuState as? DataUiState.Success)?.data?.ifEmpty { SeedMenuData.items }
        ?: SeedMenuData.items
    val tables = (tablesState as? DataUiState.Success)?.data ?: emptyList()
    val orders = (ordersState as? DataUiState.Success)?.data ?: emptyList()
    val bills = (billsState as? DataUiState.Success)?.data ?: emptyList()
    val expenses = (expensesState as? DataUiState.Success)?.data ?: emptyList()
    val employees = (employeesState as? DataUiState.Success)?.data ?: emptyList()
    val leaves = (leavesState as? DataUiState.Success)?.data ?: emptyList()
    val helpRequests = (helpRequestsState as? DataUiState.Success)?.data ?: emptyList()
    val activeTableHelpCount = remember(helpRequests, activeTable) {
        helpRequests.count {
            it.tableNumber.toInt() == activeTable &&
                HelpRequestStatus.safeValueOf(it.status) != HelpRequestStatus.RESOLVED
        }
    }

    fun lockAndReturnToLogin() {
        vesuVm.lockPortal()
        bhatarVm.lockPortal()
        activePortal = null
        ownerView = OwnerView.OVERVIEW
    }

    fun sendBillWhatsApp(
        bill: Bill,
        branch: RestaurantBranch,
        branchTables: List<DiningTable>,
        branchOrders: List<Order>,
        overrideTip: Long? = null,
        overrideMethod: com.example.data.PaymentMethod? = null,
        overrideStatus: PaymentStatus? = null
    ) {
        val billPhone = activeCustomerPhone?.takeIf { it.isNotBlank() }
            ?: branchTables.firstOrNull { it.tableNumber == bill.tableNumber }?.guestPhone?.takeIf { it.isNotBlank() }
            ?: branchOrders.firstOrNull { it.tableNumber == bill.tableNumber && !it.guestPhone.isNullOrBlank() }?.guestPhone
        val billGuest = branchTables.firstOrNull { it.tableNumber == bill.tableNumber }?.guestName?.takeIf { it.isNotBlank() }
            ?: branchOrders.firstOrNull { it.tableNumber == bill.tableNumber && it.guestName.isNotBlank() }?.guestName
            ?: activeGuestName
        val msg = WhatsAppInvoiceUtils.buildInvoiceMessage(
            bill = bill,
            orders = branchOrders,
            guestName = billGuest,
            guestPhone = billPhone,
            branch = branch,
            overrideTipInr = overrideTip,
            overrideMethod = overrideMethod,
            overrideStatus = overrideStatus
        )
        WhatsAppInvoiceUtils.openWhatsAppInvoice(context, billPhone, msg)
    }

    // Unified Multi-Branch Portal Login Gate
    val currentPortal = activePortal
    if (currentPortal == null) {
        PortalLoginScreen(
            tables = tables,
            defaultBranch = initialBranchFromDeepLink ?: activeBranch,
            defaultTableNumber = initialTableFromDeepLink ?: activeTable,
            googleDisplayName = userDisplayName,
            googleAccountEmail = googleAccountEmail,
            isGoogleSignedIn = true,
            onPortalUnlocked = { role, displayName, branch, email, phone, tableNum ->
                customerTab = CustomerTab.MENU
                val resolvedBranch = branch ?: RestaurantBranch.VESU
                activeBranch = resolvedBranch
                ownerView = OwnerView.OVERVIEW
                activePortal = role
                pendingSessionUnlock = PendingPortalUnlock(
                    role = role,
                    displayName = displayName,
                    branch = branch,
                    customerEmail = email,
                    customerPhone = phone,
                    tableNumber = tableNum
                )
            },
            onSignOutGoogle = {
                lockAndReturnToLogin()
                signOut(credentialManager, scope, onSignedOut)
            }
        )
        return
    }

    val activeTableOrderCount = remember(orders, activeTable) {
        orders.count {
            it.tableNumber.toInt() == activeTable &&
                !it.billed &&
                OrderStatus.safeValueOf(it.status) != OrderStatus.SERVED
        }
    }

    if (showQrScanner && currentPortal == UserRole.CUSTOMER) {
        QrScannerScreen(
            tables = tables,
            activeTableNumber = activeTable,
            onTableSelected = { num ->
                restaurantVm.selectTable(num, bookLiveForCustomer = true)
                customerTab = CustomerTab.MENU
            },
            onClose = { showQrScanner = false }
        )
        return
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavRail = maxWidth >= 600.dp && currentPortal == UserRole.CUSTOMER

        Scaffold(
            snackbarHost = { SnackbarHost(snackbarHostState) },
            contentWindowInsets = WindowInsets.navigationBars,
            topBar = {
                Column(modifier = Modifier.fillMaxWidth()) {
                    TopAppBar(
                        title = {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                GeethaStoreLogoMark(
                                    size = 34.dp,
                                    showPureVegLabel = false
                                )
                                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    GeethaSignatureWordmark(
                                        letterHeight = 12.dp,
                                        secondaryText = when (currentPortal) {
                                            UserRole.CUSTOMER -> "${effectiveBranch.label.uppercase()} MENU"
                                            UserRole.KITCHEN -> "${effectiveBranch.label.uppercase()} KITCHEN"
                                            UserRole.HOST -> "${effectiveBranch.label.uppercase()} HOST"
                                            UserRole.OWNER -> "OWNER • ALL"
                                        },
                                        secondaryFontSize = 7.5.sp,
                                        secondaryLetterSpacing = 1.4.sp,
                                        blueColor = GeethaBrandBlueBright,
                                        yellowColor = GeethaBrandYellow,
                                        stacked = true
                                    )
                                    Text(
                                        text = when (currentPortal) {
                                            UserRole.CUSTOMER -> "$activeGuestName • ${effectiveBranch.label} T$activeTable"
                                            UserRole.KITCHEN -> "${effectiveBranch.label} Branch • Live Kitchen"
                                            UserRole.HOST -> "${effectiveBranch.label} Branch • Host Console"
                                            UserRole.OWNER -> when (ownerView) {
                                                OwnerView.OVERVIEW -> "Vesu & Bhatar Executive View"
                                                OwnerView.VESU -> "Owner Managing Vesu Branch"
                                                OwnerView.BHATAR -> "Owner Managing Bhatar Branch"
                                            }
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = AntiqueGoldSoft,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        },
                        actions = {
                            if (currentPortal == UserRole.CUSTOMER) {
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = Color.White.copy(alpha = 0.14f),
                                    border = BorderStroke(1.dp, AntiqueGoldSoft.copy(alpha = 0.55f)),
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(50))
                                        .clickable { showQrScanner = true }
                                        .testTag("top_scan_qr_button")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            Icons.Rounded.QrCodeScanner,
                                            contentDescription = "Scan Table QR",
                                            tint = GeethaBrandYellow,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(
                                            "T$activeTable",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = Color(0xFFFFF6E8),
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                                IconButton(
                                    onClick = { showHelpDesk = true },
                                    modifier = Modifier.testTag("top_help_desk_button")
                                ) {
                                    if (activeTableHelpCount > 0) {
                                        BadgedBox(badge = { Badge { Text("$activeTableHelpCount") } }) {
                                            Icon(
                                                Icons.Rounded.SupportAgent,
                                                contentDescription = "Help Desk",
                                                tint = Color(0xFFFFF6E8)
                                            )
                                        }
                                    } else {
                                        Icon(
                                            Icons.Rounded.SupportAgent,
                                            contentDescription = "Help Desk",
                                            tint = Color(0xFFFFF6E8)
                                        )
                                    }
                                }
                            }
                            IconButton(
                                onClick = { lockAndReturnToLogin() },
                                modifier = Modifier.testTag("switch_portal_lock_button")
                            ) {
                                Icon(
                                    Icons.Rounded.Lock,
                                    contentDescription = "Lock & Switch Portal",
                                    tint = Color(0xFFFFF6E8)
                                )
                            }
                            Box {
                                IconButton(
                                    onClick = { showOverflow = true },
                                    modifier = Modifier.testTag("overflow_menu_button")
                                ) {
                                    Icon(
                                        Icons.Rounded.MoreVert,
                                        contentDescription = "More options",
                                        tint = Color(0xFFFFF6E8)
                                    )
                                }
                                DropdownMenu(
                                    expanded = showOverflow,
                                    onDismissRequest = { showOverflow = false },
                                    shape = RoundedCornerShape(36.dp)
                                ) {
                                    DropdownMenuItem(
                                        text = { Text("Switch Portal / Branch Login") },
                                        leadingIcon = { Icon(Icons.Rounded.Lock, contentDescription = null) },
                                        onClick = {
                                            showOverflow = false
                                            lockAndReturnToLogin()
                                        }
                                    )
                                    if (currentPortal == UserRole.HOST || currentPortal == UserRole.OWNER) {
                                        DropdownMenuItem(
                                            text = { Text("AI Dish Photo Studio") },
                                            leadingIcon = { Icon(Icons.Rounded.AutoAwesome, contentDescription = null) },
                                            onClick = {
                                                showOverflow = false
                                                showPhotoStudio = true
                                            }
                                        )
                                    }
                                    if (currentPortal == UserRole.CUSTOMER) {
                                        DropdownMenuItem(
                                            text = { Text("Help Desk") },
                                            leadingIcon = { Icon(Icons.Rounded.SupportAgent, contentDescription = null) },
                                            onClick = {
                                                showOverflow = false
                                                showHelpDesk = true
                                            }
                                        )
                                        DropdownMenuItem(
                                            text = { Text("Scan / Change Table") },
                                            leadingIcon = { Icon(Icons.Rounded.QrCodeScanner, contentDescription = null) },
                                            onClick = {
                                                showOverflow = false
                                                showQrScanner = true
                                            }
                                        )
                                    }
                                    DropdownMenuItem(
                                        text = { Text("Sign Out Google Account") },
                                        leadingIcon = { Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null) },
                                        onClick = {
                                            showOverflow = false
                                            lockAndReturnToLogin()
                                            signOut(credentialManager, scope, onSignedOut)
                                        }
                                    )
                                }
                            }
                        },
                        colors = TopAppBarDefaults.topAppBarColors(
                            containerColor = DeepSpiceSecondary
                        ),
                        modifier = Modifier.clip(
                            RoundedCornerShape(bottomStart = 28.dp, bottomEnd = 28.dp)
                        )
                    )
                    // 7-star brushed antique-brass curved pill accent beneath the TopAppBar
                    Box(
                        modifier = Modifier
                            .padding(horizontal = 24.dp, vertical = 2.dp)
                            .fillMaxWidth()
                            .height(3.dp)
                            .clip(RoundedCornerShape(50))
                            .background(
                                Brush.horizontalGradient(
                                    colors = listOf(
                                        TurmericGold.copy(alpha = 0.55f),
                                        AntiqueGoldSoft,
                                        TurmericGold,
                                        AntiqueGoldSoft,
                                        TurmericGold.copy(alpha = 0.55f)
                                    )
                                )
                            )
                    )
                    // Owner Supreme Branch Switcher Strip
                    if (currentPortal == UserRole.OWNER) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(MaterialTheme.colorScheme.surfaceContainerLow)
                                .padding(horizontal = 16.dp, vertical = 6.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OwnerView.entries.forEach { tab ->
                                FilterChip(
                                    selected = ownerView == tab,
                                    onClick = { ownerView = tab },
                                    label = { Text(tab.label, fontWeight = FontWeight.SemiBold) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = DeepSpiceSecondary,
                                        selectedLabelColor = AntiqueGoldSoft
                                    ),
                                    modifier = Modifier.testTag("owner_switcher_${tab.name.lowercase()}")
                                )
                            }
                        }
                    }
                }
            },
            bottomBar = {
                if (currentPortal == UserRole.CUSTOMER && !useNavRail) {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surfaceContainer,
                        modifier = Modifier.clip(
                            RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
                        )
                    ) {
                        CustomerTab.entries.forEach { tab ->
                            val icon = when (tab) {
                                CustomerTab.MENU -> Icons.Rounded.MenuBook
                                CustomerTab.TRACKER -> Icons.Rounded.ReceiptLong
                                CustomerTab.CONCIERGE -> Icons.Rounded.AutoAwesome
                            }
                            NavigationBarItem(
                                selected = customerTab == tab,
                                onClick = { customerTab = tab },
                                icon = {
                                    if (tab == CustomerTab.TRACKER && activeTableOrderCount > 0) {
                                        BadgedBox(badge = { Badge { Text("$activeTableOrderCount") } }) {
                                            Icon(icon, contentDescription = tab.label)
                                        }
                                    } else {
                                        Icon(icon, contentDescription = tab.label)
                                    }
                                },
                                label = { Text(tab.label) },
                                modifier = Modifier.testTag("nav_tab_${tab.name.lowercase()}")
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useNavRail) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surfaceContainer,
                        modifier = Modifier
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(topEnd = 28.dp, bottomEnd = 28.dp))
                    ) {
                        Spacer(modifier = Modifier.height(12.dp))
                        CustomerTab.entries.forEach { tab ->
                            val icon = when (tab) {
                                CustomerTab.MENU -> Icons.Rounded.MenuBook
                                CustomerTab.TRACKER -> Icons.Rounded.ReceiptLong
                                CustomerTab.CONCIERGE -> Icons.Rounded.AutoAwesome
                            }
                            NavigationRailItem(
                                selected = customerTab == tab,
                                onClick = { customerTab = tab },
                                icon = {
                                    if (tab == CustomerTab.TRACKER && activeTableOrderCount > 0) {
                                        BadgedBox(badge = { Badge { Text("$activeTableOrderCount") } }) {
                                            Icon(icon, contentDescription = tab.label)
                                        }
                                    } else {
                                        Icon(icon, contentDescription = tab.label)
                                    }
                                },
                                label = { Text(tab.label) }
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                    if (currentPortal != UserRole.OWNER && isSeeding && orders.isEmpty() && tables.isEmpty()) {
                        Column(
                            modifier = Modifier.fillMaxSize(),
                            verticalArrangement = Arrangement.Center,
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            CircularProgressIndicator()
                            Spacer(modifier = Modifier.height(12.dp))
                            Text(
                                "Preparing Geeta Restaurant (${effectiveBranch.label})...",
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                    } else {
                        when (currentPortal) {
                            UserRole.CUSTOMER -> when (customerTab) {
                                CustomerTab.MENU -> CustomerMenuScreen(
                                    tableNumber = activeTable,
                                    menuItems = menuItems,
                                    generatedPhotos = generatedPhotos,
                                    cartLines = cartLines,
                                    tableOrderNote = orderNote,
                                    isSubmittingOrder = isSubmitting,
                                    onAddToCart = restaurantVm::addToCart,
                                    onUpdateCartQuantity = restaurantVm::updateCartQuantity,
                                    onUpdateNote = restaurantVm::updateTableOrderNote,
                                    onPlaceOrder = restaurantVm::placeOrder,
                                    onOpenOrderTracker = { customerTab = CustomerTab.TRACKER }
                                )
                                CustomerTab.TRACKER -> LiveOrderTrackerScreen(
                                    tableNumber = activeTable,
                                    guestPhone = activeCustomerPhone
                                        ?: tables.firstOrNull { it.tableNumber.toInt() == activeTable }?.guestPhone,
                                    orders = orders,
                                    bills = bills,
                                    onEndDinnerAndBill = { unbilled ->
                                        restaurantVm.requestEndDinnerAndBill(activeTable, unbilled)
                                    },
                                    onOpenExistingBill = restaurantVm::openExistingBill,
                                    onGoToMenu = { customerTab = CustomerTab.MENU },
                                    onOpenHelpDesk = { showHelpDesk = true }
                                )
                                CustomerTab.CONCIERGE -> AiConciergeScreen(
                                    aiViewModel = aiVm,
                                    onOpenPhotoStudio = { showPhotoStudio = true }
                                )
                            }
                            UserRole.KITCHEN -> KitchenDisplayScreen(
                                orders = orders,
                                onAdvanceOrder = restaurantVm::advanceOrderStatus
                            )
                            UserRole.HOST -> HostManagerScreen(
                                branch = effectiveBranch,
                                tables = tables,
                                menuItems = menuItems,
                                orders = orders,
                                bills = bills,
                                expenses = expenses,
                                employees = employees,
                                leaves = leaves,
                                helpRequests = helpRequests,
                                onServeReadyOrder = { ord ->
                                    restaurantVm.advanceOrderStatus(ord, OrderStatus.SERVED)
                                },
                                onEndTableOrdersAndBill = { tableNum, unbilled ->
                                    restaurantVm.requestEndDinnerAndBill(tableNum, unbilled)
                                },
                                onConfirmBillPaid = { billToPay ->
                                    restaurantVm.confirmBillPaid(billToPay)
                                    sendBillWhatsApp(
                                        bill = billToPay,
                                        branch = effectiveBranch,
                                        branchTables = tables,
                                        branchOrders = orders,
                                        overrideStatus = PaymentStatus.PAID
                                    )
                                },
                                onSendBillWhatsApp = { billToSend ->
                                    sendBillWhatsApp(
                                        bill = billToSend,
                                        branch = effectiveBranch,
                                        branchTables = tables,
                                        branchOrders = orders
                                    )
                                },
                                onBookTable = restaurantVm::bookTableAsHost,
                                onReleaseTable = restaurantVm::releaseTableAsHost,
                                onOpenPhotoStudio = { showPhotoStudio = true },
                                onSaveMenuItem = mgmtVm::saveMenuItem,
                                onDeleteMenuItem = mgmtVm::deleteMenuItem,
                                onAddExpense = mgmtVm::addExpense,
                                onDeleteExpense = mgmtVm::deleteExpense,
                                onSaveEmployee = mgmtVm::saveEmployee,
                                onToggleSalaryPaid = mgmtVm::toggleSalaryPaid,
                                onDeleteEmployee = mgmtVm::deleteEmployee,
                                onLogLeave = mgmtVm::logEmployeeLeave,
                                onDeleteLeave = mgmtVm::deleteLeave,
                                onUpdateHelpStatus = mgmtVm::updateHelpRequestStatus
                            )
                            UserRole.OWNER -> when (ownerView) {
                                OwnerView.OVERVIEW -> OwnerSupremeOverviewScreen(
                                    vesu = BranchSnapshot(
                                        branch = RestaurantBranch.VESU,
                                        tables = (vesuTables as? DataUiState.Success)?.data ?: emptyList(),
                                        orders = (vesuOrders as? DataUiState.Success)?.data ?: emptyList(),
                                        bills = (vesuBills as? DataUiState.Success)?.data ?: emptyList(),
                                        expenses = (vesuExpenses as? DataUiState.Success)?.data ?: emptyList(),
                                        employees = (vesuEmployees as? DataUiState.Success)?.data ?: emptyList(),
                                        helpRequests = (vesuHelp as? DataUiState.Success)?.data ?: emptyList()
                                    ),
                                    bhatar = BranchSnapshot(
                                        branch = RestaurantBranch.BHATAR,
                                        tables = (bhatarTables as? DataUiState.Success)?.data ?: emptyList(),
                                        orders = (bhatarOrders as? DataUiState.Success)?.data ?: emptyList(),
                                        bills = (bhatarBills as? DataUiState.Success)?.data ?: emptyList(),
                                        expenses = (bhatarExpenses as? DataUiState.Success)?.data ?: emptyList(),
                                        employees = (bhatarEmployees as? DataUiState.Success)?.data ?: emptyList(),
                                        helpRequests = (bhatarHelp as? DataUiState.Success)?.data ?: emptyList()
                                    ),
                                    onOpenBranch = { chosen ->
                                        ownerView = if (chosen == RestaurantBranch.BHATAR) OwnerView.BHATAR else OwnerView.VESU
                                    }
                                )
                                OwnerView.VESU, OwnerView.BHATAR -> HostManagerScreen(
                                    branch = effectiveBranch,
                                    tables = tables,
                                    menuItems = menuItems,
                                    orders = orders,
                                    bills = bills,
                                    expenses = expenses,
                                    employees = employees,
                                    leaves = leaves,
                                    helpRequests = helpRequests,
                                    onServeReadyOrder = { ord ->
                                        restaurantVm.advanceOrderStatus(ord, OrderStatus.SERVED)
                                    },
                                    onEndTableOrdersAndBill = { tableNum, unbilled ->
                                        restaurantVm.requestEndDinnerAndBill(tableNum, unbilled)
                                    },
                                    onConfirmBillPaid = { billToPay ->
                                        restaurantVm.confirmBillPaid(billToPay)
                                        sendBillWhatsApp(
                                            bill = billToPay,
                                            branch = effectiveBranch,
                                            branchTables = tables,
                                            branchOrders = orders,
                                            overrideStatus = PaymentStatus.PAID
                                        )
                                    },
                                    onSendBillWhatsApp = { billToSend ->
                                        sendBillWhatsApp(
                                            bill = billToSend,
                                            branch = effectiveBranch,
                                            branchTables = tables,
                                            branchOrders = orders
                                        )
                                    },
                                    onBookTable = restaurantVm::bookTableAsHost,
                                    onReleaseTable = restaurantVm::releaseTableAsHost,
                                    onOpenPhotoStudio = { showPhotoStudio = true },
                                    onSaveMenuItem = mgmtVm::saveMenuItem,
                                    onDeleteMenuItem = mgmtVm::deleteMenuItem,
                                    onAddExpense = mgmtVm::addExpense,
                                    onDeleteExpense = mgmtVm::deleteExpense,
                                    onSaveEmployee = mgmtVm::saveEmployee,
                                    onToggleSalaryPaid = mgmtVm::toggleSalaryPaid,
                                    onDeleteEmployee = mgmtVm::deleteEmployee,
                                    onLogLeave = mgmtVm::logEmployeeLeave,
                                    onDeleteLeave = mgmtVm::deleteLeave,
                                    onUpdateHelpStatus = mgmtVm::updateHelpRequestStatus
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    // Customer Help Desk Sheet (strictly scoped to customer's branch)
    if (showHelpDesk && currentPortal == UserRole.CUSTOMER) {
        val tableHelpRequests = remember(helpRequests, activeTable) {
            helpRequests.filter { it.tableNumber.toInt() == activeTable }
        }
        CustomerHelpDeskSheet(
            tableNumber = activeTable,
            guestName = activeGuestName,
            tableRequests = tableHelpRequests,
            onSendRequest = { topic, msg ->
                mgmtVm.sendHelpRequest(activeTable, activeGuestName, topic, msg)
            },
            onDismiss = { showHelpDesk = false }
        )
    }

    // Bill & UPI QR Dialog (auto-sends branch-tagged WhatsApp invoice on Paid)
    val bill = activeBillDialog
    if (bill != null) {
        val billPhone = activeCustomerPhone?.takeIf { it.isNotBlank() }
            ?: tables.firstOrNull { it.tableNumber == bill.tableNumber }?.guestPhone?.takeIf { it.isNotBlank() }
            ?: orders.firstOrNull { it.tableNumber == bill.tableNumber && !it.guestPhone.isNullOrBlank() }?.guestPhone
        BillPaymentDialog(
            bill = bill,
            guestPhone = billPhone,
            onSelectPaymentMethod = { method, tip ->
                restaurantVm.selectBillPaymentMethod(bill, method, tip)
            },
            onMarkPaidByHost = { selectedTip ->
                restaurantVm.confirmBillPaid(bill)
                sendBillWhatsApp(
                    bill = bill,
                    branch = effectiveBranch,
                    branchTables = tables,
                    branchOrders = orders,
                    overrideTip = selectedTip,
                    overrideStatus = PaymentStatus.PAID
                )
            },
            onSendWhatsAppInvoice = { selectedTip, selectedMethod, selectedStatus ->
                sendBillWhatsApp(
                    bill = bill,
                    branch = effectiveBranch,
                    branchTables = tables,
                    branchOrders = orders,
                    overrideTip = selectedTip,
                    overrideMethod = selectedMethod,
                    overrideStatus = selectedStatus
                )
            },
            onDismiss = restaurantVm::dismissBillDialog
        )
    }

    // AI Dish Photo Studio Sheet
    if (showPhotoStudio) {
        PhotoStudioSheet(
            menuItems = menuItems,
            aiViewModel = aiVm,
            onAppliedToDish = { dishName ->
                aiVm.resetPhotoGenState()
                scope.launch {
                    snackbarHostState.showSnackbar("Applied new AI photo to $dishName!")
                }
            },
            onDismiss = { showPhotoStudio = false }
        )
    }
}
