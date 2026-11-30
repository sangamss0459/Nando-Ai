package com.example.nando.ui.screens

import android.content.Intent
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AttachFile
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.nando.aiengine.AiBrainRegistration
import com.example.nando.aiengine.AiProviderId
import com.example.nando.aiengine.ProviderConnectionStatus
import com.example.nando.chat.ChatConversation
import com.example.nando.chat.ChatMessage
import com.example.nando.chat.ChatStudioUiState
import com.example.nando.designsystem.HudBackdrop
import com.example.nando.designsystem.NandoColors
import com.example.nando.designsystem.StatusBadge
import com.example.nando.features.NandoCustomFeature
import com.example.nando.ui.NandoHudViewModel
import com.example.nando.ui.components.FeaturePickerDialog
import com.example.nando.ui.components.MarkdownMessageBody
import com.example.nando.ui.components.RenameChatDialog
import kotlinx.coroutines.launch

@Composable
fun ChatStudioScreen(
    viewModel: NandoHudViewModel,
    onBack: () -> Unit,
    onOpenBrainCenter: () -> Unit,
    onOpenFeatureForge: () -> Unit
) {
    val chatState by viewModel.chatState.collectAsStateWithLifecycle()
    val brainCatalog by viewModel.brainCatalog.collectAsStateWithLifecycle()
    val featureState by viewModel.customFeatureState.collectAsStateWithLifecycle()
    val context = LocalContext.current

    val imagePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            viewModel.attachFileToChat(uri, forceImage = true)
        }
    }

    val documentPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            viewModel.attachFileToChat(uri, forceImage = false)
        }
    }

    var showModelPicker by remember { mutableStateOf(false) }
    var showFeaturePicker by remember { mutableStateOf(false) }
    var renameTarget by remember { mutableStateOf<ChatConversation?>(null) }

    val activeConv = chatState.activeConversation
    val activeFeature = featureState.enabledFeatures.firstOrNull { it.id == activeConv?.activeFeatureId }

    val shareExport = {
        val md = viewModel.exportActiveChatMarkdown()
        if (!md.isNullOrBlank()) {
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "text/markdown"
                putExtra(Intent.EXTRA_SUBJECT, activeConv?.title ?: "NANDO AI Chat Export")
                putExtra(Intent.EXTRA_TEXT, md)
            }
            context.startActivity(Intent.createChooser(intent, "Export Conversation"))
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isWide = maxWidth >= 840.dp
        val drawerState = rememberDrawerState(DrawerValue.Closed)
        val scope = rememberCoroutineScope()

        if (isWide) {
            HudBackdrop {
                Row(modifier = Modifier.fillMaxSize()) {
                    Surface(
                        color = NandoColors.PanelSurface.copy(alpha = 0.94f),
                        border = BorderStroke(1.dp, NandoColors.HudBorder),
                        modifier = Modifier
                            .width(300.dp)
                            .fillMaxHeight()
                            .statusBarsPadding()
                            .navigationBarsPadding()
                    ) {
                        ConversationSidebar(
                            chatState = chatState,
                            onSearchChange = viewModel::updateChatSearch,
                            onNewChat = viewModel::createNewChat,
                            onSelectChat = viewModel::selectChat,
                            onRenameChat = { renameTarget = it },
                            onDeleteChat = { viewModel.deleteChat(it.id) }
                        )
                    }
                    ChatWorkspaceScaffold(
                        chatState = chatState,
                        activeConv = activeConv,
                        activeFeature = activeFeature,
                        showDrawerButton = false,
                        onOpenDrawer = {},
                        onBack = onBack,
                        onRenameActive = { renameTarget = activeConv },
                        onOpenModelPicker = { showModelPicker = true },
                        onOpenFeaturePicker = { showFeaturePicker = true },
                        onOpenFeatureForge = onOpenFeatureForge,
                        onToggleVoiceContext = { activeConv?.let { viewModel.toggleChatVoiceContext(it.id) } },
                        onExportChat = shareExport,
                        onPickImage = {
                            imagePicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        },
                        onPickDocument = {
                            documentPicker.launch(arrayOf("text/*", "application/pdf", "application/json", "*/*"))
                        },
                        onRemoveAttachment = viewModel::removeChatAttachment,
                        onSendMessage = viewModel::sendChatMessage,
                        onStopGeneration = viewModel::stopChatGeneration
                    )
                }
            }
        } else {
            ModalNavigationDrawer(
                drawerState = drawerState,
                drawerContent = {
                    ModalDrawerSheet(
                        drawerContainerColor = NandoColors.PanelSurface,
                        modifier = Modifier
                            .width(300.dp)
                            .statusBarsPadding()
                            .navigationBarsPadding()
                    ) {
                        ConversationSidebar(
                            chatState = chatState,
                            onSearchChange = viewModel::updateChatSearch,
                            onNewChat = {
                                viewModel.createNewChat()
                                scope.launch { drawerState.close() }
                            },
                            onSelectChat = { id ->
                                viewModel.selectChat(id)
                                scope.launch { drawerState.close() }
                            },
                            onRenameChat = { renameTarget = it },
                            onDeleteChat = { viewModel.deleteChat(it.id) }
                        )
                    }
                }
            ) {
                HudBackdrop {
                    ChatWorkspaceScaffold(
                        chatState = chatState,
                        activeConv = activeConv,
                        activeFeature = activeFeature,
                        showDrawerButton = true,
                        onOpenDrawer = { scope.launch { drawerState.open() } },
                        onBack = onBack,
                        onRenameActive = { renameTarget = activeConv },
                        onOpenModelPicker = { showModelPicker = true },
                        onOpenFeaturePicker = { showFeaturePicker = true },
                        onOpenFeatureForge = onOpenFeatureForge,
                        onToggleVoiceContext = { activeConv?.let { viewModel.toggleChatVoiceContext(it.id) } },
                        onExportChat = shareExport,
                        onPickImage = {
                            imagePicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        },
                        onPickDocument = {
                            documentPicker.launch(arrayOf("text/*", "application/pdf", "application/json", "*/*"))
                        },
                        onRemoveAttachment = viewModel::removeChatAttachment,
                        onSendMessage = viewModel::sendChatMessage,
                        onStopGeneration = viewModel::stopChatGeneration
                    )
                }
            }
        }
    }

    renameTarget?.let { target ->
        RenameChatDialog(
            initialTitle = target.title,
            onDismiss = { renameTarget = null },
            onConfirm = { newTitle ->
                viewModel.renameChat(target.id, newTitle)
                renameTarget = null
            }
        )
    }

    if (showModelPicker && activeConv != null) {
        ChatModelPickerDialog(
            currentProvider = activeConv.providerId,
            currentModelId = activeConv.modelId,
            registrations = brainCatalog,
            onSelect = { provider, modelId ->
                viewModel.setChatModel(activeConv.id, provider, modelId)
                showModelPicker = false
            },
            onOpenBrainCenter = {
                showModelPicker = false
                onOpenBrainCenter()
            },
            onDismiss = { showModelPicker = false }
        )
    }

    if (showFeaturePicker && activeConv != null) {
        FeaturePickerDialog(
            activeFeatureId = activeConv.activeFeatureId,
            features = featureState.enabledFeatures,
            onSelectFeature = { chosen ->
                viewModel.setChatCustomFeature(activeConv.id, chosen)
                showFeaturePicker = false
            },
            onCreateNewFeature = {
                showFeaturePicker = false
                onOpenFeatureForge()
            },
            onDismiss = { showFeaturePicker = false }
        )
    }
}

