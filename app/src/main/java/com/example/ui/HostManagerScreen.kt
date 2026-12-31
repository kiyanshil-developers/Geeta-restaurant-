package com.example.ui

import android.content.ClipData
import androidx.compose.foundation.BorderStroke
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.EventSeat
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.RestaurantMenu
import androidx.compose.material.icons.rounded.RoomService
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.SupportAgent
import androidx.compose.material.icons.rounded.TableRestaurant
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.example.auth.RolePortalAuth
import com.example.data.Bill
import com.example.data.DiningTable
import com.example.data.Employee
import com.example.data.EmployeeLeave
import com.example.data.Expense
import com.example.data.ExpenseCategory
import com.example.data.HelpRequest
import com.example.data.HelpRequestStatus
import com.example.data.HelpTopic
import com.example.data.MenuCategory
import com.example.data.MenuItem
import com.example.data.Order
import com.example.data.OrderStatus
import com.example.data.PaymentMethod
import com.example.data.PaymentStatus
import com.example.data.RestaurantBranch
import com.example.data.ShiftType
import com.example.data.SpiceLevel
import com.example.data.StaffRole
import com.example.data.TableStatus
import com.example.ui.theme.CardamomContainer
import com.example.ui.theme.CardamomTertiary
import com.example.ui.theme.DeepSpiceSecondary
import com.example.ui.theme.SaffronPrimary
import com.example.ui.theme.TurmericContainer
import com.example.ui.theme.TurmericGold
import com.example.util.QrCodeUtils

private enum class HostTab(val label: String) {
    FLOOR("Floor"),
    MENU("Menu"),
    FINANCE("Finance"),
    STAFF("Staff")
}

@Composable
fun HostManagerScreen(
    branch: RestaurantBranch = RestaurantBranch.VESU,
    tables: List<DiningTable>,
    menuItems: List<MenuItem>,
    orders: List<Order>,
    bills: List<Bill>,
    expenses: List<Expense>,
    employees: List<Employee>,
    leaves: List<EmployeeLeave>,
    helpRequests: List<HelpRequest>,
    onServeReadyOrder: (Order) -> Unit,
    onEndTableOrdersAndBill: (Int, List<Order>) -> Unit,
    onConfirmBillPaid: (Bill) -> Unit,
    onSendBillWhatsApp: (Bill) -> Unit = {},
    onBookTable: (Int, String, String?) -> Unit,
    onReleaseTable: (Int) -> Unit,
    onOpenPhotoStudio: () -> Unit,
    onSaveMenuItem: (String?, String, MenuCategory, String, Long, Long, SpiceLevel, Boolean, Boolean, String) -> Unit,
    onDeleteMenuItem: (String, String) -> Unit,
    onAddExpense: (String, ExpenseCategory, Long, String, String?) -> Unit,
    onDeleteExpense: (String) -> Unit,
    onSaveEmployee: (String?, String, StaffRole, ShiftType, String, Long, String?, Boolean, String?) -> Unit,
    onToggleSalaryPaid: (Employee, Boolean, Long, Boolean) -> Unit,
    onDeleteEmployee: (String, String) -> Unit,
    onLogLeave: (Employee, String, String, Long) -> Unit,
    onDeleteLeave: (String) -> Unit,
    onUpdateHelpStatus: (String, HelpRequestStatus) -> Unit
) {
    var selectedTab by remember { mutableStateOf(HostTab.FLOOR) }
    val pendingHelpCount = remember(helpRequests) {
        helpRequests.count { HelpRequestStatus.safeValueOf(it.status) != HelpRequestStatus.RESOLVED }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        PrimaryTabRow(
            selectedTabIndex = selectedTab.ordinal,
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
        ) {
            HostTab.entries.forEach { tab ->
                val icon = when (tab) {
                    HostTab.FLOOR -> Icons.Rounded.TableRestaurant
                    HostTab.MENU -> Icons.Rounded.RestaurantMenu
                    HostTab.FINANCE -> Icons.Rounded.TrendingUp
                    HostTab.STAFF -> Icons.Rounded.Badge
                }
                Tab(
                    selected = selectedTab == tab,
                    onClick = { selectedTab = tab },
                    icon = {
                        if (tab == HostTab.FLOOR && pendingHelpCount > 0) {
                            BadgedBox(badge = { Badge { Text("$pendingHelpCount") } }) {
                                Icon(icon, contentDescription = tab.label, modifier = Modifier.size(20.dp))
                            }
                        } else {
                            Icon(icon, contentDescription = tab.label, modifier = Modifier.size(20.dp))
                        }
                    },
                    text = { Text(tab.label, maxLines = 1) },
                    modifier = Modifier.testTag("host_tab_${tab.name.lowercase()}")
                )
            }
        }

        when (selectedTab) {
            HostTab.FLOOR -> HostFloorTab(
                branch = branch,
                tables = tables,
                orders = orders,
                bills = bills,
                helpRequests = helpRequests,
                onServeReadyOrder = onServeReadyOrder,
                onEndTableOrdersAndBill = onEndTableOrdersAndBill,
                onConfirmBillPaid = onConfirmBillPaid,
                onSendBillWhatsApp = onSendBillWhatsApp,
                onBookTable = onBookTable,
                onReleaseTable = onReleaseTable,
                onOpenPhotoStudio = onOpenPhotoStudio,
                onUpdateHelpStatus = onUpdateHelpStatus
            )
            HostTab.MENU -> HostMenuManagerTab(
                menuItems = menuItems,
                onSaveMenuItem = onSaveMenuItem,
                onDeleteMenuItem = onDeleteMenuItem
            )
            HostTab.FINANCE -> HostFinanceTab(
                bills = bills,
                expenses = expenses,
                onAddExpense = onAddExpense,
                onDeleteExpense = onDeleteExpense
            )
            HostTab.STAFF -> HostStaffTab(
                employees = employees,
                leaves = leaves,
                onSaveEmployee = onSaveEmployee,
                onToggleSalaryPaid = onToggleSalaryPaid,
                onDeleteEmployee = onDeleteEmployee,
                onLogLeave = onLogLeave,
                onDeleteLeave = onDeleteLeave
            )
        }
    }
}

