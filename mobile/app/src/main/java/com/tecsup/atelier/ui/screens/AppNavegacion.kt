package com.tecsup.atelier.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tecsup.atelier.model.Producto
import com.tecsup.atelier.data.auth.UsuarioSesion
import com.tecsup.atelier.data.repository.AuthRepositoryImpl
import com.tecsup.atelier.data.repository.AdminRepository
import com.tecsup.atelier.ui.navigation.Rutas
import com.tecsup.atelier.ui.screens.auth.LoginScreen
import com.tecsup.atelier.ui.screens.admin.AdminScreen
import com.tecsup.atelier.ui.screens.carrito.CarritoScreen
import com.tecsup.atelier.ui.screens.carrito.ConfirmacionPedidoScreen
import com.tecsup.atelier.ui.screens.detalle.DetalleProductoScreen
import com.tecsup.atelier.ui.screens.ia.AiAssistantScreen
import com.tecsup.atelier.ui.screens.inicio.HomeScreen
import com.tecsup.atelier.ui.screens.pedido.OrdersScreen
import com.tecsup.atelier.ui.screens.pedido.RastrearPedidoScreen
import com.tecsup.atelier.ui.screens.perfil.DireccionesScreen
import com.tecsup.atelier.ui.screens.perfil.FavoritosScreen
import com.tecsup.atelier.ui.screens.perfil.MetodosPagoScreen
import com.tecsup.atelier.ui.screens.perfil.ProfileScreen
import com.tecsup.atelier.ui.modelo.CarritoManager
import com.tecsup.atelier.ui.theme.AtelierTheme
import kotlinx.coroutines.launch

