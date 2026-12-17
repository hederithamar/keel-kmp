package dev.keel.foundation.data.remote

import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.plugins.ClientRequestException
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.http.ContentType
import io.ktor.http.HttpStatusCode
import io.ktor.http.contentType

/** Real implementation against a REST backend (`POST /auth/login`, `POST /auth/register`). */
internal class KtorAuthRemoteDataSource(private val client: HttpClient) : AuthRemoteDataSource {

    override suspend fun login(request: LoginRequest): AuthResponse = try {
        client.post("auth/login") { contentType(ContentType.Application.Json); setBody(request) }.body()
    } catch (e: ClientRequestException) {
        if (e.response.status == HttpStatusCode.Unauthorized) throw InvalidCredentialsException() else throw e
    }

    override suspend fun register(request: RegisterRequest): AuthResponse = try {
        client.post("auth/register") { contentType(ContentType.Application.Json); setBody(request) }.body()
    } catch (e: ClientRequestException) {
        if (e.response.status == HttpStatusCode.Conflict) throw EmailAlreadyInUseException() else throw e
    }
}
