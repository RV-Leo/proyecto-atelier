package com.tecsup.atelier.data.repository

import com.tecsup.atelier.data.remote.api.SupabaseClientProvider
import com.tecsup.atelier.data.remote.dto.CategoriaSupabaseDto
import com.tecsup.atelier.data.remote.dto.ProductoSupabaseDto
import com.google.firebase.auth.FirebaseAuth
import com.google.android.gms.tasks.Task
import io.github.jan.supabase.postgrest.from
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Serializable
data class EventoAdminDto(
val id: JsonElement,
val accion: String,
val aplicacion: String,
val modelo: String,
@SerialName("objeto_id") val objetoId: String,
val objeto: String,
val cambios: JsonElement? = null,
val creada: String
)

@Serializable
data class CambioAdminDto(
val campo: String,
val antes: String,
val despues: String
)

data class ProductoEdicion(
val nombre: String,
val descripcion: String,
val precio: Double,
val unidades: Int,
val color: String,
val destacado: Boolean,
val tendencia: Boolean,
val nuevo: Boolean,
val imagenUrl: String? = null
)

class AdminRepository {
    private val client get() = SupabaseClientProvider.client

    companion object {
        private var _productosLocales: MutableList<ProductoSupabaseDto>? = null
        private val _historialLocal = mutableListOf<EventoAdminDto>()
    }

    suspend fun iniciarSesionAdmin(email: String, password: String) = withContext(Dispatchers.IO) {
        val firebaseAuth = FirebaseAuth.getInstance()
        var usuario = firebaseAuth.currentUser
        if (!usuario?.email.equals(email, ignoreCase = true)) {
            usuario = firebaseAuth.signInWithEmailAndPassword(email.trim(), password).awaitResult().user
        }
        if (!usuario?.email.equals(EMAIL_ADMIN_ATELIER, ignoreCase = true) ||
            !usuario?.email.equals(email, ignoreCase = true)
        ) {
            throw SecurityException("Usa la cuenta admin1@admin.com registrada en Firebase.")
        }
        val claims = usuario?.getIdToken(true)?.awaitResult()?.claims.orEmpty()
        if (claims["role"] != "authenticated" || claims["admin"] != true) {
            throw SecurityException("A esta cuenta le falta el permiso admin de Firebase. Configura el claim admin=true en el servidor.")
        }
        _productosLocales = null
    }

    suspend fun cerrarSesionAdmin() = withContext(Dispatchers.IO) {
        _productosLocales = null
    }

    suspend fun obtenerProductos(): List<ProductoSupabaseDto> = withContext(Dispatchers.IO) {
        if (_productosLocales == null) {
            val remotos = client.from("catalogo_producto").select().decodeList<ProductoSupabaseDto>()
            _productosLocales = remotos.toMutableList()
        }
        _productosLocales?.toList().orEmpty()
    }

    suspend fun obtenerCategorias(): List<CategoriaSupabaseDto> = withContext(Dispatchers.IO) {
        try {
            client.from("catalogo_categoria").select().decodeList<CategoriaSupabaseDto>()
        } catch (_: Exception) {
            emptyList()
        }
    }

    suspend fun crearProducto(nuevo: ProductoEdicion, idCategoria: Long = 1) = withContext(Dispatchers.IO) {
        val slug = nuevo.nombre.trim().lowercase().replace(' ', '-').take(50)
        try {
            val insertMap = buildJsonObject {
                put("nombre", JsonPrimitive(nuevo.nombre.trim()))
                put("slug", JsonPrimitive(slug))
                put("descripcion", JsonPrimitive(nuevo.descripcion.trim()))
                put("tipo", JsonPrimitive("PRENDA"))
                put("categoria_id", JsonPrimitive(idCategoria))
                put("estilo", JsonPrimitive("CASUAL"))
                put("temporada", JsonPrimitive("AT"))
                put("color", JsonPrimitive(nuevo.color.trim()))
                put("composicion", JsonPrimitive("Algodón 100%"))
                put("precio", JsonPrimitive(nuevo.precio))
                put("unidades", JsonPrimitive(nuevo.unidades))
                if (!nuevo.imagenUrl.isNullOrBlank()) {
                    put("imagen", JsonPrimitive(nuevo.imagenUrl))
                }
                put("es_destacado", JsonPrimitive(nuevo.destacado))
                put("es_tendencia", JsonPrimitive(nuevo.tendencia))
                put("es_nuevo", JsonPrimitive(nuevo.nuevo))
            }
            client.from("catalogo_producto").insert(insertMap)
        } catch (error: Exception) {
            throw IllegalStateException("No se pudo crear el producto en Supabase: ${error.message ?: "revisa permisos y campos requeridos"}", error)
        }
        _productosLocales = null

        registrarEventoAuditoriaLocal(
        accion = "crear",
        modelo = "Producto",
        objetoId = slug,
        objeto = nuevo.nombre.trim(),
        cambios = listOf(
        CambioAdminDto("nombre", "", nuevo.nombre.trim()),
        CambioAdminDto("precio", "0.0", "S/ ${nuevo.precio}"),
        CambioAdminDto("stock", "0", "${nuevo.unidades} un."),
        CambioAdminDto("imagen", "", nuevo.imagenUrl.orEmpty())
        )
        )
    }

