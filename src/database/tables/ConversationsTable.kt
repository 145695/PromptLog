package database.tables

import org.jetbrains.exposed.v1.core.Table

object ConversationsTable : Table("conversations") {
    val id = integer("id").autoIncrement()
    val createdAt = long("created_at")
    override val primaryKey = PrimaryKey(id)
}