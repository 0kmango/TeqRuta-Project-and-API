package com.teqmed.teqruta.data

/** Perfil del usuario autenticado contra la API; sin valores demo por defecto. */
data class UserProfile(
    val email: String = "",
    val nombre: String = "",
    val rol: String = "", // "tecnico", "jefe", "gerencia", "admin"
    val cargo: String = "",
    val vehiculoAsignado: String = ""
)

/** Datos persistidos de forma cifrada por [SecureSessionStore]. */
data class StoredSession(
    val email: String,
    val nombre: String,
    val rol: String,
    val cargo: String,
    val vehiculoAsignado: String,
    val token: String,
    val expiresAt: Long?
)

/** Almacén seguro de sesión (implementado con Android Keystore). */
interface SessionStore {
    fun save(session: StoredSession)
    fun clear()
    fun load(): StoredSession?
}

/**
 * Gestor de sesión global.
 *
 * Mantiene en memoria el perfil y el JWT devueltos por la API y, si hay un
 * [SessionStore] adjunto (Android Keystore), los persiste cifrados para
 * restaurar la sesión al abrir la app sin guardar credenciales en texto plano.
 */
object SessionManager {
    var currentUser: UserProfile = UserProfile()
        private set

    /** JWT Bearer. Se lee desde el interceptor de OkHttp en cada petición. */
    var token: String? = null
        private set

    var expiresAt: Long? = null
        private set

    private var store: SessionStore? = null

    val vehiculoAsignado: String
        get() = currentUser.vehiculoAsignado

    var currentRole: String
        get() = currentUser.rol
        set(value) {
            currentUser = currentUser.copy(rol = value)
        }

    var currentUserEmail: String
        get() = currentUser.email
        set(value) {
            currentUser = currentUser.copy(email = value)
        }

    /** Adjunta el almacén cifrado y restaura la sesión si sigue vigente. */
    fun attachStore(sessionStore: SessionStore) {
        store = sessionStore
        restore()
    }

    private fun restore() {
        val saved = runCatching { store?.load() }.getOrNull()
        val vigente = saved != null &&
            saved.email.isNotBlank() &&
            saved.rol.isNotBlank() &&
            saved.token.isNotBlank() &&
            (saved.expiresAt == null || saved.expiresAt > System.currentTimeMillis())
        if (saved != null && !vigente) {
            runCatching { store?.clear() }
        }
        if (vigente && saved != null) {
            currentUser = UserProfile(
                email = saved.email.trim(),
                nombre = saved.nombre.ifBlank { saved.email.substringBefore("@") },
                rol = saved.rol,
                cargo = saved.cargo.ifBlank { "Usuario del sistema" },
                vehiculoAsignado = saved.vehiculoAsignado
            )
            token = saved.token
            expiresAt = saved.expiresAt
        } else {
            currentUser = UserProfile()
            token = null
            expiresAt = null
        }
    }

    /** Guarda la sesión real devuelta por POST /api/auth/login. */
    fun saveBackendSession(
        role: String,
        token: String,
        email: String,
        nombre: String,
        cargo: String,
        vehiculoAsignado: String?,
        expiresInSeconds: Int? = null
    ) {
        val perfil = UserProfile(
            email = email.trim(),
            nombre = nombre.ifBlank { email.substringBefore("@") },
            rol = role.trim(),
            cargo = cargo.ifBlank { "Usuario del sistema" },
            vehiculoAsignado = vehiculoAsignado?.trim().orEmpty()
        )
        currentUser = perfil
        this.token = token
        expiresAt = expiresInSeconds
            ?.takeIf { it > 0 }
            ?.let { System.currentTimeMillis() + it * 1000L }
        runCatching {
            store?.save(
                StoredSession(
                    email = perfil.email,
                    nombre = perfil.nombre,
                    rol = perfil.rol,
                    cargo = perfil.cargo,
                    vehiculoAsignado = perfil.vehiculoAsignado,
                    token = token,
                    expiresAt = expiresAt
                )
            )
        }
    }

    fun logout() {
        currentUser = UserProfile()
        token = null
        expiresAt = null
        runCatching { store?.clear() }
    }

    fun isLoggedIn(): Boolean =
        currentUser.email.isNotBlank() && currentUser.rol.isNotBlank() && !token.isNullOrBlank()
}
