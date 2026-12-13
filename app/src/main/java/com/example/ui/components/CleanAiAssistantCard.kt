package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Refresh
import com.example.ui.icons.AutoAwesome
import com.example.ui.icons.DeleteSweep
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.domain.AssistantChatMessage
import com.example.domain.AssistantMessageRole
import com.example.ui.theme.CardBorder
import com.example.ui.theme.ErrorRose
import com.example.ui.theme.PrimaryAccent
import com.example.ui.theme.PrimaryText
import com.example.ui.theme.SecondaryBackground
import com.example.ui.theme.SecondaryText
import com.example.ui.theme.SoftLavenderSurface
import com.example.ui.theme.SubtleSurface
import com.example.ui.theme.WarningAmber

/**
 * Clean, minimal conversational AI panel shared by the Nutrition AI Assistant
 * and Hair AI Assistant. Grounded in real Firestore data via Firebase AI Logic.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CleanAiAssistantCard(
    title: String,
    subtitle: String,
    quickPrompts: List<String>,
    messages: List<AssistantChatMessage>,
    isStreaming: Boolean,
    streamingPartialText: String,
    lastFailedQuestion: String?,
    inputPlaceholder: String,
    safetyNotice: String? = null,
    testTagPrefix: String = "ai_chat",
    onSendQuestion: (String) -> Unit,
    onRetryQuestion: (String) -> Unit,
    onClearHistory: () -> Unit,
    modifier: Modifier = Modifier
) {
    var draftQuestion by remember { mutableStateOf("") }

    HudSystemWindow(
        title = title,
        accentColor = PrimaryAccent,
        modifier = modifier
    ) {
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodySmall,
            color = SecondaryText
        )

        if (!safetyNotice.isNullOrBlank()) {
            Spacer(modifier = Modifier.height(10.dp))
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = WarningAmber.copy(alpha = 0.08f),
                border = BorderStroke(1.dp, WarningAmber.copy(alpha = 0.35f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("${testTagPrefix}_safety_notice")
            ) {
                Row(
                    modifier = Modifier.padding(10.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Icon(
                        imageVector = Icons.Filled.Info,
                        contentDescription = null,
                        tint = WarningAmber,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = safetyNotice,
                        style = MaterialTheme.typography.bodySmall,
                        color = PrimaryText
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Quick suggested prompts
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            quickPrompts.forEachIndexed { idx, prompt ->
                SuggestionChip(
                    onClick = { if (!isStreaming) onSendQuestion(prompt) },
                    label = {
                        Text(
                            text = prompt,
                            style = MaterialTheme.typography.labelSmall,
                            color = PrimaryText
                        )
                    },
                    modifier = Modifier.testTag("${testTagPrefix}_prompt_$idx")
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Conversation messages
        if (messages.isEmpty() && !isStreaming) {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = SoftLavenderSurface.copy(alpha = 0.5f),
                border = BorderStroke(1.dp, CardBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.AutoAwesome,
                        contentDescription = null,
                        tint = PrimaryAccent,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "Ask a question below or pick a quick prompt above to get personalized guidance based on your saved records.",
                        style = MaterialTheme.typography.bodySmall,
                        color = SecondaryText
                    )
                }
            }
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                messages.takeLast(12).forEach { msg ->
                    val isUser = msg.roleEnum() == AssistantMessageRole.USER
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (isUser) SoftLavenderSurface else SubtleSurface.copy(alpha = 0.6f),
                        border = BorderStroke(
                            1.dp,
                            if (isUser) PrimaryAccent.copy(alpha = 0.25f) else CardBorder
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = if (isUser) "You" else title,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = if (isUser) PrimaryAccent else SecondaryText
                            )
                            Text(
                                text = msg.content,
                                style = MaterialTheme.typography.bodyMedium,
                                color = PrimaryText
                            )
                        }
                    }
                }

                if (isStreaming) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = SecondaryBackground,
                        border = BorderStroke(1.dp, PrimaryAccent.copy(alpha = 0.35f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(14.dp),
                                    strokeWidth = 2.dp,
                                    color = PrimaryAccent
                                )
                                Text(
                                    text = "Thinking...",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = PrimaryAccent
                                )
                            }
                            if (streamingPartialText.isNotBlank()) {
                                Text(
                                    text = streamingPartialText,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = PrimaryText
                                )
                            }
                        }
                    }
                }
            }
        }

        // Retry bar if last request failed
        if (lastFailedQuestion != null && !isStreaming) {
            Spacer(modifier = Modifier.height(8.dp))
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = ErrorRose.copy(alpha = 0.08f),
                border = BorderStroke(1.dp, ErrorRose.copy(alpha = 0.35f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Unable to complete response.",
                        style = MaterialTheme.typography.bodySmall,
                        color = ErrorRose,
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(
                        onClick = { onRetryQuestion(lastFailedQuestion) },
                        modifier = Modifier.testTag("${testTagPrefix}_retry_button")
                    ) {
                        Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(15.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Retry", style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Message input row
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = draftQuestion,
                onValueChange = { draftQuestion = it.take(500) },
                placeholder = { Text(inputPlaceholder, style = MaterialTheme.typography.bodySmall) },
                singleLine = false,
                maxLines = 3,
                enabled = !isStreaming,
                modifier = Modifier
                    .weight(1f)
                    .testTag("${testTagPrefix}_input")
            )
            Button(
                onClick = {
                    val trimmed = draftQuestion.trim()
                    if (trimmed.isNotEmpty() && !isStreaming) {
                        draftQuestion = ""
                        onSendQuestion(trimmed)
                    }
                },
                enabled = draftQuestion.isNotBlank() && !isStreaming,
                shape = RoundedCornerShape(10.dp),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = PrimaryAccent,
                    contentColor = Color.White
                ),
                modifier = Modifier.testTag("${testTagPrefix}_send_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.Send,
                    contentDescription = "Send question",
                    modifier = Modifier.size(18.dp)
                )
            }
        }

        if (messages.isNotEmpty() && !isStreaming) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 6.dp),
                horizontalArrangement = Arrangement.End
            ) {
                TextButton(
                    onClick = onClearHistory,
                    modifier = Modifier.testTag("${testTagPrefix}_clear_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.DeleteSweep,
                        contentDescription = null,
                        tint = SecondaryText,
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Clear chat", style = MaterialTheme.typography.labelSmall, color = SecondaryText)
                }
            }
        }
    }
}
