package com.tecsup.atelier.model

data class Categoria(
    val id: String,
    val nombre: String,
    val iconoResId: Int? = null
)

data class VarianteColor(
    val nombre: String,
    val hex: Long
)

data class Producto(
    val id: String,
    val nombre: String,
    val idCategoria: String,
    val nombreCategoria: String,
    val precio: Double,
    val precioOriginal: Double? = null,
    val calificacion: Double = 0.0,
    val cantidadResenas: Int = 0,
    val descripcion: String = "",
    val esPopular: Boolean = false,
    val esNuevo: Boolean = false,
    val esFavorito: Boolean = false,
    val colorHex: Long = 0xFF141416,
    val variantesColor: List<VarianteColor> = listOf(
        VarianteColor("Negro Obsidiana", colorHex),
        VarianteColor("Azul Índigo Denim", 0xFF2B4C7E),
        VarianteColor("Marfil Ivory", 0xFFF5F2EB),
        VarianteColor("Dorado Champán", 0xFFC5A059)
    ),
    val imagenUrl: String? = null
)