package com.example.ui

import android.graphics.Bitmap
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Fastfood
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material.icons.rounded.SoupKitchen
import androidx.compose.material.icons.rounded.SupportAgent
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import coil.compose.AsyncImage
import com.example.R
import com.example.data.Bill
import com.example.data.CartLine
import com.example.data.DishPhotoCatalog
import com.example.data.MenuCategory
import com.example.data.MenuItem
import com.example.data.Order
import com.example.data.OrderStatus
import com.example.data.PaymentMethod
import com.example.data.PaymentStatus
import com.example.data.SpiceLevel
import com.example.ui.theme.CardamomContainer
import com.example.ui.theme.CardamomTertiary
import com.example.ui.theme.DeepSpiceSecondary
import com.example.ui.theme.SaffronPrimary
import com.example.ui.theme.TurmericContainer
import com.example.ui.theme.TurmericGold
import com.example.util.QrCodeUtils
import kotlinx.coroutines.delay

private enum class MenuSortOption(val label: String) {
    RECOMMENDED("Recommended"),
    PRICE_LOW_HIGH("Price: Low to High"),
    PRICE_HIGH_LOW("Price: High to Low"),
    FASTEST_PREP("Fastest Prep")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CustomerMenuScreen(
    tableNumber: Int,
    menuItems: List<MenuItem>,
    generatedPhotos: Map<String, Bitmap>,
    cartLines: List<CartLine>,
    tableOrderNote: String,
    isSubmittingOrder: Boolean,
    onAddToCart: (MenuItem, Int, String, Boolean) -> Unit,
    onUpdateCartQuantity: (CartLine, Int) -> Unit,
    onUpdateNote: (String) -> Unit,
    onPlaceOrder: () -> Unit,
    onOpenOrderTracker: () -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf<MenuCategory?>(null) }
    var jainOnly by remember { mutableStateOf(false) }
    var selectedSpiceFilter by remember { mutableStateOf<SpiceLevel?>(null) }
    var maxPriceFilter by remember { mutableStateOf<Long?>(null) }
    var quickPrepOnly by remember { mutableStateOf(false) }
    var sortOption by remember { mutableStateOf(MenuSortOption.RECOMMENDED) }
    var showFilterSheet by remember { mutableStateOf(false) }
    var dishForSheet by remember { mutableStateOf<MenuItem?>(null) }
    var showCartSheet by remember { mutableStateOf(false) }

    val activeFilterCount by remember(jainOnly, selectedSpiceFilter, maxPriceFilter, quickPrepOnly, sortOption) {
        derivedStateOf {
            var count = 0
            if (jainOnly) count++
            if (selectedSpiceFilter != null) count++
            if (maxPriceFilter != null) count++
            if (quickPrepOnly) count++
            if (sortOption != MenuSortOption.RECOMMENDED) count++
            count
        }
    }

    val filteredItems by remember(
        menuItems,
        searchQuery,
        selectedCategory,
        jainOnly,
        selectedSpiceFilter,
        maxPriceFilter,
        quickPrepOnly,
        sortOption
    ) {
        derivedStateOf {
            val base = menuItems.filter { item ->
                val matchesCat = selectedCategory == null || item.category == selectedCategory?.name
                val matchesJain = !jainOnly || item.jainAvailable
                val matchesSpice = selectedSpiceFilter == null || item.spiceLevel == selectedSpiceFilter?.name
                val matchesPrice = maxPriceFilter == null || item.priceInr <= (maxPriceFilter ?: Long.MAX_VALUE)
                val matchesPrep = !quickPrepOnly || item.prepMinutes <= 15L
                val matchesSearch = searchQuery.isBlank() ||
                    item.name.contains(searchQuery, ignoreCase = true) ||
                    item.description.contains(searchQuery, ignoreCase = true)
                matchesCat && matchesJain && matchesSpice && matchesPrice && matchesPrep && matchesSearch
            }
            when (sortOption) {
                MenuSortOption.RECOMMENDED -> base
                MenuSortOption.PRICE_LOW_HIGH -> base.sortedBy { it.priceInr }
                MenuSortOption.PRICE_HIGH_LOW -> base.sortedByDescending { it.priceInr }
                MenuSortOption.FASTEST_PREP -> base.sortedBy { it.prepMinutes }
            }
        }
    }

