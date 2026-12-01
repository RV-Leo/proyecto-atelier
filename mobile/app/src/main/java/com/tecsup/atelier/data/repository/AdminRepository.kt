package com.tecsup.atelier.data.repository

import android.content.Context
import android.net.Uri
import com.tecsup.atelier.data.remote.api.SupabaseClientProvider
import com.tecsup.atelier.data.remote.dto.CategoriaSupabaseDto
import com.tecsup.atelier.data.remote.dto.ProductoSupabaseDto
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.storage.storage
import io.ktor.http.ContentType
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.time.Instant
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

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

class AdminRepository(private val appContext: Context? = null) {
    private val client get() = SupabaseClientProvider.client

    companion object {
        private var _productosLocales: MutableList<ProductoSupabaseDto>? = null
        private val _historialLocal = mutableListOf<EventoAdminDto>()
    }

    suspend fun iniciarSesionAdmin(email: String, password: String) = withContext(Dispatchers.IO) {
        val usuario = client.auth.currentUserOrNull()
        if (!usuario?.email.equals(EMAIL_ADMIN_ATELIER, ignoreCase = true) ||
            !usuario?.email.equals(email, ignoreCase = true)
        ) {
            throw SecurityException("Inicia sesión con $EMAIL_ADMIN_ATELIER para abrir el panel.")
        }
        val role = usuario?.appMetadata?.get("role")?.jsonPrimitive?.contentOrNull
        if (role != "admin") {
            throw SecurityException("Esta cuenta no tiene app_metadata.role=admin en Supabase.")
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
        validarSesionAdmin()
        val slug = nuevo.nombre.trim().lowercase().replace(' ', '-').take(50)
        try {
            val imagenGuardada = guardarReferenciaImagen(nuevo.imagenUrl, slug)
            val ahora = Instant.now().toString()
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
                put("creado", JsonPrimitive(ahora))
                put("actualizado", JsonPrimitive(ahora))
                if (!imagenGuardada.isNullOrBlank()) {
                    put("imagen", JsonPrimitive(imagenGuardada))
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
        validarSesionAdmin()
        val imagenGuardada = guardarReferenciaImagen(nuevo.imagenUrl, nuevo.nombre.trim().lowercase().replace(' ', '-').take(50))
        try {
            val updateMap = buildJsonObject {
                put("nombre", JsonPrimitive(nuevo.nombre.trim()))
                put("descripcion", JsonPrimitive(nuevo.descripcion.trim()))
                put("precio", JsonPrimitive(nuevo.precio))
                put("unidades", JsonPrimitive(nuevo.unidades))
                put("color", JsonPrimitive(nuevo.color.trim()))
                if (!imagenGuardada.isNullOrBlank()) {
                    put("imagen", JsonPrimitive(imagenGuardada))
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
            val imagenAnterior = anterior.imagen.orEmpty()
            val imagenNueva = nuevo.imagenUrl?.takeIf(String::isNotBlank)
            if (imagenNueva != null && imagenAnterior != imagenNueva) add(CambioAdminDto("imagen", imagenAnterior, imagenGuardada ?: imagenNueva))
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
        validarSesionAdmin()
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

    private fun validarSesionAdmin() {
        val usuario = client.auth.currentUserOrNull()
        val rol = usuario?.appMetadata?.get("role")?.jsonPrimitive?.contentOrNull
        if (!usuario?.email.equals(EMAIL_ADMIN_ATELIER, ignoreCase = true) || rol != "admin") {
            throw SecurityException("Solo $EMAIL_ADMIN_ATELIER con app_metadata.role=admin puede modificar el catálogo.")
        }
    }

    private suspend fun guardarReferenciaImagen(referencia: String?, slug: String): String? {
        val valor = referencia?.trim()?.takeIf(String::isNotEmpty) ?: return null
        val uri = runCatching { Uri.parse(valor) }.getOrNull() ?: return valor
        if (uri.scheme != "content" && uri.scheme != "file") return valor

        val context = appContext ?: throw IllegalStateException("No se puede leer la foto seleccionada. Vuelve a elegirla desde Galería.")
        val mimeType = context.contentResolver.getType(uri)?.takeIf { it.startsWith("image/") }
            ?: "image/jpeg"
        val extension = when (mimeType.lowercase(Locale.ROOT)) {
            "image/png" -> "png"
            "image/webp" -> "webp"
            "image/avif" -> "avif"
            "image/gif" -> "gif"
            else -> "jpg"
        }
        val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
            ?: throw IllegalStateException("No se pudo leer la fotografía seleccionada.")
        if (bytes.isEmpty()) throw IllegalStateException("La fotografía seleccionada está vacía.")
        if (bytes.size > 10 * 1024 * 1024) throw IllegalStateException("La foto supera el límite de 10 MB. Elige una imagen más pequeña.")

        val rutaObjeto = "productos/${slug}-${UUID.randomUUID()}.$extension"
        try {
            client.storage.from("atelier-media").upload(rutaObjeto, bytes) {
                upsert = false
                contentType = ContentType.parse(mimeType)
            }
        } catch (error: Exception) {
            val detalle = error.cause?.message?.takeIf(String::isNotBlank)
                ?: error.message?.takeIf(String::isNotBlank)
                ?: "Supabase no devolvió detalle."
            throw IllegalStateException(
                "No se pudo subir la foto a Supabase Storage. Motivo: $detalle. Revisa el bucket atelier-media y la política de carga admin.",
                error
            )
        }
        return rutaObjeto
    }
}
