package com.spgrvl.kissos.frp.monad

@Deprecated("Legacy code. Use Arrow's Either")
sealed class Res<out E, out T> {
    data class Ok<out T>(val data: T) : Res<Nothing, T>()

    data class Err<out E>(val error: E) : Res<E, Nothing>()
}
