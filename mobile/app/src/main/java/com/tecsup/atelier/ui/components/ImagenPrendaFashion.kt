package com.tecsup.atelier.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tecsup.atelier.model.Producto
import coil.compose.AsyncImage

/** Ilustración editorial local de la prenda; funciona también sin conexión ni fotos remotas. */
@Composable
fun ImagenPrendaFashion(
    producto: Producto,
    modifier: Modifier = Modifier,
    varianteIndice: Int = 0,
    etiquetaFoto: String? = null,
    mostrarEtiqueta: Boolean = true
) {
    val variante = producto.variantesColor.getOrNull(varianteIndice)
    val colorPrenda = Color(variante?.hex ?: producto.colorHex)
    val luminosidad = colorPrenda.red * 0.299f + colorPrenda.green * 0.587f + colorPrenda.blue * 0.114f
    val fondo = if (luminosidad > 0.72f) Color(0xFFE5DFD2) else Color(0xFFECE7DE)
    val tinta = Color(0xFF272522).copy(alpha = 0.22f)

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(20.dp))
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xFFF3F0EA), fondo, Color(0xFFD9D1C4))
                )
            )
    ) {
        // Sutil halo de estudio y base: da profundidad sin competir con el producto.
        Canvas(Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            drawCircle(
                color = Color.White.copy(alpha = 0.55f),
                radius = w * 0.36f,
                center = Offset(w * 0.5f, h * 0.43f)
            )
            drawOval(
                color = Color(0xFF8C8376).copy(alpha = 0.18f),
                topLeft = Offset(w * 0.23f, h * 0.79f),
                size = Size(w * 0.54f, h * 0.075f)
            )

            val scaleFactor = minOf(w / 180f, h / 180f, 1.15f)
            scale(scaleFactor, pivot = Offset(w / 2f, h / 2f)) {
                val cx = w / 2f
                val top = h / 2f - 72f
                val garment = producto.idCategoria.lowercase()
                val base = when {
                    garment.contains("pantal") -> pantalon(cx, top)
                    garment.contains("saco") || garment.contains("blazer") -> saco(cx, top)
                    garment.contains("casaca") -> casaca(cx, top)
                    else -> polo(cx, top)
                }
                drawPath(base, color = colorPrenda)
                drawPath(base, color = Color.Black.copy(alpha = 0.20f),
                    style = Stroke(width = 2.2f))

                if (garment.contains("pantal")) {
                    val seam = Path().apply {
                        moveTo(cx, top + 78f)
                        lineTo(cx, top + 154f)
                    }
                    drawPath(seam, color = tinta, style = Stroke(width = 1.4f))
                    drawLine(tinta, Offset(cx - 31f, top + 84f), Offset(cx + 31f, top + 84f), 1.2f)
                } else {
                    val seamY = if (garment.contains("saco") || garment.contains("blazer") || garment.contains("casaca")) top + 111f else top + 128f
                    drawLine(tinta, Offset(cx, top + 43f), Offset(cx, seamY), 1.3f)
                    drawLine(tinta, Offset(cx - 28f, seamY), Offset(cx + 28f, seamY), 1.1f)
                    if (garment.contains("saco") || garment.contains("blazer")) {
                        val lapel = Path().apply {
                            moveTo(cx, top + 42f); lineTo(cx - 17f, top + 67f); lineTo(cx - 5f, top + 78f)
                            moveTo(cx, top + 42f); lineTo(cx + 17f, top + 67f); lineTo(cx + 5f, top + 78f)
                        }
                        drawPath(lapel, color = Color.White.copy(alpha = 0.42f), style = Stroke(width = 2f))
                    } else if (!garment.contains("casaca")) {
                        drawCircle(Color.White.copy(alpha = 0.75f), 7f, Offset(cx, top + 36f), style = Stroke(width = 1.5f))
                    }
                    repeat(3) { i ->
                        drawCircle(Color(0xFFC5A059), 1.7f, Offset(cx + 4f, top + 88f + i * 9f))
                    }
                }
            }
        }

        producto.imagenUrl?.let { url ->
            AsyncImage(
                model = url,
                contentDescription = producto.nombre,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        }

        if (mostrarEtiqueta) {
            Surface(
                color = Color(0xFF171719).copy(alpha = 0.84f),
                shape = RoundedCornerShape(6.dp),
                modifier = Modifier.align(Alignment.TopStart).padding(10.dp)
            ) {
                Text(
                    text = when {
                        producto.idCategoria.contains("pantal") -> "DENIM PERUANO"
                        producto.idCategoria.contains("saco") -> "SASTRERÍA"
                        else -> "ALGODÓN PIMA"
                    },
                    color = Color(0xFFE0BE79),
                    fontSize = 8.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.sp,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                )
            }
        }

        etiquetaFoto?.let { tag ->
            Surface(
                color = Color(0xFF171719).copy(alpha = 0.82f),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.align(Alignment.BottomStart).padding(10.dp)
            ) {
                Text(tag, color = Color.White, fontSize = 9.sp, fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp))
            }
        }
    }
}