@Composable
private fun HostFloorTab(
    branch: RestaurantBranch = RestaurantBranch.VESU,
    tables: List<DiningTable>,
    orders: List<Order>,
    bills: List<Bill>,
    helpRequests: List<HelpRequest>,
    onServeReadyOrder: (Order) -> Unit,
    onEndTableOrdersAndBill: (Int, List<Order>) -> Unit,
    onConfirmBillPaid: (Bill) -> Unit,
    onSendBillWhatsApp: (Bill) -> Unit = {},
    onBookTable: (Int, String, String?) -> Unit,
    onReleaseTable: (Int) -> Unit,
    onOpenPhotoStudio: () -> Unit,
    onUpdateHelpStatus: (String, HelpRequestStatus) -> Unit
) {
    val context = LocalContext.current
    var qrPreviewTable by remember { mutableStateOf<Int?>(null) }
    var manageTableNum by remember { mutableStateOf<Int?>(null) }

    val readyOrders = remember(orders) {
        orders.filter { OrderStatus.safeValueOf(it.status) == OrderStatus.READY }
    }
    val activeHelpRequests = remember(helpRequests) {
        helpRequests.filter { HelpRequestStatus.safeValueOf(it.status) != HelpRequestStatus.RESOLVED }
    }
    val openBills = remember(bills) {
        bills.filter { PaymentStatus.safeValueOf(it.paymentStatus) != PaymentStatus.PAID }
    }
    val settledRevenue = remember(bills) {
        bills.filter { PaymentStatus.safeValueOf(it.paymentStatus) == PaymentStatus.PAID }
            .sumOf { it.grandTotalInr }
    }
    val bookedCount = remember(tables) {
        tables.count { TableStatus.safeValueOf(it.status) != TableStatus.AVAILABLE }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val gridColumns = when {
            maxWidth >= 840.dp -> 6
            maxWidth >= 560.dp -> 4
            else -> 3
        }
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
        item {
            Card(
                shape = RoundedCornerShape(32.dp),
                colors = CardDefaults.cardColors(containerColor = DeepSpiceSecondary),
                border = BorderStroke(1.5.dp, TurmericGold.copy(alpha = 0.7f)),
                elevation = CardDefaults.cardElevation(defaultElevation = 6.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                "${branch.label} Branch • Settled Revenue",
                                style = MaterialTheme.typography.labelMedium,
                                color = Color(0xFFF6E3CE)
                            )
                            Text(
                                "₹$settledRevenue",
                                style = MaterialTheme.typography.displayMedium,
                                color = Color.White
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(24.dp),
                            color = Color.White.copy(alpha = 0.14f)
                        ) {
                            Text(
                                "$bookedCount / 12 Booked Live",
                                style = MaterialTheme.typography.labelLarge,
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                            )
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = onOpenPhotoStudio,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = SaffronPrimary,
                                contentColor = Color.White
                            ),
                            shape = RoundedCornerShape(24.dp),
                            modifier = Modifier
                                .weight(1.3f)
                                .height(48.dp)
                                .testTag("open_photo_studio_button")
                        ) {
                            Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("AI Photo Studio", maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        OutlinedButton(
                            onClick = { qrPreviewTable = 1 },
                            border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFEDC979)),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFFFFF6E8)),
                            shape = RoundedCornerShape(24.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("host_share_qr_hero_button")
                        ) {
                            Icon(Icons.Rounded.QrCode2, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Share QR", maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }
        }

        // Live Customer Help Desk Alerts
        if (activeHelpRequests.isNotEmpty()) {
            item {
                Text(
                    "Customer Help Desk Alerts (${activeHelpRequests.size})",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.secondary
                )
            }
            items(activeHelpRequests, key = { "help_${it.id}" }) { req ->
                val st = HelpRequestStatus.safeValueOf(req.status)
                Surface(
                    shape = RoundedCornerShape(26.dp),
                    color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.55f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Rounded.SupportAgent, contentDescription = null, tint = DeepSpiceSecondary)
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    "Table ${req.tableNumber} • ${HelpTopic.safeValueOf(req.topic).label}",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    "${req.guestName}" + if (!req.message.isNullOrBlank()) " — ${req.message}" else "",
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            if (st == HelpRequestStatus.PENDING) {
                                OutlinedButton(
                                    onClick = { onUpdateHelpStatus(req.id, HelpRequestStatus.ACKNOWLEDGED) },
                                    modifier = Modifier.weight(1f).height(48.dp)
                                ) { Text("On the Way") }
                            }
                            Button(
                                onClick = { onUpdateHelpStatus(req.id, HelpRequestStatus.RESOLVED) },
                                colors = ButtonDefaults.buttonColors(containerColor = CardamomTertiary),
                                modifier = Modifier.weight(1f).height(48.dp)
                            ) { Text("Resolve") }
                        }
                    }
                }
            }
        }

        // Ready Orders to Serve
        if (readyOrders.isNotEmpty()) {
            item {
                Text("Ready for Table Service", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            }
            items(readyOrders, key = { "ready_${it.id}" }) { order ->
                Surface(
                    shape = RoundedCornerShape(26.dp),
                    color = MaterialTheme.colorScheme.tertiaryContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                "Table ${order.tableNumber} • ${order.items.sumOf { it.quantity }} dishes ready",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onTertiaryContainer,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                order.items.joinToString { "${it.quantity}x ${it.name}" },
                                style = MaterialTheme.typography.bodySmall,
                                maxLines = 2
                            )
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Button(
                            onClick = { onServeReadyOrder(order) },
                            colors = ButtonDefaults.buttonColors(containerColor = CardamomTertiary)
                        ) {
                            Icon(Icons.Rounded.RoomService, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Serve")
                        }
                    }
                }
            }
        }

        // Open / Awaiting Settlement Bills
        if (openBills.isNotEmpty()) {
            item {
                Text("Bills Awaiting Settlement", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            }
            items(openBills, key = { "bill_${it.id}" }) { bill ->
                val billPhone = tables.firstOrNull { it.tableNumber == bill.tableNumber }?.guestPhone
                    ?.takeIf { it.isNotBlank() }
                    ?: orders.firstOrNull { it.tableNumber == bill.tableNumber && !it.guestPhone.isNullOrBlank() }?.guestPhone
                Surface(
                    shape = RoundedCornerShape(26.dp),
                    color = TurmericContainer,
                    border = BorderStroke(1.dp, TurmericGold.copy(alpha = 0.55f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                "Table ${bill.tableNumber} • ₹${bill.grandTotalInr}",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                buildString {
                                    append("${PaymentMethod.safeValueOf(bill.paymentMethod).label} • ${PaymentStatus.safeValueOf(bill.paymentStatus).label}")
                                    if (!billPhone.isNullOrBlank()) append("\nWA: $billPhone")
                                },
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                        IconButton(
                            onClick = { onSendBillWhatsApp(bill) },
                            modifier = Modifier.testTag("host_whatsapp_bill_${bill.id}")
                        ) {
                            Icon(
                                Icons.Rounded.Share,
                                contentDescription = "Send WhatsApp invoice",
                                tint = CardamomTertiary
                            )
                        }
                        Button(
                            onClick = { onConfirmBillPaid(bill) },
                            colors = ButtonDefaults.buttonColors(containerColor = CardamomTertiary),
                            modifier = Modifier.testTag("host_settle_bill_${bill.id}")
                        ) {
                            Icon(Icons.Rounded.Payments, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Mark Paid")
                        }
                    }
                }
            }
        }

        // Tables 1-12 Live Floor Grid
        item {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    "Live Tables 1–12 Floor Manager",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    "Tap any table to seat guests, end forgotten orders & bill, release, or show QR",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        items((1..12).chunked(gridColumns)) { rowNums ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                rowNums.forEach { num ->
                    val tbl = tables.firstOrNull { it.tableNumber.toInt() == num }
                    val status = TableStatus.safeValueOf(tbl?.status)
                    val isBooked = status != TableStatus.AVAILABLE
                    val unbilledCount = orders.count { it.tableNumber.toInt() == num && !it.billed }
                    val badgeColor = when (status) {
                        TableStatus.AVAILABLE -> CardamomTertiary
                        TableStatus.ACTIVE -> SaffronPrimary
                        TableStatus.BILL_REQUESTED -> TurmericGold
                        TableStatus.PAID -> CardamomTertiary
                    }
                    Surface(
                        shape = RoundedCornerShape(28.dp),
                        color = if (isBooked) {
                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f)
                        } else {
                            MaterialTheme.colorScheme.surfaceContainer
                        },
                        tonalElevation = 2.dp,
                        modifier = Modifier
                            .weight(1f)
                            .border(
                                width = if (isBooked) 1.5.dp else 1.dp,
                                color = if (isBooked) badgeColor else MaterialTheme.colorScheme.outlineVariant,
                                shape = RoundedCornerShape(28.dp)
                            )
                            .clip(RoundedCornerShape(28.dp))
                            .clickable { manageTableNum = num }
                            .testTag("host_table_card_$num")
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .clip(RoundedCornerShape(50))
                                        .background(badgeColor)
                                )
                                IconButton(
                                    onClick = { qrPreviewTable = num },
                                    modifier = Modifier.testTag("table_qr_btn_$num")
                                ) {
                                    Icon(
                                        Icons.Rounded.QrCode2,
                                        contentDescription = "Show QR code for Table $num",
                                        tint = MaterialTheme.colorScheme.secondary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                            Icon(
                                Icons.Rounded.TableRestaurant,
                                contentDescription = null,
                                tint = if (isBooked) SaffronPrimary else MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(24.dp)
                            )
                            Text("T$num", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text(
                                text = when {
                                    unbilledCount > 0 -> "$unbilledCount open ord"
                                    status == TableStatus.ACTIVE -> "Booked"
                                    else -> status.label
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isBooked) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                                fontWeight = if (isBooked) FontWeight.Bold else FontWeight.Normal,
                                textAlign = TextAlign.Center
                            )
                            val guest = tbl?.guestName?.takeIf { it.isNotBlank() }
                            if (guest != null && isBooked) {
                                Text(
                                    text = guest,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.secondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    textAlign = TextAlign.Center
                                )
                            }
                            val phone = tbl?.guestPhone?.takeIf { it.isNotBlank() }
                            if (phone != null && isBooked) {
                                Text(
                                    text = phone,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }
                }
            }
        }
        }
    }

    // Live Table Booking / End Orders / Release Dialog
    val activeManageNum = manageTableNum
    if (activeManageNum != null) {
        val tbl = tables.firstOrNull { it.tableNumber.toInt() == activeManageNum }
        val status = TableStatus.safeValueOf(tbl?.status)
        val tableUnbilledOrders = remember(orders, activeManageNum) {
            orders.filter { it.tableNumber.toInt() == activeManageNum && !it.billed }
        }
        var guestNameInput by remember(activeManageNum, tbl?.guestName) {
            mutableStateOf(tbl?.guestName.orEmpty())
        }
        var guestPhoneInput by remember(activeManageNum, tbl?.guestPhone) {
            mutableStateOf(tbl?.guestPhone.orEmpty())
        }
        var phoneError by remember(activeManageNum) { mutableStateOf<String?>(null) }
        val hasOpenBill = openBills.any { it.tableNumber.toInt() == activeManageNum }

        Dialog(onDismissRequest = { manageTableNum = null }) {
            Surface(
                shape = RoundedCornerShape(34.dp),
                color = MaterialTheme.colorScheme.background,
                tonalElevation = 6.dp
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("Table $activeManageNum", style = MaterialTheme.typography.headlineMedium)
                            Text(
                                text = if (status == TableStatus.ACTIVE) "Status: Booked (Live)" else "Status: ${status.label}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        IconButton(onClick = { manageTableNum = null }) {
                            Icon(Icons.Rounded.Close, contentDescription = "Close table dialog")
                        }
                    }

                    // Host action to End forgotten customer orders and generate bill
                    if (tableUnbilledOrders.isNotEmpty()) {
                        val runningTotal = tableUnbilledOrders.sumOf { it.totalInr }
                        Button(
                            onClick = {
                                onEndTableOrdersAndBill(activeManageNum, tableUnbilledOrders)
                                manageTableNum = null
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = DeepSpiceSecondary),
                            shape = RoundedCornerShape(24.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .testTag("host_end_table_orders_button")
                        ) {
                            Icon(Icons.Rounded.ReceiptLong, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("End Orders & Bill (₹$runningTotal)")
                        }
                    }

                    OutlinedTextField(
                        value = guestNameInput,
                        onValueChange = { guestNameInput = it.take(80) },
                        label = { Text("Guest / Family Name") },
                        placeholder = { Text("e.g. Patel Family") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = guestPhoneInput,
                        onValueChange = {
                            guestPhoneInput = it.take(20)
                            phoneError = null
                        },
                        label = { Text("Guest Phone (Optional)") },
                        placeholder = { Text("+91 98765 43210") },
                        leadingIcon = { Icon(Icons.Rounded.Phone, contentDescription = null) },
                        isError = phoneError != null,
                        supportingText = phoneError?.let { msg -> { Text(msg) } },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        modifier = Modifier.fillMaxWidth().testTag("host_guest_phone_input")
                    )

                    Button(
                        onClick = {
                            val validation = RolePortalAuth.validateOptionalPhone(guestPhoneInput)
                            if (validation != null) {
                                phoneError = validation
                            } else {
                                onBookTable(
                                    activeManageNum,
                                    guestNameInput,
                                    RolePortalAuth.sanitizePhone(guestPhoneInput)
                                )
                                manageTableNum = null
                            }
                        },
                        shape = RoundedCornerShape(24.dp),
                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("host_book_table_button")
                    ) {
                        Icon(Icons.Rounded.EventSeat, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(if (status == TableStatus.AVAILABLE) "Seat & Book Table" else "Update Guest Details")
                    }

                    val dialable = remember(guestPhoneInput) {
                        guestPhoneInput.filter { it.isDigit() || it == '+' }
                    }
                    if (dialable.count { it.isDigit() } >= 7) {
                        OutlinedButton(
                            onClick = {
                                val dialIntent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:$dialable"))
                                try {
                                    context.startActivity(dialIntent)
                                } catch (_: Exception) {
                                    phoneError = "No dialer app available on this device."
                                }
                            },
                            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("host_call_guest_button")
                        ) {
                            Icon(Icons.Rounded.Call, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Call Guest ($dialable)")
                        }
                    }

                    if (status != TableStatus.AVAILABLE && !hasOpenBill) {
                        OutlinedButton(
                            onClick = {
                                onReleaseTable(activeManageNum)
                                manageTableNum = null
                            },
                            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("host_release_table_button")
                        ) {
                            Text("Mark Table Available")
                        }
                    }

                    OutlinedButton(
                        onClick = {
                            manageTableNum = null
                            qrPreviewTable = activeManageNum
                        },
                        modifier = Modifier.fillMaxWidth().height(48.dp)
                    ) {
                        Icon(Icons.Rounded.QrCode2, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Show Table QR Code")
                    }
                }
            }
        }
    }

    // Printable Table QR Code Dialog
    // Universal Shareable Table QR Preview & Print Card Dialog
    val previewNum = qrPreviewTable
    if (previewNum != null) {
        var useWebLink by remember(previewNum) { mutableStateOf(true) }
        var customBaseUrl by remember(previewNum) { mutableStateOf(QrCodeUtils.DEFAULT_WEB_BASE_URL) }
        val activeLink = remember(previewNum, useWebLink, customBaseUrl, branch) {
            if (useWebLink) {
                QrCodeUtils.buildUniversalTableLink(previewNum, branch, customBaseUrl)
            } else {
                QrCodeUtils.buildTableDeepLink(previewNum, branch)
            }
        }
        val brandedBitmap = remember(previewNum, activeLink, branch) {
            QrCodeUtils.generateBrandedTableQrBitmap(previewNum, activeLink, branch)
        }
        Dialog(onDismissRequest = { qrPreviewTable = null }) {
            Surface(
                shape = RoundedCornerShape(36.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .verticalScroll(rememberScrollState())
                        .padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                "${branch.label} • Table $previewNum QR",
                                style = MaterialTheme.typography.headlineMedium,
                                color = MaterialTheme.colorScheme.secondary
                            )
                            Text(
                                "Send via WhatsApp/SMS or print for ${branch.label} table tents",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        IconButton(onClick = { qrPreviewTable = null }) {
                            Icon(
                                Icons.Rounded.Close,
                                contentDescription = "Close QR preview",
                                tint = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterChip(
                            selected = useWebLink,
                            onClick = { useWebLink = true },
                            label = { Text("Browser Link (All Phones)") },
                            modifier = Modifier.testTag("qr_mode_web_chip")
                        )
                        FilterChip(
                            selected = !useWebLink,
                            onClick = { useWebLink = false },
                            label = { Text("App Link") },
                            modifier = Modifier.testTag("qr_mode_app_chip")
                        )
                    }

                    if (useWebLink) {
                        OutlinedTextField(
                            value = customBaseUrl,
                            onValueChange = { customBaseUrl = it },
                            label = { Text("Restaurant Website / Share URL") },
                            leadingIcon = { Icon(Icons.Rounded.Link, contentDescription = null) },
                            singleLine = true,
                            shape = RoundedCornerShape(22.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("qr_custom_base_url_input")
                        )
                    }

                    if (brandedBitmap != null) {
                        Image(
                            bitmap = brandedBitmap.asImageBitmap(),
                            contentDescription = "Shareable branded QR code for Table $previewNum",
                            modifier = Modifier
                                .size(240.dp)
                                .clip(RoundedCornerShape(24.dp))
                        )
                    }

                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = activeLink,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                cm?.setPrimaryClip(
                                    ClipData.newPlainText("Geetha Table $previewNum Link", activeLink)
                                )
                                Toast.makeText(
                                    context,
                                    "Table $previewNum link copied!",
                                    Toast.LENGTH_SHORT
                                ).show()
                            },
                            shape = RoundedCornerShape(24.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("qr_copy_link_button")
                        ) {
                            Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Copy Link")
                        }
                        Button(
                            onClick = {
                                if (brandedBitmap != null) {
                                    QrCodeUtils.shareQrCard(context, previewNum, activeLink, brandedBitmap)
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = SaffronPrimary),
                            shape = RoundedCornerShape(24.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("qr_share_image_button")
                        ) {
                            Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Share QR")
                        }
                    }

                    // Quick table switcher row inside dialog
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedButton(
                            onClick = { qrPreviewTable = if (previewNum > 1) previewNum - 1 else 12 },
                            shape = RoundedCornerShape(22.dp),
                            modifier = Modifier.height(48.dp)
                        ) {
                            Text("Prev Table")
                        }
                        Text(
                            "Table $previewNum / 12",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold
                        )
                        OutlinedButton(
                            onClick = { qrPreviewTable = if (previewNum < 12) previewNum + 1 else 1 },
                            shape = RoundedCornerShape(22.dp),
                            modifier = Modifier.height(48.dp)
                        ) {
                            Text("Next Table")
                        }
                    }
                }
            }
        }
    }
}
