package hr.foi.tunnelwatch.ui.login

import hr.foi.tunnelwatch.core.auth.LoginResult
import hr.foi.tunnelwatch.data.FakeAuthRepository
import junit.framework.TestCase.assertEquals
import junit.framework.TestCase.assertFalse
import junit.framework.TestCase.assertNull
import junit.framework.TestCase.assertTrue
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class LoginViewModelTest {

    private val dispatcher = StandardTestDispatcher()
    private val authRepository = FakeAuthRepository()

    @Before
    fun setUp() = Dispatchers.setMain(dispatcher)

    @After
    fun tearDown() = Dispatchers.resetMain()

    @Test
    fun emptyFields_showErrorsAndDoNotCallLogin() = runTest(dispatcher) {
        val viewModel = LoginViewModel(authRepository)

        viewModel.login()
        advanceUntilIdle()
        val state = viewModel.state

        assertTrue("Username error should be true", state.usernameError)
        assertTrue("Password error should be true", state.passwordError)
        assertEquals("Login should not be called", 0, authRepository.loginCalls)
    }

    @Test
    fun onlyPasswordEmpty_showsOnlyPasswordError() = runTest(dispatcher) {
        val viewModel = LoginViewModel(authRepository)
        viewModel.onUsernameChange("username")

        viewModel.login()
        advanceUntilIdle()

        assertFalse("Username error should be false", viewModel.state.usernameError)
        assertTrue("Password error should be true", viewModel.state.passwordError)
        assertEquals("Login should not be called", 0, authRepository.loginCalls)
    }

    @Test
    fun typingInField_clearsItsError() = runTest(dispatcher) {
        val viewModel = LoginViewModel(authRepository)
        viewModel.login()
        advanceUntilIdle()

        viewModel.onUsernameChange("username")

        assertFalse("Username error should be false", viewModel.state.usernameError)
        assertTrue("Password error should be true", viewModel.state.passwordError)

        viewModel.onPasswordChange("password")

        assertFalse("Password error should be false",viewModel.state.passwordError)
    }

    @Test
    fun whitespaceOnlyFields_countAsEmpty() = runTest(dispatcher) {
        val viewModel = LoginViewModel(authRepository)
        viewModel.onUsernameChange(" ")
        viewModel.onPasswordChange(" ")

        viewModel.login()
        advanceUntilIdle()

        assertTrue("Username error should be true", viewModel.state.usernameError)
        assertTrue("Password error should be true", viewModel.state.passwordError)
        assertEquals("Login should not be called", 0, authRepository.loginCalls)
    }

    @Test
    fun validFields_callsLoginWithTrimmedUsernameAndRawPassword() = runTest(dispatcher) {
        val viewModel = LoginViewModel(authRepository)
        viewModel.onUsernameChange("  tin  ")
        viewModel.onPasswordChange("  secret  ")

        viewModel.login()
        advanceUntilIdle()

        assertEquals("Login should be called once", 1, authRepository.loginCalls)
        assertEquals("Last username should be tin", "tin", authRepository.lastUsername)
        assertEquals("Last password should be secret", "  secret  ", authRepository.lastPassword)
    }

    @Test
    fun invalidCredentials_showsError() = runTest(dispatcher) {
        authRepository.result = LoginResult.InvalidCredentials
        val viewModel = LoginViewModel(authRepository)
        viewModel.onUsernameChange("username")
        viewModel.onPasswordChange("password")

        viewModel.login()
        advanceUntilIdle()

        assertEquals("Wrong credentials should show an error", LoginError.INVALID_CREDENTIALS, viewModel.state.error)
    }

    @Test
    fun networkError_showsNetworkError() = runTest(dispatcher) {
        authRepository.result = LoginResult.NetworkError
        val viewModel = LoginViewModel(authRepository)
        viewModel.onUsernameChange("username")
        viewModel.onPasswordChange("password")

        viewModel.login()
        advanceUntilIdle()

        assertEquals(LoginError.NETWORK_ERROR, viewModel.state.error)
    }

    @Test
    fun typingAfterLoginError_clearsError() = runTest(dispatcher) {
        authRepository.result = LoginResult.InvalidCredentials
        val viewModel = LoginViewModel(authRepository)
        viewModel.onUsernameChange("username")
        viewModel.onPasswordChange("password")
        viewModel.login()
        advanceUntilIdle()

        viewModel.onPasswordChange("new-password")

        assertNull(viewModel.state.error)
    }

    @Test
    fun whileLoading_setsIsLoadingAndIgnoresSecondLoginClick() = runTest(dispatcher) {
        val deferred = CompletableDeferred<LoginResult>()
        authRepository.pending = deferred
        val viewModel = LoginViewModel(authRepository)
        viewModel.onUsernameChange("username")
        viewModel.onPasswordChange("password")

        viewModel.login()
        runCurrent()

        assertTrue(viewModel.state.isLoading)

        viewModel.login() // drugi klik dok prvi još traje
        runCurrent()
        assertEquals(1, authRepository.loginCalls)

        deferred.complete(LoginResult.InvalidCredentials)
        advanceUntilIdle()

        assertFalse(viewModel.state.isLoading)
        assertEquals(LoginError.INVALID_CREDENTIALS, viewModel.state.error)
    }

    @Test
    fun validCredentials_passesTokenToOnAuthenticatedAndStopsLoading() = runTest(dispatcher) {
        authRepository.result = LoginResult.Success("jwt-123")
        var savedToken: String? = null
        val viewModel = LoginViewModel(authRepository) { token -> savedToken = token }
        viewModel.onUsernameChange("username")
        viewModel.onPasswordChange("password")

        viewModel.login()
        advanceUntilIdle()

        assertEquals("jwt-123", savedToken)
        assertFalse(viewModel.state.isLoading)
        assertNull(viewModel.state.error)
    }

}