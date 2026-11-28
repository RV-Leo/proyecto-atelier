package com.tecsup.atelier.ui.modelo

object DatosFake {
    val categorias = listOf(
        Categoria("all", "Todos"),
        Categoria("polos", "Polos Pima"),
        Categoria("pantalones", "Pantalones"),
        Categoria("casacas", "Casacas"),
        Categoria("sacos", "Sacos & Blazers")
    )

    val productos = listOf(
        Producto(
            id = "1",
            nombre = "Polo Pima Executive Crewneck",
            idCategoria = "polos",
            nombreCategoria = "Polos Pima",
            precio = 79.90,
            precioOriginal = 99.90,
            calificacion = 4.9,
            cantidadResenas = 142,
            descripcion = "Confeccionado en 100% Algodón Pima Peruano de fibra extralarga. Suavidad extrema, resistencia al lavado y caída elegante.",
            esPopular = true,
            esNuevo = true,
            esFavorito = true,
            colorHex = 0xFF141416,
            variantesColor = listOf(
                VarianteColor("Negro Obsidiana", 0xFF141416),
                VarianteColor("Azul Índigo Denim", 0xFF2B4C7E),
                VarianteColor("Marfil Ivory", 0xFFF5F2EB),
                VarianteColor("Dorado Champán", 0xFFC5A059)
            )
        ),
        Producto(
            id = "2",
            nombre = "Pantalón Denim Tailored Slim",
            idCategoria = "pantalones",
            nombreCategoria = "Pantalones",
            precio = 149.90,
            precioOriginal = 179.90,
            calificacion = 4.8,
            cantidadResenas = 98,
            descripcion = "Denim índigo peruano de confección artesanal con elasticidad confort y corte Slim Anatómico.",
            esPopular = true,
            esFavorito = false,
            colorHex = 0xFF2B4C7E,
            variantesColor = listOf(
                VarianteColor("Azul Índigo Denim", 0xFF2B4C7E),
                VarianteColor("Azul Noche Dark", 0xFF1E293B),
                VarianteColor("Gris Grafito", 0xFF475569)
            )
        ),
        Producto(
            id = "3",
            nombre = "Casaca Denim Heavyweight Indigo",
            idCategoria = "casacas",
            nombreCategoria = "Casacas",
            precio = 219.90,
            precioOriginal = 259.90,
            calificacion = 4.9,
            cantidadResenas = 67,
            descripcion = "Casaca estructurada de jeans índigo con costuras reforzadas, acabado lavado en piedra y herrajes bronce vintage.",
            esPopular = true,
            esNuevo = true,
            esFavorito = true,
            colorHex = 0xFF1E3A8A,
            variantesColor = listOf(
                VarianteColor("Azul Índigo Vintage", 0xFF1E3A8A),
                VarianteColor("Azul Oscuro Slate", 0xFF334155),
                VarianteColor("Negro Carbón", 0xFF0F172A)
            )
        ),
        Producto(
            id = "4",
            nombre = "Saco Blazer Structured Ivory",
            idCategoria = "sacos",
            nombreCategoria = "Sacos & Blazers",
            precio = 289.90,
            precioOriginal = 329.90,
            calificacion = 4.9,
            cantidadResenas = 53,
            descripcion = "Saco sastrería atelier en tono marfil refinado. Solapa de muesca clásica, forro de seda interior y ajuste moderno.",
            esPopular = true,
            esNuevo = true,
            esFavorito = false,
            colorHex = 0xFFF5F2EB,
            variantesColor = listOf(
                VarianteColor("Marfil Ivory", 0xFFF5F2EB),
                VarianteColor("Negro Atelier", 0xFF141416),
                VarianteColor("Dorado Champán", 0xFFC5A059)
            )
        ),
        Producto(
            id = "5",
            nombre = "Polo Pima Oversized Essential",
            idCategoria = "polos",
            nombreCategoria = "Polos Pima",
            precio = 69.90,
            calificacion = 4.7,
            cantidadResenas = 85,
            descripcion = "Polo de corte holgado relajado en Algodón Pima 100%. Cuello acanalado y silueta urbana de alta calidad.",
            esFavorito = false,
            colorHex = 0xFFC5A059,
            variantesColor = listOf(
                VarianteColor("Dorado Champán", 0xFFC5A059),
                VarianteColor("Negro Obsidiana", 0xFF141416),
                VarianteColor("Marfil Ivory", 0xFFF5F2EB)
            )
        ),
        Producto(
            id = "6",
            nombre = "Pantalón Chino Tapered Beige",
            idCategoria = "pantalones",
            nombreCategoria = "Pantalones",
            precio = 129.90,
            precioOriginal = 149.90,
            calificacion = 4.6,
            cantidadResenas = 71,
            descripcion = "Pantalón chino de dril suave 98% algodón, 2% elastano. Ideal para combinar con sacos y polos de la colección.",
            esFavorito = true,
            colorHex = 0xFFD8D2C2,
            variantesColor = listOf(
                VarianteColor("Beige Atacama", 0xFFD8D2C2),
                VarianteColor("Negro Obsidiana", 0xFF141416),
                VarianteColor("Azul Índigo", 0xFF2B4C7E)
            )
        ),
        Producto(
            id = "7",
            nombre = "Saco Sastre Wool-Blend Onyx",
            idCategoria = "sacos",
            nombreCategoria = "Sacos & Blazers",
            precio = 319.90,
            calificacion = 5.0,
            cantidadResenas = 39,
            descripcion = "Saco negro carbón de confección sastre premium. Estructura liviana con caída recta y sofisticada.",
            esNuevo = true,
            esFavorito = false,
            colorHex = 0xFF141416,
            variantesColor = listOf(
                VarianteColor("Negro ónix", 0xFF141416),
                VarianteColor("Gris Marengo", 0xFF3F3F46),
                VarianteColor("Marfil Sastre", 0xFFF5F2EB)
            )
        ),
        Producto(
            id = "8",
            nombre = "Casaca Cortaviento Minimalist Navy",
            idCategoria = "casacas",
            nombreCategoria = "Casacas",
            precio = 179.90,
            precioOriginal = 199.90,
            calificacion = 4.7,
            cantidadResenas = 44,
            descripcion = "Casaca ligera impermeable con cierre oculto, bolsillos laterales limpios y cuello alzado elegante.",
            esFavorito = false,
            colorHex = 0xFF0F172A,
            variantesColor = listOf(
                VarianteColor("Azul Navy", 0xFF0F172A),
                VarianteColor("Negro Obsidiana", 0xFF141416),
                VarianteColor("Azul Índigo", 0xFF2B4C7E)
            )
        )
    )
}