@Composable
private fun ConversationSidebar(
    chatState: ChatStudioUiState,
    onSearchChange: (String) -> Unit,
    onNewChat: () -> Unit,
    onSelectChat: (String) -> Unit,
    onRenameChat: (ChatConversation) -> Unit,
    onDeleteChat: (ChatConversation) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "CHAT THREADS",
                style = MaterialTheme.typography.titleMedium,
                color = NandoColors.ElectricCyan
            )
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = NandoColors.ElectricCyan.copy(alpha = 0.16f),
                border = BorderStroke(1.dp, NandoColors.ElectricCyan.copy(alpha = 0.6f)),
                modifier = Modifier
                    .clickable(onClick = onNewChat)
                    .testTag("chat_new_thread_button")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Filled.Add, contentDescription = null, tint = NandoColors.ElectricCyan, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("New", style = MaterialTheme.typography.labelMedium, color = NandoColors.ElectricCyan)
                }
            }
        }
        Spacer(modifier = Modifier.height(10.dp))
        OutlinedTextField(
            value = chatState.searchQuery,
            onValueChange = onSearchChange,
            singleLine = true,
            leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null, tint = NandoColors.TextSecondary) },
            placeholder = { Text("Search chats...", color = NandoColors.TextMuted) },
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = NandoColors.ElectricCyan,
                unfocusedBorderColor = NandoColors.HudBorder,
                focusedTextColor = NandoColors.TextPrimary,
                unfocusedTextColor = NandoColors.TextPrimary
            ),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("chat_search_input")
        )
        Spacer(modifier = Modifier.height(10.dp))
        LazyColumn(
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.weight(1f)
        ) {
            items(chatState.filteredConversations, key = { it.id }) { conv ->
                val isSelected = conv.id == chatState.activeConversation?.id
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = if (isSelected) NandoColors.PanelElevated else NandoColors.DeepSpace.copy(alpha = 0.55f),
                    border = BorderStroke(
                        width = if (isSelected) 1.5.dp else 1.dp,
                        color = if (isSelected) NandoColors.ElectricCyan else NandoColors.HudBorder
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onSelectChat(conv.id) }
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = conv.title,
                                style = MaterialTheme.typography.titleMedium,
                                color = NandoColors.TextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${conv.providerId.brainLabel} • ${conv.messages.size} msgs",
                                style = MaterialTheme.typography.labelSmall,
                                color = NandoColors.TextSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        IconButton(onClick = { onRenameChat(conv) }, modifier = Modifier.size(34.dp)) {
                            Icon(Icons.Filled.Edit, contentDescription = "Rename chat", tint = NandoColors.TextSecondary, modifier = Modifier.size(16.dp))
                        }
                        IconButton(onClick = { onDeleteChat(conv) }, modifier = Modifier.size(34.dp)) {
                            Icon(Icons.Filled.Delete, contentDescription = "Delete chat", tint = NandoColors.StatusAlert, modifier = Modifier.size(16.dp))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ChatWorkspaceScaffold(
    chatState: ChatStudioUiState,
    activeConv: ChatConversation?,
    activeFeature: NandoCustomFeature?,
    showDrawerButton: Boolean,
    onOpenDrawer: () -> Unit,
    onBack: () -> Unit,
    onRenameActive: () -> Unit,
    onOpenModelPicker: () -> Unit,
    onOpenFeaturePicker: () -> Unit,
    onOpenFeatureForge: () -> Unit,
    onToggleVoiceContext: () -> Unit,
    onExportChat: () -> Unit,
    onPickImage: () -> Unit,
    onPickDocument: () -> Unit,
    onRemoveAttachment: (String) -> Unit,
    onSendMessage: (String) -> Unit,
    onStopGeneration: () -> Unit
) {
    var draft by remember { mutableStateOf("") }
    val listState = rememberLazyListState()
    val messages = activeConv?.messages.orEmpty()

    LaunchedEffect(messages.size, chatState.streamingText) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.size - 1)
        }
    }

    Scaffold(
        containerColor = Color.Transparent,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            Surface(
                color = NandoColors.PanelSurface.copy(alpha = 0.92f),
                border = BorderStroke(1.dp, NandoColors.HudBorder),
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
            ) {
                Column(modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = onBack,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("chat_back_button")
                        ) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.cd_back_button), tint = NandoColors.ElectricCyan)
                        }
                        if (showDrawerButton) {
                            IconButton(
                                onClick = onOpenDrawer,
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("chat_threads_button")
                            ) {
                                Icon(Icons.Filled.Menu, contentDescription = "Open chat threads", tint = NandoColors.ElectricCyan)
                            }
                        }
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .clickable(onClick = onRenameActive)
                        ) {
                            Text(
                                text = activeConv?.title ?: "Text Chat Studio",
                                style = MaterialTheme.typography.titleMedium,
                                color = NandoColors.TextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "Phase 2 Separate Chat • Tap title to rename",
                                style = MaterialTheme.typography.labelSmall,
                                color = NandoColors.TextSecondary,
                                maxLines = 1
                            )
                        }
                        IconButton(
                            onClick = onExportChat,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("chat_export_button")
                        ) {
                            Icon(Icons.Filled.Share, contentDescription = "Export conversation", tint = NandoColors.ElectricCyan)
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = NandoColors.PanelElevated,
                            border = BorderStroke(1.dp, NandoColors.ElectricCyan.copy(alpha = 0.5f)),
                            modifier = Modifier
                                .clickable(onClick = onOpenModelPicker)
                                .testTag("chat_model_chip")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Filled.Psychology, contentDescription = null, tint = NandoColors.ElectricCyan, modifier = Modifier.size(15.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "${activeConv?.providerId?.brainLabel ?: "Gemini"}: ${activeConv?.modelId ?: "gemini-3.5-flash-lite"}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = NandoColors.ElectricCyan
                                )
                            }
                        }

                        val voiceSyncOn = activeConv?.shareVoiceContext == true
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = if (voiceSyncOn) NandoColors.StatusOnline.copy(alpha = 0.14f) else NandoColors.PanelElevated,
                            border = BorderStroke(1.dp, if (voiceSyncOn) NandoColors.StatusOnline else NandoColors.HudBorder),
                            modifier = Modifier
                                .clickable(onClick = onToggleVoiceContext)
                                .testTag("chat_voice_context_chip")
                        ) {
                            Text(
                                text = if (voiceSyncOn) "Voice Context: SHARED" else "Voice Context: ISOLATED",
                                style = MaterialTheme.typography.labelMedium,
                                color = if (voiceSyncOn) NandoColors.StatusOnline else NandoColors.TextSecondary,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }

                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = if (activeFeature != null) NandoColors.ElectricCyan.copy(alpha = 0.16f) else NandoColors.PanelElevated,
                            border = BorderStroke(
                                1.dp,
                                if (activeFeature != null) NandoColors.ElectricCyan else NandoColors.NeonAzure.copy(alpha = 0.55f)
                            ),
                            modifier = Modifier
                                .clickable(onClick = onOpenFeaturePicker)
                                .testTag("chat_feature_picker_chip")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Filled.AutoAwesome, contentDescription = null, tint = NandoColors.ElectricCyan, modifier = Modifier.size(14.dp))
                                Spacer(modifier = Modifier.width(5.dp))
                                Text(
                                    text = "Feature: ${activeFeature?.name ?: "Standard"}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (activeFeature != null) NandoColors.ElectricCyan else NandoColors.TextPrimary
                                )
                            }
                        }

                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = NandoColors.ElectricCyan.copy(alpha = 0.18f),
                            border = BorderStroke(1.dp, NandoColors.ElectricCyan),
                            modifier = Modifier
                                .clickable(onClick = onOpenFeatureForge)
                                .testTag("chat_add_feature_chip")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Filled.Add, contentDescription = null, tint = NandoColors.ElectricCyan, modifier = Modifier.size(14.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = "Add Feature",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = NandoColors.ElectricCyan
                                )
                            }
                        }
                    }
                }
            }
        },
        bottomBar = {
            Surface(
                color = NandoColors.PanelSurface.copy(alpha = 0.95f),
                border = BorderStroke(1.dp, NandoColors.HudBorder),
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .imePadding()
            ) {
                Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)) {
                    if (activeFeature != null && activeFeature.quickPrompts.isNotEmpty()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState())
                                .padding(bottom = 6.dp),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            activeFeature.quickPrompts.forEach { qp ->
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = NandoColors.ElectricCyan.copy(alpha = 0.12f),
                                    border = BorderStroke(1.dp, NandoColors.ElectricCyan.copy(alpha = 0.55f)),
                                    modifier = Modifier.clickable { onSendMessage(qp) }
                                ) {
                                    Text(
                                        text = qp,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = NandoColors.ElectricCyan,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
                                    )
                                }
                            }
                        }
                    }

                    if (chatState.pendingAttachments.isNotEmpty()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState())
                                .padding(bottom = 6.dp),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            chatState.pendingAttachments.forEach { att ->
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = NandoColors.PanelElevated,
                                    border = BorderStroke(1.dp, NandoColors.ElectricCyan.copy(alpha = 0.5f))
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = att.displayName,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = NandoColors.ElectricCyan,
                                            maxLines = 1
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Icon(
                                            imageVector = Icons.Filled.Close,
                                            contentDescription = "Remove attachment",
                                            tint = NandoColors.StatusAlert,
                                            modifier = Modifier
                                                .size(15.dp)
                                                .clickable { onRemoveAttachment(att.id) }
                                        )
                                    }
                                }
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        IconButton(
                            onClick = onPickImage,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(10.dp))
                                .background(NandoColors.PanelElevated)
                                .border(1.dp, NandoColors.HudBorder, RoundedCornerShape(10.dp))
                                .testTag("chat_attach_image_button")
                        ) {
                            Icon(Icons.Filled.Image, contentDescription = "Attach image", tint = NandoColors.ElectricCyan)
                        }
                        IconButton(
                            onClick = onPickDocument,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(10.dp))
                                .background(NandoColors.PanelElevated)
                                .border(1.dp, NandoColors.HudBorder, RoundedCornerShape(10.dp))
                                .testTag("chat_attach_doc_button")
                        ) {
                            Icon(Icons.Filled.AttachFile, contentDescription = "Attach document", tint = NandoColors.NeonAzure)
                        }
                        OutlinedTextField(
                            value = draft,
                            onValueChange = { draft = it },
                            placeholder = { Text("Ask NANDO (Markdown, code, files)...", color = NandoColors.TextMuted) },
                            maxLines = 4,
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                            keyboardActions = KeyboardActions(
                                onSend = {
                                    if (draft.isNotBlank() || chatState.pendingAttachments.isNotEmpty()) {
                                        onSendMessage(draft)
                                        draft = ""
                                    }
                                }
                            ),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = NandoColors.ElectricCyan,
                                unfocusedBorderColor = NandoColors.HudBorder,
                                focusedTextColor = NandoColors.TextPrimary,
                                unfocusedTextColor = NandoColors.TextPrimary,
                                cursorColor = NandoColors.ElectricCyan
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("chat_input_field")
                        )
                        if (chatState.isSending) {
                            IconButton(
                                onClick = onStopGeneration,
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(NandoColors.StatusAlert.copy(alpha = 0.2f))
                                    .border(1.dp, NandoColors.StatusAlert, RoundedCornerShape(10.dp))
                                    .testTag("chat_stop_button")
                            ) {
                                Icon(Icons.Filled.Stop, contentDescription = "Stop generating", tint = NandoColors.StatusAlert)
                            }
                        } else {
                            IconButton(
                                onClick = {
                                    if (draft.isNotBlank() || chatState.pendingAttachments.isNotEmpty()) {
                                        onSendMessage(draft)
                                        draft = ""
                                    }
                                },
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(NandoColors.ElectricCyan.copy(alpha = 0.2f))
                                    .border(1.dp, NandoColors.ElectricCyan, RoundedCornerShape(10.dp))
                                    .testTag("chat_send_button")
                            ) {
                                Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Send chat message", tint = NandoColors.ElectricCyan)
                            }
                        }
                    }
                }
            }
        }
    ) { innerPadding ->
        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (messages.isEmpty() && chatState.streamingText == null) {
                item {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = NandoColors.PanelSurface.copy(alpha = 0.85f),
                        border = BorderStroke(1.dp, NandoColors.HudBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text(
                                text = "NANDO TEXT CHAT STUDIO",
                                style = MaterialTheme.typography.titleMedium,
                                color = NandoColors.ElectricCyan
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "Dedicated workspace for code formatting, Markdown, image/document analysis, Multi-Brain synthesis, and exportable threads. Voice Chat remains separate unless you enable Voice Context.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = NandoColors.TextSecondary
                            )
                        }
                    }
                }
            }

            items(messages, key = { it.id }) { msg ->
                ChatMessageBubble(message = msg)
            }

            chatState.streamingText?.let { liveText ->
                item(key = "streaming_bubble") {
                    ChatMessageBubble(
                        message = ChatMessage(
                            isUser = false,
                            text = liveText.ifBlank { "Thinking..." },
                            providerId = activeConv?.providerId ?: AiProviderId.GEMINI,
                            modelId = activeConv?.modelId ?: "gemini-3.5-flash-lite"
                        )
                    )
                }
            }
        }
    }
}

