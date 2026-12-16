package repository

import model.Conversation
import model.Message
import model.NewMessage
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.util.concurrent.atomic.AtomicInteger
import kotlin.time.Clock

class InMemoryConversationRepository : ConversationRepository {

    private val mutex = Mutex()
    private val conversations = linkedMapOf<Int, Conversation>()
    private val nextConversationId = AtomicInteger(1)
    private val nextMessageId = AtomicInteger(1)

    override suspend fun findById(id: Int): Conversation? =
        mutex.withLock { conversations[id] }

    override suspend fun createConversation(firstMessage: NewMessage?): Conversation =
        mutex.withLock {
            val conversationId = nextConversationId.getAndIncrement()
            val message = firstMessage?.let { toMessage(it) }
            val conversation = Conversation(
                id = conversationId,
                messages = listOfNotNull(message),
                createdAt = Clock.System.now()
            )
            conversations[conversationId] = conversation
            conversation
        }

    override suspend fun addMessage(
        conversationId: Int,
        message: NewMessage
    ): Conversation? = mutex.withLock {
        val existing = conversations[conversationId] ?: return@withLock null
        val updated = existing.copy(messages = existing.messages + toMessage(message))
        conversations[conversationId] = updated
        updated
    }

    override suspend fun listConversations(
        limit: Int?,
        offset: Int?
    ): List<Conversation> = mutex.withLock {
        val all = conversations.values.toList()
        val start = (offset ?: 0).coerceIn(0, all.size)
        val end = if (limit != null) (start + limit).coerceAtMost(all.size) else all.size
        all.subList(start, end)
    }

    override suspend fun listMessages(
        conversationId: Int,
        limit: Int?,
        offset: Int?
    ): List<Message>? = mutex.withLock {
        val messages = conversations[conversationId]?.messages ?: return@withLock null
        val start = (offset ?: 0).coerceIn(0, messages.size)
        val end = if (limit != null) (start + limit).coerceAtMost(messages.size) else messages.size
        messages.subList(start, end)
    }

    override suspend fun searchConversations(
        keyword: String,
        limit: Int?,
        offset: Int?
    ): List<Conversation> = mutex.withLock {
        val filtered = conversations.values.filter { conversation ->
            conversation.messages.any {
                it.content.contains(keyword, ignoreCase = true)
            }
        }
        val start = (offset ?: 0).coerceIn(0, filtered.size)
        val end = if (limit != null) (start + limit).coerceAtMost(filtered.size) else filtered.size
        filtered.subList(start, end)
    }

    override suspend fun searchMessages(
        conversationId: Int,
        keyword: String,
        limit: Int?,
        offset: Int?
    ): List<Message>? = mutex.withLock {
        val messages = conversations[conversationId]?.messages?.filter {
            it.content.contains(keyword, ignoreCase = true)
        } ?: return@withLock null
        val start = (offset ?: 0).coerceIn(0, messages.size)
        val end = if (limit != null) (start + limit).coerceAtMost(messages.size) else messages.size
        messages.subList(start, end)
    }

    private fun toMessage(newMessage: NewMessage): Message =
        Message(
            id = nextMessageId.getAndIncrement(),
            role = newMessage.role,
            content = newMessage.content,
            createdAt = newMessage.createdAt
        )
}