package service

import dto.CreateConversationRequest
import dto.CreateMessageRequest
import dto.toNewMessage
import model.Conversation
import model.Message
import repository.ConversationRepository

class ConversationService(
    private val repository: ConversationRepository
) {
    suspend fun createConversation(request: CreateConversationRequest): Conversation =
        repository.createConversation(request.firstMessage?.toNewMessage())

    suspend fun listConversations(limit: Int? = null, offset: Int? = null): List<Conversation> =
        repository.listConversations(limit, offset)

    suspend fun getConversation(id: Int): Conversation? =
        repository.findById(id)

    suspend fun addMessage(
        conversationId: Int,
        request: CreateMessageRequest
    ): Message? =
        repository.addMessage(conversationId, request.toNewMessage())
            ?.messages
            ?.lastOrNull()

    suspend fun searchConversations(
        keyword: String,
        limit: Int? = null,
        offset: Int? = null
    ): List<Conversation> =
        repository.searchConversations(keyword, limit, offset)

    suspend fun searchMessages(
        conversationId: Int,
        keyword: String?,
        limit: Int? = null,
        offset: Int? = null
    ): List<Message>? =
        if (keyword.isNullOrBlank()) {
            repository.listMessages(conversationId, limit, offset)
        } else {
            repository.searchMessages(conversationId, keyword, limit, offset)
        }
}