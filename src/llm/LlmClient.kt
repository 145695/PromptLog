package llm

import model.LlmResult

interface LlmClient {
    suspend fun ask(prompt: String): LlmResult
}