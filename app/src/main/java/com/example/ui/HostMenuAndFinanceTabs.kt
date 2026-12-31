package com.example.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.RestaurantMenu
import androidx.compose.material.icons.rounded.TrendingDown
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.example.data.Bill
import com.example.data.DishPhotoCatalog
import com.example.data.Expense
import com.example.data.ExpenseCategory
import com.example.data.GeetaManagementRepository
import com.example.data.MenuCategory
import com.example.data.MenuItem
import com.example.data.PaymentStatus
import com.example.data.SpiceLevel
import com.example.ui.theme.CardamomContainer
import com.example.ui.theme.CardamomTertiary
import com.example.ui.theme.DeepSpiceSecondary
import com.example.ui.theme.SaffronPrimary
import com.example.ui.theme.TurmericContainer
import com.example.ui.theme.TurmericGold
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun HostMenuManagerTab(
    menuItems: List<MenuItem>,
    onSaveMenuItem: (
        existingId: String?,
        name: String,
        category: MenuCategory,
        description: String,
        priceInr: Long,
        prepMinutes: Long,
        spiceLevel: SpiceLevel,
        jainAvailable: Boolean,
        available: Boolean,
        photoKey: String
    ) -> Unit,
    onDeleteMenuItem: (itemId: String, name: String) -> Unit
) {
    var editingItem by remember { mutableStateOf<MenuItem?>(null) }
    var showAddDialog by remember { mutableStateOf(false) }
    var categoryFilter by remember { mutableStateOf<MenuCategory?>(null) }

    val displayed = remember(menuItems, categoryFilter) {
        if (categoryFilter == null) menuItems
        else menuItems.filter { it.category == categoryFilter?.name }
    }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Card(
                shape = RoundedCornerShape(30.dp),
                colors = CardDefaults.cardColors(containerColor = DeepSpiceSecondary),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            "Live Menu Manager",
                            style = MaterialTheme.typography.titleLarge,
                            color = Color.White
                        )
                        Text(
                            "${menuItems.size} dishes • Add new items or update prices live",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFFF3DEC0)
                        )
                    }
                    Button(
                        onClick = { showAddDialog = true },
                        colors = ButtonDefaults.buttonColors(containerColor = SaffronPrimary),
                        shape = RoundedCornerShape(24.dp),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("host_add_menu_item_button")
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Add Dish")
                    }
                }
            }
        }

        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = categoryFilter == null,
                    onClick = { categoryFilter = null },
                    label = { Text("All (${menuItems.size})") }
                )
                MenuCategory.entries.forEach { cat ->
                    FilterChip(
                        selected = categoryFilter == cat,
                        onClick = { categoryFilter = if (categoryFilter == cat) null else cat },
                        label = { Text(cat.label) }
                    )
                }
            }
        }

        if (displayed.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Rounded.RestaurantMenu,
                    title = "No dishes in this category",
                    subtitle = "Tap Add Dish above to publish a new item with rates and photo."
                )
            }
        } else {
            items(displayed, key = { it.id }) { item ->
                Card(
                    shape = RoundedCornerShape(28.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        DishPhotoView(
                            photoKey = item.photoKey,
                            itemId = item.id,
                            customBitmap = null,
                            contentDescription = item.name,
                            modifier = Modifier
                                .size(68.dp)
                                .clip(RoundedCornerShape(24.dp))
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = item.name,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${MenuCategory.safeValueOf(item.category).label} • ${item.prepMinutes}m",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = "₹${item.priceInr}",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = SaffronPrimary,
                                    fontWeight = FontWeight.Bold
                                )
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = if (item.available) CardamomContainer else MaterialTheme.colorScheme.errorContainer
                                ) {
                                    Text(
                                        text = if (item.available) "In Stock" else "Unavailable",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (item.available) CardamomTertiary else MaterialTheme.colorScheme.error,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                            }
                        }
                        IconButton(
                            onClick = { editingItem = item },
                            modifier = Modifier.testTag("host_edit_dish_${item.id}")
                        ) {
                            Icon(
                                Icons.Rounded.Edit,
                                contentDescription = "Edit ${item.name} price and details",
                                tint = MaterialTheme.colorScheme.secondary
                            )
                        }
                        IconButton(
                            onClick = { onDeleteMenuItem(item.id, item.name) },
                            modifier = Modifier.testTag("host_delete_dish_${item.id}")
                        ) {
                            Icon(
                                Icons.Rounded.DeleteOutline,
                                contentDescription = "Remove ${item.name}",
                                tint = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                }
            }
        }
    }

    if (showAddDialog || editingItem != null) {
        AddEditMenuItemDialog(
            existing = editingItem,
            onDismiss = {
                showAddDialog = false
                editingItem = null
            },
            onSave = { name, cat, desc, price, prep, spice, jain, avail, photoKey ->
                onSaveMenuItem(
                    editingItem?.id,
                    name,
                    cat,
                    desc,
                    price,
                    prep,
                    spice,
                    jain,
                    avail,
                    photoKey
                )
                showAddDialog = false
                editingItem = null
            }
        )
    }
}