    val totalCartItems by remember(cartLines) { derivedStateOf { cartLines.sumOf { it.quantity } } }
    val totalCartAmount by remember(cartLines) { derivedStateOf { cartLines.sumOf { it.lineTotalInr } } }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useTwoColumns = maxWidth >= 680.dp
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = 8.dp,
                bottom = if (totalCartItems > 0) 104.dp else 24.dp
            ),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // 7-Star Editorial Hero Banner
            item {
                Card(
                    shape = RoundedCornerShape(34.dp),
                    border = BorderStroke(1.5.dp, TurmericGold.copy(alpha = 0.72f)),
                    elevation = CardDefaults.cardElevation(defaultElevation = 8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(188.dp)
                    ) {
                        val previewPainter = if (LocalInspectionMode.current) {
                            painterResource(R.drawable.img_hero_banner)
                        } else null
                        AsyncImage(
                            model = R.drawable.img_hero_banner,
                            contentDescription = "Geeta Restaurant pure vegetarian feast",
                            placeholder = previewPainter,
                            error = previewPainter,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.verticalGradient(
                                        colors = listOf(
                                            Color.Transparent,
                                            Color(0xFF6B3D1E).copy(alpha = 0.64f)
                                        )
                                    )
                                )
                        )
                        Surface(
                            shape = RoundedCornerShape(50.dp),
                            color = CardamomTertiary,
                            modifier = Modifier
                                .align(Alignment.TopStart)
                                .padding(14.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                VegIndicatorDot(color = Color.White)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    "PURE VEG • TABLE $tableNumber",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                        Column(
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .padding(16.dp)
                        ) {
                            Text(
                                text = "North & South Indian Craft",
                                style = MaterialTheme.typography.headlineMedium,
                                color = Color(0xFFFFF4E4)
                            )
                            Text(
                                text = "Fresh ghee dosas, rich paneer curries & Jain options served hot.",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color(0xFFF3DAC6)
                            )
                        }
                    }
                }
            }

            // Search bar
            item {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Search dosas, paneer, chaas, sweets...") },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { searchQuery = "" }) {
                                Icon(Icons.Rounded.Close, contentDescription = "Clear search")
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(26.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                        unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                        focusedBorderColor = SaffronPrimary,
                        unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
                        focusedLeadingIconColor = SaffronPrimary,
                        unfocusedLeadingIconColor = MaterialTheme.colorScheme.onSurfaceVariant
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("menu_search_input")
                )
            }

            // Category, Filter & Jain Filter Chips
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    FilterChip(
                        selected = activeFilterCount > 0,
                        onClick = { showFilterSheet = true },
                        label = {
                            Text(if (activeFilterCount > 0) "Filter ($activeFilterCount)" else "Filter")
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Rounded.Tune,
                                contentDescription = "Open menu filters",
                                modifier = Modifier.size(18.dp)
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = DeepSpiceSecondary,
                            selectedLabelColor = Color.White,
                            selectedLeadingIconColor = Color.White
                        ),
                        modifier = Modifier.testTag("menu_filter_button")
                    )
                    FilterChip(
                        selected = jainOnly,
                        onClick = { jainOnly = !jainOnly },
                        label = { Text("Jain Only") },
                        leadingIcon = {
                            VegIndicatorDot(color = if (jainOnly) Color.White else CardamomTertiary)
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = CardamomTertiary,
                            selectedLabelColor = Color.White
                        ),
                        modifier = Modifier.testTag("filter_jain_chip")
                    )
                    FilterChip(
                        selected = selectedCategory == null,
                        onClick = { selectedCategory = null },
                        label = { Text("All") }
                    )
                    MenuCategory.entries.forEach { category ->
                        FilterChip(
                            selected = selectedCategory == category,
                            onClick = {
                                selectedCategory = if (selectedCategory == category) null else category
                            },
                            label = { Text(category.label) }
                        )
                    }
                }
            }

            if (filteredItems.isEmpty()) {
                item {
                    EmptyStateCard(
                        icon = Icons.Rounded.Fastfood,
                        title = "No matching dishes",
                        subtitle = "Try clearing your search or filters to explore our full pure-veg menu.",
                        actionLabel = if (activeFilterCount > 0 || selectedCategory != null || searchQuery.isNotEmpty()) {
                            "Clear All Filters"
                        } else null,
                        onAction = {
                            searchQuery = ""
                            selectedCategory = null
                            jainOnly = false
                            selectedSpiceFilter = null
                            maxPriceFilter = null
                            quickPrepOnly = false
                            sortOption = MenuSortOption.RECOMMENDED
                        }
                    )
                }
            } else if (useTwoColumns) {
                items(filteredItems.chunked(2)) { pair ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        pair.forEach { item ->
                            val qtyInCart = cartLines.filter { it.item.id == item.id }.sumOf { it.quantity }
                            Box(modifier = Modifier.weight(1f)) {
                                MenuItemCard(
                                    item = item,
                                    customBitmap = generatedPhotos[item.id],
                                    qtyInCart = qtyInCart,
                                    onTapCustomize = { dishForSheet = item },
                                    onQuickAdd = {
                                        onAddToCart(
                                            item,
                                            1,
                                            SpiceLevel.safeValueOf(item.spiceLevel).label,
                                            false
                                        )
                                    }
                                )
                            }
                        }
                        if (pair.size == 1) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            } else {
                items(filteredItems, key = { it.id }) { item ->
                    val qtyInCart = cartLines.filter { it.item.id == item.id }.sumOf { it.quantity }
                    MenuItemCard(
                        item = item,
                        customBitmap = generatedPhotos[item.id],
                        qtyInCart = qtyInCart,
                        onTapCustomize = { dishForSheet = item },
                        onQuickAdd = {
                            onAddToCart(
                                item,
                                1,
                                SpiceLevel.safeValueOf(item.spiceLevel).label,
                                false
                            )
                        }
                    )
                }
            }
        }

        // Floating Cart Pill
        AnimatedVisibility(
            visible = totalCartItems > 0,
            enter = slideInVertically { it } + fadeIn(),
            exit = slideOutVertically { it } + fadeOut(),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(horizontal = 16.dp, vertical = 14.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(32.dp),
                color = DeepSpiceSecondary,
                border = BorderStroke(1.5.dp, TurmericGold.copy(alpha = 0.8f)),
                shadowElevation = 10.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 600.dp)
                    .clip(RoundedCornerShape(32.dp))
                    .clickable { showCartSheet = true }
                    .testTag("floating_cart_bar")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(SaffronPrimary),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "$totalCartItems",
                                style = MaterialTheme.typography.titleSmall,
                                color = Color.White,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                text = "₹$totalCartAmount",
                                style = MaterialTheme.typography.titleMedium,
                                color = Color.White,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Table $tableNumber • View Cart",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(0xFFF3DAC6)
                            )
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "Checkout",
                            style = MaterialTheme.typography.titleSmall,
                            color = Color(0xFFFFD199),
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Icon(
                            imageVector = Icons.Rounded.ShoppingBag,
                            contentDescription = "Open cart",
                            tint = Color(0xFFFFD199)
                        )
                    }
                }
            }
        }
    }

    // Dish Customization Sheet
    val selectedDish = dishForSheet
    if (selectedDish != null) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        var quantity by remember(selectedDish.id) { mutableIntStateOf(1) }
        var spiceChoice by remember(selectedDish.id) {
            mutableStateOf(SpiceLevel.safeValueOf(selectedDish.spiceLevel).label)
        }
        var requestJain by remember(selectedDish.id) { mutableStateOf(false) }

        ModalBottomSheet(
            onDismissRequest = { dishForSheet = null },
            sheetState = sheetState,
            containerColor = MaterialTheme.colorScheme.background
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                DishPhotoView(
                    photoKey = selectedDish.photoKey,
                    itemId = selectedDish.id,
                    customBitmap = generatedPhotos[selectedDish.id],
                    contentDescription = selectedDish.name,
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(16f / 10f)
                        .clip(RoundedCornerShape(30.dp))
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        VegIndicatorDot()
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(selectedDish.name, style = MaterialTheme.typography.headlineMedium)
                    }
                    Text(
                        "₹${selectedDish.priceInr}",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                Text(
                    text = selectedDish.description,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Text("Spice Preference", style = MaterialTheme.typography.titleSmall)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("Mild", "Medium", "Spicy").forEach { level ->
                        FilterChip(
                            selected = spiceChoice == level,
                            onClick = { spiceChoice = level },
                            label = { Text(level) }
                        )
                    }
                }

                if (selectedDish.jainAvailable) {
                    Surface(
                        shape = RoundedCornerShape(24.dp),
                        color = CardamomContainer.copy(alpha = 0.55f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Prepare as Jain", style = MaterialTheme.typography.titleSmall)
                                Text(
                                    "No onion, garlic, or root vegetables",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Switch(
                                checked = requestJain,
                                onCheckedChange = { requestJain = it }
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .clip(RoundedCornerShape(24.dp))
                            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                    ) {
                        IconButton(onClick = { if (quantity > 1) quantity-- }) {
                            Icon(Icons.Rounded.Remove, contentDescription = "Decrease quantity")
                        }
                        Text(
                            text = "$quantity",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 10.dp)
                        )
                        IconButton(onClick = { if (quantity < 20) quantity++ }) {
                            Icon(Icons.Rounded.Add, contentDescription = "Increase quantity")
                        }
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Button(
                        onClick = {
                            onAddToCart(selectedDish, quantity, spiceChoice, requestJain)
                            dishForSheet = null
                        },
                        shape = RoundedCornerShape(26.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(52.dp)
                            .testTag("sheet_add_to_cart_button")
                    ) {
                        Text(
                            text = "Add • ₹${selectedDish.priceInr * quantity}",
                            style = MaterialTheme.typography.titleSmall
                        )
                    }
                }
            }
        }
    }

    // Cart & Order Confirmation Sheet
    if (showCartSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showCartSheet = false },
            sheetState = sheetState,
            containerColor = MaterialTheme.colorScheme.background
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "Table $tableNumber Order Cart",
                    style = MaterialTheme.typography.headlineMedium
                )
                cartLines.forEach { line ->
                    Surface(
                        shape = RoundedCornerShape(26.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(line.item.name, style = MaterialTheme.typography.titleSmall)
                                Text(
                                    text = buildString {
                                        append(line.spiceNote)
                                        if (line.jainRequested) append(" • Jain")
                                        append(" • ₹${line.item.priceInr} each")
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconButton(onClick = { onUpdateCartQuantity(line, -1) }) {
                                    Icon(Icons.Rounded.Remove, contentDescription = "Remove one")
                                }
                                Text(
                                    text = "${line.quantity}",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                IconButton(onClick = { onUpdateCartQuantity(line, 1) }) {
                                    Icon(Icons.Rounded.Add, contentDescription = "Add one")
                                }
                            }
                        }
                    }
                }

                OutlinedTextField(
                    value = tableOrderNote,
                    onValueChange = onUpdateNote,
                    label = { Text("Kitchen instructions (optional)") },
                    placeholder = { Text("Less oil, extra sambhar, serve together...") },
                    maxLines = 2,
                    shape = RoundedCornerShape(24.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Order Subtotal", style = MaterialTheme.typography.titleMedium)
                    Text(
                        "₹$totalCartAmount",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                Text(
                    "Taxes (5% GST) are calculated when you tap End Dinner / Get Bill.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Button(
                    onClick = {
                        onPlaceOrder()
                        showCartSheet = false
                        onOpenOrderTracker()
                    },
                    enabled = !isSubmittingOrder && cartLines.isNotEmpty(),
                    shape = RoundedCornerShape(26.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .testTag("place_order_button")
                ) {
                    if (isSubmittingOrder) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            color = MaterialTheme.colorScheme.onPrimary,
                            strokeWidth = 2.dp
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text("Sending to Kitchen...")
                    } else {
                        Icon(Icons.Rounded.SoupKitchen, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Place Order • Send to Kitchen", style = MaterialTheme.typography.titleSmall)
                    }
                }
            }
        }
    }

    // Menu Filter & Sort Sheet
    if (showFilterSheet) {
        val filterSheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showFilterSheet = false },
            sheetState = filterSheetState,
            containerColor = MaterialTheme.colorScheme.background
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Filter & Sort Menu",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.secondary
                    )
                    IconButton(onClick = { showFilterSheet = false }) {
                        Icon(Icons.Rounded.Close, contentDescription = "Close filters")
                    }
                }

                // Dietary Toggle
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = CardamomContainer.copy(alpha = 0.65f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Jain Only", style = MaterialTheme.typography.titleSmall)
                            Text(
                                "No onion, garlic, or root vegetables",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = jainOnly,
                            onCheckedChange = { jainOnly = it },
                            modifier = Modifier.testTag("filter_sheet_jain_switch")
                        )
                    }
                }

                // Quick Prep Toggle
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Quick Serve (15 min or less)", style = MaterialTheme.typography.titleSmall)
                            Text(
                                "Fastest dishes fresh from the kitchen",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = quickPrepOnly,
                            onCheckedChange = { quickPrepOnly = it },
                            modifier = Modifier.testTag("filter_sheet_quick_prep_switch")
                        )
                    }
                }

                // Spice Level
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Spice Level", style = MaterialTheme.typography.titleSmall)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterChip(
                            selected = selectedSpiceFilter == null,
                            onClick = { selectedSpiceFilter = null },
                            label = { Text("Any") }
                        )
                        SpiceLevel.entries.forEach { level ->
                            FilterChip(
                                selected = selectedSpiceFilter == level,
                                onClick = {
                                    selectedSpiceFilter = if (selectedSpiceFilter == level) null else level
                                },
                                label = { Text(level.label) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = SaffronPrimary,
                                    selectedLabelColor = Color.White
                                )
                            )
                        }
                    }
                }

                // Price Range
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Price Limit", style = MaterialTheme.typography.titleSmall)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(null to "Any Price", 150L to "Under ₹150", 200L to "Under ₹200", 300L to "Under ₹300")
                            .forEach { (limit, label) ->
                                FilterChip(
                                    selected = maxPriceFilter == limit,
                                    onClick = { maxPriceFilter = limit },
                                    label = { Text(label) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = DeepSpiceSecondary,
                                        selectedLabelColor = Color.White
                                    )
                                )
                            }
                    }
                }

                // Sort By
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Sort Dishes", style = MaterialTheme.typography.titleSmall)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        MenuSortOption.entries.forEach { option ->
                            FilterChip(
                                selected = sortOption == option,
                                onClick = { sortOption = option },
                                label = { Text(option.label) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = SaffronPrimary,
                                    selectedLabelColor = Color.White
                                )
                            )
                        }
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            jainOnly = false
                            selectedSpiceFilter = null
                            maxPriceFilter = null
                            quickPrepOnly = false
                            sortOption = MenuSortOption.RECOMMENDED
                        },
                        shape = RoundedCornerShape(24.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                            .testTag("filter_sheet_reset_button")
                    ) {
                        Text("Reset All")
                    }
                    Button(
                        onClick = { showFilterSheet = false },
                        shape = RoundedCornerShape(24.dp),
                        modifier = Modifier
                            .weight(1.4f)
                            .height(50.dp)
                            .testTag("filter_sheet_apply_button")
                    ) {
                        Text("Show ${filteredItems.size} Dishes")
                    }
                }
            }
        }
    }
}

