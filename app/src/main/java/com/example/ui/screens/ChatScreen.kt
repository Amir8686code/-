package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Chat
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.ChatMessageEntity
import com.example.ui.HamyarUiState
import com.example.ui.components.HamyarEmptyState
import com.example.ui.components.dialPhone

@Composable
fun ChatScreen(
    state: HamyarUiState,
    onRequireLogin: () -> Unit,
    onReply: (ChatMessageEntity, String) -> Unit
) {
    val currentUser = state.currentUser
    var activeThreadKey by remember { mutableStateOf<String?>(null) }

    if (currentUser == null) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            verticalArrangement = Arrangement.Center
        ) {
            HamyarEmptyState(
                icon = Icons.AutoMirrored.Rounded.Chat,
                title = "گفت‌وگوی خریدار و فروشنده",
                description = "برای ارسال و دریافت پیام با فروشندگان و همسایگان، وارد حساب کاربری خود شوید.",
                actionLabel = "ورود یا ثبت‌نام",
                onAction = onRequireLogin
            )
        }
        return
    }

    val groupedThreads = remember(state.userMessages) {
        state.userMessages.groupBy { it.threadKey }
    }

    val openKey = activeThreadKey
    if (openKey != null) {
        val threadMessages = groupedThreads[openKey].orEmpty()
        BackHandler { activeThreadKey = null }
        ThreadConversationView(
            messages = threadMessages,
            currentUserId = currentUser.id,
            onBack = { activeThreadKey = null },
            onSend = { text ->
                threadMessages.firstOrNull()?.let { sample -> onReply(sample, text) }
            }
        )
        return
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text(
                text = "پیام‌های من",
                style = MaterialTheme.typography.headlineSmall
            )
        }

        if (groupedThreads.isEmpty()) {
            item {
                HamyarEmptyState(
                    icon = Icons.AutoMirrored.Rounded.Chat,
                    title = "هنوز گفت‌وگویی ندارید",
                    description = "هر آگهی را باز کنید و دکمه «ارسال پیام در گفت‌وگو» را بزنید تا اینجا با فروشنده صحبت کنید."
                )
            }
        } else {
            items(groupedThreads.entries.toList(), key = { it.key }) { (threadKey, msgs) ->
                val last = msgs.last()
                val otherName = if (currentUser.id == last.sellerUserId) last.buyerName else last.sellerName
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { activeThreadKey = threadKey }
                        .testTag("chat_thread_$threadKey"),
                    shape = MaterialTheme.shapes.large,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = last.listingTitle,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "طرف گفت‌وگو: $otherName",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "${last.senderName}: ${last.body}",
                            style = MaterialTheme.typography.bodyMedium,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ThreadConversationView(
    messages: List<ChatMessageEntity>,
    currentUserId: Long,
    onBack: () -> Unit,
    onSend: (String) -> Unit
) {
    val context = LocalContext.current
    var draft by remember { mutableStateOf("") }
    val header = messages.firstOrNull()

    Column(modifier = Modifier.fillMaxSize()) {
        Surface(
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 2.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack, modifier = Modifier.size(48.dp)) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "بازگشت")
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = header?.listingTitle ?: "گفت‌وگو",
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (header != null) {
                        val other = if (currentUserId == header.sellerUserId) header.buyerName else header.sellerName
                        Text(
                            text = other,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                if (header != null && currentUserId != header.sellerUserId) {
                    IconButton(
                        onClick = { dialPhone(context, header.sellerPhone) },
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(
                            Icons.Rounded.Phone,
                            contentDescription = "تماس با فروشنده",
                            tint = MaterialTheme.colorScheme.secondary
                        )
                    }
                }
            }
        }

        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(messages, key = { it.id }) { msg ->
                val isMine = msg.senderUserId == currentUserId
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = if (isMine) Arrangement.Start else Arrangement.End
                ) {
                    Surface(
                        color = if (isMine) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.widthIn(max = 290.dp)
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text(
                                text = msg.senderName,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = if (isMine) MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.85f)
                                else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = msg.body,
                                style = MaterialTheme.typography.bodyLarge,
                                color = if (isMine) MaterialTheme.colorScheme.onPrimary
                                else MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }
        }

        Surface(
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 3.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = draft,
                    onValueChange = { draft = it },
                    placeholder = { Text("پیام خود را بنویسید...") },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("chat_message_input"),
                    maxLines = 3
                )
                FilledIconButton(
                    onClick = {
                        if (draft.isNotBlank()) {
                            onSend(draft)
                            draft = ""
                        }
                    },
                    modifier = Modifier
                        .size(52.dp)
                        .testTag("chat_send_button"),
                    colors = IconButtonDefaults.filledIconButtonColors(
                        containerColor = MaterialTheme.colorScheme.primary
                    )
                ) {
                    Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = "ارسال")
                }
            }
        }
    }
}
