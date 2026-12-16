package com.example

import llm.LlmClient
import model.LlmResult
import repository.ConversationRepository
import repository.InMemoryConversationRepository
import service.ChatService
import service.ConversationService
import configureTestModule
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.HttpStatusCode
import io.ktor.http.contentType
import io.ktor.server.testing.testApplication
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class FakeLlmClient : LlmClient {
    override suspend fun ask(prompt: String): LlmResult =
        LlmResult.Success("Fake reply for: $prompt")
}

class ServerTest {

    @Test
    fun `unknown conversation returns 404`() = testApplication {
        val repository: ConversationRepository = InMemoryConversationRepository()
        val conversationService = ConversationService(repository)
        val chatService = ChatService(conversationService, FakeLlmClient())
        application {
            configureTestModule(conversationService, chatService)
        }

        val response = client.post("/chat") {
            contentType(ContentType.Application.Json)
            setBody("""{"prompt":"Hello"}""")
        }

        assertEquals(HttpStatusCode.OK, response.status)
        assertTrue(response.bodyAsText().contains("Fake reply for: Hello"))
    }
}