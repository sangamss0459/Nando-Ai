package com.example.nando.ui.components

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.nando.chat.MarkdownBlock
import com.example.nando.chat.MarkdownParser
import com.example.nando.designsystem.JetBrainsMonoFontFamily
import com.example.nando.designsystem.NandoColors

@Composable
fun MarkdownMessageBody(
    text: String,
    isError: Boolean
) {
    val blocks = remember(text) { MarkdownParser.parse(text) }
    val clipboard = LocalClipboardManager.current
    val context = LocalContext.current

    if (blocks.isEmpty()) {
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium,
            color = if (isError) NandoColors.StatusWarning else NandoColors.TextPrimary
        )
        return
    }

    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        blocks.forEach { block ->
            when (block) {
                is MarkdownBlock.Heading -> {
                    Text(
                        text = block.text,
                        style = when (block.level) {
                            1 -> MaterialTheme.typography.titleLarge
                            2 -> MaterialTheme.typography.titleMedium
                            else -> MaterialTheme.typography.labelLarge
                        },
                        color = NandoColors.ElectricCyan
                    )
                }
                is MarkdownBlock.BulletItem -> {
                    Row(verticalAlignment = Alignment.Top) {
                        Text(
                            text = "•",
                            style = MaterialTheme.typography.bodyMedium,
                            color = NandoColors.ElectricCyan,
                            modifier = Modifier.padding(end = 6.dp)
                        )
                        Text(
                            text = block.text.replace("**", ""),
                            style = MaterialTheme.typography.bodyMedium,
                            color = if (isError) NandoColors.StatusWarning else NandoColors.TextPrimary
                        )
                    }
                }
                is MarkdownBlock.Paragraph -> {
                    Text(
                        text = block.text.replace("**", ""),
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (isError) NandoColors.StatusWarning else NandoColors.TextPrimary
                    )
                }
                is MarkdownBlock.CodeBlock -> {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = NandoColors.DeepSpace,
                        border = BorderStroke(1.dp, NandoColors.HudBorderBright.copy(alpha = 0.45f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(NandoColors.PanelElevated)
                                    .padding(horizontal = 10.dp, vertical = 6.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = block.language.uppercase(),
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontFamily = JetBrainsMonoFontFamily
                                    ),
                                    color = NandoColors.ElectricCyan
                                )
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = NandoColors.ElectricCyan.copy(alpha = 0.14f),
                                    onClick = {
                                        clipboard.setText(AnnotatedString(block.code))
                                        Toast.makeText(context, "Code copied", Toast.LENGTH_SHORT).show()
                                    }
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.ContentCopy,
                                            contentDescription = "Copy code",
                                            tint = NandoColors.ElectricCyan,
                                            modifier = Modifier.size(13.dp)
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(
                                            text = "Copy",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = NandoColors.ElectricCyan
                                        )
                                    }
                                }
                            }
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState())
                                    .padding(10.dp)
                            ) {
                                Text(
                                    text = block.code,
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        fontFamily = JetBrainsMonoFontFamily,
                                        fontSize = 12.sp,
                                        lineHeight = 18.sp
                                    ),
                                    color = NandoColors.TextPrimary
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun RenameChatDialog(
    initialTitle: String,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    var title by remember(initialTitle) { mutableStateOf(initialTitle) }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = NandoColors.PanelSurface,
        title = {
            Text(
                text = "Rename Conversation",
                style = MaterialTheme.typography.titleLarge,
                color = NandoColors.ElectricCyan
            )
        },
        text = {
            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                singleLine = true,
                label = { Text("Title") },
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = NandoColors.ElectricCyan,
                    unfocusedBorderColor = NandoColors.HudBorder,
                    focusedTextColor = NandoColors.TextPrimary,
                    unfocusedTextColor = NandoColors.TextPrimary
                ),
                modifier = Modifier.fillMaxWidth()
            )
        },
        confirmButton = {
            TextButton(onClick = { if (title.isNotBlank()) onConfirm(title) }) {
                Text("Save", color = NandoColors.ElectricCyan, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = NandoColors.TextSecondary)
            }
        }
    )
}