@Composable
private fun AddEditMenuItemDialog(
    existing: MenuItem?,
    onDismiss: () -> Unit,
    onSave: (String, MenuCategory, String, Long, Long, SpiceLevel, Boolean, Boolean, String) -> Unit
) {
    var name by remember(existing?.id) { mutableStateOf(existing?.name.orEmpty()) }
    var description by remember(existing?.id) { mutableStateOf(existing?.description.orEmpty()) }
    var priceText by remember(existing?.id) { mutableStateOf(existing?.priceInr?.toString().orEmpty()) }
    var prepText by remember(existing?.id) { mutableStateOf((existing?.prepMinutes ?: 15L).toString()) }
    var category by remember(existing?.id) { mutableStateOf(MenuCategory.safeValueOf(existing?.category)) }
    var spice by remember(existing?.id) { mutableStateOf(SpiceLevel.safeValueOf(existing?.spiceLevel)) }
    var jainAvailable by remember(existing?.id) { mutableStateOf(existing?.jainAvailable ?: true) }
    var available by remember(existing?.id) { mutableStateOf(existing?.available ?: true) }
    var photoKey by remember(existing?.id) { mutableStateOf(existing?.photoKey ?: "paneer") }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(34.dp),
            color = MaterialTheme.colorScheme.background,
            tonalElevation = 6.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (existing == null) "Add New Dish" else "Edit Dish & Price",
                        style = MaterialTheme.typography.headlineMedium
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Rounded.Close, contentDescription = "Close dish editor")
                    }
                }

                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it.take(80); errorMsg = null },
                    label = { Text("Dish Name *") },
                    placeholder = { Text("e.g. Shahi Paneer") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("dish_name_input")
                )

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = priceText,
                        onValueChange = { priceText = it.filter(Char::isDigit).take(5); errorMsg = null },
                        label = { Text("Rate (₹) *") },
                        placeholder = { Text("240") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f).testTag("dish_price_input")
                    )
                    OutlinedTextField(
                        value = prepText,
                        onValueChange = { prepText = it.filter(Char::isDigit).take(3) },
                        label = { Text("Prep (min)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f)
                    )
                }

                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it.take(240) },
                    label = { Text("Short Description") },
                    placeholder = { Text("Ingredients, style, served with...") },
                    maxLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )

                Text("Category", style = MaterialTheme.typography.labelLarge)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    MenuCategory.entries.forEach { cat ->
                        FilterChip(
                            selected = category == cat,
                            onClick = { category = cat },
                            label = { Text(cat.label) }
                        )
                    }
                }

                Text("Spice Level", style = MaterialTheme.typography.labelLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    SpiceLevel.entries.forEach { level ->
                        FilterChip(
                            selected = spice == level,
                            onClick = { spice = level },
                            label = { Text(level.label) }
                        )
                    }
                }

                Text("Matching Dish Photo", style = MaterialTheme.typography.labelLarge)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    DishPhotoCatalog.options.forEach { opt ->
                        FilterChip(
                            selected = photoKey == opt.key,
                            onClick = { photoKey = opt.key },
                            label = { Text(opt.label) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = SaffronPrimary,
                                selectedLabelColor = Color.White
                            )
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Jain Option Available", style = MaterialTheme.typography.bodyMedium)
                    Switch(checked = jainAvailable, onCheckedChange = { jainAvailable = it })
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Available to Order (In Stock)", style = MaterialTheme.typography.bodyMedium)
                    Switch(checked = available, onCheckedChange = { available = it })
                }

                if (errorMsg != null) {
                    Text(errorMsg.orEmpty(), color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }

                Button(
                    onClick = {
                        val parsedPrice = priceText.toLongOrNull() ?: 0L
                        val parsedPrep = prepText.toLongOrNull() ?: 15L
                        when {
                            name.trim().isEmpty() -> errorMsg = "Please enter a dish name."
                            parsedPrice <= 0L -> errorMsg = "Please enter a valid price in ₹."
                            else -> onSave(name, category, description, parsedPrice, parsedPrep, spice, jainAvailable, available, photoKey)
                        }
                    },
                    shape = RoundedCornerShape(24.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("save_menu_item_button")
                ) {
                    Text(if (existing == null) "Publish to Menu" else "Save Changes")
                }
            }
        }
    }
}

