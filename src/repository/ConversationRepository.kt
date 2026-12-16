package repository

import model.Conversation
import model.Message
import model.NewMessage

interface ConversationRepository {
    suspend fun findById(id: Int): Conversation?
    suspend fun createConversation(firstMessage: NewMessage?): Conversation
    suspend fun addMessage(conversationId: Int, message: NewMessage): Conversation?
    suspend fun listConversations(limit: Int? = null, offset: Int? = null): List<Conversation>
    suspend fun listMessages(
        conversationId: Int,
        limit: Int? = null,
        offset: Int? = null
    ): List<Message>?

    suspend fun searchConversations(
        keyword: String,
        limit: Int? = null,
        offset: Int? = null
    ): List<Conversation>

    suspend fun searchMessages(
        conversationId: Int,
        keyword: String,
        limit: Int? = null,
        offset: Int? = null
    ): List<Message>?
}