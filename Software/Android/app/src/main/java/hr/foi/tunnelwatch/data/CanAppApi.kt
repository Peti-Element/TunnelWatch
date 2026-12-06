
package hr.foi.tunnelwatch.data

import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.GET

interface CanAppApi {

    @GET("can/ports")
    suspend fun getPorts(): List<String>
}

object CanAppPortApi {

    private val retrofit = Retrofit.Builder()
        .baseUrl("http://127.0.0.1:8765/")
        .addConverterFactory(GsonConverterFactory.create())
        .build()

    val service: CanAppApi =
        retrofit.create(CanAppApi::class.java)
}