@Composable
fun HostFinanceTab(
    bills: List<Bill>,
    expenses: List<Expense>,
    onAddExpense: (title: String, category: ExpenseCategory, amountInr: Long, date: String, notes: String?) -> Unit,
    onDeleteExpense: (expenseId: String) -> Unit
) {
    var showAddExpense by remember { mutableStateOf(false) }

    val todayKey = remember { GeetaManagementRepository.currentDateString() }
    val monthKey = remember { GeetaManagementRepository.currentMonthKey() }
    val yearKey = remember { GeetaManagementRepository.currentYearKey() }
    val dateFmt = remember { SimpleDateFormat("yyyy-MM-dd", Locale.US) }

    val paidBills = remember(bills) {
        bills.filter { PaymentStatus.safeValueOf(it.paymentStatus) == PaymentStatus.PAID }
    }

    fun billDate(bill: Bill): String =
        bill.updatedAt?.toDate()?.let { dateFmt.format(it) }
            ?: bill.createdAt?.toDate()?.let { dateFmt.format(it) }
            ?: todayKey

    val earnToday = remember(paidBills, todayKey) {
        paidBills.filter { billDate(it) == todayKey }.sumOf { it.grandTotalInr }
    }
    val earnMonth = remember(paidBills, monthKey) {
        paidBills.filter { billDate(it).startsWith(monthKey) }.sumOf { it.grandTotalInr }
    }
    val earnYear = remember(paidBills, yearKey) {
        paidBills.filter { billDate(it).startsWith(yearKey) }.sumOf { it.grandTotalInr }
    }
    val earnAll = remember(paidBills) { paidBills.sumOf { it.grandTotalInr } }

    val expToday = remember(expenses, todayKey) {
        expenses.filter { it.expenseDate == todayKey }.sumOf { it.amountInr }
    }
    val expMonth = remember(expenses, monthKey) {
        expenses.filter { it.expenseDate.startsWith(monthKey) }.sumOf { it.amountInr }
    }
    val expYear = remember(expenses, yearKey) {
        expenses.filter { it.expenseDate.startsWith(yearKey) }.sumOf { it.amountInr }
    }
    val expAll = remember(expenses) { expenses.sumOf { it.amountInr } }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Card(
                shape = RoundedCornerShape(32.dp),
                colors = CardDefaults.cardColors(containerColor = DeepSpiceSecondary),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        "Earnings & Expenditure Ledger",
                        style = MaterialTheme.typography.titleLarge,
                        color = Color.White
                    )
                    val netAll = earnAll - expAll
                    Text(
                        text = "Net Profit (All-Time): ₹$netAll",
                        style = MaterialTheme.typography.headlineMedium,
                        color = if (netAll >= 0) Color(0xFF9DF2B2) else Color(0xFFFFB4AB)
                    )
                    val maxBar = maxOf(earnAll, expAll, 1L).toFloat()
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        RatioBarRow("All Earnings", "₹$earnAll", earnAll / maxBar, CardamomTertiary)
                        RatioBarRow("All Expenses", "₹$expAll", expAll / maxBar, TurmericGold)
                    }
                }
            }
        }

        // Per-Day, Monthly, Yearly, All-Time Grid
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    FinancePeriodCard("Today (Per Day)", earnToday, expToday, Modifier.weight(1f))
                    FinancePeriodCard("This Month", earnMonth, expMonth, Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    FinancePeriodCard("This Year", earnYear, expYear, Modifier.weight(1f))
                    FinancePeriodCard("All-Time", earnAll, expAll, Modifier.weight(1f))
                }
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Expenditures (${expenses.size})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Button(
                    onClick = { showAddExpense = true },
                    colors = ButtonDefaults.buttonColors(containerColor = SaffronPrimary),
                    shape = RoundedCornerShape(24.dp),
                    modifier = Modifier.height(48.dp).testTag("host_add_expense_button")
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Add Expense")
                }
            }
        }

        if (expenses.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Rounded.ReceiptLong,
                    title = "No expenditures recorded yet",
                    subtitle = "Log veggies, dairy, rent, utilities, or staff salaries to track daily, monthly & yearly profit."
                )
            }
        } else {
            items(expenses, key = { it.id }) { exp ->
                Surface(
                    shape = RoundedCornerShape(26.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(exp.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            Text(
                                "${ExpenseCategory.safeValueOf(exp.category).label} • ${exp.expenseDate}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (!exp.notes.isNullOrBlank()) {
                                Text(exp.notes, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                        Text(
                            "-₹${exp.amountInr}",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.error,
                            fontWeight = FontWeight.Bold
                        )
                        IconButton(onClick = { onDeleteExpense(exp.id) }) {
                            Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete expense")
                        }
                    }
                }
            }
        }
    }

    if (showAddExpense) {
        AddExpenseDialog(
            onDismiss = { showAddExpense = false },
            onSave = { title, cat, amount, date, notes ->
                onAddExpense(title, cat, amount, date, notes)
                showAddExpense = false
            }
        )
    }
}

@Composable
private fun RatioBarRow(label: String, amount: String, fraction: Float, barColor: Color) {
    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = Color(0xFFF3DEC0))
            Text(amount, style = MaterialTheme.typography.labelSmall, color = Color.White, fontWeight = FontWeight.Bold)
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(RoundedCornerShape(50))
                .background(Color.White.copy(alpha = 0.16f))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(fraction.coerceIn(0.03f, 1f))
                    .height(8.dp)
                    .clip(RoundedCornerShape(50))
                    .background(barColor)
            )
        }
    }
}

