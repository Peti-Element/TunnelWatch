package hr.foi.tunnelwatch.ws

import okhttp3.Interceptor
import okhttp3.Response

class AuthInterceptor(
    private val tokenProvider: () -> String?,
    private val onUnauthorized: (String) -> Unit = {},
) : Interceptor {

    override fun intercept(chain: Interceptor.Chain): Response {
        val original = chain.request()

        if (original.url.encodedPath == LOGIN_PATH) {
            return chain.proceed(original)
        }

        val token = tokenProvider()
        if (!token.isNullOrBlank()) {
            val newRequest = original.newBuilder()
                .header("Authorization", "Bearer $token")
                .build()
            val response = chain.proceed(newRequest)
            if (response.code == HTTP_UNAUTHORIZED) {
                onUnauthorized(token)
            }
            return response
        }

        return chain.proceed(original)
    }

    private companion object {
        const val LOGIN_PATH = "/api/auth/login"
        const val HTTP_UNAUTHORIZED = 401
    }
}