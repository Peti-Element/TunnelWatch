package hr.foi.tunnelwatch.data

import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SessionManagerTest {

    @Test
    fun restore_withoutSavedToken_isUnauthenticated() = runTest {
        val manager = SessionManager(FakeTokenStorage(storedToken = null))

        manager.restore()

        assertEquals(SessionState.Unauthenticated(sessionExpired = false), manager.state.value)
        assertNull(manager.currentToken())
    }

    @Test
    fun restore_withSavedToken_isAuthenticated() = runTest {
        val manager = SessionManager(FakeTokenStorage(storedToken = "saved-jwt"))

        manager.restore()

        assertEquals(SessionState.Authenticated("saved-jwt"), manager.state.value)
        assertEquals("saved-jwt", manager.currentToken())
    }

    @Test
    fun restore_whenStorageFails_fallsBackToUnauthenticated() = runTest {
        val manager = SessionManager(FakeTokenStorage(failOnRead = true))

        manager.restore()

        assertEquals(SessionState.Unauthenticated(sessionExpired = false), manager.state.value)
    }

    @Test
    fun signIn_savesTokenAndAuthenticates() = runTest {
        val storage = FakeTokenStorage()
        val manager = SessionManager(storage)

        manager.signIn("new-jwt")

        assertEquals("new-jwt", storage.storedToken)
        assertEquals(SessionState.Authenticated("new-jwt"), manager.state.value)
    }

    @Test
    fun signOut_clearsTokenAndUnauthenticates() = runTest {
        val storage = FakeTokenStorage(storedToken = "old-jwt")
        val manager = SessionManager(storage)
        manager.restore()

        manager.signOut()

        assertNull(storage.storedToken)
        assertEquals(1, storage.clearCalls)
        assertEquals(SessionState.Unauthenticated(sessionExpired = false), manager.state.value)
    }

    @Test
    fun expireSession_clearsTokenAndMarksExpired() = runTest {
        val storage = FakeTokenStorage(storedToken = "old-jwt")
        val manager = SessionManager(storage)
        manager.restore()

        manager.expireSession()

        assertNull(storage.storedToken)
        assertEquals(SessionState.Unauthenticated(sessionExpired = true), manager.state.value)
    }

    @Test
    fun expireSession_whenNotAuthenticated_doesNothing() = runTest {
        val storage = FakeTokenStorage(storedToken = null)
        val manager = SessionManager(storage)
        manager.restore()

        manager.expireSession()

        assertEquals(0, storage.clearCalls)
        assertEquals(SessionState.Unauthenticated(sessionExpired = false), manager.state.value)
    }

    @Test
    fun expireSession_calledTwice_clearsStorageOnlyOnce() = runTest {
        val storage = FakeTokenStorage(storedToken = "old-jwt")
        val manager = SessionManager(storage)
        manager.restore()

        manager.expireSession()
        manager.expireSession()

        assertEquals(1, storage.clearCalls)
        assertEquals(SessionState.Unauthenticated(sessionExpired = true), manager.state.value)
    }

    @Test
    fun expireSession_withStaleToken_doesNotLogoutNewSession() = runTest {
        val storage = FakeTokenStorage(storedToken = "old-jwt")
        val manager = SessionManager(storage)
        manager.restore()
        manager.signIn("new-jwt")

        manager.expireSession("old-jwt")

        assertEquals("new-jwt", storage.storedToken)
        assertEquals(0, storage.clearCalls)
        assertEquals(SessionState.Authenticated("new-jwt"), manager.state.value)
    }
}