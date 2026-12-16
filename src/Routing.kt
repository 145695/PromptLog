import com.example.chatPageHtml
import dto.ChatRequest
import dto.CreateConversationRequest
import dto.CreateMessageRequest
import dto.toResponse
import service.ChatService
import service.ConversationService
import io.ktor.http.ContentType
import io.ktor.http.HttpStatusCode
import io.ktor.server.application.Application
import io.ktor.server.application.ApplicationCall
import io.ktor.server.plugins.BadRequestException
import io.ktor.server.plugins.NotFoundException
import io.ktor.server.request.receive
import io.ktor.server.response.respond
import io.ktor.server.response.respondText
import io.ktor.server.routing.get
import io.ktor.server.routing.post
import io.ktor.server.routing.route
import io.ktor.server.routing.routing

fun Application.configureRouting(
    conversationService: ConversationService,
    chatService: ChatService
) {
    routing {
        // Serves the browser chat UI at http://localhost:8080/
        get("/") {
            call.respondText(chatPageHtml, ContentType.Text.Html)
        }

        route("/conversations") {
            post {
                val request = call.receive<CreateConversationRequest?>()
                    ?: CreateConversationRequest()
                val created = conversationService.createConversation(request)
                call.respond(HttpStatusCode.Created, created.toResponse())
            }

            get {
                val limit = call.request.queryParameters["limit"]?.toIntOrNull()
                val offset = call.request.queryParameters["offset"]?.toIntOrNull()
                val conversations = conversationService.listConversations(limit, offset)
                call.respond(conversations.map { it.toResponse() })
            }

            get("/search") {
                val keyword = call.request.queryParameters["keyword"]
                    ?.takeIf { it.isNotBlank() }
                    ?: throw BadRequestException(
                        "Query parameter 'keyword' is required and must not be blank"
                    )
                val limit = call.request.queryParameters["limit"]?.toIntOrNull()
                val offset = call.request.queryParameters["offset"]?.toIntOrNull()
                val results = conversationService.searchConversations(keyword, limit, offset)
                call.respond(results.map { it.toResponse() })
            }

            get("/{id}") {
                val id = call.conversationIdOrBadRequest()
                val conversation = conversationService.getConversation(id)
                    ?: throw NotFoundException("Conversation $id not found")
                call.respond(conversation.toResponse())
            }

            post("/{id}/messages") {
                val id = call.conversationIdOrBadRequest()
                val request = call.receive<CreateMessageRequest>()
                val createdMessage = conversationService.addMessage(id, request)
                    ?: throw NotFoundException("Conversation $id not found")
                call.respond(HttpStatusCode.Created, createdMessage.toResponse())
            }

            get("/{id}/messages") {
                val id = call.conversationIdOrBadRequest()
                val keyword = call.request.queryParameters["keyword"]
                val limit = call.request.queryParameters["limit"]?.toIntOrNull()
                val offset = call.request.queryParameters["offset"]?.toIntOrNull()
                val messages = conversationService.searchMessages(id, keyword, limit, offset)
                    ?: throw NotFoundException("Conversation $id not found")
                call.respond(messages.map { it.toResponse() })
            }
        }

        route("/chat") {
            post {
                val request = call.receive<ChatRequest>()
                val response = chatService.chat(request)
                call.respond(response)
            }
        }
    }
}

private fun ApplicationCall.conversationIdOrBadRequest(): Int =
    parameters["id"]?.toIntOrNull()
        ?: throw BadRequestException("Path parameter 'id' must be an integer")