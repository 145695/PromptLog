package llm

import model.LlmResult
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.engine.cio.CIO
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.http.ContentType
import io.ktor.http.contentType
import io.ktor.http.isSuccess
import io.ktor.serialization.kotlinx.json.json
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

class GeminiLlmClient(
    private val apiKey: String,
    private val model: String = "gemini-3.8-flash"
) : LlmClient {

    private val client = HttpClient(CIO) {
        install(ContentNegotiation) {
            json(Json { ignoreUnknownKeys = true })
        }
        install(HttpTimeout) {
            requestTimeoutMillis = 30_000
        }
    }

    override suspend fun ask(prompt: String): LlmResult {
        val url = "https://generativelanguage.googleapis.com/v1beta/models/$model:generateContent?key=$apiKey"
        return try {
            val response = client.post(url) {
                contentType(ContentType.Application.Json)
                setBody(GeminiRequest(contents = listOf(GeminiContent(parts = listOf(GeminiPart(text = prompt))))))
            }
            if (response.status.isSuccess()) {
                val body = response.body<GeminiResponse>()
                val text = body.candidates
                    ?.firstOrNull()
                    ?.content
                    ?.parts
                    ?.firstOrNull()
                    ?.text
                if (text != null) {
                    LlmResult.Success(text)
                } else {
                    LlmResult.Failure("Gemini returned no text")
                }
            } else {
                LlmResult.Failure("Gemini API error: ${response.status.value}")
            }
        } catch (e: Exception) {
            LlmResult.Failure("LLM request failed: ${e.message}", e)
        }
    }
}

@Serializable
private data class GeminiRequest(val contents: List<GeminiContent>)

@Serializable
private data class GeminiContent(val parts: List<GeminiPart>)

@Serializable
private data class GeminiPart(val text: String)

@Serializable
private data class GeminiResponse(val candidates: List<GeminiCandidate>? = null)

@Serializable
private data class GeminiCandidate(val content: GeminiContent?)