package hr.foi.tunnelwatch.ws

import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test

class AuthInterceptorTest {

    private lateinit var server: MockWebServer
    private lateinit var client: OkHttpClient
    private var token: String? = null
    private var unauthorizedCalls = 0
    private var lastUnauthorizedToken: String? = null

    @Before
    fun setUp() {
        server = MockWebServer()
        server.start()
        token = null
        unauthorizedCalls = 0
        lastUnauthorizedToken = null
        client = OkHttpClient.Builder()
            .addInterceptor(
                AuthInterceptor(
                    tokenProvider = { token },
                    onUnauthorized = { expiredToken ->
                        unauthorizedCalls++
                        lastUnauthorizedToken = expiredToken
                    },
                )
            )
            .build()
    }

    @After
    fun tearDown() {
        server.shutdown()
    }

    private fun sendRequest(path: String): Int {
        val request = Request.Builder().url(server.url(path)).build()
        return client.newCall(request).execute().use { it.code }
    }

    @Test
    fun whenTokenPresent_addsBearerAuthorizationHeader() {
        token = "jwt-abc"
        server.enqueue(MockResponse().setResponseCode(200))

        sendRequest("/api/rules")

        val recorded = server.takeRequest()
        assertEquals("Bearer jwt-abc", recorded.getHeader("Authorization"))
    }

    @Test
    fun whenTokenMissing_doesNotAddAuthorizationHeader() {
        server.enqueue(MockResponse().setResponseCode(200))
        sendRequest("/api/rules")
        assertNull(server.takeRequest().getHeader("Authorization"))
    }

    @Test
    fun loginEndpoint_doesNotReceiveAuthorizationHeader() {
        token = "old-jwt"
        server.enqueue(MockResponse().setResponseCode(200))
        sendRequest("/api/auth/login")
        assertNull(server.takeRequest().getHeader("Authorization"))
    }

    @Test
    fun whenProtectedEndpointReturns401WithToken_callsOnUnauthorized() {
        token = "jwt"
        server.enqueue(MockResponse().setResponseCode(401))

        val code = sendRequest("/api/rules")

        assertEquals(401, code)
        assertEquals(1, unauthorizedCalls)
        assertEquals("jwt", lastUnauthorizedToken)
    }

    @Test
    fun whenProtectedEndpointReturnsNon401_doesNotCallOnUnauthorized(){
        token = "jwt"
        server.enqueue(MockResponse().setResponseCode(200))

        sendRequest("/api/rules")

        assertEquals(0, unauthorizedCalls)
    }

    @Test
    fun whenLoginReturns401_doesNotCallOnUnauthorized() {
        token = "old-jwt"
        server.enqueue(MockResponse().setResponseCode(401))

        sendRequest("/api/auth/login")

        assertEquals(0, unauthorizedCalls)
    }

    @Test
    fun when401WithoutToken_doesNotCallOnUnauthorized() {
        server.enqueue(MockResponse().setResponseCode(401))

        sendRequest("/api/rules")

        assertEquals(0, unauthorizedCalls)
    }
}