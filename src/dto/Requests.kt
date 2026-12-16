package dto

import model.Role
import kotlinx.serialization.Serializable

@Serializable
data class CreateConversationRequest(
    val firstMessage: CreateMessageRequest? = null
)

@Serializable
data class CreateMessageRequest(
    val role: Role,
    val content: String
)

@Serializable
data class ChatRequest(
    val prompt: String,
    val conversationId: Int? = null
)