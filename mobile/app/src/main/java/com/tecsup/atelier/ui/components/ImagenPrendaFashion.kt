package com.tecsup.atelier.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tecsup.atelier.R
import com.tecsup.atelier.ui.modelo.Producto

@Composable
fun ImagenPrendaFashion(
    producto: Producto,
    modifier: Modifier = Modifier,
    varianteIndice: Int = 0,
    etiquetaFoto: String? = null
) {
    val variante = producto.variantesColor.getOrNull(varianteIndice) ?: producto.variantesColor.firstOrNull()
    val colorPrenda = Color(variante?.hex ?: producto.colorHex)
    val esColorClaro = (colorPrenda.red * 0.299 + colorPrenda.green * 0.587 + colorPrenda.blue * 0.114) > 0.65

    val fondoGradient = if (esColorClaro) {
        Brush.verticalGradient(
            colors = listOf(Color(0xFFE5E2DC), Color(0xFFC8C4BC), Color(0xFFB5B0A6))
        )
    } else {
        Brush.verticalGradient(
            colors = listOf(Color(0xFF2C2C30), Color(0xFF1B1B1E), Color(0xFF101012))
        )
    }

    val textoEtiquetaTejido = when (producto.idCategoria) {
        "polos" -> "PIMA 100%"
        "pantalones" -> "DENIM 14OZ"
        "casacas" -> "INDIGO VINTAGE"
        "sacos" -> "SASTRE WOOL"
        else -> "ATELIER PERU"
    }

    val iconoCategoria = when (producto.idCategoria) {
        "polos" -> R.drawable.ic_home
        "pantalones" -> R.drawable.ic_orders
        "casacas" -> R.drawable.ic_ai_assistant
        "sacos" -> R.drawable.ic_account_box
        else -> R.drawable.ic_home
    }

    Box(
        modifier = modifier
            .background(fondoGradient)
            .clip(RoundedCornerShape(20.dp))
    ) {
        // Silueta Editorial Central de Prenda
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Ilustración de prenda con insignia circular
                Surface(
                    shape = CircleShape,
                    color = colorPrenda,
                    shadowElevation = 6.dp,
                    modifier = Modifier.size(76.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            painter = painterResource(iconoCategoria),
                            contentDescription = producto.nombre,
                            tint = if (esColorClaro) Color(0xFF141416) else Color.White,
                            modifier = Modifier.size(36.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.size(6.dp))

                // Etiqueta de Marca Impresa estilo alta costura
                Surface(
                    color = Color.Black.copy(alpha = 0.45f),
                    shape = RoundedCornerShape(6.dp)
                ) {
                    Text(
                        text = "ATELIER • $textoEtiquetaTejido",
                        color = Color(0xFFC5A059),
                        fontSize = 8.sp,
                        fontWeight = FontWeight.Black,
                        letterSpacing = 1.sp,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                    )
                }
            }
        }

        // Etiqueta de Perspectiva/Foto si aplica (Vista Frontal, Perfil, Detalle)
        etiquetaFoto?.let { tag ->
            Surface(
                color = Color.Black.copy(alpha = 0.65f),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(10.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(text = "📷 ", fontSize = 9.sp)
                    Text(
                        text = tag,
                        color = Color.White,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}
