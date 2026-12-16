package dto

import model.Role
import kotlinx.serialization.Serializable

@Serializable
data class ConversationResponse(
    val id: Int,
    val createdAt: String,
    val messages: List<MessageResponse>
)

@Serializable
data class MessageResponse(
    val id: Int,
    val role: Role,
    val content: String,
    val createdAt: String
)

@Serializable
data class ChatResponse(
    val conversationId: Int,
    val userMessage: MessageResponse,
    val assistantMessage: MessageResponse
)

@Serializable
data class ErrorResponse(
    val error: String,
    val code: String
)