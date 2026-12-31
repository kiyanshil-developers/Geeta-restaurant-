package com.example.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material.icons.rounded.TableRestaurant
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.Bill
import com.example.data.DiningTable
import com.example.data.Employee
import com.example.data.Expense
import com.example.data.HelpRequest
import com.example.data.HelpRequestStatus
import com.example.data.Order
import com.example.data.OrderStatus
import com.example.data.PaymentStatus
import com.example.data.RestaurantBranch
import com.example.data.TableStatus
import com.example.ui.theme.AntiqueGoldSoft
import com.example.ui.theme.CardamomTertiary
import com.example.ui.theme.DeepSpiceSecondary
import com.example.ui.theme.SaffronPrimary
import com.example.ui.theme.TurmericGold

data class BranchSnapshot(
    val branch: RestaurantBranch,
    val tables: List<DiningTable>,
    val orders: List<Order>,
    val bills: List<Bill>,
    val expenses: List<Expense>,
    val employees: List<Employee>,
    val helpRequests: List<HelpRequest>
) {
    val settledRevenue: Long get() = bills
        .filter { PaymentStatus.safeValueOf(it.paymentStatus) == PaymentStatus.PAID }
        .sumOf { it.grandTotalInr }
    val totalExpenses: Long get() = expenses.sumOf { it.amountInr }
    val netProfit: Long get() = settledRevenue - totalExpenses
    val bookedTables: Int get() = tables.count { TableStatus.safeValueOf(it.status) != TableStatus.AVAILABLE }
    val activeOrders: Int get() = orders.count { OrderStatus.safeValueOf(it.status) != OrderStatus.SERVED }
    val unpaidSalaries: Int get() = employees.count { !it.salaryPaid }
    val openHelpAlerts: Int get() = helpRequests.count { HelpRequestStatus.safeValueOf(it.status) != HelpRequestStatus.RESOLVED }
}

