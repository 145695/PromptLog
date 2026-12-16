package dto

import model.Conversation
import model.Message
import model.NewMessage

fun Conversation.toResponse(): ConversationResponse =
    ConversationResponse(
        id = id,
        createdAt = createdAt.toString(),
        messages = messages.map { it.toResponse() }
    )

fun Message.toResponse(): MessageResponse =
    MessageResponse(
        id = id,
        role = role,
        content = content,
        createdAt = createdAt.toString()
    )

fun CreateMessageRequest.toNewMessage(): NewMessage =
    NewMessage(role = role, content = content)