@Composable
private fun ChatMessageBubble(message: ChatMessage) {
    val clipboard = LocalClipboardManager.current
    val context = LocalContext.current

    Box(
        modifier = Modifier.fillMaxWidth(),
        contentAlignment = if (message.isUser) Alignment.CenterEnd else Alignment.CenterStart
    ) {
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = if (message.isUser) NandoColors.ElectricCyan.copy(alpha = 0.14f) else NandoColors.PanelSurface.copy(alpha = 0.92f),
            border = BorderStroke(
                1.dp,
                when {
                    message.isError -> NandoColors.StatusWarning
                    message.isUser -> NandoColors.ElectricCyan.copy(alpha = 0.55f)
                    else -> NandoColors.HudBorder
                }
            ),
            modifier = Modifier.widthIn(max = 640.dp)
        ) {
            Column(modifier = Modifier.padding(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (message.isUser) "YOU" else "NANDO • ${message.modelId}",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (message.isUser) NandoColors.ElectricCyan else NandoColors.NeonAzure
                    )
                    if (!message.isUser) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            if (message.tokenCount > 0) {
                                Text(
                                    text = "${message.tokenCount} tok",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = NandoColors.TextMuted,
                                    modifier = Modifier.padding(end = 8.dp)
                                )
                            }
                            Icon(
                                imageVector = Icons.Filled.ContentCopy,
                                contentDescription = "Copy response",
                                tint = NandoColors.TextSecondary,
                                modifier = Modifier
                                    .size(16.dp)
                                    .clickable {
                                        clipboard.setText(AnnotatedString(message.text))
                                        Toast.makeText(context, "Response copied", Toast.LENGTH_SHORT).show()
                                    }
                            )
                        }
                    }
                }
                if (message.attachments.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        message.attachments.forEach { att ->
                            StatusBadge(label = att.displayName.take(22), color = NandoColors.NeonAzure)
                        }
                    }
                }
                Spacer(modifier = Modifier.height(6.dp))
                if (message.isUser) {
                    Text(
                        text = message.text,
                        style = MaterialTheme.typography.bodyMedium,
                        color = NandoColors.TextPrimary
                    )
                } else {
                    MarkdownMessageBody(text = message.text, isError = message.isError)
                }
            }
        }
    }
}

