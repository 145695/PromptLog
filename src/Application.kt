

import database.tables.DatabaseFactory
import dto.ErrorResponse
import llm.GeminiLlmClient
import llm.LlmClient

import repository.ConversationRepository
import repository.MySqlConversationRepository
import service.ChatService
import service.ConversationService
import io.ktor.http.HttpStatusCode
import io.ktor.serialization.kotlinx.json.json
import io.ktor.server.application.Application
import io.ktor.server.application.install
import io.ktor.server.application.log
import io.ktor.server.plugins.BadRequestException
import io.ktor.server.plugins.NotFoundException
import io.ktor.server.plugins.contentnegotiation.ContentNegotiation
import io.ktor.server.plugins.statuspages.StatusPages
import io.ktor.server.response.respond
import kotlinx.serialization.json.Json

fun Application.module() {
    DatabaseFactory.init()

    val repository: ConversationRepository = MySqlConversationRepository()
    val conversationService = ConversationService(repository)

    val apiKey = System.getenv("GEMINI_API_KEY")
        ?: error("GEMINI_API_KEY environment variable is required")
    val model = System.getenv("GEMINI_MODEL") ?: "gemini-2.5-flash"
    val llmClient: LlmClient = GeminiLlmClient(apiKey, model)
    val chatService = ChatService(conversationService, llmClient)

    install(ContentNegotiation) {
        json(Json {
            ignoreUnknownKeys = true
            prettyPrint = true
        })
    }

    install(StatusPages) {
        exception<BadRequestException> { call, cause ->
            call.respond(
                HttpStatusCode.BadRequest,
                ErrorResponse(error = cause.message ?: "Bad request", code = "BAD_REQUEST")
            )
        }

        exception<NotFoundException> { call, cause ->
            call.respond(
                HttpStatusCode.NotFound,
                ErrorResponse(error = cause.message ?: "Not found", code = "NOT_FOUND")
            )
        }



        exception<Throwable> { call, cause ->
            call.application.log.error("Unhandled error", cause)
            call.respond(
                HttpStatusCode.InternalServerError,
                ErrorResponse(error = "Internal server error", code = "INTERNAL_ERROR")
            )
        }
    }

    configureRouting(conversationService, chatService)
}

fun Application.configureTestModule(
    conversationService: ConversationService,
    chatService: ChatService
) {
    install(ContentNegotiation) {
        json(Json { ignoreUnknownKeys = true })
    }
    install(StatusPages) {
        exception<NotFoundException> { call, cause ->
            call.respond(
                HttpStatusCode.NotFound,
                ErrorResponse(error = cause.message ?: "Not found", code = "NOT_FOUND")
            )
        }
       
    }
    configureRouting(conversationService, chatService)
}