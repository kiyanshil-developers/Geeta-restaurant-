package com.example.ui

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.RoomService
import androidx.compose.material.icons.rounded.SupportAgent
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.HelpRequest
import com.example.data.HelpRequestStatus
import com.example.data.HelpTopic
import com.example.ui.theme.CardamomContainer
import com.example.ui.theme.CardamomTertiary
import com.example.ui.theme.DeepSpiceSecondary
import com.example.ui.theme.SaffronPrimary
import com.example.ui.theme.TurmericContainer

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CustomerHelpDeskSheet(
    tableNumber: Int,
    guestName: String,
    tableRequests: List<HelpRequest>,
    onSendRequest: (HelpTopic, String?) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var selectedTopic by remember { mutableStateOf(HelpTopic.WAITER) }
    var customMessage by remember { mutableStateOf("") }
    var dialError by remember { mutableStateOf<String?>(null) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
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
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Icon(
                        Icons.Rounded.SupportAgent,
                        contentDescription = null,
                        tint = SaffronPrimary,
                        modifier = Modifier.size(28.dp)
                    )
                    Column {
                        Text("Geeta Help Desk", style = MaterialTheme.typography.headlineMedium)
                        Text(
                            "Table $tableNumber • Instant alert to our Host desk",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close help desk")
                }
            }

            Text("What do you need help with?", style = MaterialTheme.typography.titleSmall)

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                HelpTopic.entries.forEach { topic ->
                    val icon = when (topic) {
                        HelpTopic.WAITER -> Icons.Rounded.RoomService
                        HelpTopic.WATER -> Icons.Rounded.WaterDrop
                        HelpTopic.CUTLERY -> Icons.Rounded.Restaurant
                        HelpTopic.BILL_HELP -> Icons.Rounded.ReceiptLong
                        HelpTopic.CLEANING -> Icons.Rounded.CleaningServices
                        HelpTopic.OTHER -> Icons.Rounded.SupportAgent
                    }
                    FilterChip(
                        selected = selectedTopic == topic,
                        onClick = { selectedTopic = topic },
                        leadingIcon = {
                            Icon(icon, contentDescription = null, modifier = Modifier.size(16.dp))
                        },
                        label = { Text(topic.label) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = DeepSpiceSecondary,
                            selectedLabelColor = Color.White,
                            selectedLeadingIconColor = Color.White
                        ),
                        modifier = Modifier.testTag("help_topic_${topic.name.lowercase()}")
                    )
                }
            }

            OutlinedTextField(
                value = customMessage,
                onValueChange = { customMessage = it.take(240) },
                label = { Text("Add a note (optional)") },
                placeholder = { Text("e.g. 2 chilled water bottles, extra spoons...") },
                maxLines = 2,
                shape = RoundedCornerShape(24.dp),
                modifier = Modifier.fillMaxWidth().testTag("help_message_input")
            )

            Button(
                onClick = {
                    onSendRequest(selectedTopic, customMessage.ifBlank { null })
                    customMessage = ""
                },
                colors = ButtonDefaults.buttonColors(containerColor = SaffronPrimary),
                shape = RoundedCornerShape(26.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("send_help_request_button")
            ) {
                Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Notify Host Desk • Table $tableNumber", fontWeight = FontWeight.Bold)
            }

            if (tableRequests.isNotEmpty()) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Text("Your Table's Help Requests", style = MaterialTheme.typography.titleSmall)
                tableRequests.take(5).forEach { req ->
                    val st = HelpRequestStatus.safeValueOf(req.status)
                    Surface(
                        shape = RoundedCornerShape(24.dp),
                        color = when (st) {
                            HelpRequestStatus.RESOLVED -> CardamomContainer
                            HelpRequestStatus.ACKNOWLEDGED -> TurmericContainer
                            HelpRequestStatus.PENDING -> MaterialTheme.colorScheme.surfaceContainer
                        },
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    HelpTopic.safeValueOf(req.topic).label,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                if (!req.message.isNullOrBlank()) {
                                    Text(req.message, style = MaterialTheme.typography.bodySmall)
                                }
                            }
                            Surface(
                                shape = RoundedCornerShape(50.dp),
                                color = when (st) {
                                    HelpRequestStatus.RESOLVED -> CardamomTertiary
                                    HelpRequestStatus.ACKNOWLEDGED -> SaffronPrimary
                                    HelpRequestStatus.PENDING -> DeepSpiceSecondary
                                }
                            ) {
                                Text(
                                    st.label,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            Surface(
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.tertiaryContainer,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        VegIndicatorDot(color = MaterialTheme.colorScheme.tertiary)
                        Text("100% Pure Veg & Jain Promise", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onTertiaryContainer)
                    }
                    Text(
                        "Separate utensils are used for Jain orders. Hello $guestName, ask our host anytime for allergy or spice guidance.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onTertiaryContainer
                    )
                }
            }

            OutlinedButton(
                onClick = {
                    val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:+919825000000"))
                    try {
                        context.startActivity(intent)
                    } catch (_: Exception) {
                        dialError = "No dialer app available on this device."
                    }
                },
                shape = RoundedCornerShape(24.dp),
                modifier = Modifier.fillMaxWidth().height(48.dp)
            ) {
                Icon(Icons.Rounded.Call, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Call Front Desk")
            }

            if (dialError != null) {
                Text(dialError.orEmpty(), color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}
