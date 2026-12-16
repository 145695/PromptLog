package database.tables

import org.jetbrains.exposed.v1.core.ReferenceOption
import org.jetbrains.exposed.v1.core.Table

object MessagesTable : Table("messages") {
    val id = integer("id").autoIncrement()
    val conversationId = reference(
        "conversation_id",
        ConversationsTable.id,
        onDelete = ReferenceOption.CASCADE
    )
    val role = varchar("role", 20)
    val content = text("content")
    val createdAt = long("created_at")
    override val primaryKey = PrimaryKey(id)
}