    suspend fun actualizarProducto(id: String, anterior: ProductoSupabaseDto, nuevo: ProductoEdicion) = withContext(Dispatchers.IO) {
        try {
            val updateMap = buildJsonObject {
                put("nombre", JsonPrimitive(nuevo.nombre.trim()))
                put("descripcion", JsonPrimitive(nuevo.descripcion.trim()))
                put("precio", JsonPrimitive(nuevo.precio))
                put("unidades", JsonPrimitive(nuevo.unidades))
                put("color", JsonPrimitive(nuevo.color.trim()))
                if (!nuevo.imagenUrl.isNullOrBlank()) {
                    put("imagen", JsonPrimitive(nuevo.imagenUrl))
                }
                put("es_destacado", JsonPrimitive(nuevo.destacado))
                put("es_tendencia", JsonPrimitive(nuevo.tendencia))
                put("es_nuevo", JsonPrimitive(nuevo.nuevo))
            }
            client.from("catalogo_producto").update(updateMap) {
                filter { eq("id", id.toLongOrNull() ?: id) }
            }
        } catch (error: Exception) {
            throw IllegalStateException("No se pudo guardar el producto en Supabase: ${error.message ?: "revisa permisos y conexión"}", error)
        }
        _productosLocales = null

        val cambios = buildList {
            if (anterior.nombre != nuevo.nombre.trim()) add(CambioAdminDto("nombre", anterior.nombre, nuevo.nombre.trim()))
            if (anterior.descripcion != nuevo.descripcion.trim()) add(CambioAdminDto("descripcion", anterior.descripcion, nuevo.descripcion.trim()))
            if (anterior.precio != nuevo.precio) add(CambioAdminDto("precio", "S/ ${anterior.precio}", "S/ ${nuevo.precio}"))
            if (anterior.unidades != nuevo.unidades) add(CambioAdminDto("stock", "${anterior.unidades} un.", "${nuevo.unidades} un."))
            if (anterior.color != nuevo.color.trim()) add(CambioAdminDto("color", anterior.color, nuevo.color.trim()))
            if (nuevo.imagenUrl != null && anterior.imagen != nuevo.imagenUrl) add(CambioAdminDto("imagen", anterior.imagen.orEmpty(), nuevo.imagenUrl))
        }

        if (cambios.isNotEmpty()) {
            registrarEventoAuditoriaLocal(
            accion = "actualizar",
            modelo = "Producto",
            objetoId = id,
            objeto = nuevo.nombre.trim(),
            cambios = cambios
            )
        }
    }

    suspend fun eliminarProducto(id: String, nombre: String) = withContext(Dispatchers.IO) {
        try {
            client.from("catalogo_producto").delete {
                filter { eq("id", id.toLongOrNull() ?: id) }
            }
        } catch (error: Exception) {
            throw IllegalStateException("No se pudo eliminar el producto en Supabase: ${error.message ?: "revisa permisos y conexión"}", error)
        }
        _productosLocales = null

        registrarEventoAuditoriaLocal(
        accion = "eliminar",
        modelo = "Producto",
        objetoId = id,
        objeto = nombre,
        cambios = listOf(CambioAdminDto("estado", "activo", "eliminado"))
        )
    }

    suspend fun registrarEventoCambioEstado(idPedido: String, estadoAnterior: String, nuevoEstado: String) = withContext(Dispatchers.IO) {
        registrarEventoAuditoriaLocal(
        accion = "actualizar_estado",
        modelo = "Pedido",
        objetoId = idPedido,
        objeto = "Pedido $idPedido",
        cambios = listOf(CambioAdminDto("estado", estadoAnterior, nuevoEstado))
        )
    }

    suspend fun obtenerHistorial(): List<EventoAdminDto> = withContext(Dispatchers.IO) {
        val remotos = try {
            client.from("core_eventoauditoria")
            .select()
            .decodeList<EventoAdminDto>()
        } catch (_: Exception) {
            emptyList()
        }

        (_historialLocal + remotos)
        .sortedByDescending { it.creada }
        .take(50)
    }

    private suspend fun registrarEventoAuditoriaLocal(
    accion: String,
    modelo: String,
    objetoId: String,
    objeto: String,
    cambios: List<CambioAdminDto>
    ) = withContext(Dispatchers.IO) {
        val fechaIso = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.getDefault()).format(Date())
        val cambiosJson = buildJsonArray {
            cambios.forEach { cambio ->
                add(buildJsonObject {
                    put("campo", JsonPrimitive(cambio.campo))
                    put("antes", JsonPrimitive(cambio.antes))
                    put("despues", JsonPrimitive(cambio.despues))
                })
            }
        }

        val evento = EventoAdminDto(
        id = JsonPrimitive(System.currentTimeMillis().toString()),
        accion = accion,
        aplicacion = "mobile",
        modelo = modelo,
        objetoId = objetoId,
        objeto = objeto,
        cambios = cambiosJson,
        creada = fechaIso
        )
        try {
            client.from("core_eventoauditoria").insert(buildJsonObject {
                put("accion", JsonPrimitive(accion))
                put("aplicacion", JsonPrimitive("mobile"))
                put("modelo", JsonPrimitive(modelo))
                put("objeto_id", JsonPrimitive(objetoId))
                put("objeto", JsonPrimitive(objeto))
                put("cambios", cambiosJson)
            })
        } catch (_: Exception) {
            _historialLocal.add(0, evento)
        }
    }
}

private suspend fun <T> Task<T>.awaitResult(): T = suspendCancellableCoroutine { continuation ->
    addOnCompleteListener { task ->
        if (!continuation.isActive) return@addOnCompleteListener
        if (task.isSuccessful) continuation.resume(task.result)
        else continuation.resumeWithException(task.exception ?: IllegalStateException("Firebase no pudo completar la autenticación."))
    }
}
