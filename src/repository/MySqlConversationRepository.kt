package repository

import database.tables.ConversationsTable
import database.tables.MessagesTable
import model.Conversation
import model.Message
import model.NewMessage
import model.Role
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.jetbrains.exposed.v1.core.ResultRow
import org.jetbrains.exposed.v1.core.SortOrder
import org.jetbrains.exposed.v1.core.and
import org.jetbrains.exposed.v1.core.eq
import org.jetbrains.exposed.v1.core.like
import org.jetbrains.exposed.v1.core.lowerCase
import org.jetbrains.exposed.v1.jdbc.insert
import org.jetbrains.exposed.v1.jdbc.selectAll
import org.jetbrains.exposed.v1.jdbc.transactions.suspendTransaction
import kotlin.time.Clock
import kotlin.time.Instant

class MySqlConversationRepository : ConversationRepository {

    private suspend fun <T> dbQuery(block: suspend () -> T): T =
        withContext(Dispatchers.IO) {
            suspendTransaction { block() }
        }

    override suspend fun findById(id: Int): Conversation? = dbQuery {
        val conversationRow = ConversationsTable
            .selectAll()
            .where { ConversationsTable.id eq id }
            .singleOrNull()
            ?: return@dbQuery null

        val messages = MessagesTable
            .selectAll()
            .where { MessagesTable.conversationId eq id }
            .orderBy(MessagesTable.id, SortOrder.ASC)
            .map { it.toMessage() }

        conversationRow.toConversation(messages)
    }

    override suspend fun createConversation(firstMessage: NewMessage?): Conversation =
        dbQuery {
            val now = Clock.System.now()
            val statement = ConversationsTable.insert {
                it[createdAt] = now.toEpochMilliseconds()
            }
            val conversationId = statement[ConversationsTable.id]

            val messages = if (firstMessage != null) {
                listOf(insertMessage(conversationId, firstMessage))
            } else {
                emptyList()
            }

            Conversation(
                id = conversationId,
                messages = messages,
                createdAt = now
            )
        }

    override suspend fun addMessage(
        conversationId: Int,
        message: NewMessage
    ): Conversation? = dbQuery {
        val exists = ConversationsTable
            .selectAll()
            .where { ConversationsTable.id eq conversationId }
            .any()
        if (!exists) return@dbQuery null

        insertMessage(conversationId, message)

        val conversationRow = ConversationsTable
            .selectAll()
            .where { ConversationsTable.id eq conversationId }
            .single()

        val messages = MessagesTable
            .selectAll()
            .where { MessagesTable.conversationId eq conversationId }
            .orderBy(MessagesTable.id, SortOrder.ASC)
            .map { it.toMessage() }

        conversationRow.toConversation(messages)
    }

    override suspend fun listConversations(
        limit: Int?,
        offset: Int?
    ): List<Conversation> = dbQuery {
        ConversationsTable
            .selectAll()
            .orderBy(ConversationsTable.id, SortOrder.ASC)
            .limit(limit ?: Int.MAX_VALUE)
            .offset(offset?.toLong() ?: 0L)
            .map { row ->
                val messages = MessagesTable
                    .selectAll()
                    .where { MessagesTable.conversationId eq row[ConversationsTable.id] }
                    .orderBy(MessagesTable.id, SortOrder.ASC)
                    .map { it.toMessage() }
                row.toConversation(messages)
            }
    }

    override suspend fun listMessages(
        conversationId: Int,
        limit: Int?,
        offset: Int?
    ): List<Message>? = dbQuery {
        val exists = ConversationsTable
            .selectAll()
            .where { ConversationsTable.id eq conversationId }
            .any()
        if (!exists) return@dbQuery null

        MessagesTable
            .selectAll()
            .where { MessagesTable.conversationId eq conversationId }
            .orderBy(MessagesTable.id, SortOrder.ASC)
            .limit(limit ?: Int.MAX_VALUE)
            .offset(offset?.toLong() ?: 0L)
            .map { it.toMessage() }
    }

    override suspend fun searchConversations(
        keyword: String,
        limit: Int?,
        offset: Int?
    ): List<Conversation> = dbQuery {
        val matchingConversationIds = MessagesTable
            .selectAll()
            .where { MessagesTable.content.lowerCase() like "%${keyword.lowercase()}%" }
            .map { it[MessagesTable.conversationId] }
            .distinct()

        val sliced = matchingConversationIds
            .drop(offset ?: 0)
            .take(limit ?: Int.MAX_VALUE)

        sliced.mapNotNull { conversationId ->
            val conversationRow = ConversationsTable
                .selectAll()
                .where { ConversationsTable.id eq conversationId }
                .singleOrNull()
                ?: return@mapNotNull null

            val messages = MessagesTable
                .selectAll()
                .where { MessagesTable.conversationId eq conversationId }
                .orderBy(MessagesTable.id, SortOrder.ASC)
                .map { it.toMessage() }

            conversationRow.toConversation(messages)
        }
    }

    override suspend fun searchMessages(
        conversationId: Int,
        keyword: String,
        limit: Int?,
        offset: Int?
    ): List<Message>? = dbQuery {
        val exists = ConversationsTable
            .selectAll()
            .where { ConversationsTable.id eq conversationId }
            .any()
        if (!exists) return@dbQuery null

        MessagesTable
            .selectAll()
            .where {
                (MessagesTable.conversationId eq conversationId) and
                        (MessagesTable.content.lowerCase() like "%${keyword.lowercase()}%")
            }
            .orderBy(MessagesTable.id, SortOrder.ASC)
            .limit(limit ?: Int.MAX_VALUE)
            .offset(offset?.toLong() ?: 0L)
            .map { it.toMessage() }
    }

    private fun insertMessage(conversationId: Int, newMessage: NewMessage): Message {
        val statement = MessagesTable.insert {
            it[MessagesTable.conversationId] = conversationId
            it[MessagesTable.role] = newMessage.role.name.lowercase()
            it[MessagesTable.content] = newMessage.content
            it[MessagesTable.createdAt] = newMessage.createdAt.toEpochMilliseconds()
        }
        val id = statement[MessagesTable.id]

        return Message(
            id = id,
            role = newMessage.role,
            content = newMessage.content,
            createdAt = newMessage.createdAt
        )
    }

    private fun ResultRow.toConversation(messages: List<Message>): Conversation =
        Conversation(
            id = this[ConversationsTable.id],
            messages = messages,
            createdAt = Instant.fromEpochMilliseconds(this[ConversationsTable.createdAt])
        )

    private fun ResultRow.toMessage(): Message =
        Message(
            id = this[MessagesTable.id],
            role = Role.valueOf(this[MessagesTable.role].uppercase()),
            content = this[MessagesTable.content],
            createdAt = Instant.fromEpochMilliseconds(this[MessagesTable.createdAt])
        )
}