package com.zghonnyk.domain

import kotlin.coroutines.cancellation.CancellationException

sealed interface Either<out L, out R> {
    data class Left<out L>(val value: L) : Either<L, Nothing>
    data class Right<out R>(val value: R) : Either<Nothing, R>
}

inline fun <L, R, T> Either<L, R>.map(f: (R) -> T): Either<L, T> = when (this) {
    is Either.Right -> Either.Right(f(value))
    is Either.Left -> this
}

inline fun <L, R, T> Either<L, R>.flatMap(f: (R) -> Either<L, T>): Either<L, T> = when (this) {
    is Either.Right -> f(value)
    is Either.Left -> this
}

inline fun <L, R, T> Either<L, R>.fold(onLeft: (L) -> T, onRight: (R) -> T): T = when (this) {
    is Either.Left -> onLeft(value)
    is Either.Right -> onRight(value)
}

inline fun <L, R> R?.toEither(onNull: () -> L): Either<L, R> =
    if (this != null) Either.Right(this) else Either.Left(onNull())

@Suppress("TooGenericExceptionCaught")
inline fun <L, R> eitherCatching(onError: (Exception) -> L, block: () -> R): Either<L, R> = try {
    Either.Right(block())
} catch (e: CancellationException) {
    throw e
} catch (e: Exception) {
    Either.Left(onError(e))
}