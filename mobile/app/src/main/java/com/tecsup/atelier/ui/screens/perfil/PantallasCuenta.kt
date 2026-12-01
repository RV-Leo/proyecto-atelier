package com.tecsup.atelier.ui.screens.perfil

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tecsup.atelier.R
import com.tecsup.atelier.model.DireccionEnvio
import com.tecsup.atelier.model.MetodoPago
import com.tecsup.atelier.model.Producto
import com.tecsup.atelier.model.TipoPago
import com.tecsup.atelier.ui.components.ImagenPrendaFashion
import com.tecsup.atelier.ui.modelo.CarritoManager
import com.tecsup.atelier.ui.modelo.DireccionesManager
import com.tecsup.atelier.ui.modelo.FavoritosManager
import com.tecsup.atelier.ui.modelo.MetodosPagoManager

@Composable
private fun CabeceraPantalla(titulo: String, subtitulo: String, alVolver: () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
        Surface(shape = CircleShape, color = MaterialTheme.colorScheme.surfaceVariant, modifier = Modifier.size(42.dp)) {
            IconButton(onClick = alVolver) {
                Icon(
                    painter = painterResource(R.drawable.ic_arrow_back),
                    contentDescription = "Volver",
                    tint = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
        Column(modifier = Modifier.padding(start = 14.dp)) {
            Text(titulo, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            Text(subtitulo, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun EstadoVacio(mensaje: String, detalle: String) {
    Column(
        modifier = Modifier.fillMaxWidth().padding(vertical = 56.dp, horizontal = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(mensaje, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
        Spacer(Modifier.height(6.dp))
        Text(detalle, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 13.sp)
    }
}

// ───────────────────────── Favoritos ─────────────────────────

@Composable
fun FavoritosScreen(
    alVolver: () -> Unit,
    alSeleccionarProducto: (Producto) -> Unit
) {
    BackHandler(onBack = alVolver)
    val favoritos by FavoritosManager.favoritos.collectAsState()
    var mensaje by remember { mutableStateOf<String?>(null) }

    Column(
        modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).padding(16.dp)
    ) {
        CabeceraPantalla("Mis Favoritos", "${favoritos.size} prenda(s) guardada(s)", alVolver)
        Spacer(Modifier.height(14.dp))
        mensaje?.let {
            Text(it, color = MaterialTheme.colorScheme.secondary, fontWeight = FontWeight.Bold, fontSize = 12.sp)
            Spacer(Modifier.height(8.dp))
        }
        if (favoritos.isEmpty()) {
            EstadoVacio("Aún no tienes favoritos", "Toca el corazón en cualquier prenda del catálogo para guardarla aquí.")
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                items(favoritos, key = { it.id }) { producto ->
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                        modifier = Modifier.fillMaxWidth().clickable { alSeleccionarProducto(producto) }
                    ) {
                        Row(modifier = Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                            ImagenPrendaFashion(
                                producto = producto,
                                modifier = Modifier.size(84.dp).clip(RoundedCornerShape(12.dp)),
                                mostrarEtiqueta = false
                            )
                            Column(modifier = Modifier.weight(1f).padding(horizontal = 12.dp)) {
                                Text(producto.nombreCategoria, fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(producto.nombre, fontWeight = FontWeight.SemiBold, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                Text("S/ ${"%.2f".format(producto.precio)}", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                                TextButton(onClick = {
                                    CarritoManager.agregarProducto(producto)
                                    mensaje = "Añadido al carrito: ${producto.nombre}"
                                }) { Text("Añadir al carrito", fontSize = 12.sp) }
                            }
                            IconButton(onClick = { FavoritosManager.quitar(producto.id) }) {
                                Icon(
                                    painter = painterResource(R.drawable.ic_heart_filled),
                                    contentDescription = "Quitar de favoritos",
                                    tint = androidx.compose.ui.graphics.Color(0xFFE53935),
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }
                    }
                }
                item { Spacer(Modifier.height(24.dp)) }
            }
        }
    }
}

// ───────────────────────── Direcciones ─────────────────────────

@Composable
fun DireccionesScreen(alVolver: () -> Unit, nombreUsuario: String = "") {
    BackHandler(onBack = alVolver)
    val direcciones by DireccionesManager.direcciones.collectAsState()
    var editando by remember { mutableStateOf<DireccionEnvio?>(null) }
    var creando by remember { mutableStateOf(false) }
    var porEliminar by remember { mutableStateOf<DireccionEnvio?>(null) }

    Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).padding(16.dp)) {
        CabeceraPantalla("Direcciones de Envío", "Elige dónde recibir tus pedidos", alVolver)
        Spacer(Modifier.height(14.dp))
        Button(onClick = { creando = true }, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) {
            Text("+ Agregar dirección", fontWeight = FontWeight.Bold)
        }
        Spacer(Modifier.height(12.dp))
        if (direcciones.isEmpty()) {
            EstadoVacio("Sin direcciones", "Agrega una para poder finalizar tus compras.")
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                items(direcciones, key = { it.id }) { d ->
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(d.alias, fontWeight = FontWeight.Bold)
                                if (d.esPrincipal) {
                                    Spacer(Modifier.width(8.dp))
                                    Text("PRINCIPAL", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.secondary)
                                }
                            }
                            Text(d.resumen(), fontSize = 13.sp)
                            if (d.referencia.isNotBlank()) {
                                Text("Ref.: ${d.referencia}", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Text("${d.destinatario} · ${d.telefono}", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Row {
                                TextButton(onClick = { editando = d }) { Text("Editar") }
                                if (!d.esPrincipal) {
                                    TextButton(onClick = { DireccionesManager.hacerPrincipal(d.id) }) { Text("Hacer principal") }
                                }
                                TextButton(onClick = { porEliminar = d }) { Text("Eliminar", color = MaterialTheme.colorScheme.error) }
                            }
                        }
                    }
                }
                item { Spacer(Modifier.height(24.dp)) }
            }
        }
    }

    if (creando) {
        DialogoDireccion(null, nombreUsuario, { DireccionesManager.guardar(it); creando = false }, { creando = false })
    }
    editando?.let { actual ->
        DialogoDireccion(actual, nombreUsuario, { DireccionesManager.guardar(it); editando = null }, { editando = null })
    }
    porEliminar?.let { d ->
        AlertDialog(
            onDismissRequest = { porEliminar = null },
            title = { Text("Eliminar dirección") },
            text = { Text("¿Eliminar \"${d.alias}\"? Los pedidos ya hechos conservan su dirección.") },
            confirmButton = { Button(onClick = { DireccionesManager.eliminar(d.id); porEliminar = null }) { Text("Eliminar") } },
            dismissButton = { TextButton(onClick = { porEliminar = null }) { Text("Cancelar") } }
        )
    }
}

// ───────────────────────── Métodos de pago ─────────────────────────

@Composable
fun MetodosPagoScreen(alVolver: () -> Unit, nombreUsuario: String = "") {
    BackHandler(onBack = alVolver)
    val metodos by MetodosPagoManager.metodos.collectAsState()
    var creando by remember { mutableStateOf(false) }
    var porEliminar by remember { mutableStateOf<MetodoPago?>(null) }

    Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).padding(16.dp)) {
        CabeceraPantalla("Métodos de Pago", "Tarjetas y billeteras guardadas", alVolver)
        Spacer(Modifier.height(14.dp))
        Button(onClick = { creando = true }, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) {
            Text("+ Agregar método de pago", fontWeight = FontWeight.Bold)
        }
        Spacer(Modifier.height(12.dp))
        LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            items(metodos, key = { it.id }) { m ->
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(m.detalle, fontWeight = FontWeight.Bold)
                            if (m.esPrincipal) {
                                Spacer(Modifier.width(8.dp))
                                Text("PRINCIPAL", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.secondary)
                            }
                        }
                        if (m.tipo == TipoPago.TARJETA) {
                            Text("${m.titular} · vence ${m.vence}", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Row {
                            if (!m.esPrincipal) {
                                TextButton(onClick = { MetodosPagoManager.hacerPrincipal(m.id) }) { Text("Hacer principal") }
                            }
                            TextButton(onClick = { porEliminar = m }) { Text("Eliminar", color = MaterialTheme.colorScheme.error) }
                        }
                    }
                }
            }
            item {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text(MetodoPago.CONTRAENTREGA.titulo, fontWeight = FontWeight.Bold)
                        Text("Siempre disponible: ${MetodoPago.CONTRAENTREGA.detalle.lowercase()}.", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
            item { Spacer(Modifier.height(24.dp)) }
        }
    }

    if (creando) {
        DialogoMetodoPago(nombreUsuario, { MetodosPagoManager.guardar(it); creando = false }, { creando = false })
    }
    porEliminar?.let { m ->
        AlertDialog(
            onDismissRequest = { porEliminar = null },
            title = { Text("Eliminar método de pago") },
            text = { Text("¿Eliminar ${m.detalle}?") },
            confirmButton = { Button(onClick = { MetodosPagoManager.eliminar(m.id); porEliminar = null }) { Text("Eliminar") } },
            dismissButton = { TextButton(onClick = { porEliminar = null }) { Text("Cancelar") } }
        )
    }
}
