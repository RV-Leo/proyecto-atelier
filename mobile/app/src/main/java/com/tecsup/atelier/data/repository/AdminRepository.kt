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
        val nuevoId = (System.currentTimeMillis() % 100000).toString()
        val nuevoDto = ProductoSupabaseDto(
        id = JsonPrimitive(nuevoId),
        nombre = nuevo.nombre.trim(),
        slug = nuevo.nombre.lowercase().replace(' ', '-'),
        descripcion = nuevo.descripcion.trim(),
        tipo = "PRENDA",
        categoriaId = JsonPrimitive(idCategoria.toString()),
        color = nuevo.color.trim(),
        precio = nuevo.precio,
        unidades = nuevo.unidades,
        imagen = nuevo.imagenUrl,
        esDestacado = nuevo.destacado,
        esTendencia = nuevo.tendencia,
        esNuevo = nuevo.nuevo
        )

        val lista = _productosLocales ?: mutableListOf()
        lista.add(0, nuevoDto)
        _productosLocales = lista

        // Intentar guardar objeto Json en Supabase con nombres exactos de columnas Postgres
        try {
            val insertMap = buildJsonObject {
                put("nombre", JsonPrimitive(nuevo.nombre.trim()))
                put("slug", JsonPrimitive(nuevo.nombre.lowercase().replace(' ', '-').take(50)))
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
        } catch (_: Exception) { }

        // Registrar auditoría local
        registrarEventoAuditoriaLocal(
        accion = "crear",
        modelo = "Producto",
        objetoId = nuevoId,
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
        val lista = _productosLocales ?: mutableListOf()
        val idx = lista.indexOfFirst { it.id.jsonPrimitive.content == id }
        if (idx != -1) {
            val actualizado = lista[idx].copy(
            nombre = nuevo.nombre.trim(),
            descripcion = nuevo.descripcion.trim(),
            precio = nuevo.precio,
            unidades = nuevo.unidades,
            color = nuevo.color.trim(),
            imagen = nuevo.imagenUrl ?: lista[idx].imagen,
            esDestacado = nuevo.destacado,
            esTendencia = nuevo.tendencia,
            esNuevo = nuevo.nuevo
            )
            lista[idx] = actualizado
            _productosLocales = lista
        }

        // Intentar actualizar en Supabase con JsonObject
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
        } catch (_: Exception) { }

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
        val lista = _productosLocales ?: mutableListOf()
        lista.removeAll { it.id.jsonPrimitive.content == id }
        _productosLocales = lista

        // Intentar eliminar en Supabase
        try {
            client.from("catalogo_producto").delete {
                filter { eq("id", id.toLongOrNull() ?: id) }
            }
        } catch (_: Exception) { }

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

    private fun registrarEventoAuditoriaLocal(
    accion: String,
    modelo: String,
    objetoId: String,
    objeto: String,
    cambios: List<CambioAdminDto>
    ) {
        val fechaIso = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.getDefault()).format(Date())
        val cambiosJson = buildJsonArray {
            cambios.forEach { c ->
                add(buildJsonObject {
                    put("campo", JsonPrimitive(c.campo))
                    put("antes", JsonPrimitive(c.antes))
                    put("despues", JsonPrimitive(c.despues))
                })
            }
        }

        val evento = EventoAdminDto(
        id = JsonPrimitive(System.currentTimeMillis().toString()),
        accion = accion,
        aplicacion = "catalogo",
        modelo = modelo,
        objetoId = objetoId,
        objeto = objeto,
        cambios = cambiosJson,
        creada = fechaIso
        )
        _historialLocal.add(0, evento)
    }
}

private suspend fun <T> Task<T>.awaitResult(): T = suspendCancellableCoroutine { continuation ->
    addOnCompleteListener { task ->
        if (!continuation.isActive) return@addOnCompleteListener
        if (task.isSuccessful) continuation.resume(task.result)
        else continuation.resumeWithException(task.exception ?: IllegalStateException("Firebase no pudo completar la autenticación."))
    }
}
