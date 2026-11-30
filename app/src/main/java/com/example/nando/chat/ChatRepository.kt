package com.example.nando.chat

import android.content.Context
import com.example.nando.aiengine.AiProviderId
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class ChatRepository(context: Context) {

    private val storageFile = File(context.filesDir, "nando_chat_threads.json")

    suspend fun loadConversations(): List<ChatConversation> = withContext(Dispatchers.IO) {
        if (!storageFile.exists()) return@withContext emptyList()
        val raw = runCatching { storageFile.readText(Charsets.UTF_8) }.getOrNull().orEmpty()
        if (raw.isBlank()) return@withContext emptyList()
        parseConversationsJson(raw)
    }

    suspend fun saveConversations(conversations: List<ChatConversation>) = withContext(Dispatchers.IO) {
        val json = serializeConversationsJson(conversations)
        runCatching { storageFile.writeText(json, Charsets.UTF_8) }
    }

    companion object {
        fun serializeConversationsJson(conversations: List<ChatConversation>): String {
            val root = JSONArray()
            conversations.forEach { conv ->
                val msgArr = JSONArray()
                conv.messages.forEach { msg ->
                    val attArr = JSONArray()
                    msg.attachments.forEach { att ->
                        attArr.put(
                            JSONObject()
                                .put("id", att.id)
                                .put("displayName", att.displayName)
                                .put("mimeType", att.mimeType)
                                .put("isImage", att.isImage)
                                .put("uriString", att.uriString)
                                .put("sizeBytes", att.sizeBytes)
                        )
                    }
                    msgArr.put(
                        JSONObject()
                            .put("id", msg.id)
                            .put("isUser", msg.isUser)
                            .put("text", msg.text)
                            .put("timestampMillis", msg.timestampMillis)
                            .put("providerId", msg.providerId.id)
                            .put("modelId", msg.modelId)
                            .put("tokenCount", msg.tokenCount)
                            .put("isError", msg.isError)
                            .put("attachments", attArr)
                    )
                }
                root.put(
                    JSONObject()
                        .put("id", conv.id)
                        .put("title", conv.title)
                        .put("createdAtMillis", conv.createdAtMillis)
                        .put("updatedAtMillis", conv.updatedAtMillis)
                        .put("providerId", conv.providerId.id)
                        .put("modelId", conv.modelId)
                        .put("shareVoiceContext", conv.shareVoiceContext)
                        .put("activeFeatureId", conv.activeFeatureId ?: "")
                        .put("messages", msgArr)
                )
            }
            return root.toString()
        }

        fun parseConversationsJson(raw: String): List<ChatConversation> {
            return runCatching {
                val arr = JSONArray(raw)
                val out = mutableListOf<ChatConversation>()
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val msgArr = obj.optJSONArray("messages") ?: JSONArray()
                    val messages = mutableListOf<ChatMessage>()
                    for (m in 0 until msgArr.length()) {
                        val mObj = msgArr.optJSONObject(m) ?: continue
                        val attArr = mObj.optJSONArray("attachments") ?: JSONArray()
                        val attachments = mutableListOf<ChatAttachmentMeta>()
                        for (a in 0 until attArr.length()) {
                            val aObj = attArr.optJSONObject(a) ?: continue
                            attachments.add(
                                ChatAttachmentMeta(
                                    id = aObj.optString("id"),
                                    displayName = aObj.optString("displayName", "Attachment"),
                                    mimeType = aObj.optString("mimeType", "application/octet-stream"),
                                    isImage = aObj.optBoolean("isImage", false),
                                    uriString = aObj.optString("uriString"),
                                    sizeBytes = aObj.optLong("sizeBytes", 0L)
                                )
                            )
                        }
                        messages.add(
                            ChatMessage(
                                id = mObj.optString("id"),
                                isUser = mObj.optBoolean("isUser", false),
                                text = mObj.optString("text"),
                                timestampMillis = mObj.optLong("timestampMillis", 0L),
                                providerId = AiProviderId.fromId(mObj.optString("providerId", "gemini")),
                                modelId = mObj.optString("modelId", "gemini-3.5-flash-lite"),
                                attachments = attachments,
                                tokenCount = mObj.optInt("tokenCount", 0),
                                isError = mObj.optBoolean("isError", false)
                            )
                        )
                    }
                    out.add(
                        ChatConversation(
                            id = obj.optString("id"),
                            title = obj.optString("title", "New Chat"),
                            createdAtMillis = obj.optLong("createdAtMillis", 0L),
                            updatedAtMillis = obj.optLong("updatedAtMillis", 0L),
                            providerId = AiProviderId.fromId(obj.optString("providerId", "gemini")),
                            modelId = obj.optString("modelId", "gemini-3.5-flash-lite"),
                            shareVoiceContext = obj.optBoolean("shareVoiceContext", false),
                            activeFeatureId = obj.optString("activeFeatureId").ifBlank { null },
                            messages = messages
                        )
                    )
                }
                out.sortedByDescending { it.updatedAtMillis }
            }.getOrElse { emptyList() }
        }

        fun exportConversationToMarkdown(conversation: ChatConversation): String {
            val fmt = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US)
            val sb = StringBuilder()
            sb.append("# ${conversation.title}\n")
            sb.append("- Assistant: NANDO AI\n")
            sb.append("- Brain: ${conversation.providerId.brainLabel} (${conversation.modelId})\n")
            sb.append("- Updated: ${fmt.format(Date(conversation.updatedAtMillis))}\n\n---\n\n")
            conversation.messages.forEach { msg ->
                val author = if (msg.isUser) "You" else "NANDO (${msg.modelId})"
                sb.append("### $author\n")
                if (msg.attachments.isNotEmpty()) {
                    val names = msg.attachments.joinToString(", ") { it.displayName }
                    sb.append("_Attachments: ${names}_\n\n")
                }
                sb.append(msg.text).append("\n\n")
            }
            return sb.toString().trim()
        }
    }
}
