package com.example.nando.chat

import com.example.nando.aiengine.AiProviderId
import java.util.UUID

data class ChatAttachmentMeta(
    val id: String = UUID.randomUUID().toString(),
    val displayName: String,
    val mimeType: String,
    val isImage: Boolean,
    val uriString: String,
    val sizeBytes: Long = 0L,
    val textExtract: String? = null
)

data class ChatMessage(
    val id: String = UUID.randomUUID().toString(),
    val isUser: Boolean,
    val text: String,
    val timestampMillis: Long = System.currentTimeMillis(),
    val providerId: AiProviderId = AiProviderId.GEMINI,
    val modelId: String = "gemini-3.5-flash-lite",
    val attachments: List<ChatAttachmentMeta> = emptyList(),
    val tokenCount: Int = 0,
    val isError: Boolean = false
)

data class ChatConversation(
    val id: String = UUID.randomUUID().toString(),
    val title: String = "New Chat",
    val createdAtMillis: Long = System.currentTimeMillis(),
    val updatedAtMillis: Long = System.currentTimeMillis(),
    val providerId: AiProviderId = AiProviderId.GEMINI,
    val modelId: String = "gemini-3.5-flash-lite",
    val shareVoiceContext: Boolean = false,
    val activeFeatureId: String? = null,
    val messages: List<ChatMessage> = emptyList()
)
