package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.db.*
import com.example.data.model.MessageTargetType
import com.example.ui.components.*
import com.example.ui.theme.*
import java.net.URLEncoder

@Composable
fun CommsScreen(
    currentUser: UserAccountEntity,
    permissions: RolePermissionEntity,
    societyProfile: SocietyProfileEntity?,
    houses: List<HouseEntity>,
    users: List<UserAccountEntity>,
    messageLogs: List<MessageLogEntity>,
    onToggleWhatsappOptIn: (Boolean) -> Unit,
    onLogMessage: (MessageTargetType, String, String, String, String, String) -> Unit,
    onToast: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var targetType by remember { mutableStateOf(MessageTargetType.ALL) }
    var selectedHouse by remember { mutableStateOf(houses.firstOrNull { !it.isArchived }) }
    var selectedBlock by remember { mutableStateOf("Block A") }
    var templateName by remember { mutableStateOf("Custom") }
    var messageBody by remember { mutableStateOf("") }

    val templates = listOf(
        "Maintenance Due" to "Dear Resident, kindly clear your pending society maintenance dues by the 10th to avoid late fees. Thank you!",
        "Water Cleaning" to "Notice: Overhead water tanks will be cleaned tomorrow between 11 AM and 3 PM. Please store water in advance.",
        "AGM Reminder" to "Reminder: Society General Body Meeting starts at 10:30 AM this Sunday at the Clubhouse Banquet Hall.",
        "Festival Notice" to "Warm greetings from ${societyProfile?.name ?: "Society Committee"}! Join us at the Central Lawn this Saturday evening."
    )

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            CivicCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(Modifier.weight(1f)) {
                        Text("Resident Messaging Consent", style = MaterialTheme.typography.titleMedium)
                        Text(
                            "Control your WhatsApp / direct notice opt-in preference",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = currentUser.whatsappOptIn,
                        onCheckedChange = onToggleWhatsappOptIn
                    )
                }
            }
        }

        if (!permissions.canSendMessages) {
            item {
                PermissionGateBanner("Broadcasting & bulk messaging is restricted to roles with 'Send Messages' permission.")
            }
        } else {
            item {
                CivicCard {
                    Text("Compose Message / WhatsApp Share", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(8.dp))

                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(MessageTargetType.entries) { t ->
                            FilterChip(
                                selected = targetType == t,
                                onClick = { targetType = t },
                                label = { Text(t.label) }
                            )
                        }
                    }

                    Spacer(Modifier.height(8.dp))
                    when (targetType) {
                        MessageTargetType.INDIVIDUAL -> {
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                items(houses.filter { !it.isArchived }) { h ->
                                    FilterChip(
                                        selected = selectedHouse?.id == h.id,
                                        onClick = { selectedHouse = h },
                                        label = { Text("${h.flatNumber} (${h.ownerName.split(" ").first()})") }
                                    )
                                }
                            }
                        }
                        MessageTargetType.BLOCK -> {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                houses.filter { !it.isArchived }.map { it.blockName }.distinct().forEach { block ->
                                    FilterChip(
                                        selected = selectedBlock == block,
                                        onClick = { selectedBlock = block },
                                        label = { Text(block) }
                                    )
                                }
                            }
                        }
                        MessageTargetType.ALL -> {
                            Text(
                                "Target: All ${houses.count { !it.isArchived }} active units • Group: ${societyProfile?.whatsappGroupName ?: "Society WhatsApp"}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Spacer(Modifier.height(10.dp))
                    Text("Templates", style = MaterialTheme.typography.labelMedium)
                    Spacer(Modifier.height(4.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(templates) { (name, body) ->
                            AssistChip(
                                onClick = {
                                    templateName = name
                                    messageBody = body
                                },
                                label = { Text(name) }
                            )
                        }
                    }

                    Spacer(Modifier.height(10.dp))
                    OutlinedTextField(
                        value = messageBody,
                        onValueChange = { messageBody = it },
                        label = { Text("Message Text") },
                        minLines = 3,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("comms_message_input")
                    )

                    Spacer(Modifier.height(6.dp))
                    Text(
                        "WhatsApp note: Individual messages open via official click-to-chat (wa.me) with resident consent; group messages use WhatsApp's manual share picker.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Spacer(Modifier.height(12.dp))
                    val targetLabel = when (targetType) {
                        MessageTargetType.INDIVIDUAL -> selectedHouse?.let { "${it.flatNumber} (${it.ownerName})" } ?: "Individual"
                        MessageTargetType.BLOCK -> selectedBlock
                        MessageTargetType.ALL -> "All Active Residents"
                    }
                    val targetPhone = if (targetType == MessageTargetType.INDIVIDUAL) selectedHouse?.ownerPhone.orEmpty() else ""

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = {
                                onLogMessage(targetType, targetLabel, targetPhone, "IN_APP", templateName, messageBody.trim())
                                messageBody = ""
                            },
                            enabled = messageBody.isNotBlank(),
                            modifier = Modifier
                                .weight(1f)
                                .defaultMinSize(minHeight = 48.dp)
                                .testTag("send_in_app_msg")
                        ) {
                            Icon(Icons.Outlined.Notifications, contentDescription = null)
                            Spacer(Modifier.width(4.dp))
                            Text("In-App Log")
                        }

                        Button(
                            onClick = {
                                val text = messageBody.trim()
                                if (targetType == MessageTargetType.INDIVIDUAL && targetPhone.isNotBlank()) {
                                    val linkedUser = users.firstOrNull { it.houseId == selectedHouse?.id }
                                    if (linkedUser != null && !linkedUser.whatsappOptIn) {
                                        onToast("${linkedUser.fullName} has opted out of WhatsApp messages.")
                                    } else {
                                        onLogMessage(targetType, targetLabel, targetPhone, "WHATSAPP_DIRECT", templateName, text)
                                        val digits = targetPhone.filter { it.isDigit() }
                                        val url = "https://wa.me/$digits?text=${URLEncoder.encode(text, "UTF-8")}"
                                        runCatching {
                                            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                                        }.onFailure {
                                            onToast("Logged message; WhatsApp/browser not available in emulator.")
                                        }
                                    }
                                } else {
                                    onLogMessage(targetType, targetLabel, "", "WHATSAPP_GROUP", templateName, text)
                                    val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                        type = "text/plain"
                                        putExtra(Intent.EXTRA_TEXT, text)
                                        setPackage("com.whatsapp")
                                    }
                                    runCatching {
                                        context.startActivity(shareIntent)
                                    }.onFailure {
                                        val fallback = Intent.createChooser(
                                            Intent(Intent.ACTION_SEND).apply {
                                                type = "text/plain"
                                                putExtra(Intent.EXTRA_TEXT, text)
                                            },
                                            "Share to WhatsApp / Residents"
                                        )
                                        runCatching { context.startActivity(fallback) }
                                    }
                                }
                            },
                            enabled = messageBody.isNotBlank(),
                            modifier = Modifier
                                .weight(1f)
                                .defaultMinSize(minHeight = 48.dp)
                                .testTag("share_whatsapp_button")
                        ) {
                            Icon(Icons.Filled.Share, contentDescription = null)
                            Spacer(Modifier.width(4.dp))
                            Text(if (targetType == MessageTargetType.INDIVIDUAL) "WhatsApp Chat" else "Share Group")
                        }
                    }
                }
            }
        }

        item {
            SectionHeader(title = "Delivery Logs", subtitle = "${messageLogs.size} communications recorded in SQLite")
        }

        items(messageLogs, key = { it.id }) { log ->
            CivicCard(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    StatusPill(
                        label = log.channel.replace("_", " "),
                        containerColor = if (log.channel.contains("WHATSAPP")) StatusSuccessBg else StatusInfoBg,
                        contentColor = if (log.channel.contains("WHATSAPP")) StatusSuccess else StatusInfo
                    )
                    Text(formatTimestamp(log.sentAt), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Spacer(Modifier.height(6.dp))
                Text("To: ${log.targetLabel} • Template: ${log.templateUsed}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(4.dp))
                Text(log.messageBody, style = MaterialTheme.typography.bodySmall)
                Spacer(Modifier.height(4.dp))
                Text("Sent by ${log.senderName}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }

        item { Spacer(Modifier.height(24.dp)) }
    }
}