@Composable
private fun MenuItemCard(
    item: MenuItem,
    customBitmap: Bitmap?,
    qtyInCart: Int,
    onTapCustomize: () -> Unit,
    onQuickAdd: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(30.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onTapCustomize() }
            .testTag("menu_item_${item.id}")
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
                customBitmap = customBitmap,
                contentDescription = item.name,
                modifier = Modifier
                    .size(104.dp)
                    .clip(RoundedCornerShape(26.dp))
                    .border(1.dp, TurmericGold.copy(alpha = 0.35f), RoundedCornerShape(26.dp))
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    VegIndicatorDot()
                    Spacer(modifier = Modifier.width(6.dp))
                    if (item.jainAvailable) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = CardamomContainer
                        ) {
                            Text(
                                "Jain",
                                style = MaterialTheme.typography.labelSmall,
                                color = CardamomTertiary,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(6.dp))
                    }
                    Text(
                        "${item.prepMinutes}m",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = item.name,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = item.description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "₹${item.priceInr}",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.secondary,
                        fontWeight = FontWeight.Bold
                    )
                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = if (qtyInCart > 0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(22.dp))
                            .clickable { onQuickAdd() }
                            .testTag("add_dish_${item.id}")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Add,
                                contentDescription = "Add ${item.name}",
                                tint = if (qtyInCart > 0) Color.White else MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = if (qtyInCart > 0) "ADD ($qtyInCart)" else "ADD",
                                style = MaterialTheme.typography.labelMedium,
                                color = if (qtyInCart > 0) Color.White else MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun DishPhotoView(
    photoKey: String,
    customBitmap: Bitmap?,
    contentDescription: String,
    modifier: Modifier = Modifier,
    itemId: String = ""
) {
    if (customBitmap != null) {
        Image(
            bitmap = customBitmap.asImageBitmap(),
            contentDescription = contentDescription,
            contentScale = ContentScale.Crop,
            modifier = modifier
        )
    } else {
        val drawableRes = DishPhotoCatalog.drawableFor(photoKey, itemId)
        val previewPainter = if (LocalInspectionMode.current) painterResource(drawableRes) else null
        AsyncImage(
            model = drawableRes,
            contentDescription = contentDescription,
            placeholder = previewPainter,
            error = previewPainter,
            contentScale = ContentScale.Crop,
            modifier = modifier
        )
    }
}

