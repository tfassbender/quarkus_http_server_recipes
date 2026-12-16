package com.tfassbender.recipes.data.remote

sealed interface ApiResult<out T> {
    data class Success<T>(val value: T) : ApiResult<T>
    data class Failure(val error: ApiError) : ApiResult<Nothing>
}

sealed interface ApiError {
    /** No connection or a timeout. */
    data object Network : ApiError

    data object NotFound : ApiError

    /** The last manual sync is too recent (429). */
    data class Cooldown(val retryAfterSeconds: Long) : ApiError

    /** Any other error status; [message] is the server's (German or technical) explanation, if there is one. */
    data class Server(val status: Int, val message: String?) : ApiError

    /** 2xx, but the body didn't have the expected format. */
    data object Unexpected : ApiError
}

inline fun <T, R> ApiResult<T>.map(transform: (T) -> R): ApiResult<R> = when (this) {
    is ApiResult.Success -> ApiResult.Success(transform(value))
    is ApiResult.Failure -> this
}
