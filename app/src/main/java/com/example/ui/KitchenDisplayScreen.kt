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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DoneAll
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.RoomService
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.SoupKitchen
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.Order
import com.example.data.OrderStatus
import com.example.ui.theme.CardamomContainer
import com.example.ui.theme.CardamomTertiary
import com.example.ui.theme.SaffronPrimary
import com.example.ui.theme.TurmericContainer
import com.example.ui.theme.TurmericGold
import kotlinx.coroutines.delay

private enum class KitchenFilter(val label: String) {
    NEW("New"),
    COOKING("Preparing"),
    READY("Ready"),
    ALL("Active"),
    COMPLETED("Ended")
}

@Composable
fun KitchenDisplayScreen(
    orders: List<Order>,
    onAdvanceOrder: (Order, OrderStatus) -> Unit
) {
    var filter by remember { mutableStateOf(KitchenFilter.ALL) }
    var nowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }

    LaunchedEffect(Unit) {
        while (true) {
            delay(1000L)
            nowMillis = System.currentTimeMillis()
        }
    }

    val activeOrders = remember(orders) {
        orders.filter { OrderStatus.safeValueOf(it.status) != OrderStatus.SERVED }
    }
    val completedOrders = remember(orders) {
        orders.filter { OrderStatus.safeValueOf(it.status) == OrderStatus.SERVED }
    }
    val newCount = activeOrders.count {
        val st = OrderStatus.safeValueOf(it.status)
        st == OrderStatus.RECEIVED || st == OrderStatus.ACCEPTED
    }
    val cookingCount = activeOrders.count { OrderStatus.safeValueOf(it.status) == OrderStatus.COOKING }
    val readyCount = activeOrders.count { OrderStatus.safeValueOf(it.status) == OrderStatus.READY }

    val displayed = remember(activeOrders, completedOrders, filter) {
        when (filter) {
            KitchenFilter.NEW -> activeOrders.filter {
                val st = OrderStatus.safeValueOf(it.status)
                st == OrderStatus.RECEIVED || st == OrderStatus.ACCEPTED
            }
            KitchenFilter.COOKING -> activeOrders.filter {
                OrderStatus.safeValueOf(it.status) == OrderStatus.COOKING
            }
            KitchenFilter.READY -> activeOrders.filter {
                OrderStatus.safeValueOf(it.status) == OrderStatus.READY
            }
            KitchenFilter.ALL -> activeOrders
            KitchenFilter.COMPLETED -> completedOrders
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // KDS Summary Counters
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            KdsCounterPill("New", newCount, SaffronPrimary, Modifier.weight(1f))
            KdsCounterPill("Cooking", cookingCount, TurmericGold, Modifier.weight(1f))
            KdsCounterPill("Ready", readyCount, CardamomTertiary, Modifier.weight(1f))
        }

        // Filter Chips (scrollable on narrow screens)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(androidx.compose.foundation.rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            KitchenFilter.entries.forEach { tab ->
                FilterChip(
                    selected = filter == tab,
                    onClick = { filter = tab },
                    label = { Text(tab.label) },
                    modifier = Modifier.testTag("kds_filter_${tab.name.lowercase()}")
                )
            }
        }

        if (displayed.isEmpty()) {
            EmptyStateCard(
                icon = Icons.Rounded.SoupKitchen,
                title = "Kitchen queue is clear",
                subtitle = "New table orders placed by guests appear here immediately with prep timers and Jain notes."
            )
        } else {
            LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = 290.dp),
                contentPadding = PaddingValues(bottom = 24.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                items(displayed, key = { it.id }) { order ->
                    KitchenTicketCard(
                        order = order,
                        nowMillis = nowMillis,
                        onAdvanceOrder = onAdvanceOrder
                    )
                }
            }
        }
    }
}

