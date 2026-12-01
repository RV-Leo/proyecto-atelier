package com.tecsup.atelier.ui.screens.admin

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.tecsup.atelier.R
import com.tecsup.atelier.data.remote.dto.ProductoSupabaseDto
import com.tecsup.atelier.data.repository.AdminRepository
import com.tecsup.atelier.data.repository.EventoAdminDto
import com.tecsup.atelier.data.repository.ProductoEdicion
import com.tecsup.atelier.model.Pedido
import com.tecsup.atelier.ui.components.ImagenPrendaFashion
import com.tecsup.atelier.ui.modelo.PedidosManager
import kotlinx.coroutines.launch
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

private enum class SeccionAdmin(val titulo: String) {
    Productos("Catálogo"),
    Pedidos("Pedidos"),
    Informes("Informes"),
    Historial("Auditoría"),
    Perfil("Perfil")
}

data class EstadoOpcionPedido(
val estado: String,
val paso: Int,
val colorHex: Long
)

val ESTADOS_PEDIDO_OPCIONES = listOf(
EstadoOpcionPedido("Recibido", 1, 0xFFC5A059),
EstadoOpcionPedido("En preparación", 2, 0xFF3B82F6),
EstadoOpcionPedido("En camino", 3, 0xFF8B5CF6),
EstadoOpcionPedido("Entregado", 4, 0xFF10B981),
EstadoOpcionPedido("Cancelado", 0, 0xFFEF4444)
)

private fun formatearCambios(cambiosJson: JsonElement?): List<String> {
    if (cambiosJson == null) return emptyList()
    return try {
        val array = cambiosJson.jsonArray
        array.mapNotNull { el ->
            val obj = el.jsonObject
            val campo = obj["campo"]?.jsonPrimitive?.contentOrNull.orEmpty()
            val antes = obj["antes"]?.jsonPrimitive?.contentOrNull.orEmpty()
            val despues = obj["despues"]?.jsonPrimitive?.contentOrNull.orEmpty()
            "• $campo: '$antes' -> '$despues'"
        }
    } catch (_: Exception) {
        listOf(cambiosJson.toString())
    }
}

