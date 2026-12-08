package hr.foi.tunnelwatch.ws

import hr.foi.tunnelwatch.core.auth.LoginResult
import hr.foi.tunnelwatch.ws.repositories.WsAuthRepository
import kotlinx.coroutines.runBlocking
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class WsAuthRepositoryTest {

    private lateinit var server: MockWebServer
    private lateinit var repository: WsAuthRepository

    @Before
    fun setUp() {
        server = MockWebServer()
        server.start()
        val client = BackendClient(baseUrl = server.url("/").toString())
        repository = WsAuthRepository(client.authService)
    }

    @After
    fun tearDown() {
        server.shutdown()
    }

    @Test
    fun login_success_postsCredentialsAndReturnsToken() = runBlocking {
        server.enqueue(MockResponse().setResponseCode(200).setBody("""{"token":"jwt-abc"}"""))

        val result = repository.login("admin", "secret")

        assertEquals(LoginResult.Success("jwt-abc"), result)
        val request = server.takeRequest()
        assertEquals("POST", request.method)
        assertEquals("/api/auth/login", request.path)
        val body = request.body.readUtf8()
        assertTrue(body.contains(""""username":"admin""""))
        assertTrue(body.contains(""""password":"secret""""))
    }

    @Test
    fun login_unauthorized_returnsInvalidCredentials() = runBlocking {
        server.enqueue(MockResponse().setResponseCode(401).setBody("""{"title":"Neispravno"}"""))

        val result = repository.login("admin", "wrong")

        assertEquals(LoginResult.InvalidCredentials, result)
    }

    @Test
    fun login_serverError_returnsNetworkError() = runBlocking {
        server.enqueue(MockResponse().setResponseCode(500))

        val result = repository.login("admin", "secret")

        assertEquals(LoginResult.NetworkError, result)
    }

    @Test
    fun login_missingTokenInBody_returnsNetworkError() = runBlocking {
        server.enqueue(MockResponse().setResponseCode(200).setBody("""{}"""))

        val result = repository.login("admin", "secret")

        assertEquals(LoginResult.NetworkError, result)
    }

    @Test
    fun login_unreachableServer_returnsNetworkError() = runBlocking {
        server.shutdown()

        val result = repository.login("admin", "secret")

        assertEquals(LoginResult.NetworkError, result)
    }
}