@Composable
fun OwnerSupremeOverviewScreen(
    vesu: BranchSnapshot,
    bhatar: BranchSnapshot,
    onOpenBranch: (RestaurantBranch) -> Unit
) {
    val totalRevenue = vesu.settledRevenue + bhatar.settledRevenue
    val totalExpenses = vesu.totalExpenses + bhatar.totalExpenses
    val totalNetProfit = totalRevenue - totalExpenses
    val totalBookedTables = vesu.bookedTables + bhatar.bookedTables
    val totalActiveOrders = vesu.activeOrders + bhatar.activeOrders
    val totalStaff = vesu.employees.size + bhatar.employees.size
    val totalUnpaid = vesu.unpaidSalaries + bhatar.unpaidSalaries
    val totalHelp = vesu.openHelpAlerts + bhatar.openHelpAlerts

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val sideBySide = maxWidth >= 680.dp

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Supreme Owner Executive Hero Card
            item {
                Card(
                    shape = RoundedCornerShape(34.dp),
                    border = BorderStroke(1.8.dp, TurmericGold),
                    elevation = CardDefaults.cardElevation(defaultElevation = 10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                Brush.linearGradient(
                                    colors = listOf(
                                        Color(0xFF4A2510),
                                        DeepSpiceSecondary,
                                        SaffronPrimary
                                    )
                                )
                            )
                            .padding(20.dp)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(
                                        text = "SUPREME OWNER CONSOLE",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = AntiqueGoldSoft,
                                        letterSpacing = 1.6.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Text(
                                        text = "All Branches Combined",
                                        style = MaterialTheme.typography.headlineMedium,
                                        color = Color(0xFFFFFCF6),
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                Surface(
                                    shape = RoundedCornerShape(50.dp),
                                    color = Color.White.copy(alpha = 0.14f),
                                    border = BorderStroke(1.dp, AntiqueGoldSoft.copy(alpha = 0.6f))
                                ) {
                                    Text(
                                        text = "Vesu + Bhatar",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = AntiqueGoldSoft,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                    )
                                }
                            }

                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(1.5.dp)
                                    .background(AntiqueGoldSoft.copy(alpha = 0.45f))
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                OwnerHeroStat("Net Profit", "₹$totalNetProfit", AntiqueGoldSoft, Modifier.weight(1f))
                                OwnerHeroStat("Revenue", "₹$totalRevenue", Color.White, Modifier.weight(1f))
                                OwnerHeroStat("Expenses", "₹$totalExpenses", Color(0xFFFFD1B3), Modifier.weight(1f))
                            }
                        }
                    }
                }
            }

            // Combined Live Operational Pulse
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OwnerMiniKpi(
                        icon = Icons.Rounded.TableRestaurant,
                        label = "Booked",
                        value = "$totalBookedTables/24",
                        accent = SaffronPrimary,
                        modifier = Modifier.weight(1f)
                    )
                    OwnerMiniKpi(
                        icon = Icons.Rounded.ReceiptLong,
                        label = "Orders",
                        value = "$totalActiveOrders",
                        accent = TurmericGold,
                        modifier = Modifier.weight(1f)
                    )
                    OwnerMiniKpi(
                        icon = Icons.Rounded.Badge,
                        label = "Staff",
                        value = "$totalStaff",
                        accent = CardamomTertiary,
                        modifier = Modifier.weight(1f)
                    )
                    OwnerMiniKpi(
                        icon = Icons.Rounded.NotificationsActive,
                        label = "Alerts",
                        value = "$totalHelp",
                        accent = if (totalHelp > 0) Color(0xFFB32020) else CardamomTertiary,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            if (totalUnpaid > 0) {
                item {
                    Surface(
                        shape = RoundedCornerShape(24.dp),
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        border = BorderStroke(1.dp, TurmericGold.copy(alpha = 0.55f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(Icons.Rounded.AccountBalanceWallet, contentDescription = null, tint = SaffronPrimary)
                            Text(
                                text = "$totalUnpaid staff salaries pending across Vesu (${vesu.unpaidSalaries}) & Bhatar (${bhatar.unpaidSalaries}).",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                }
            }

            item {
                Text(
                    text = "Branch-by-Branch Live Control",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }

            // Side-by-side on tablets/landscape, stacked on phones
            if (sideBySide) {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        BranchExecutiveCard(vesu, onOpenBranch, Modifier.weight(1f))
                        BranchExecutiveCard(bhatar, onOpenBranch, Modifier.weight(1f))
                    }
                }
            } else {
                item { BranchExecutiveCard(vesu, onOpenBranch, Modifier.fillMaxWidth()) }
                item { BranchExecutiveCard(bhatar, onOpenBranch, Modifier.fillMaxWidth()) }
            }
        }
    }
}

@Composable
private fun OwnerHeroStat(label: String, value: String, color: Color, modifier: Modifier = Modifier) {
    Column(modifier = modifier) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = Color(0xFFF6E3CE))
        Text(value, style = MaterialTheme.typography.titleLarge, color = color, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun OwnerMiniKpi(
    icon: ImageVector,
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(26.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        shadowElevation = 3.dp,
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(vertical = 12.dp, horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(18.dp))
            Text(value, style = MaterialTheme.typography.titleMedium, color = accent, fontWeight = FontWeight.Bold)
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun BranchExecutiveCard(
    snap: BranchSnapshot,
    onOpenBranch: (RestaurantBranch) -> Unit,
    modifier: Modifier = Modifier
) {
    val profitColor = if (snap.netProfit >= 0L) CardamomTertiary else Color(0xFFB32020)

    Card(
        shape = RoundedCornerShape(32.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        border = BorderStroke(1.5.dp, TurmericGold.copy(alpha = 0.68f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 6.dp),
        modifier = modifier.testTag("owner_branch_card_${snap.branch.name.lowercase()}")
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(bottomStart = 22.dp, bottomEnd = 22.dp))
                    .background(
                        if (snap.branch == RestaurantBranch.VESU) DeepSpiceSecondary else SaffronPrimary
                    )
                    .padding(horizontal = 18.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(Icons.Rounded.Storefront, contentDescription = null, tint = AntiqueGoldSoft)
                    Column {
                        Text(
                            text = "${snap.branch.label} Branch",
                            style = MaterialTheme.typography.titleLarge,
                            color = Color.White,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "${snap.bookedTables}/12 Tables Booked • ${snap.activeOrders} Open Orders",
                            style = MaterialTheme.typography.labelSmall,
                            color = AntiqueGoldSoft
                        )
                    }
                }
            }
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Revenue", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text("₹${snap.settledRevenue}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Expenses", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text("₹${snap.totalExpenses}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Rounded.TrendingUp, contentDescription = null, tint = profitColor, modifier = Modifier.size(18.dp))
                        Text("Branch Profit", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    }
                    Text("₹${snap.netProfit}", style = MaterialTheme.typography.titleMedium, color = profitColor, fontWeight = FontWeight.Bold)
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Staff: ${snap.employees.size} (${snap.unpaidSalaries} unpaid)",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "Help Alerts: ${snap.openHelpAlerts}",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (snap.openHelpAlerts > 0) Color(0xFFB32020) else CardamomTertiary,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                Spacer(modifier = Modifier.height(2.dp))
                Button(
                    onClick = { onOpenBranch(snap.branch) },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (snap.branch == RestaurantBranch.VESU) DeepSpiceSecondary else SaffronPrimary
                    ),
                    shape = RoundedCornerShape(24.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("owner_open_${snap.branch.name.lowercase()}_button")
                ) {
                    Text("Manage ${snap.branch.label} Branch", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}