@Composable
fun AdminScreen(
alVolver: () -> Unit,
autenticadoInicial: Boolean = false,
adminEmailInicial: String? = null
) {
    val repository = remember { AdminRepository() }
    val scope = rememberCoroutineScope()
    val pedidosApp by PedidosManager.pedidos.collectAsState()

    var email by remember(adminEmailInicial) { mutableStateOf(adminEmailInicial.orEmpty()) }
    var password by remember { mutableStateOf("") }
    var autenticado by remember(autenticadoInicial) { mutableStateOf(autenticadoInicial) }
    var cargando by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var mensajeExito by remember { mutableStateOf<String?>(null) }

    var productos by remember { mutableStateOf<List<ProductoSupabaseDto>>(emptyList()) }
    var historial by remember { mutableStateOf<List<EventoAdminDto>>(emptyList()) }
    var seccion by remember { mutableStateOf(SeccionAdmin.Productos) }

    // Búsqueda y Diálogos Modales
    var busquedaProducto by remember { mutableStateOf("") }
    var productoEditando by remember { mutableStateOf<ProductoSupabaseDto?>(null) }
    var productoEliminando by remember { mutableStateOf<ProductoSupabaseDto?>(null) }
    var mostrandoCrearProducto by remember { mutableStateOf(false) }
    var pedidoCambiarEstado by remember { mutableStateOf<Pedido?>(null) }
    var filtroEstadoPedido by remember { mutableStateOf("Todos") }

    fun cargarDatos() {
        scope.launch {
            cargando = true
            error = null
            try {
                productos = repository.obtenerProductos()
                historial = repository.obtenerHistorial()
            } catch (exception: Exception) {
                error = exception.message ?: "No se pudieron consultar los datos de Supabase."
            } finally {
                cargando = false
            }
        }
    }

    LaunchedEffect(autenticadoInicial) {
        if (autenticadoInicial) cargarDatos()
    }

    Scaffold(
    modifier = Modifier.fillMaxSize(),
    bottomBar = {
        if (autenticado) {
            FlotanteBarraNavegacionAdmin(
            seccionActual = seccion,
            alSeleccionarSeccion = { seccion = it }
            )
        }
    }
    ) { paddingValores ->
        Box(
        modifier = Modifier
        .fillMaxSize()
        .background(
        Brush.verticalGradient(
        colors = listOf(Color(0xFF141417), Color(0xFF1A1A1E), Color(0xFF0F0F12))
        )
        )
        .padding(paddingValores)
        ) {
            Column(
            modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 12.dp)
            ) {
                // =============================================================
                // CABECERA EDITORIAL ADMIN ATELIER (SOLO ATELIER ADMIN)
                // =============================================================
                Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                        text = "A T E L I E R",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Black,
                        letterSpacing = 2.sp,
                        color = Color.White
                        )
                        Spacer(Modifier.width(8.dp))
                        Surface(
                        color = Color(0xFFC5A059),
                        shape = RoundedCornerShape(4.dp)
                        ) {
                            Text(
                            text = "ADMIN",
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.Black,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }

                    Surface(
                    color = Color(0xFF24242B),
                    shape = CircleShape,
                    border = BorderStroke(1.dp, Color(0xFF383842)),
                    modifier = Modifier.clickable(onClick = alVolver)
                    ) {
                        Text(
                        text = "Volver ",
                        color = Color.White,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                        )
                    }
                }

                Spacer(Modifier.height(10.dp))

                if (!autenticado) {
                    // =========================================================
                    // TARJETA LOGIN ADMIN
                    // =========================================================
                    Card(
                    shape = RoundedCornerShape(24.dp),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF1E1E24)),
                    border = BorderStroke(1.dp, Color(0xFF2E2E38)),
                    elevation = CardDefaults.cardElevation(defaultElevation = 6.dp),
                    modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                        modifier = Modifier
                        .fillMaxWidth()
                        .padding(22.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Text(
                            text = "Acceso de Administrador",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                            )

                            OutlinedTextField(
                            value = email,
                            onValueChange = { email = it },
                            label = { Text("Correo electrónico", color = Color.White.copy(alpha = 0.7f)) },
                            singleLine = true,
                            colors = camposAdminTextoColores(),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth()
                            )

                            OutlinedTextField(
                            value = password,
                            onValueChange = { password = it },
                            label = { Text("Contraseña", color = Color.White.copy(alpha = 0.7f)) },
                            singleLine = true,
                            visualTransformation = PasswordVisualTransformation(),
                            colors = camposAdminTextoColores(),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth()
                            )

                            Button(
                            onClick = {
                                scope.launch {
                                    cargando = true
                                    error = null
                                    try {
                                        repository.iniciarSesionAdmin(email.trim(), password)
                                        autenticado = true
                                        cargarDatos()
                                    } catch (exception: Exception) {
                                        error = exception.message ?: "Error al iniciar sesión de administrador."
                                    } finally {
                                        cargando = false
                                    }
                                }
                            },
                            enabled = !cargando && email.isNotBlank() && password.isNotBlank(),
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                            containerColor = Color(0xFFC5A059),
                            contentColor = Color.Black
                            ),
                            modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            ) {
                                if (cargando) {
                                    CircularProgressIndicator(
                                    modifier = Modifier.size(20.dp),
                                    color = Color.Black,
                                    strokeWidth = 2.dp
                                    )
                                } else {
                                    Text("Iniciar Sesión como Admin", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                }
                            }
                        }
                    }
                } else {
                    // =========================================================
                    // ESTADO DE SESIÓN Y CARGANDO
                    // =========================================================
                    Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Surface(
                            shape = CircleShape,
                            color = Color(0xFF10B981),
                            modifier = Modifier.size(8.dp)
                            ) {}
                            Spacer(Modifier.width(6.dp))
                            Text(
                            text = "Sesión Activa · Supabase",
                            fontSize = 11.sp,
                            color = Color(0xFF10B981),
                            fontWeight = FontWeight.Bold
                            )
                        }

                        TextButton(onClick = {
                            scope.launch {
                                repository.cerrarSesionAdmin()
                                autenticado = false
                            }
                        }) {
                            Text("Cerrar sesión", color = Color(0xFFEF4444), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                    }

                    Spacer(Modifier.height(6.dp))

                    if (cargando) {
                        Box(
                        modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                        contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator(modifier = Modifier.size(20.dp), color = Color(0xFFC5A059))
                        }
                    }

                    when (seccion) {
                        // =====================================================
                        // 1. PESTAÑA CATÁLOGO DE PRODUCTOS
                        // =====================================================
                        SeccionAdmin.Productos -> {
                            val productosFiltrados = remember(productos, busquedaProducto) {
                                if (busquedaProducto.isBlank()) productos
                                else productos.filter {
                                    it.nombre.contains(busquedaProducto, ignoreCase = true) ||
                                    it.color.contains(busquedaProducto, ignoreCase = true)
                                }
                            }

                            Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                text = "Catálogo (${productosFiltrados.size} prendas)",
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Button(
                                    onClick = { mostrandoCrearProducto = true },
                                    shape = RoundedCornerShape(12.dp),
                                    colors = ButtonDefaults.buttonColors(
                                    containerColor = Color(0xFFC5A059),
                                    contentColor = Color.Black
                                    )
                                    ) {
                                        Text("+ Crear Producto", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                    }

                                    Surface(
                                    color = Color(0xFF24242B),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.clickable(onClick = ::cargarDatos)
                                    ) {
                                        Text(
                                        text = "Refrescar",
                                        fontSize = 11.sp,
                                        color = Color.White,
                                        fontWeight = FontWeight.SemiBold,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                        )
                                    }
                                }
                            }

                            Spacer(Modifier.height(8.dp))

                            OutlinedTextField(
                            value = busquedaProducto,
                            onValueChange = { busquedaProducto = it },
                            placeholder = { Text("Buscar prenda por nombre o color...", color = Color.White.copy(alpha = 0.4f), fontSize = 12.sp) },
                            singleLine = true,
                            colors = camposAdminTextoColores(),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            )

                            Spacer(Modifier.height(10.dp))

                            LazyColumn(
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            contentPadding = PaddingValues(bottom = 80.dp)
                            ) {
                                items(productosFiltrados, key = { it.id.jsonPrimitive.content }) { producto ->
                                    TarjetaProductoAdmin(
                                    producto = producto,
                                    alEditar = { productoEditando = producto },
                                    alEliminar = { productoEliminando = producto }
                                    )
                                }

                                if (productosFiltrados.isEmpty()) {
                                    item {
                                        Text(
                                        text = "No hay productos coincidentes en el catálogo.",
                                        color = Color.White.copy(alpha = 0.5f),
                                        modifier = Modifier.padding(vertical = 24.dp)
                                        )
                                    }
                                }
                            }
                        }

                        // =====================================================
                        // 2. PESTAÑA GESTIÓN DE PEDIDOS
                        // =====================================================
                        SeccionAdmin.Pedidos -> {
                            val filtrosPedidos = listOf("Todos", "Recibido", "En preparación", "En camino", "Entregado", "Cancelado")
                            val pedidosFiltrados = remember(pedidosApp, filtroEstadoPedido) {
                                if (filtroEstadoPedido == "Todos") pedidosApp
                                else pedidosApp.filter { it.estado.equals(filtroEstadoPedido, ignoreCase = true) }
                            }

                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text(
                                text = "Control de Pedidos (${pedidosFiltrados.size})",
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                                fontSize = 14.sp
                                )

                                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    items(filtrosPedidos) { filtro ->
                                        val esActivo = filtro == filtroEstadoPedido
                                        Surface(
                                        shape = RoundedCornerShape(14.dp),
                                        color = if (esActivo) Color(0xFFC5A059) else Color(0xFF222228),
                                        border = BorderStroke(1.dp, if (esActivo) Color(0xFFC5A059) else Color(0xFF33333D)),
                                        modifier = Modifier.clickable { filtroEstadoPedido = filtro }
                                        ) {
                                            Text(
                                            text = filtro,
                                            fontSize = 11.sp,
                                            fontWeight = if (esActivo) FontWeight.Bold else FontWeight.Medium,
                                            color = if (esActivo) Color.Black else Color.White.copy(alpha = 0.8f),
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                            )
                                        }
                                    }
                                }

                                LazyColumn(
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                                contentPadding = PaddingValues(bottom = 80.dp)
                                ) {
                                    items(pedidosFiltrados, key = { it.id }) { pedido ->
                                        TarjetaPedidoAdmin(
                                        pedido = pedido,
                                        alCambiarEstado = { pedidoCambiarEstado = pedido }
                                        )
                                    }

                                    if (pedidosFiltrados.isEmpty()) {
                                        item {
                                            Text(
                                            text = "No hay pedidos con el estado '$filtroEstadoPedido'.",
                                            color = Color.White.copy(alpha = 0.5f),
                                            modifier = Modifier.padding(vertical = 24.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // =====================================================
                        // 3. PESTAÑA INFORMES Y ESTADÍSTICAS
                        // =====================================================
                        SeccionAdmin.Informes -> {
                            val totalStock = productos.sumOf { it.unidades }
                            val valorInventario = productos.sumOf { it.precio * it.unidades }
                            val bajoStockCount = productos.count { it.unidades < 5 }
                            val destacadosCount = productos.count { it.esDestacado }
                            val nuevosCount = productos.count { it.esNuevo }

                            LazyColumn(
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                            contentPadding = PaddingValues(bottom = 80.dp)
                            ) {
                                item {
                                    Text(
                                    text = "Resumen de Métricas e Inventario",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White
                                    )
                                }

                                item {
                                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                        Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            TarjetaKpiChic(
                                            titulo = "Productos en Catálogo",
                                            valor = "${productos.size}",
                                            subtitulo = "Registrados en sistema",
                                            color = Color(0xFFC5A059),
                                            modifier = Modifier.weight(1f)
                                            )
                                            TarjetaKpiChic(
                                            titulo = "Stock en Almacén",
                                            valor = "$totalStock un.",
                                            subtitulo = "Unidades disponibles",
                                            color = Color(0xFF3B82F6),
                                            modifier = Modifier.weight(1f)
                                            )
                                        }

                                        Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            TarjetaKpiChic(
                                            titulo = "Valor del Inventario",
                                            valor = "S/ ${"%.2f".format(valorInventario)}",
                                            subtitulo = "Valor comercial total",
                                            color = Color(0xFF10B981),
                                            modifier = Modifier.weight(1f)
                                            )
                                            TarjetaKpiChic(
                                            titulo = "Alertas de Stock",
                                            valor = "$bajoStockCount",
                                            subtitulo = "Menos de 5 unidades",
                                            color = if (bajoStockCount > 0) Color(0xFFEF4444) else Color(0xFF10B981),
                                            modifier = Modifier.weight(1f)
                                            )
                                        }
                                    }
                                }

                                item {
                                    Card(
                                    shape = RoundedCornerShape(18.dp),
                                    colors = CardDefaults.cardColors(containerColor = Color(0xFF1E1E24)),
                                    border = BorderStroke(1.dp, Color(0xFF2E2E38)),
                                    modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                            Text("Clasificación de Productos", fontWeight = FontWeight.Bold, color = Color.White)
                                            HorizontalDivider(color = Color(0xFF2D2D38))
                                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                                Text("Destacados:", color = Color.White.copy(alpha = 0.7f))
                                                Text("$destacadosCount prendas", fontWeight = FontWeight.Bold, color = Color(0xFFC5A059))
                                            }
                                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                                Text("Nuevas Colecciones:", color = Color.White.copy(alpha = 0.7f))
                                                Text("$nuevosCount prendas", fontWeight = FontWeight.Bold, color = Color(0xFF10B981))
                                            }
                                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                                Text("Pedidos Activos:", color = Color.White.copy(alpha = 0.7f))
                                                Text("${pedidosApp.size} pedidos", fontWeight = FontWeight.Bold, color = Color(0xFF8B5CF6))
                                            }
                                        }
                                    }
                                }

                                if (bajoStockCount > 0) {
                                    item {
                                        Text("Reabastecimiento urgente requerido", fontWeight = FontWeight.Bold, color = Color(0xFFEF4444))
                                    }
                                    items(productos.filter { it.unidades < 5 }) { prod ->
                                        Card(
                                        shape = RoundedCornerShape(14.dp),
                                        colors = CardDefaults.cardColors(containerColor = Color(0xFF2A1B1D)),
                                        border = BorderStroke(1.dp, Color(0xFF5C2629)),
                                        modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Row(
                                            modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(14.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Column {
                                                    Text(prod.nombre, fontWeight = FontWeight.Bold, color = Color.White)
                                                    Text("Color: ${prod.color} · S/ ${"%.2f".format(prod.precio)}", fontSize = 11.sp, color = Color.White.copy(alpha = 0.7f))
                                                }
                                                Text("${prod.unidades} un.", fontWeight = FontWeight.Bold, color = Color(0xFFEF4444), fontSize = 14.sp)
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        // =====================================================
                        // 4. PESTAÑA HISTORIAL DE AUDITORÍA
                        // =====================================================
                        SeccionAdmin.Historial -> {
                            Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                text = "Auditoría de Eventos (${historial.size})",
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                                fontSize = 14.sp
                                )
                                TextButton(onClick = ::cargarDatos) {
                                    Text("Refrescar", color = Color(0xFFC5A059), fontSize = 12.sp)
                                }
                            }

                            LazyColumn(
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            contentPadding = PaddingValues(bottom = 80.dp)
                            ) {
                                items(historial, key = { "${it.id.jsonPrimitive.content}-${it.creada}" }) { evento ->
                                    val lineasCambios = remember(evento.cambios) { formatearCambios(evento.cambios) }

                                    Card(
                                    shape = RoundedCornerShape(16.dp),
                                    colors = CardDefaults.cardColors(containerColor = Color(0xFF1E1E24)),
                                    border = BorderStroke(1.dp, Color(0xFF2E2E38)),
                                    modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                            Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                BadgeEtiquetaChic(
                                                texto = evento.accion.uppercase(),
                                                color = when (evento.accion) {
                                                    "crear" -> Color(0xFF10B981)
                                                    "eliminar" -> Color(0xFFEF4444)
                                                    "actualizar_estado" -> Color(0xFF8B5CF6)
                                                    else -> Color(0xFF3B82F6)
                                                }
                                                )
                                                Text(
                                                text = evento.creada.take(19).replace('T', ' '),
                                                style = MaterialTheme.typography.bodySmall,
                                                color = Color.White.copy(alpha = 0.5f),
                                                fontSize = 11.sp
                                                )
                                            }

                                            Text(
                                            text = "${evento.modelo}: ${evento.objeto}",
                                            fontWeight = FontWeight.Bold,
                                            color = Color.White,
                                            fontSize = 13.sp
                                            )

                                            lineasCambios.forEach { linea ->
                                                Text(
                                                text = linea,
                                                fontSize = 11.sp,
                                                color = Color.White.copy(alpha = 0.7f)
                                                )
                                            }
                                        }
                                    }
                                }

                                if (historial.isEmpty()) {
                                    item {
                                        Text(
                                        text = "No hay eventos registrados en auditoría.",
                                        color = Color.White.copy(alpha = 0.5f),
                                        modifier = Modifier.padding(vertical = 24.dp)
                                        )
                                    }
                                }
                            }
                        }

                        // =====================================================
                        // 5. PESTAÑA PERFIL DE ADMINISTRADOR
                        // =====================================================
                        SeccionAdmin.Perfil -> {
                            LazyColumn(
                            verticalArrangement = Arrangement.spacedBy(14.dp),
                            contentPadding = PaddingValues(bottom = 80.dp)
                            ) {
                                item {
                                    Text(
                                    text = "Perfil del Administrador",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White
                                    )
                                }

                                item {
                                    Card(
                                    shape = RoundedCornerShape(20.dp),
                                    colors = CardDefaults.cardColors(containerColor = Color(0xFF1E1E24)),
                                    border = BorderStroke(1.dp, Color(0xFF2C2C35)),
                                    modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Surface(
                                                shape = CircleShape,
                                                color = Color(0xFFC5A059),
                                                modifier = Modifier.size(54.dp)
                                                ) {
                                                    Box(contentAlignment = Alignment.Center) {
                                                        Text("AD", fontWeight = FontWeight.Bold, color = Color.Black, fontSize = 20.sp)
                                                    }
                                                }

                                                Spacer(Modifier.width(14.dp))

                                                Column {
                                                    Text("Administrador", fontWeight = FontWeight.Bold, color = Color.White, fontSize = 18.sp)
                                                    Text("Cuenta verificada en Supabase", fontSize = 12.sp, color = Color(0xFFC5A059), fontWeight = FontWeight.SemiBold)
                                                    Text("Permisos de administración confirmados", fontSize = 11.sp, color = Color.White.copy(0.6f))
                                                }
                                            }

                                            HorizontalDivider(color = Color(0xFF2C2C35))

                                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                                Text("Estado de Credenciales:", color = Color.White.copy(0.7f), fontSize = 12.sp)
                                                Text("Sesión Activa - SuperUsuario", color = Color(0xFF10B981), fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                            }
                                        }
                                    }
                                }

                                item {
                                    Card(
                                    shape = RoundedCornerShape(20.dp),
                                    colors = CardDefaults.cardColors(containerColor = Color(0xFF1E1E24)),
                                    border = BorderStroke(1.dp, Color(0xFF2C2C35)),
                                    modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                            Text("Gestión de Acceso", fontWeight = FontWeight.Bold, color = Color.White)
                                            Text("El acceso se valida con los permisos de tu cuenta de Supabase.", fontSize = 12.sp, color = Color.White.copy(0.7f))

                                            Button(
                                            onClick = {
                                                scope.launch {
                                                    repository.cerrarSesionAdmin()
                                                    autenticado = false
                                                    alVolver()
                                                }
                                            },
                                            shape = RoundedCornerShape(14.dp),
                                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFEF4444), contentColor = Color.White),
                                            modifier = Modifier.fillMaxWidth().height(48.dp)
                                            ) {
                                                Text("Cerrar Sesión de Administrador", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Mensajes de Alerta (Error y Éxito)
                error?.let { msg ->
                    Spacer(Modifier.height(8.dp))
                    Surface(
                    color = Color(0xFF3A1A1C),
                    border = BorderStroke(1.dp, Color(0xFF7A2E33)),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                        modifier = Modifier.padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(msg, color = Color(0xFFFFA8A8), modifier = Modifier.weight(1f), fontSize = 11.sp)
                            IconButton(onClick = { error = null }, modifier = Modifier.size(18.dp)) {
                                Text("", color = Color(0xFFFFA8A8), fontWeight = FontWeight.Bold, fontSize = 11.sp)
                            }
                        }
                    }
                }

                mensajeExito?.let { msg ->
                    Spacer(Modifier.height(8.dp))
                    Surface(
                    color = Color(0xFF143324),
                    border = BorderStroke(1.dp, Color(0xFF1B6B46)),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                        modifier = Modifier.padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(msg, color = Color(0xFF6EE7B7), modifier = Modifier.weight(1f), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            IconButton(onClick = { mensajeExito = null }, modifier = Modifier.size(18.dp)) {
                                Text("", color = Color(0xFF6EE7B7), fontWeight = FontWeight.Bold, fontSize = 11.sp)
                            }
                        }
                    }
                }
            }
        }
    }

    // =========================================================================
    // DIÁLOGOS MODALES ESTILIZADOS CON SOPORTE DE IMAGEN
    // =========================================================================

    // Diálogo Editar Producto
    productoEditando?.let { producto ->
        DialogoEditarProductoEstilizado(
        producto = producto,
        alCancelar = { productoEditando = null },
        alGuardar = { edicion ->
            scope.launch {
                cargando = true
                error = null
                try {
                    repository.actualizarProducto(producto.id.jsonPrimitive.content, producto, edicion)
                    productoEditando = null
                    mensajeExito = "Producto '${edicion.nombre}' actualizado."
                    cargarDatos()
                } catch (exception: Exception) {
                    error = exception.message ?: "Error al actualizar producto."
                } finally {
                    cargando = false
                }
            }
        }
        )
    }

    // Diálogo Crear Producto
    if (mostrandoCrearProducto) {
        DialogoCrearProductoEstilizado(
        alCancelar = { mostrandoCrearProducto = false },
        alGuardar = { edicion ->
            scope.launch {
                cargando = true
                error = null
                try {
                    repository.crearProducto(edicion)
                    mostrandoCrearProducto = false
                    mensajeExito = "Producto '${edicion.nombre}' creado exitosamente."
                    cargarDatos()
                } catch (exception: Exception) {
                    error = exception.message ?: "Error al crear producto."
                } finally {
                    cargando = false
                }
            }
        }
        )
    }

    // Diálogo Eliminar Producto
    productoEliminando?.let { producto ->
        AlertDialog(
        onDismissRequest = { productoEliminando = null },
        containerColor = Color(0xFF1E1E24),
        shape = RoundedCornerShape(22.dp),
        title = { Text("¿Eliminar producto?", color = Color.White, fontWeight = FontWeight.Bold) },
        text = { Text("Se eliminará '${producto.nombre}' del catálogo de productos.", color = Color.White.copy(alpha = 0.8f)) },
        confirmButton = {
            Button(
            onClick = {
                val prod = producto
                productoEliminando = null
                scope.launch {
                    cargando = true
                    error = null
                    try {
                        repository.eliminarProducto(prod.id.jsonPrimitive.content, prod.nombre)
                        mensajeExito = "Producto '${prod.nombre}' eliminado del catálogo."
                        cargarDatos()
                    } catch (exception: Exception) {
                        error = exception.message ?: "Error al eliminar producto."
                    } finally {
                        cargando = false
                    }
                }
            },
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFEF4444), contentColor = Color.White)
            ) { Text("Eliminar", fontWeight = FontWeight.Bold) }
        },
        dismissButton = {
            TextButton(onClick = { productoEliminando = null }) {
                Text("Cancelar", color = Color.White.copy(alpha = 0.7f))
            }
        }
        )
    }

    // Diálogo Cambiar Estado de Pedido
    pedidoCambiarEstado?.let { pedido ->
        AlertDialog(
        onDismissRequest = { pedidoCambiarEstado = null },
        containerColor = Color(0xFF1E1E24),
        shape = RoundedCornerShape(24.dp),
        title = {
            Text("Actualizar Pedido ${pedido.id}", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 16.sp)
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Selecciona el nuevo estado:", color = Color.White.copy(alpha = 0.7f), fontSize = 12.sp)
                ESTADOS_PEDIDO_OPCIONES.forEach { op ->
                    val esSeleccionado = pedido.estado == op.estado
                    Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = if (esSeleccionado) Color(op.colorHex).copy(alpha = 0.25f) else Color(0xFF141418),
                    border = BorderStroke(1.dp, if (esSeleccionado) Color(op.colorHex) else Color(0xFF2C2C36)),
                    modifier = Modifier
                    .fillMaxWidth()
                    .clickable {
                        val estadoAnterior = pedido.estado
                        PedidosManager.actualizarEstadoPedido(
                        idPedido = pedido.id,
                        nuevoEstado = op.estado,
                        nuevoPaso = op.paso,
                        colorHex = op.colorHex
                        )
                        pedidoCambiarEstado = null
                        mensajeExito = "Pedido ${pedido.id} actualizado a '${op.estado}'"
                        scope.launch {
                            repository.registrarEventoCambioEstado(pedido.id, estadoAnterior, op.estado)
                            historial = repository.obtenerHistorial()
                        }
                    }
                    ) {
                        Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                            modifier = Modifier
                            .size(10.dp)
                            .clip(CircleShape)
                            .background(Color(op.colorHex))
                            )
                            Spacer(Modifier.width(10.dp))
                            Text(op.estado, fontWeight = FontWeight.Bold, color = Color.White, fontSize = 13.sp)
                        }
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = { pedidoCambiarEstado = null }) {
                Text("Cancelar", color = Color.White.copy(alpha = 0.7f))
            }
        }
        )
    }
}

