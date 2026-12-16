package model

import kotlin.time.Clock
import kotlin.time.Instant

data class Conversation(
    val id: Int,
    val messages: List<Message> = emptyList(),
    val createdAt: Instant = Clock.System.now()
)