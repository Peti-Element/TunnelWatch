package hr.foi.tunnelwatch.data.remote

import java.util.concurrent.TimeUnit
import kotlinx.coroutines.test.runTest
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import okhttp3.mockwebserver.SocketPolicy
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/** MockWebServer glumi CAN App na gatewayu, pa se provjera testira s pravim HTTP odgovorima. */
class RetrofitGatewayHealthCheckerTest {

    private val server = MockWebServer()
    private val checker = RetrofitGatewayHealthChecker()

    @Before
    fun setUp() = server.start()

    @After
    fun tearDown() = server.shutdown()

    private suspend fun checkServer(): Boolean = checker.isReachable(server.hostName, server.port)

    @Test
    fun successfulResponse_isReachable() = runTest {
        server.enqueue(MockResponse().setResponseCode(200).setBody("""{"status":"ok"}"""))

        assertTrue(checkServer())
    }

    @Test
    fun serverError_isNotReachable() = runTest {
        server.enqueue(MockResponse().setResponseCode(500))

        assertFalse(checkServer())
    }

    @Test
    fun requestGoesToHealthEndpoint() = runTest {
        server.enqueue(MockResponse().setResponseCode(200))

        checkServer()

        val request = server.takeRequest(1, TimeUnit.SECONDS)
        assertEquals("GET", request?.method)
        assertEquals("/api/v1/health", request?.path)
        assertNull(request?.getHeader("Authorization"))
    }

    @Test
    fun noResponse_isNotReachableWithinTimeout() = runTest {
        // Server primi vezu, ali nikad ne odgovori
        server.enqueue(MockResponse().setSocketPolicy(SocketPolicy.NO_RESPONSE))

        val start = System.nanoTime()
        val reachable = checkServer()
        val elapsedMs = TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - start)

        assertFalse(reachable)
        // Timeout je 3 s; malo zalihe za spora računala
        assertTrue("Provjera je trajala $elapsedMs ms", elapsedMs < 5_000)
    }

    @Test
    fun invalidAddress_isNotReachable() = runTest {
        assertFalse(checker.isReachable("not a valid host", 10000))
    }

    @Test
    fun closedPortOnLocalMachine_isNotReachable() = runTest {
        // Na portu 1 lokalnog računala nitko ne sluša, pa se veza odmah odbija
        assertFalse(checker.isReachable("127.0.0.1", 1))
    }
}
