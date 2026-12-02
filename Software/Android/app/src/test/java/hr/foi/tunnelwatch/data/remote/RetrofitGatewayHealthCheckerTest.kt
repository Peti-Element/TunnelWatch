package hr.foi.tunnelwatch.data.remote

import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertFalse
import org.junit.Test

class RetrofitGatewayHealthCheckerTest {

    private val checker = RetrofitGatewayHealthChecker()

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