@Composable
fun AppNavegacion() {
    val authRepository = remember { AuthRepositoryImpl() }
    val adminRepository = remember { AdminRepository() }
    val scope = rememberCoroutineScope()
    var usuarioAutenticado by remember { mutableStateOf(authRepository.usuarioActual.value) }
    var esModoOscuro by rememberSaveable { mutableStateOf(false) }
    val requiereRevalidarAdmin = usuarioAutenticado?.esAdmin == true
    var mostrandoLogin by rememberSaveable { mutableStateOf(usuarioAutenticado == null || requiereRevalidarAdmin) }
    var mostrandoAdmin by rememberSaveable { mutableStateOf(false) }
    var rutaActual by rememberSaveable { mutableStateOf(Rutas.Inicio.ruta) }
    var productoSeleccionado by remember { mutableStateOf<Producto?>(null) }
    var idPedidoRastreoSeleccionado by remember { mutableStateOf<String?>(null) }
    var mostrandoCarrito by remember { mutableStateOf(false) }
    var mostrandoCheckout by remember { mutableStateOf(false) }
    var subPantallaPerfil by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(authRepository) {
        runCatching { authRepository.restaurarSesion() }
        usuarioAutenticado = authRepository.usuarioActual.value
        mostrandoLogin = usuarioAutenticado == null || usuarioAutenticado?.esAdmin == true
    }

    AtelierTheme(darkTheme = esModoOscuro) {
        if (mostrandoLogin) {
            LoginScreen(
            authRepository = authRepository,
            alIniciarSesionExitosoAdmin = { email, password ->
                // El usuario inicia sesión en Supabase y el panel verifica app_metadata.role.
                adminRepository.iniciarSesionAdmin(email, password)
                usuarioAutenticado = authRepository.usuarioActual.value
                mostrandoLogin = false
                mostrandoAdmin = true
            },
            alIniciarSesionExitosoCliente = {
                usuarioAutenticado = authRepository.usuarioActual.value
                mostrandoLogin = false
                mostrandoAdmin = false
                rutaActual = Rutas.Inicio.ruta
            }
            )
        } else {
            Scaffold(
            modifier = Modifier.fillMaxSize(),
            bottomBar = {
                // Ocultar la barra flotante al estar en vista de Detalle, Carrito, Checkout o Rastreo
                if (productoSeleccionado == null && idPedidoRastreoSeleccionado == null && !mostrandoCarrito && !mostrandoCheckout && !mostrandoAdmin && subPantallaPerfil == null) {
                    FlotanteBarraNavegacion(
                    rutaActual = rutaActual,
                    alSeleccionarRuta = { rutaActual = it }
                    )
                }
            }
            ) { innerPadding ->
                Box(modifier = Modifier.padding(innerPadding)) {
                    when {
                        mostrandoAdmin -> AdminScreen(
                        autenticadoInicial = true,
                        adminEmailInicial = usuarioAutenticado?.email,
                        alVolver = {
                            scope.launch {
                                adminRepository.cerrarSesionAdmin()
                                if (usuarioAutenticado?.esAdmin == true) {
                                    authRepository.cerrarSesion()
                                    usuarioAutenticado = null
                                    mostrandoLogin = true
                                }
                                mostrandoAdmin = false
                            }
                        }
                        )
                        mostrandoCheckout -> {
                            ConfirmacionPedidoScreen(
                            alVolver = { mostrandoCheckout = false },
                            alCompletarPedido = {
                                mostrandoCheckout = false
                                mostrandoCarrito = false
                                rutaActual = Rutas.Pedido.ruta
                            }
                            )
                        }
                        mostrandoCarrito -> {
                            CarritoScreen(
                            alVolver = { mostrandoCarrito = false },
                            alIrAPagar = {
                                mostrandoCheckout = true
                            }
                            )
                        }
                        productoSeleccionado != null -> {
                            DetalleProductoScreen(
                            producto = productoSeleccionado!!,
                            alVolver = { productoSeleccionado = null },
                            alAgregarAlCarrito = {
                                productoSeleccionado = null
                                mostrandoCarrito = true
                            }
                            )
                        }
                        subPantallaPerfil == "favoritos" -> FavoritosScreen(
                        alVolver = { subPantallaPerfil = null },
                        alSeleccionarProducto = { productoSeleccionado = it }
                        )
                        subPantallaPerfil == "direcciones" -> DireccionesScreen(
                        alVolver = { subPantallaPerfil = null },
                        nombreUsuario = usuarioAutenticado?.nombre.orEmpty()
                        )
                        subPantallaPerfil == "pagos" -> MetodosPagoScreen(
                        alVolver = { subPantallaPerfil = null },
                        nombreUsuario = usuarioAutenticado?.nombre.orEmpty()
                        )
                        idPedidoRastreoSeleccionado != null -> {
                            RastrearPedidoScreen(
                            idPedido = idPedidoRastreoSeleccionado!!,
                            alVolver = { idPedidoRastreoSeleccionado = null }
                            )
                        }
                        else -> {
                            when (rutaActual) {
                                Rutas.Inicio.ruta -> HomeScreen(
                                alSeleccionarProducto = { producto ->
                                    productoSeleccionado = producto
                                },
                                alAbrirCarrito = {
                                    mostrandoCarrito = true
                                },
                                alAbrirPerfil = {
                                    rutaActual = Rutas.Perfil.ruta
                                },
                                alAbrirIaAssistant = {
                                    rutaActual = Rutas.IA.ruta
                                }
                                )
                                Rutas.Pedido.ruta -> OrdersScreen(
                                alSeleccionarRastrear = { idPedido ->
                                    idPedidoRastreoSeleccionado = idPedido
                                },
                                alVolverAComprar = { pedido ->
                                    pedido.items.forEach { item ->
                                        CarritoManager.agregarProducto(item.producto, item.talla, item.cantidad)
                                    }
                                    rutaActual = Rutas.Inicio.ruta
                                    mostrandoCarrito = true
                                }
                                )
                                Rutas.IA.ruta -> AiAssistantScreen()
                                Rutas.Perfil.ruta -> ProfileScreen(
                                esModoOscuro = esModoOscuro,
                                alAlternarModoOscuro = { esModoOscuro = it },
                                alAbrirLogin = {
                                    scope.launch {
                                        authRepository.cerrarSesion()
                                        usuarioAutenticado = null
                                        mostrandoLogin = true
                                    }
                                },
                            alAbrirAdmin = {
                                mostrandoAdmin = false
                                mostrandoLogin = true
                            },
                                alAbrirFavoritos = { subPantallaPerfil = "favoritos" },
                                alAbrirDirecciones = { subPantallaPerfil = "direcciones" },
                                alAbrirPagos = { subPantallaPerfil = "pagos" },
                                usuarioAutenticado = usuarioAutenticado
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FlotanteBarraNavegacion(
rutaActual: String,
alSeleccionarRuta: (String) -> Unit
) {
    Box(
    modifier = Modifier
    .fillMaxWidth()
    .padding(horizontal = 16.dp, vertical = 12.dp),
    contentAlignment = Alignment.Center
    ) {
        Surface(
        shape = RoundedCornerShape(32.dp),
        color = Color(0xFF141416), // Color Negro Obsidiana Consistente Chic
        contentColor = Color.White,
        border = BorderStroke(1.dp, Color(0xFF27272A)),
        shadowElevation = 10.dp,
        modifier = Modifier.fillMaxWidth()
        ) {
            Row(
            modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
            ) {
                Rutas.items().forEach { destino ->
                    val estaSeleccionado = rutaActual == destino.ruta

                    val colorFondoCapsula by animateColorAsState(
                    targetValue = if (estaSeleccionado) Color.White else Color.Transparent,
                    label = "colorFondo"
                    )

                    val colorIconoTexto by animateColorAsState(
                    targetValue = if (estaSeleccionado) Color(0xFF141416) else Color.White.copy(alpha = 0.7f),
                    label = "colorContenido"
                    )

                    val escalaIcono by animateFloatAsState(
                    targetValue = if (estaSeleccionado) 1.08f else 1.0f,
                    label = "escala"
                    )

                    Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = colorFondoCapsula,
                    modifier = Modifier
                    .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = { alSeleccionarRuta(destino.ruta) }
                    )
                    ) {
                        Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                        ) {
                            Icon(
                            painter = painterResource(destino.icono),
                            contentDescription = destino.titulo,
                            tint = colorIconoTexto,
                            modifier = Modifier
                            .size(20.dp)
                            .scale(escalaIcono)
                            )

                            if (estaSeleccionado) {
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                text = destino.titulo,
                                color = colorIconoTexto,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                                )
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
fun AppNavegacionPreview() {
    AtelierTheme {
        AppNavegacion()
    }
}
