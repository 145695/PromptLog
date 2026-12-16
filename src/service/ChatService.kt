package service

import dto.ChatRequest
import dto.ChatResponse
import dto.toResponse
import model.LlmResult
import model.Role
import llm.LlmClient
import dto.CreateConversationRequest
import dto.CreateMessageRequest
import io.ktor.server.plugins.NotFoundException

class ChatService(
    private val conversationService: ConversationService,
    private val llmClient: LlmClient
) {
    suspend fun chat(request: ChatRequest): ChatResponse {
        // If no conversationId is given, create a new conversation.
        val conversation = if (request.conversationId != null) {
            conversationService.getConversation(request.conversationId)
                ?: throw NotFoundException("Conversation ${request.conversationId} not found")
        } else {
            conversationService.createConversation(
                CreateConversationRequest()
            )
        }

        // Save the user message.
        val userMessage = conversationService.addMessage(
            conversation.id,
            CreateMessageRequest(role = Role.USER, content = request.prompt)
        ) ?: throw IllegalStateException("Failed to save user message")

        // Build context from the conversation history (multi-turn).
        val history = conversation.messages.joinToString("\n") { "${it.role.name.lowercase()}: ${it.content}" }
        val fullPrompt = if (history.isBlank()) {
            request.prompt
        } else {
            "Conversation history:\n$history\n\nNew user message: ${request.prompt}"
        }

        val llmResult = llmClient.ask(fullPrompt)
        val assistantText = when (llmResult) {
            is LlmResult.Success -> llmResult.text
            is LlmResult.Failure -> throw RuntimeException("LLM failure: ${llmResult.reason}")
        }

        // Save the assistant message.
        val assistantMessage = conversationService.addMessage(
            conversation.id,
            CreateMessageRequest(
                role = Role.ASSISTANT,
                content = assistantText
            )
        ) ?: throw IllegalStateException("Failed to save assistant message")

        return ChatResponse(
            conversationId = conversation.id,
            userMessage = userMessage.toResponse(),
            assistantMessage = assistantMessage.toResponse()
        )
    }
}