private fun polo(cx: Float, top: Float) = Path().apply {
    moveTo(cx - 24f, top + 10f)
    lineTo(cx - 45f, top + 24f); lineTo(cx - 60f, top + 57f)
    lineTo(cx - 42f, top + 68f); lineTo(cx - 32f, top + 52f)
    lineTo(cx - 32f, top + 132f); quadraticTo(cx, top + 140f, cx + 32f, top + 132f)
    lineTo(cx + 32f, top + 52f); lineTo(cx + 42f, top + 68f)
    lineTo(cx + 60f, top + 57f); lineTo(cx + 45f, top + 24f)
    lineTo(cx + 24f, top + 10f); quadraticTo(cx, top + 30f, cx - 24f, top + 10f)
    close()
}

private fun casaca(cx: Float, top: Float) = Path().apply {
    moveTo(cx - 24f, top + 10f); lineTo(cx - 46f, top + 24f); lineTo(cx - 61f, top + 61f)
    lineTo(cx - 41f, top + 69f); lineTo(cx - 32f, top + 53f); lineTo(cx - 32f, top + 137f)
    lineTo(cx + 32f, top + 137f); lineTo(cx + 32f, top + 53f); lineTo(cx + 41f, top + 69f)
    lineTo(cx + 61f, top + 61f); lineTo(cx + 46f, top + 24f); lineTo(cx + 24f, top + 10f)
    lineTo(cx + 12f, top + 24f); lineTo(cx, top + 15f); lineTo(cx - 12f, top + 24f); close()
}

private fun saco(cx: Float, top: Float) = Path().apply {
    moveTo(cx - 25f, top + 10f); lineTo(cx - 47f, top + 24f); lineTo(cx - 60f, top + 62f)
    lineTo(cx - 42f, top + 70f); lineTo(cx - 32f, top + 53f); lineTo(cx - 29f, top + 142f)
    lineTo(cx + 29f, top + 142f); lineTo(cx + 32f, top + 53f); lineTo(cx + 42f, top + 70f)
    lineTo(cx + 60f, top + 62f); lineTo(cx + 47f, top + 24f); lineTo(cx + 25f, top + 10f)
    lineTo(cx + 17f, top + 45f); lineTo(cx + 5f, top + 67f); lineTo(cx, top + 47f)
    lineTo(cx - 5f, top + 67f); lineTo(cx - 17f, top + 45f); close()
}

private fun pantalon(cx: Float, top: Float) = Path().apply {
    moveTo(cx - 34f, top + 10f); lineTo(cx + 34f, top + 10f); lineTo(cx + 31f, top + 76f)
    lineTo(cx + 39f, top + 148f); lineTo(cx + 8f, top + 150f); lineTo(cx, top + 89f)
    lineTo(cx - 8f, top + 150f); lineTo(cx - 39f, top + 148f); lineTo(cx - 31f, top + 76f); close()
}
