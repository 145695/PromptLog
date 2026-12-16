package model

import kotlin.time.Clock
import kotlin.time.Instant

data class Message(
    val id: Int,
    val role: Role,
    val content: String,
    val createdAt: Instant = Clock.System.now()
)