@Composable
private fun FinancePeriodCard(title: String, earning: Long, expense: Long, modifier: Modifier = Modifier) {
    val net = earning - expense
    Surface(
        shape = RoundedCornerShape(28.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(title, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                Icon(Icons.Rounded.TrendingUp, contentDescription = null, tint = CardamomTertiary, modifier = Modifier.size(16.dp))
                Text("₹$earning", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = CardamomTertiary)
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                Icon(Icons.Rounded.TrendingDown, contentDescription = null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(15.dp))
                Text("Exp: ₹$expense", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Text(
                text = "Net: ₹$net",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = if (net >= 0) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.error
            )
        }
    }
}

@Composable
private fun AddExpenseDialog(
    onDismiss: () -> Unit,
    onSave: (String, ExpenseCategory, Long, String, String?) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var amountText by remember { mutableStateOf("") }
    var category by remember { mutableStateOf(ExpenseCategory.INGREDIENTS) }
    var dateText by remember { mutableStateOf(GeetaManagementRepository.currentDateString()) }
    var notes by remember { mutableStateOf("") }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(34.dp),
            color = MaterialTheme.colorScheme.background,
            tonalElevation = 6.dp
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Record Expenditure", style = MaterialTheme.typography.headlineMedium)
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Rounded.Close, contentDescription = "Close expense dialog")
                    }
                }

                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it.take(80); errorMsg = null },
                    label = { Text("Expense Title *") },
                    placeholder = { Text("e.g. Paneer & Milk Supply") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("expense_title_input")
                )

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = amountText,
                        onValueChange = { amountText = it.filter(Char::isDigit).take(7); errorMsg = null },
                        label = { Text("Amount (₹) *") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f).testTag("expense_amount_input")
                    )
                    OutlinedTextField(
                        value = dateText,
                        onValueChange = { dateText = it.take(10) },
                        label = { Text("Date (YYYY-MM-DD)") },
                        singleLine = true,
                        modifier = Modifier.weight(1.2f)
                    )
                }

                Text("Category", style = MaterialTheme.typography.labelLarge)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ExpenseCategory.entries.forEach { cat ->
                        FilterChip(
                            selected = category == cat,
                            onClick = { category = cat },
                            label = { Text(cat.label) }
                        )
                    }
                }

                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it.take(240) },
                    label = { Text("Notes (Optional)") },
                    maxLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )

                if (errorMsg != null) {
                    Text(errorMsg.orEmpty(), color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }

                Button(
                    onClick = {
                        val amt = amountText.toLongOrNull() ?: 0L
                        when {
                            title.trim().isEmpty() -> errorMsg = "Enter an expense title."
                            amt <= 0L -> errorMsg = "Enter a valid amount in ₹."
                            else -> onSave(title, category, amt, dateText, notes.ifBlank { null })
                        }
                    },
                    shape = RoundedCornerShape(24.dp),
                    modifier = Modifier.fillMaxWidth().height(50.dp).testTag("save_expense_button")
                ) {
                    Text("Save Expenditure")
                }
            }
        }
    }
}
