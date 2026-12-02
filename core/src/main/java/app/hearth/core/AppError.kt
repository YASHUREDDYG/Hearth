package app.hearth.core

sealed interface AppError {
    val message: String
    val cause: Throwable?

    data class NetworkError(override val message: String, override val cause: Throwable? = null) : AppError
    data class UnknownError(override val message: String, override val cause: Throwable? = null) : AppError
}