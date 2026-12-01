package com.tecsup.atelier.ui.screens.ia

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import com.tecsup.atelier.R
import com.tecsup.atelier.model.ItemCarrito
import com.tecsup.atelier.ui.modelo.CarritoManager
import com.tecsup.atelier.ui.theme.AtelierTheme
import com.tecsup.atelier.viewmodel.AsistenteIaViewModel

data class MensajeChat(
val remitente: String,
val texto: String,
val esUsuario: Boolean,
val outfitRecomendado: OutfitRecomendado? = null,
val imagenGeneradaUrl: String? = null
)

data class OutfitRecomendado(
val titulo: String,
val prendasSummary: String,
val precioTotal: Double,
val matchScore: String,
val colorHex: Long,
val prendas: List<ItemCarrito> = emptyList()
)

@Composable
fun AiAssistantScreen(
modifier: Modifier = Modifier,
viewModel: AsistenteIaViewModel = viewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    var textoEntrada by remember { mutableStateOf("") }
    var crearImagen by remember { mutableStateOf(false) }

    val sugerencias = listOf(
    "Armar outfit casual de fin de semana",
    "¿Qué polo combina con un jean azul?",
    "Recomiéndame una casaca de algodón Pima"
    )

    Column(
    modifier = modifier
    .fillMaxSize()
    .background(MaterialTheme.colorScheme.background)
    .padding(horizontal = 16.dp, vertical = 14.dp)
    ) {
        // Encabezado Superior
        Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
            shape = CircleShape,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(44.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                    painter = painterResource(R.drawable.ic_ai_assistant),
                    contentDescription = "Asistente IA",
                    tint = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.size(20.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.width(10.dp))

            Column {
                Text(
                text = "Atelier AI Studio ",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                text = "Asesoría de estilo y creación de imágenes",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Sugerencias Rápidas
        Text(
        text = "Puedes preguntarme sobre estilo o productos",
        style = MaterialTheme.typography.labelSmall,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Spacer(modifier = Modifier.height(6.dp))

        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            sugerencias.take(2).forEach { sugerencia ->
                Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surface,
                modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .border(
                width = 1.dp,
                color = MaterialTheme.colorScheme.outlineVariant,
                shape = RoundedCornerShape(18.dp)
                )
                .clickable {
                    viewModel.enviarConsulta(sugerencia)
                }
                ) {
                    Text(
                    text = " $sugerencia",
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Lista de Mensajes
        LazyColumn(
        modifier = Modifier.weight(1f),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        contentPadding = PaddingValues(bottom = 80.dp)
        ) {
            items(uiState.mensajes) { mensaje ->
                BurbujaMensajeChat(mensaje = mensaje)
            }

            if (uiState.cargando) {
                item {
                    Row(
                    modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp),
                    horizontalArrangement = Arrangement.Start,
                    verticalAlignment = Alignment.CenterVertically
                    ) {
                        CircularProgressIndicator(
                        modifier = Modifier.size(22.dp),
                        color = MaterialTheme.colorScheme.primary,
                        strokeWidth = 2.dp
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                        text = if (uiState.creandoImagen) "Creando la imagen con Pollinations..." else "Pensando una respuesta con Gemini...",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        // El selector envía la siguiente petición de imagen dentro de este mismo chat.
        Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.End
        ) {
            FilterChip(
            selected = crearImagen,
            onClick = { crearImagen = !crearImagen },
            label = { Text(if (crearImagen) "Crear imagen activado" else "Crear imagen") },
            enabled = !uiState.cargando
            )
        }

        // Campo de entrada de texto
        Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedTextField(
            value = textoEntrada,
            onValueChange = { textoEntrada = it },
            placeholder = {
                Text(
                if (crearImagen) "Describe la imagen de moda que quieres crear..."
                else "Escribe tu consulta..."
                )
            },
            singleLine = true,
            shape = RoundedCornerShape(24.dp),
            colors = OutlinedTextFieldDefaults.colors(
            focusedContainerColor = MaterialTheme.colorScheme.surface,
            unfocusedContainerColor = MaterialTheme.colorScheme.surface
            ),
            modifier = Modifier.weight(1f)
            )

            Spacer(modifier = Modifier.width(8.dp))

            Surface(
            shape = CircleShape,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier
            .size(48.dp)
            .clickable {
                if (textoEntrada.isNotBlank()) {
                    viewModel.enviarConsulta(textoEntrada, crearImagen = crearImagen)
                    textoEntrada = ""
                    crearImagen = false
                }
            }
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                    painter = painterResource(R.drawable.ic_add),
                    contentDescription = "Enviar",
                    tint = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun BurbujaMensajeChat(mensaje: MensajeChat) {
    Column(
    modifier = Modifier.fillMaxWidth(),
    horizontalAlignment = if (mensaje.esUsuario) Alignment.End else Alignment.Start
    ) {
        Surface(
        shape = RoundedCornerShape(
        topStart = 18.dp,
        topEnd = 18.dp,
        bottomStart = if (mensaje.esUsuario) 18.dp else 4.dp,
        bottomEnd = if (mensaje.esUsuario) 4.dp else 18.dp
        ),
        color = if (mensaje.esUsuario) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
        contentColor = if (mensaje.esUsuario) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.fillMaxWidth(0.88f)
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                Text(
                text = mensaje.texto,
                style = MaterialTheme.typography.bodyMedium
                )

                // Renderizado de Imagen Generada por IA (Modo Bocetos)
                mensaje.imagenGeneradaUrl?.let { urlImagen ->
                    Spacer(modifier = Modifier.height(10.dp))

                    Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF141418)),
                    border = BorderStroke(1.dp, Color(0xFFC5A059)),
                    modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(8.dp)) {
                            Box(
                            modifier = Modifier
                            .fillMaxWidth()
                            .height(200.dp)
                            .clip(RoundedCornerShape(12.dp))
                            ) {
                                AsyncImage(
                                model = urlImagen,
                                contentDescription = "Boceto de Moda IA",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                                )

                                Surface(
                                color = Color.Black.copy(alpha = 0.75f),
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(8.dp)
                                ) {
                                    Text(
                                    text = " BOCETO IA",
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFFC5A059),
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(8.dp))

                            Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                text = "Boceto Creado por Pollinations AI",
                                fontSize = 11.sp,
                                color = Color.White.copy(alpha = 0.7f)
                                )

                                Surface(
                                color = Color(0xFFC5A059),
                                shape = RoundedCornerShape(8.dp)
                                ) {
                                    Text(
                                    text = "Guardar",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.Black,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                // Tarjeta de Outfit Recomendado
                mensaje.outfitRecomendado?.let { outfit ->
                    Spacer(modifier = Modifier.height(12.dp))

                    Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                    modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text(
                            text = outfit.titulo,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                            )
                            Text(
                            text = outfit.prendasSummary,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                            )

                            Spacer(modifier = Modifier.height(8.dp))

                            Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                text = "S/ ${"%.2f".format(outfit.precioTotal)}",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                                )

                                Button(
                                onClick = {
                                    outfit.prendas.forEach { item ->
                                        CarritoManager.agregarProducto(item.producto, item.talla, item.cantidad)
                                    }
                                },
                                enabled = outfit.prendas.isNotEmpty(),
                                shape = RoundedCornerShape(10.dp),
                                colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary
                                ),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp)
                                ) {
                                    Text("Añadir Outfit", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
fun AiAssistantScreenPreview() {
    AtelierTheme {
        AiAssistantScreen()
    }
}
