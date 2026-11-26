package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.AiCommentary
import com.example.data.model.RagStatus
import com.example.data.model.UiState
import com.example.data.model.UserRole
import com.example.data.model.WorkspaceSettings
import com.example.ui.components.RagStatusBadge
import com.example.ui.theme.LocalMisColors
import com.example.ui.viewmodel.AiUiState

@Composable
fun AiAnalystScreen(
    settings: WorkspaceSettings,
    aiState: AiUiState,
    lastPrompt: String,
    aiCommentariesState: UiState<List<AiCommentary>>,
    onAskAi: (String) -> Unit,
    onSaveCommentary: (title: String, body: String) -> Unit,
    onUpdateCommentaryApproval: (AiCommentary, editedNotes: String, status: String) -> Unit
) {
    val misColors = LocalMisColors.current
    val role = UserRole.safeValueOf(settings.activeRole)
    var promptInput by remember { mutableStateOf("") }
    var saveTitleInput by remember { mutableStateOf("Executive Board MIS Brief (${settings.activePeriod})") }
    var showSaveDialog by remember { mutableStateOf(false) }
    var reviewCommentary by remember { mutableStateOf<AiCommentary?>(null) }

    val quickPrompts = remember {
        listOf(
            "Board Brief" to "Provide a concise CFO Board Brief summarizing November 2026 portfolio performance, key variances, and priority management actions.",
            "Marina Cost Overrun" to "Analyze Marina Residences cost overrun and 5pp schedule lag, distinguishing confirmed metrics from operational causes to verify.",
            "Liquidity & Covenants" to "Evaluate unrestricted cash vs threshold, restricted escrow coverage, and DSCR covenant headroom across active facilities.",
            "Collections Recovery" to "Identify overdue receivables concentration and recommend structured collection recovery actions with accountable owners."
        )
    }

    if (showSaveDialog && aiState is AiUiState.Success) {
        AlertDialog(
            onDismissRequest = { showSaveDialog = false },
            title = { Text("Save to Board Audit Log") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Saves this grounded AI commentary as DRAFT under period ${settings.activePeriod}.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = saveTitleInput,
                        onValueChange = { saveTitleInput = it },
                        label = { Text("Commentary Title") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("save_commentary_title_input")
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val title = saveTitleInput.trim().ifBlank { "Executive MIS Commentary" }
                        onSaveCommentary(title, aiState.text)
                        showSaveDialog = false
                    },
                    modifier = Modifier.testTag("confirm_save_commentary_button")
                ) {
                    Text("Save Draft")
                }
            },
            dismissButton = {
                TextButton(onClick = { showSaveDialog = false }) { Text("Cancel") }
            }
        )
    }

    if (reviewCommentary != null) {
        val target = reviewCommentary!!
        var editedNotes by remember(target.id) { mutableStateOf(target.editedNotes) }
        AlertDialog(
            onDismissRequest = { reviewCommentary = null },
            title = { Text("Review & Approve Commentary") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = target.title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    OutlinedTextField(
                        value = editedNotes,
                        onValueChange = { editedNotes = it },
                        label = { Text("Controller / CFO Addendum Notes") },
                        minLines = 3,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("edit_commentary_notes_input")
                    )
                    if (!role.canApproveMis) {
                        Text(
                            text = "Note: Active role (${role.label}) is non-approving. Switch to CFO or CEO in Settings to Approve/Lock.",
                            style = MaterialTheme.typography.bodySmall,
                            color = misColors.warning
                        )
                    }
                }
            },
            confirmButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (role.canApproveMis) {
                        OutlinedButton(
                            onClick = {
                                onUpdateCommentaryApproval(target, editedNotes.trim(), "APPROVED")
                                reviewCommentary = null
                            },
                            modifier = Modifier.testTag("approve_commentary_button")
                        ) {
                            Text("Approve")
                        }
                        Button(
                            onClick = {
                                onUpdateCommentaryApproval(target, editedNotes.trim(), "LOCKED")
                                reviewCommentary = null
                            },
                            modifier = Modifier.testTag("lock_commentary_button")
                        ) {
                            Text("Lock")
                        }
                    } else {
                        Button(
                            onClick = {
                                onUpdateCommentaryApproval(target, editedNotes.trim(), "DRAFT")
                                reviewCommentary = null
                            },
                            modifier = Modifier.testTag("save_notes_commentary_button")
                        ) {
                            Text("Save Notes")
                        }
                    }
                }
            },
            dismissButton = {
                TextButton(onClick = { reviewCommentary = null }) { Text("Cancel") }
            }
        )
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Card(
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)),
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
                        Icon(
                            imageVector = Icons.Default.AutoAwesome,
                            contentDescription = "AI Analyst",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = "AI Management Analyst · Grounded Board Commentary",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Text(
                        text = "Uses verified deterministic figures from the calculation engine for period ${settings.activePeriod}. Commentary requires CFO/Controller review before Board distribution.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // Quick-ask chips
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                quickPrompts.forEachIndexed { idx, (label, prompt) ->
                    AssistChip(
                        onClick = {
                            promptInput = prompt
                            onAskAi(prompt)
                        },
                        enabled = aiState !is AiUiState.Loading && aiState !is AiUiState.Streaming,
                        label = { Text(label, style = MaterialTheme.typography.labelMedium) },
                        modifier = Modifier.testTag("ai_quick_chip_$idx")
                    )
                }
            }
        }

        // Prompt input + Analyze trigger
        item {
            Card(
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, misColors.cardBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedTextField(
                        value = promptInput,
                        onValueChange = { promptInput = it },
                        label = { Text("Ask Executive Question") },
                        placeholder = { Text("e.g., Why did forecast margin shift and which project needs cash priority?") },
                        minLines = 2,
                        maxLines = 4,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("ai_prompt_input")
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        Button(
                            onClick = { onAskAi(promptInput.trim()) },
                            enabled = promptInput.isNotBlank() &&
                                aiState !is AiUiState.Loading &&
                                aiState !is AiUiState.Streaming,
                            modifier = Modifier.testTag("ai_analyze_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.Send,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.size(6.dp))
                            Text("Generate Analysis")
                        }
                    }
                }
            }
        }

        // Live Output Card
        item {
            when (aiState) {
                is AiUiState.Idle -> {
                    Card(
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)),
                        border = BorderStroke(1.dp, misColors.cardBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Select an executive prompt chip above or enter a question to stream real-time portfolio commentary.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                }

                is AiUiState.Loading -> {
                    Card(
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(20.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.dp)
                            Text(
                                text = "Grounding portfolio KPIs & streaming management analysis...",
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                    }
                }

                is AiUiState.Streaming -> {
                    Card(
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.6f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("ai_streaming_card")
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                                Text(
                                    text = "Streaming AI Commentary...",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            Text(
                                text = aiState.text,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }

                is AiUiState.Success -> {
                    Card(
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, misColors.positive.copy(alpha = 0.6f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("ai_success_card")
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                RagStatusBadge(RagStatus.GREEN, "Grounded Draft")
                                Text(
                                    text = settings.activePeriod,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            if (lastPrompt.isNotBlank()) {
                                Text(
                                    text = "Q: $lastPrompt",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            HorizontalDivider(color = misColors.cardBorder)
                            Text(
                                text = aiState.text,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.End
                            ) {
                                Button(
                                    onClick = { showSaveDialog = true },
                                    modifier = Modifier.testTag("save_commentary_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.BookmarkAdd,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.size(6.dp))
                                    Text("Save to Board Log")
                                }
                            }
                        }
                    }
                }

                is AiUiState.Error -> {
                    Card(
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.error.copy(alpha = 0.12f)),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.55f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("ai_error_card")
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "AI Analyst Error",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.error,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = aiState.message,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error
                            )
                            if (lastPrompt.isNotBlank()) {
                                OutlinedButton(
                                    onClick = { onAskAi(lastPrompt) },
                                    modifier = Modifier.testTag("ai_retry_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Refresh,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.size(6.dp))
                                    Text("Retry Request")
                                }
                            }
                        }
                    }
                }
            }
        }

        // Saved Board Commentary Audit Log
        item {
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Board Commentary Audit Log",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onBackground
            )
        }

        when (aiCommentariesState) {
            is UiState.Loading -> {
                item {
                    CircularProgressIndicator(modifier = Modifier.padding(16.dp))
                }
            }

            is UiState.Error -> {
                item {
                    Text(
                        text = aiCommentariesState.message,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }

            is UiState.Success -> {
                val items = aiCommentariesState.data
                if (items.isEmpty()) {
                    item {
                        Card(
                            shape = RoundedCornerShape(12.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, misColors.cardBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "No saved Board commentaries yet. Generate an analysis above and tap 'Save to Board Log'.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(16.dp)
                            )
                        }
                    }
                } else {
                    items(items, key = { it.id.ifBlank { it.title } }) { entry ->
                        val isLocked = entry.approvalStatus == "LOCKED"
                        val rag = when (entry.approvalStatus) {
                            "LOCKED", "APPROVED" -> RagStatus.GREEN
                            else -> RagStatus.AMBER
                        }
                        Card(
                            shape = RoundedCornerShape(14.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, misColors.cardBorder),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("commentary_card_${entry.id}")
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = entry.title,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        modifier = Modifier.weight(1f)
                                    )
                                    RagStatusBadge(rag, entry.approvalStatus)
                                }
                                Text(
                                    text = "Period ${entry.periodCode} · Prompt: ${entry.promptText}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = entry.commentaryBody,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                if (entry.editedNotes.isNotBlank()) {
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text(
                                            text = "CFO / Controller Note: ${entry.editedNotes}",
                                            style = MaterialTheme.typography.bodySmall,
                                            fontWeight = FontWeight.Medium,
                                            modifier = Modifier.padding(10.dp)
                                        )
                                    }
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.End,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    if (isLocked) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Lock,
                                                contentDescription = "Locked",
                                                tint = misColors.positive,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Text(
                                                text = "Sealed for Board Pack (Immutable)",
                                                style = MaterialTheme.typography.labelMedium,
                                                color = misColors.positive
                                            )
                                        }
                                    } else {
                                        OutlinedButton(
                                            onClick = { reviewCommentary = entry },
                                            modifier = Modifier.testTag("review_commentary_${entry.id}")
                                        ) {
                                            Icon(
                                                imageVector = if (entry.approvalStatus == "APPROVED") Icons.Default.CheckCircle else Icons.Default.EditNote,
                                                contentDescription = null,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Spacer(modifier = Modifier.size(6.dp))
                                            Text("Edit & Approve")
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
