package com.teqmed.teqruta.data.repository

/** Contrato de autenticación contra la API TeqRuta. */
interface AuthRepository {
    suspend fun login(email: String, password: String): LoginResult

    /** Notifica el cierre de sesión al backend (best-effort) y limpia la sesión local. */
    suspend fun logout()
}

sealed interface LoginResult {
    data class Success(val role: String) : LoginResult
    data class Error(val message: String) : LoginResult
}