@Composable
fun LiveOrderTrackerScreen(
    tableNumber: Int,
    guestPhone: String? = null,
    orders: List<Order>,
    bills: List<Bill>,
    onEndDinnerAndBill: (List<Order>) -> Unit,
    onOpenExistingBill: (Bill) -> Unit,
    onGoToMenu: () -> Unit,
    onOpenHelpDesk: () -> Unit = {}
) {
    val tableOrders = remember(orders, tableNumber) {
        orders.filter { it.tableNumber.toInt() == tableNumber }
    }
    val unbilledOrders = remember(tableOrders) { tableOrders.filter { !it.billed } }
    val pendingBill = remember(bills, tableNumber) {
        bills.firstOrNull {
            it.tableNumber.toInt() == tableNumber &&
                PaymentStatus.safeValueOf(it.paymentStatus) != PaymentStatus.PAID
        }
    }

    var nowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(1000L)
            nowMillis = System.currentTimeMillis()
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Table $tableNumber Live Orders", style = MaterialTheme.typography.headlineMedium)
                    Text(
                        text = buildString {
                            append("Updates automatically from Kitchen & Host screens")
                            if (!guestPhone.isNullOrBlank()) append(" • $guestPhone")
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                OutlinedButton(
                    onClick = onOpenHelpDesk,
                    shape = RoundedCornerShape(22.dp),
                    modifier = Modifier.height(48.dp).testTag("tracker_help_desk_button")
                ) {
                    Icon(Icons.Rounded.SupportAgent, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Help")
                }
            }
        }

        if (pendingBill != null) {
            item {
                Surface(
                    shape = RoundedCornerShape(28.dp),
                    color = TurmericContainer,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onOpenExistingBill(pendingBill) }
                        .testTag("open_pending_bill_card")
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                "Bill Ready • ₹${pendingBill.grandTotalInr}",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                "Status: ${PaymentStatus.safeValueOf(pendingBill.paymentStatus).label} (${PaymentMethod.safeValueOf(pendingBill.paymentMethod).label})",
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                        Button(onClick = { onOpenExistingBill(pendingBill) }) {
                            Icon(Icons.Rounded.QrCode2, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("View Bill")
                        }
                    }
                }
            }
        }

        if (tableOrders.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Rounded.SoupKitchen,
                    title = "No orders placed yet",
                    subtitle = "Browse Geeta Restaurant's pure-veg menu and send your first order to the kitchen.",
                    actionLabel = "Browse Menu",
                    onAction = onGoToMenu
                )
            }
        } else {
            items(tableOrders, key = { it.id }) { order ->
                OrderProgressCard(order = order, nowMillis = nowMillis)
            }
        }

        if (unbilledOrders.isNotEmpty()) {
            item {
                val runningSubtotal = unbilledOrders.sumOf { it.totalInr }
                Spacer(modifier = Modifier.height(6.dp))
                Card(
                    shape = RoundedCornerShape(32.dp),
                    colors = CardDefaults.cardColors(containerColor = DeepSpiceSecondary),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                "Running Table Total",
                                style = MaterialTheme.typography.titleMedium,
                                color = Color(0xFFFFE5CC)
                            )
                            Text(
                                "₹$runningSubtotal",
                                style = MaterialTheme.typography.headlineMedium,
                                color = Color.White
                            )
                        }
                        Text(
                            "Finished dining? Close Table $tableNumber to generate your itemized GST bill and pay via Cash or UPI QR.",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFFF3DAC6)
                        )
                        Button(
                            onClick = { onEndDinnerAndBill(unbilledOrders) },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = SaffronPrimary,
                                contentColor = Color.White
                            ),
                            shape = RoundedCornerShape(24.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .testTag("end_dinner_button")
                        ) {
                            Icon(Icons.Rounded.ReceiptLong, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("End Dinner & Get Bill", style = MaterialTheme.typography.titleSmall)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun OrderProgressCard(order: Order, nowMillis: Long) {
    val status = OrderStatus.safeValueOf(order.status)
    val elapsedSec = order.createdAt?.toDate()?.time?.let {
        ((nowMillis - it) / 1000L).coerceAtLeast(0L)
    } ?: 0L
    val mins = elapsedSec / 60
    val secs = elapsedSec % 60

    Card(
        shape = RoundedCornerShape(30.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text(
                        text = if (order.billed) "Order • Billed" else "Live Order • ${status.label}",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = when (status) {
                            OrderStatus.COOKING -> SaffronPrimary
                            OrderStatus.READY, OrderStatus.SERVED -> CardamomTertiary
                            else -> MaterialTheme.colorScheme.onSurface
                        }
                    )
                    Text(
                        text = "₹${order.totalInr} • ${order.items.sumOf { it.quantity }} items",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Surface(
                    shape = RoundedCornerShape(50.dp),
                    color = MaterialTheme.colorScheme.primaryContainer
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            Icons.Rounded.Schedule,
                            contentDescription = null,
                            modifier = Modifier.size(14.dp),
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            String.format("%02d:%02d", mins, secs),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            // 5-Step Animated Timeline
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                OrderStatus.entries.forEach { step ->
                    val reached = status.stepIndex >= step.stepIndex
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.weight(1f)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(24.dp)
                                .clip(CircleShape)
                                .background(
                                    when {
                                        step == status && status == OrderStatus.COOKING -> TurmericGold
                                        reached -> CardamomTertiary
                                        else -> MaterialTheme.colorScheme.outlineVariant
                                    }
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            if (reached) {
                                Icon(
                                    Icons.Rounded.CheckCircle,
                                    contentDescription = step.label,
                                    tint = Color.White,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = step.label,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (reached) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                            fontWeight = if (step == status) FontWeight.Bold else FontWeight.Normal,
                            maxLines = 1
                        )
                    }
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            order.items.forEach { item ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "${item.quantity}x ${item.name}" + if (item.jainRequested) " (Jain)" else "",
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = "₹${item.unitPriceInr * item.quantity}",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
            if (!order.notes.isNullOrBlank()) {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = TurmericContainer.copy(alpha = 0.65f)
                ) {
                    Text(
                        text = "Note: ${order.notes}",
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun BillPaymentDialog(
    bill: Bill,
    guestPhone: String? = null,
    onSelectPaymentMethod: (PaymentMethod, Long) -> Unit,
    onMarkPaidByHost: (Long) -> Unit,
    onSendWhatsAppInvoice: (Long, PaymentMethod, PaymentStatus) -> Unit = { _, _, _ -> },
    onDismiss: () -> Unit
) {
    var selectedTip by remember(bill.id) { mutableLongStateOf(bill.tipInr) }
    val currentMethod = PaymentMethod.safeValueOf(bill.paymentMethod)
    val currentStatus = PaymentStatus.safeValueOf(bill.paymentStatus)
    val dynamicGrandTotal = bill.subtotalInr + bill.taxInr + selectedTip
    val upiUri = remember(dynamicGrandTotal, bill.tableNumber) {
        QrCodeUtils.buildUpiPaymentUri(dynamicGrandTotal.toInt(), bill.tableNumber.toInt())
    }
    val qrBitmap = remember(upiUri, currentMethod) {
        if (currentMethod == PaymentMethod.ONLINE_UPI) {
            QrCodeUtils.generateQrBitmap(upiUri, sizePx = 520)
        } else null
    }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(36.dp),
            color = MaterialTheme.colorScheme.background,
            tonalElevation = 6.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text("Geeta Restaurant Bill", style = MaterialTheme.typography.headlineMedium)
                        Text(
                            text = buildString {
                                append("Table ${bill.tableNumber} • ${currentStatus.label}")
                                if (!guestPhone.isNullOrBlank()) append("\nCustomer WhatsApp: $guestPhone")
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Rounded.Close, contentDescription = "Close bill")
                    }
                }

                // Itemized Summary
                Surface(
                    shape = RoundedCornerShape(26.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        BillRow("Subtotal", "₹${bill.subtotalInr}")
                        BillRow("CGST (2.5%)", "₹${bill.taxInr / 2}")
                        BillRow("SGST (2.5%)", "₹${bill.taxInr - bill.taxInr / 2}")
                        BillRow("Tip", "₹$selectedTip")
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Grand Total", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text(
                                "₹$dynamicGrandTotal",
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                if (currentStatus != PaymentStatus.PAID) {
                    Text("Optional Tip", style = MaterialTheme.typography.labelLarge)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(0L, 20L, 50L, 100L).forEach { tip ->
                            FilterChip(
                                selected = selectedTip == tip,
                                onClick = { selectedTip = tip },
                                label = { Text(if (tip == 0L) "None" else "₹$tip") }
                            )
                        }
                    }

                    Text("Choose Payment Option", style = MaterialTheme.typography.labelLarge)
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(
                            onClick = { onSelectPaymentMethod(PaymentMethod.CASH, selectedTip) },
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("pay_cash_button")
                        ) {
                            Icon(Icons.Rounded.Payments, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Cash")
                        }
                        Button(
                            onClick = { onSelectPaymentMethod(PaymentMethod.ONLINE_UPI, selectedTip) },
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("pay_online_qr_button")
                        ) {
                            Icon(Icons.Rounded.QrCode2, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("UPI QR")
                        }
                    }
                }

                if (currentMethod == PaymentMethod.ONLINE_UPI && qrBitmap != null) {
                    Surface(
                        shape = RoundedCornerShape(28.dp),
                        color = Color.White,
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(28.dp))
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                "Scan to Pay ₹$dynamicGrandTotal",
                                style = MaterialTheme.typography.titleSmall,
                                color = Color(0xFF2A1C15),
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Image(
                                bitmap = qrBitmap.asImageBitmap(),
                                contentDescription = "UPI payment QR code for Geeta Restaurant",
                                modifier = Modifier.size(210.dp)
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                "UPI ID: geetarestaurant@upi",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(0xFF6E5749)
                            )
                        }
                    }
                }

                if (currentMethod == PaymentMethod.CASH) {
                    Surface(
                        shape = RoundedCornerShape(24.dp),
                        color = TurmericContainer,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            "Host notified for Cash payment of ₹$dynamicGrandTotal. Thank you for dining at Geeta Restaurant!",
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }

                if (currentStatus == PaymentStatus.AWAITING_HOST || currentStatus == PaymentStatus.OPEN) {
                    Button(
                        onClick = {
                            onMarkPaidByHost(selectedTip)
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = CardamomTertiary),
                        shape = RoundedCornerShape(24.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("confirm_payment_received_button")
                    ) {
                        Icon(Icons.Rounded.CheckCircle, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Mark Paid & Send WhatsApp Invoice")
                    }
                }

                // Direct 1-tap WhatsApp Invoice button (available anytime during end dinner / payment / after paid)
                OutlinedButton(
                    onClick = {
                        onSendWhatsAppInvoice(selectedTip, currentMethod, currentStatus)
                    },
                    border = BorderStroke(1.2.dp, CardamomTertiary),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = CardamomTertiary),
                    shape = RoundedCornerShape(24.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("send_whatsapp_invoice_button")
                ) {
                    Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        if (!guestPhone.isNullOrBlank()) {
                            "Send Invoice to $guestPhone (WhatsApp)"
                        } else {
                            "Send Invoice via WhatsApp"
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun BillRow(label: String, value: String) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
    }
}

@Composable
fun EmptyStateCard(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null
) {
    Surface(
        shape = RoundedCornerShape(32.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(44.dp)
            )
            Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Text(
                subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (actionLabel != null && onAction != null) {
                Spacer(modifier = Modifier.height(6.dp))
                Button(onClick = onAction) { Text(actionLabel) }
            }
        }
    }
}
