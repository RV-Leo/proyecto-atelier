package com.tecsup.atelier.data.remote.dto

import android.net.Uri
import com.tecsup.atelier.BuildConfig
import com.tecsup.atelier.model.Categoria
import com.tecsup.atelier.model.Producto
import kotlinx.serialization.Serializable
import kotlinx.serialization.SerialName
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.jsonPrimitive

@Serializable
data class CategoriaSupabaseDto(
val id: JsonElement,
val nombre: String,
val slug: String = ""
) {
    fun aCategoria(): Categoria = Categoria(
    id = slug.ifBlank { id.jsonPrimitive.content },
    nombre = nombre
    )
}

@Serializable
data class ProductoSupabaseDto(
val id: JsonElement,
val nombre: String,
val slug: String = "",
val descripcion: String = "",
val tipo: String = "PRENDA",
@SerialName("categoria_id") val categoriaId: JsonElement,
val estilo: String = "",
val temporada: String = "AT",
val color: String = "",
val composicion: String = "",
val precio: Double = 0.0,
val unidades: Int = 0,
val imagen: String? = null,
@SerialName("es_destacado") val esDestacado: Boolean = false,
@SerialName("es_tendencia") val esTendencia: Boolean = false,
@SerialName("es_nuevo") val esNuevo: Boolean = false
) {
    fun aProducto(categoriasPorId: Map<String, CategoriaSupabaseDto>): Producto {
        val categoria = categoriasPorId[categoriaId.jsonPrimitive.content]
        val idCategoria = categoria?.slug?.ifBlank { null } ?: "prendas"
        val nombreCategoria = categoria?.nombre ?: "Prendas"
        val colorNormalizado = color.lowercase()
        val colorHex = when {
            "blanco" in colorNormalizado || "marfil" in colorNormalizado || "crudo" in colorNormalizado -> 0xFFF5F2EBL
            "azul" in colorNormalizado || "índigo" in colorNormalizado || "indigo" in colorNormalizado -> 0xFF31527DL
            "beige" in colorNormalizado || "arena" in colorNormalizado -> 0xFFD8D2C2L
            "rojo" in colorNormalizado || "vino" in colorNormalizado -> 0xFF7D2638L
            "verde" in colorNormalizado -> 0xFF4B6655L
            else -> 0xFF202124L
        }

        return Producto(
        id = id.jsonPrimitive.content,
        nombre = nombre,
        idCategoria = idCategoria,
        nombreCategoria = nombreCategoria,
        precio = precio,
        calificacion = 0.0,
        cantidadResenas = 0,
        descripcion = descripcion,
        imagenUrl = imagen?.trim()?.takeIf(String::isNotEmpty)?.let { ruta ->
            when {
                ruta.startsWith("https://", ignoreCase = true) || ruta.startsWith("http://", ignoreCase = true) -> ruta
                ruta.startsWith("storage/v1/object/public/", ignoreCase = true) ->
                    "${BuildConfig.SUPABASE_URL.trimEnd('/')}/${ruta.trimStart('/')}"
                else -> {
                    val rutaObjeto = ruta.trimStart('/')
                    val rutaCodificada = rutaObjeto.split('/').joinToString("/") { Uri.encode(it) }
                    val bucket = Uri.encode(BuildConfig.SUPABASE_STORAGE_BUCKET.trim())
                    "${BuildConfig.SUPABASE_URL.trimEnd('/')}/storage/v1/object/public/$bucket/$rutaCodificada"
                }
            }
        },
        esPopular = esDestacado || esTendencia,
        esNuevo = esNuevo,
        colorHex = colorHex
        )
    }
}
