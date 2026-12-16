package model

sealed interface LlmResult {
    data class Success(val text: String) : LlmResult
    data class Failure(val reason: String, val cause: Throwable? = null) : LlmResult
}