@Composable
private fun KdsCounterPill(label: String, count: Int, accent: Color, modifier: Modifier = Modifier) {
    Surface(
        shape = RoundedCornerShape(26.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.2.dp, accent.copy(alpha = 0.45f)),
        shadowElevation = 3.dp,
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(vertical = 12.dp, horizontal = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "$count",
                style = MaterialTheme.typography.headlineLarge,
                color = accent,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun KitchenTicketCard(
    order: Order,
    nowMillis: Long,
    onAdvanceOrder: (Order, OrderStatus) -> Unit
) {
    val status = OrderStatus.safeValueOf(order.status)
    val nextStatus = status.nextKitchenStep()
    val elapsedSec = order.createdAt?.toDate()?.time?.let {
        ((nowMillis - it) / 1000L).coerceAtLeast(0L)
    } ?: 0L
    val mins = elapsedSec / 60
    val secs = elapsedSec % 60

    val headerColor = when (status) {
        OrderStatus.RECEIVED -> MaterialTheme.colorScheme.secondary
        OrderStatus.ACCEPTED -> SaffronPrimary
        OrderStatus.COOKING -> TurmericGold
        OrderStatus.READY -> CardamomTertiary
        OrderStatus.SERVED -> CardamomTertiary
    }

    Card(
        shape = RoundedCornerShape(30.dp),
        border = BorderStroke(1.2.dp, headerColor.copy(alpha = 0.45f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 5.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("kds_ticket_${order.id}")
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Colored Ticket Header with soft curved contour
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(bottomStart = 22.dp, bottomEnd = 22.dp))
                    .background(headerColor)
                    .padding(horizontal = 16.dp, vertical = 12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "TABLE ${order.tableNumber}",
                            style = MaterialTheme.typography.titleMedium,
                            color = Color.White,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Surface(
                            shape = RoundedCornerShape(50.dp),
                            color = Color.White.copy(alpha = 0.22f)
                        ) {
                            Text(
                                text = status.label.uppercase(),
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Rounded.Schedule,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            String.format("%02d:%02d", mins, secs),
                            style = MaterialTheme.typography.labelMedium,
                            color = Color.White,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                order.items.forEach { item ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .clip(RoundedCornerShape(50))
                                .background(MaterialTheme.colorScheme.primaryContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                "${item.quantity}",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(item.name, style = MaterialTheme.typography.titleSmall)
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(
                                    item.spiceNote,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                if (item.jainRequested) {
                                    Surface(
                                        shape = RoundedCornerShape(50),
                                        color = CardamomContainer
                                    ) {
                                        Text(
                                            "JAIN",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = CardamomTertiary,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                if (!order.notes.isNullOrBlank()) {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = TurmericContainer,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Note: ${order.notes}",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                if (nextStatus != null) {
                    val actionLabel = when (status) {
                        OrderStatus.RECEIVED -> "Accept Order"
                        OrderStatus.ACCEPTED -> "Start Cooking"
                        OrderStatus.COOKING -> "Mark Ready"
                        OrderStatus.READY -> "Mark Served"
                        OrderStatus.SERVED -> "Served"
                    }
                    val actionIcon = when (status) {
                        OrderStatus.RECEIVED -> Icons.Rounded.NotificationsActive
                        OrderStatus.ACCEPTED -> Icons.Rounded.LocalFireDepartment
                        OrderStatus.COOKING -> Icons.Rounded.CheckCircle
                        OrderStatus.READY -> Icons.Rounded.RoomService
                        OrderStatus.SERVED -> Icons.Rounded.CheckCircle
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = { onAdvanceOrder(order, nextStatus) },
                            colors = ButtonDefaults.buttonColors(containerColor = headerColor),
                            shape = RoundedCornerShape(24.dp),
                            modifier = Modifier
                                .weight(1.3f)
                                .height(48.dp)
                                .testTag("kds_advance_${order.id}")
                        ) {
                            Icon(actionIcon, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(actionLabel, style = MaterialTheme.typography.titleSmall, maxLines = 1)
                        }
                        if (nextStatus != OrderStatus.SERVED) {
                            OutlinedButton(
                                onClick = { onAdvanceOrder(order, OrderStatus.SERVED) },
                                shape = RoundedCornerShape(24.dp),
                                modifier = Modifier
                                    .weight(0.95f)
                                    .height(48.dp)
                                    .testTag("kds_end_order_${order.id}")
                            ) {
                                Icon(Icons.Rounded.DoneAll, contentDescription = null, modifier = Modifier.size(17.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("End Order", style = MaterialTheme.typography.labelLarge, maxLines = 1)
                            }
                        }
                    }
                }
            }
        }
    }
}