@Composable
private fun ChatModelPickerDialog(
    currentProvider: AiProviderId,
    currentModelId: String,
    registrations: List<AiBrainRegistration>,
    onSelect: (AiProviderId, String) -> Unit,
    onOpenBrainCenter: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = NandoColors.PanelSurface,
        title = {
            Text(
                text = "Select Brain & Model",
                style = MaterialTheme.typography.titleLarge,
                color = NandoColors.ElectricCyan
            )
        },
        text = {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(registrations, key = { it.provider.id }) { reg ->
                    val isConnected = reg.status is ProviderConnectionStatus.Connected
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = "${reg.provider.brainLabel} (${if (isConnected) "Connected" else "Not Configured"})",
                            style = MaterialTheme.typography.labelLarge,
                            color = if (isConnected) NandoColors.StatusOnline else NandoColors.TextMuted
                        )
                        reg.availableModels.take(4).forEach { model ->
                            val selected = currentProvider == reg.provider && currentModelId == model.modelId
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = if (selected) NandoColors.ElectricCyan.copy(alpha = 0.16f) else NandoColors.PanelElevated,
                                border = BorderStroke(
                                    1.dp,
                                    if (selected) NandoColors.ElectricCyan else NandoColors.HudBorder
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable(enabled = isConnected) { onSelect(reg.provider, model.modelId) }
                            ) {
                                Text(
                                    text = model.displayName,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = if (isConnected) NandoColors.TextPrimary else NandoColors.TextMuted,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onOpenBrainCenter) {
                Text("Configure Brains", color = NandoColors.ElectricCyan)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Close", color = NandoColors.TextSecondary)
            }
        }
    )
}