// =============================================================================
// NAVBAR INFERIOR FLOTANTE DE ADMINISTRACIÓN
// =============================================================================

@Composable
private fun FlotanteBarraNavegacionAdmin(
seccionActual: SeccionAdmin,
alSeleccionarSeccion: (SeccionAdmin) -> Unit
) {
    Box(
    modifier = Modifier
    .fillMaxWidth()
    .padding(horizontal = 12.dp, vertical = 6.dp),
    contentAlignment = Alignment.Center
    ) {
        Surface(
        shape = RoundedCornerShape(32.dp),
        color = Color(0xFF141416),
        contentColor = Color.White,
        border = BorderStroke(1.dp, Color(0xFF27272A)),
        shadowElevation = 10.dp,
        modifier = Modifier.fillMaxWidth()
        ) {
            Row(
            modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
            ) {
                SeccionAdmin.entries.forEach { seccion ->
                    val estaSeleccionado = seccionActual == seccion

                    val colorFondoCapsula by animateColorAsState(
                    targetValue = if (estaSeleccionado) Color(0xFFC5A059) else Color.Transparent,
                    label = "colorFondo"
                    )

                    val colorIconoTexto by animateColorAsState(
                    targetValue = if (estaSeleccionado) Color.Black else Color.White.copy(alpha = 0.7f),
                    label = "colorContenido"
                    )

                    val escalaIcono by animateFloatAsState(
                    targetValue = if (estaSeleccionado) 1.05f else 1.0f,
                    label = "escala"
                    )

                    Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = colorFondoCapsula,
                    modifier = Modifier.clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = { alSeleccionarSeccion(seccion) }
                    )
                    ) {
                        Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                        ) {
                            Icon(
                            painter = painterResource(
                            when (seccion) {
                                SeccionAdmin.Productos -> R.drawable.ic_home
                                SeccionAdmin.Pedidos -> R.drawable.ic_orders
                                SeccionAdmin.Informes -> R.drawable.ic_ai_assistant
                                SeccionAdmin.Historial -> R.drawable.ic_orders
                                SeccionAdmin.Perfil -> R.drawable.ic_account_box
                            }
                            ),
                            contentDescription = seccion.titulo,
                            tint = colorIconoTexto,
                            modifier = Modifier
                            .size(16.dp)
                            .scale(escalaIcono)
                            )

                            if (estaSeleccionado) {
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                text = seccion.titulo,
                                color = colorIconoTexto,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

// =============================================================================
// COMPONENTES SECUNDARIOS DE UI Y TARJETAS
// =============================================================================

@Composable
private fun TarjetaProductoAdmin(
producto: ProductoSupabaseDto,
alEditar: () -> Unit,
alEliminar: () -> Unit
) {
    val productoModelo = remember(producto) { producto.aProducto(emptyMap()) }

    Card(
    shape = RoundedCornerShape(18.dp),
    colors = CardDefaults.cardColors(containerColor = Color(0xFF1E1E24)),
    border = BorderStroke(1.dp, Color(0xFF2C2C35)),
    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
    modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically
                ) {
                    ImagenPrendaFashion(
                    producto = productoModelo,
                    modifier = Modifier.size(54.dp),
                    mostrarEtiqueta = false
                    )

                    Spacer(Modifier.width(12.dp))

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                        text = producto.nombre,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        fontSize = 14.sp
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                        text = "Color: ${producto.color} · S/ ${"%.2f".format(producto.precio)}",
                        fontSize = 12.sp,
                        color = Color(0xFFC5A059),
                        fontWeight = FontWeight.SemiBold
                        )
                        Text(
                        text = "Stock disponible: ${producto.unidades} un.",
                        fontSize = 11.sp,
                        color = if (producto.unidades < 5) Color(0xFFEF4444) else Color.White.copy(alpha = 0.6f),
                        fontWeight = if (producto.unidades < 5) FontWeight.Bold else FontWeight.Normal
                        )
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Surface(
                    color = Color(0xFFC5A059),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.clickable(onClick = alEditar)
                    ) {
                        Text(
                        text = "Editar",
                        color = Color.Black,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }

                    Surface(
                    color = Color(0xFF2D1B1E),
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, Color(0xFF5C2629)),
                    modifier = Modifier.clickable(onClick = alEliminar)
                    ) {
                        Text(
                        text = "Borrar",
                        color = Color(0xFFEF4444),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                }
            }

            Spacer(Modifier.height(8.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                if (producto.esDestacado) BadgeEtiquetaChic("Destacado", Color(0xFFC68A4C))
                if (producto.esTendencia) BadgeEtiquetaChic("Tendencia", Color(0xFF3B82F6))
                if (producto.esNuevo) BadgeEtiquetaChic("Nuevo", Color(0xFF10B981))
            }
        }
    }
}

@Composable
private fun TarjetaPedidoAdmin(
pedido: Pedido,
alCambiarEstado: () -> Unit
) {
    Card(
    shape = RoundedCornerShape(18.dp),
    colors = CardDefaults.cardColors(containerColor = Color(0xFF1E1E24)),
    border = BorderStroke(1.dp, Color(0xFF2C2C35)),
    modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                    modifier = Modifier
                    .size(10.dp)
                    .clip(CircleShape)
                    .background(Color(pedido.colorEstadoHex))
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                    text = pedido.id,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    fontSize = 15.sp
                    )
                }

                Surface(
                color = Color(pedido.colorEstadoHex).copy(alpha = 0.18f),
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, Color(pedido.colorEstadoHex).copy(alpha = 0.4f))
                ) {
                    Text(
                    text = pedido.estado,
                    color = Color(pedido.colorEstadoHex),
                    fontWeight = FontWeight.Bold,
                    fontSize = 11.sp,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            Spacer(Modifier.height(6.dp))
            Text(
            text = "Fecha: ${pedido.fecha} · Total: S/ ${"%.2f".format(pedido.total)}",
            fontSize = 12.sp,
            color = Color.White.copy(alpha = 0.6f)
            )
            Text(
            text = "Productos: ${pedido.resumenProductos}",
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium,
            color = Color.White
            )

            Spacer(Modifier.height(10.dp))
            HorizontalDivider(color = Color(0xFF2C2C35))
            Spacer(Modifier.height(8.dp))

            Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End
            ) {
                Button(
                onClick = alCambiarEstado,
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                containerColor = Color(0xFFC5A059),
                contentColor = Color.Black
                )
                ) {
                    Text("Cambiar Estado ->", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun BadgeEtiquetaChic(texto: String, color: Color) {
    Surface(
    color = color.copy(alpha = 0.18f),
    border = BorderStroke(1.dp, color.copy(alpha = 0.4f)),
    shape = RoundedCornerShape(8.dp)
    ) {
        Text(
        text = texto,
        color = color,
        fontSize = 9.sp,
        fontWeight = FontWeight.Bold,
        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
        )
    }
}

@Composable
private fun TarjetaKpiChic(
titulo: String,
valor: String,
subtitulo: String,
color: Color,
modifier: Modifier = Modifier
) {
    Card(
    shape = RoundedCornerShape(18.dp),
    colors = CardDefaults.cardColors(containerColor = Color(0xFF1E1E24)),
    border = BorderStroke(1.dp, Color(0xFF2C2C35)),
    modifier = modifier
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text(titulo, fontSize = 11.sp, color = Color.White.copy(alpha = 0.6f))
            Spacer(Modifier.height(4.dp))
            Text(valor, fontSize = 18.sp, fontWeight = FontWeight.Bold, color = color)
            Spacer(Modifier.height(2.dp))
            Text(subtitulo, fontSize = 10.sp, color = Color.White.copy(alpha = 0.5f))
        }
    }
}

// =============================================================================
// FORMULARIOS MODALES EDITAR Y CREAR PRODUCTOS (CON GALERÍA E IMÁGENES)
// =============================================================================

@Composable
private fun DialogoEditarProductoEstilizado(
producto: ProductoSupabaseDto,
alCancelar: () -> Unit,
alGuardar: (ProductoEdicion) -> Unit
) {
    var nombre by remember(producto.id) { mutableStateOf(producto.nombre) }
    var descripcion by remember(producto.id) { mutableStateOf(producto.descripcion) }
    var precio by remember(producto.id) { mutableStateOf(producto.precio.toString()) }
    var unidades by remember(producto.id) { mutableStateOf(producto.unidades.toString()) }
    var color by remember(producto.id) { mutableStateOf(producto.color) }
    var imagenUrl by remember(producto.id) { mutableStateOf(producto.imagen.orEmpty()) }
    var destacado by remember(producto.id) { mutableStateOf(producto.esDestacado) }
    var tendencia by remember(producto.id) { mutableStateOf(producto.esTendencia) }
    var nuevo by remember(producto.id) { mutableStateOf(producto.esNuevo) }
    var validacion by remember(producto.id) { mutableStateOf<String?>(null) }

    val launcherGaleria = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        uri?.let { imagenUrl = it.toString() }
    }

    AlertDialog(
    onDismissRequest = alCancelar,
    containerColor = Color(0xFF1E1E24),
    shape = RoundedCornerShape(24.dp),
    title = { Text("Editar Producto", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 18.sp) },
    text = {
        LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            item {
                OutlinedTextField(
                value = nombre,
                onValueChange = { nombre = it },
                label = { Text("Nombre del producto", color = Color.White.copy(0.7f)) },
                singleLine = true,
                colors = camposAdminTextoColores(),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
                )
            }
            item {
                OutlinedTextField(
                value = descripcion,
                onValueChange = { descripcion = it },
                label = { Text("Descripción", color = Color.White.copy(0.7f)) },
                minLines = 2,
                colors = camposAdminTextoColores(),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
                )
            }
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                    value = precio,
                    onValueChange = { precio = it },
                    label = { Text("Precio S/", color = Color.White.copy(0.7f)) },
                    singleLine = true,
                    colors = camposAdminTextoColores(),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                    value = unidades,
                    onValueChange = { unidades = it },
                    label = { Text("Unidades (Stock)", color = Color.White.copy(0.7f)) },
                    singleLine = true,
                    colors = camposAdminTextoColores(),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f)
                    )
                }
            }
            item {
                OutlinedTextField(
                value = color,
                onValueChange = { color = it },
                label = { Text("Color principal", color = Color.White.copy(0.7f)) },
                singleLine = true,
                colors = camposAdminTextoColores(),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
                )
            }

            // Selección y Vista Previa de Imagen
            item {
                Text("Fotografía de la Prenda", fontWeight = FontWeight.Bold, color = Color.White, fontSize = 12.sp)
                Spacer(Modifier.height(4.dp))
                Button(
                onClick = { launcherGaleria.launch("image/*") },
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2C2C36), contentColor = Color.White),
                modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Seleccionar de Galería", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                }
            }

            item {
                OutlinedTextField(
                value = imagenUrl,
                onValueChange = { imagenUrl = it },
                label = { Text("O ingresar URL de Imagen (https://...)", color = Color.White.copy(0.7f)) },
                singleLine = true,
                colors = camposAdminTextoColores(),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
                )
            }

            if (imagenUrl.isNotBlank()) {
                item {
                    Box(
                    modifier = Modifier
                    .fillMaxWidth()
                    .height(120.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color(0xFF141418))
                    .border(BorderStroke(1.dp, Color(0xFFC5A059)), RoundedCornerShape(14.dp)),
                    contentAlignment = Alignment.Center
                    ) {
                        AsyncImage(
                        model = imagenUrl,
                        contentDescription = "Vista previa de prenda",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                        )
                        IconButton(
                        onClick = { imagenUrl = "" },
                        modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(6.dp)
                        .background(Color.Black.copy(0.7f), CircleShape)
                        .size(24.dp)
                        ) {
                            Text("", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            item { FilaCheckChic("Destacado", destacado) { destacado = it } }
            item { FilaCheckChic("Tendencia", tendencia) { tendencia = it } }
            item { FilaCheckChic("Nuevo", nuevo) { nuevo = it } }
            item { validacion?.let { Text(it, color = Color(0xFFEF4444), fontSize = 11.sp) } }
        }
    },
    confirmButton = {
        Button(
        onClick = {
            val precioNumero = precio.replace(',', '.').toDoubleOrNull()
            val stockNumero = unidades.toIntOrNull()
            if (nombre.isBlank() || precioNumero == null || precioNumero < 0 || stockNumero == null || stockNumero < 0) {
                validacion = "Ingresa datos válidos (nombre no vacío, precio >= 0 y stock >= 0)."
            } else {
                alGuardar(
                ProductoEdicion(
                nombre = nombre,
                descripcion = descripcion,
                precio = precioNumero,
                unidades = stockNumero,
                color = color,
                destacado = destacado,
                tendencia = tendencia,
                nuevo = nuevo,
                imagenUrl = imagenUrl.ifBlank { null }
                )
                )
            }
        },
        shape = RoundedCornerShape(12.dp),
        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFC5A059), contentColor = Color.Black)
        ) { Text("Guardar Cambios", fontWeight = FontWeight.Bold) }
    },
    dismissButton = {
        TextButton(onClick = alCancelar) { Text("Cancelar", color = Color.White.copy(0.7f)) }
    }
    )
}

@Composable
private fun DialogoCrearProductoEstilizado(
alCancelar: () -> Unit,
alGuardar: (ProductoEdicion) -> Unit
) {
    var nombre by remember { mutableStateOf("") }
    var descripcion by remember { mutableStateOf("") }
    var precio by remember { mutableStateOf("") }
    var unidades by remember { mutableStateOf("") }
    var color by remember { mutableStateOf("Marfil") }
    var imagenUrl by remember { mutableStateOf("") }
    var destacado by remember { mutableStateOf(false) }
    var tendencia by remember { mutableStateOf(false) }
    var nuevo by remember { mutableStateOf(true) }
    var validacion by remember { mutableStateOf<String?>(null) }

    val launcherGaleria = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        uri?.let { imagenUrl = it.toString() }
    }

    AlertDialog(
    onDismissRequest = alCancelar,
    containerColor = Color(0xFF1E1E24),
    shape = RoundedCornerShape(24.dp),
    title = { Text("Nuevo Producto", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 18.sp) },
    text = {
        LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            item {
                OutlinedTextField(
                value = nombre,
                onValueChange = { nombre = it },
                label = { Text("Nombre del producto", color = Color.White.copy(0.7f)) },
                singleLine = true,
                colors = camposAdminTextoColores(),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
                )
            }
            item {
                OutlinedTextField(
                value = descripcion,
                onValueChange = { descripcion = it },
                label = { Text("Descripción", color = Color.White.copy(0.7f)) },
                minLines = 2,
                colors = camposAdminTextoColores(),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
                )
            }
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                    value = precio,
                    onValueChange = { precio = it },
                    label = { Text("Precio S/", color = Color.White.copy(0.7f)) },
                    singleLine = true,
                    colors = camposAdminTextoColores(),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                    value = unidades,
                    onValueChange = { unidades = it },
                    label = { Text("Stock inicial", color = Color.White.copy(0.7f)) },
                    singleLine = true,
                    colors = camposAdminTextoColores(),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f)
                    )
                }
            }
            item {
                OutlinedTextField(
                value = color,
                onValueChange = { color = it },
                label = { Text("Color principal", color = Color.White.copy(0.7f)) },
                singleLine = true,
                colors = camposAdminTextoColores(),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
                )
            }

            // Selección de Fotografía de Galería o URL
            item {
                Text("Fotografía de la Prenda", fontWeight = FontWeight.Bold, color = Color.White, fontSize = 12.sp)
                Spacer(Modifier.height(4.dp))
                Button(
                onClick = { launcherGaleria.launch("image/*") },
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2C2C36), contentColor = Color.White),
                modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Seleccionar de Galería", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                }
            }

            item {
                OutlinedTextField(
                value = imagenUrl,
                onValueChange = { imagenUrl = it },
                label = { Text("O ingresar URL de Imagen (https://...)", color = Color.White.copy(0.7f)) },
                singleLine = true,
                colors = camposAdminTextoColores(),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
                )
            }

            if (imagenUrl.isNotBlank()) {
                item {
                    Box(
                    modifier = Modifier
                    .fillMaxWidth()
                    .height(120.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color(0xFF141418))
                    .border(BorderStroke(1.dp, Color(0xFFC5A059)), RoundedCornerShape(14.dp)),
                    contentAlignment = Alignment.Center
                    ) {
                        AsyncImage(
                        model = imagenUrl,
                        contentDescription = "Vista previa de prenda",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                        )
                        IconButton(
                        onClick = { imagenUrl = "" },
                        modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(6.dp)
                        .background(Color.Black.copy(0.7f), CircleShape)
                        .size(24.dp)
                        ) {
                            Text("", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            item { FilaCheckChic("Marcar como Destacado", destacado) { destacado = it } }
            item { FilaCheckChic("Marcar como Tendencia", tendencia) { tendencia = it } }
            item { FilaCheckChic("Marcar como Nuevo", nuevo) { nuevo = it } }
            item { validacion?.let { Text(it, color = Color(0xFFEF4444), fontSize = 11.sp) } }
        }
    },
    confirmButton = {
        Button(
        onClick = {
            val precioNumero = precio.replace(',', '.').toDoubleOrNull()
            val stockNumero = unidades.toIntOrNull()
            if (nombre.isBlank() || precioNumero == null || precioNumero < 0 || stockNumero == null || stockNumero < 0) {
                validacion = "Ingresa datos válidos (nombre, precio >= 0 y stock >= 0)."
            } else {
                alGuardar(
                ProductoEdicion(
                nombre = nombre,
                descripcion = descripcion,
                precio = precioNumero,
                unidades = stockNumero,
                color = color,
                destacado = destacado,
                tendencia = tendencia,
                nuevo = nuevo,
                imagenUrl = imagenUrl.ifBlank { null }
                )
                )
            }
        },
        shape = RoundedCornerShape(12.dp),
        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFC5A059), contentColor = Color.Black)
        ) { Text("Crear Producto", fontWeight = FontWeight.Bold) }
    },
    dismissButton = {
        TextButton(onClick = alCancelar) { Text("Cancelar", color = Color.White.copy(0.7f)) }
    }
    )
}

@Composable
private fun FilaCheckChic(texto: String, marcado: Boolean, alCambiar: (Boolean) -> Unit) {
    Row(
    modifier = Modifier.fillMaxWidth(),
    verticalAlignment = Alignment.CenterVertically
    ) {
        Checkbox(
        checked = marcado,
        onCheckedChange = alCambiar,
        colors = CheckboxDefaults.colors(checkedColor = Color(0xFFC5A059), uncheckedColor = Color.White.copy(0.5f))
        )
        Spacer(Modifier.width(4.dp))
        Text(texto, fontSize = 12.sp, color = Color.White.copy(alpha = 0.9f))
    }
}

@Composable
private fun camposAdminTextoColores() = OutlinedTextFieldDefaults.colors(
focusedBorderColor = Color(0xFFC5A059),
unfocusedBorderColor = Color(0xFF33333E),
focusedTextColor = Color.White,
unfocusedTextColor = Color.White,
cursorColor = Color(0xFFC5A059)
)
