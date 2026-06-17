package com.example.lab10.data.remote

import retrofit2.HttpException
import java.io.IOException

// Task 5 — distinguishes the three error situations the UI must react to
// differently: no connection at all, a non-2xx HTTP status, or a response
// the client could not parse.
sealed class NetworkResult<out T> {
    data class Success<T>(val data: T) : NetworkResult<T>()
    data class Error(val message: String, val isConnectionError: Boolean = false) : NetworkResult<Nothing>()
}

suspend fun <T> safeApiCall(block: suspend () -> T): NetworkResult<T> = try {
    NetworkResult.Success(block())
} catch (e: IOException) {
    NetworkResult.Error("Не вдалося з'єднатися з сервером. Перевірте підключення до мережі.", isConnectionError = true)
} catch (e: HttpException) {
    NetworkResult.Error("Сервер повернув помилку: ${e.code()} ${e.message()}")
} catch (e: Exception) {
    NetworkResult.Error("Некоректна відповідь сервера.")
}
