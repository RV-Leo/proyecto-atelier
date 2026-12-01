package com.tecsup.atelier.ui.screens.perfil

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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.tecsup.atelier.ui.theme.AtelierTheme
import com.tecsup.atelier.viewmodel.ProfileViewModel
import com.tecsup.atelier.data.auth.UsuarioSesion

data class OpcionPerfil(
val titulo: String,
val subtitulo: String
)

val opcionesPerfil = listOf(
OpcionPerfil("Mis Tallas", "Guarda tus medidas para recomendaciones personalizadas"),
OpcionPerfil("Direcciones de Envío", "Administra tus lugares de entrega"),
OpcionPerfil("Métodos de Pago", "Tarjetas y formas de pago guardadas"),
OpcionPerfil("Notificaciones VIP", "Novedades y lanzamientos exclusivos"),
OpcionPerfil("Centro de Ayuda", "Soporte técnico y preguntas frecuentes")
)

@Composable
fun ProfileScreen(
modifier: Modifier = Modifier,
viewModel: ProfileViewModel = viewModel(),
esModoOscuro: Boolean = false,
alAlternarModoOscuro: (Boolean) -> Unit = {},
alAbrirLogin: () -> Unit = {},
alAbrirAdmin: () -> Unit = {},
alAbrirFavoritos: () -> Unit = {},
alAbrirDirecciones: () -> Unit = {},
alAbrirPagos: () -> Unit = {},
usuarioAutenticado: UsuarioSesion? = null
) {
    val uiState by viewModel.uiState.collectAsState()

    var mostrandoDialogoEditarDatos by remember { mutableStateOf(false) }
    var mostrandoDialogoCambiarPass by remember { mutableStateOf(false) }
    var mensajeConfirmacion by remember { mutableStateOf<String?>(null) }

    Column(
    modifier = modifier
    .fillMaxSize()
    .background(MaterialTheme.colorScheme.background)
    .verticalScroll(rememberScrollState())
    .padding(horizontal = 18.dp, vertical = 18.dp)
    .padding(bottom = 92.dp),
    verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        Column {
            Text(
            text = "Mi Cuenta",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onBackground
            )
            Text(
            text = "Perfil, seguridad y preferencias",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        // Tarjeta de Usuario con opción de Editar Datos
        Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        modifier = Modifier.fillMaxWidth()
        ) {
            Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(52.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                            text = "AT",
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimary
                            )
                        }
                    }
                    Column(modifier = Modifier.padding(start = 14.dp)) {
                        Text(
                        text = usuarioAutenticado?.nombre?.takeIf { it.isNotBlank() } ?: "Cliente Atelier",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                        text = usuarioAutenticado?.email?.takeIf { it.isNotBlank() } ?: "Sesión de invitado",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                TextButton(onClick = { mostrandoDialogoEditarDatos = true }) {
                    Text("Editar", fontWeight = FontWeight.Bold)
                }
            }
        }

        // Mis compras: favoritos, direcciones y pagos
        val favoritosGuardados by com.tecsup.atelier.ui.modelo.FavoritosManager.favoritos.collectAsState()
        val direccionesGuardadas by com.tecsup.atelier.ui.modelo.DireccionesManager.direcciones.collectAsState()
        val metodosGuardados by com.tecsup.atelier.ui.modelo.MetodosPagoManager.metodos.collectAsState()
        Column {
            Text(
            text = "Mis Compras",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(bottom = 8.dp)
            )
            Card(
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
            modifier = Modifier.fillMaxWidth()
            ) {
                Column {
                    FilaOpcionPerfil("Mis Favoritos", if (favoritosGuardados.isEmpty()) "Guarda las prendas que te gustan" else "${favoritosGuardados.size} prenda(s) guardada(s)", alAbrirFavoritos)
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    FilaOpcionPerfil("Direcciones de Envío", if (direccionesGuardadas.isEmpty()) "Agrega dónde recibir tus pedidos" else "${direccionesGuardadas.size} dirección(es) guardada(s)", alAbrirDirecciones)
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    FilaOpcionPerfil("Métodos de Pago", if (metodosGuardados.isEmpty()) "Tarjetas, Yape / Plin y contraentrega" else "${metodosGuardados.size} método(s) guardado(s)", alAbrirPagos)
                }
            }
        }

        // Sección Seguridad del Cliente
        Column {
            Text(
            text = "Seguridad",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(bottom = 8.dp)
            )

            Card(
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
            modifier = Modifier.fillMaxWidth()
            ) {
                Column {
                    Row(
                    modifier = Modifier
                    .fillMaxWidth()
                    .clickable { mostrandoDialogoCambiarPass = true }
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text("Cambiar Contraseña", fontWeight = FontWeight.Medium)
                            Text("Actualiza tus credenciales de acceso", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Text(" ", fontSize = 14.sp)
                    }

                    if (usuarioAutenticado?.esAdmin == true) {
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        Row(
                        modifier = Modifier
                        .fillMaxWidth()
                        .clickable { alAbrirAdmin() }
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column {
                                Text("Acceso de Administrador", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                                Text("Verificar permisos de administrador", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            }
        }

        // Sección Preferencias
        Column {
            Text(
            text = "Preferencias",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(bottom = 8.dp)
            )

            Card(
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
            modifier = Modifier.fillMaxWidth()
            ) {
                Column {
                    Row(
                    modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text("Modo Oscuro", fontWeight = FontWeight.Medium)
                            Text("Alternar tema visual de la boutique", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Switch(
                        checked = esModoOscuro,
                        onCheckedChange = { activo ->
                            viewModel.alternarModoOscuro(activo)
                            alAlternarModoOscuro(activo)
                        }
                        )
                    }
                }
            }
        }

        mensajeConfirmacion?.let { msg ->
            Surface(
            color = Color(0xFF10B981).copy(alpha = 0.15f),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                text = msg,
                color = Color(0xFF047857),
                fontWeight = FontWeight.Bold,
                fontSize = 12.sp,
                modifier = Modifier.padding(12.dp)
                )
            }
        }

        OutlinedButton(
        onClick = alAbrirLogin,
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.fillMaxWidth()
        ) {
            Text("Cerrar Sesión", modifier = Modifier.padding(vertical = 4.dp))
        }
    }

    // Diálogo Editar Datos
    if (mostrandoDialogoEditarDatos) {
        var nombreEdit by remember { mutableStateOf(usuarioAutenticado?.nombre.orEmpty()) }
        var emailEdit by remember { mutableStateOf(usuarioAutenticado?.email.orEmpty()) }

        AlertDialog(
        onDismissRequest = { mostrandoDialogoEditarDatos = false },
        title = { Text("Editar Mis Datos") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                value = nombreEdit,
                onValueChange = { nombreEdit = it },
                label = { Text("Nombre Completo") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                value = emailEdit,
                onValueChange = { emailEdit = it },
                label = { Text("Correo Electrónico") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(onClick = {
                mostrandoDialogoEditarDatos = false
                mensajeConfirmacion = "Datos personales actualizados correctamente."
            }) { Text("Guardar") }
        },
        dismissButton = {
            TextButton(onClick = { mostrandoDialogoEditarDatos = false }) { Text("Cancelar") }
        }
        )
    }

    // Diálogo Cambiar Contraseña
    if (mostrandoDialogoCambiarPass) {
        var passActual by remember { mutableStateOf("") }
        var passNueva by remember { mutableStateOf("") }
        var passConfirmar by remember { mutableStateOf("") }
        var errorPass by remember { mutableStateOf<String?>(null) }

        AlertDialog(
        onDismissRequest = { mostrandoDialogoCambiarPass = false },
        title = { Text("Cambiar Contraseña") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                value = passActual,
                onValueChange = { passActual = it; errorPass = null },
                label = { Text("Contraseña Actual") },
                singleLine = true,
                visualTransformation = PasswordVisualTransformation(),
                modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                value = passNueva,
                onValueChange = { passNueva = it; errorPass = null },
                label = { Text("Nueva Contraseña") },
                singleLine = true,
                visualTransformation = PasswordVisualTransformation(),
                modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                value = passConfirmar,
                onValueChange = { passConfirmar = it; errorPass = null },
                label = { Text("Confirmar Nueva Contraseña") },
                singleLine = true,
                visualTransformation = PasswordVisualTransformation(),
                modifier = Modifier.fillMaxWidth()
                )
                errorPass?.let { Text(it, color = MaterialTheme.colorScheme.error, fontSize = 11.sp) }
            }
        },
        confirmButton = {
            Button(onClick = {
                if (passActual.isBlank() || passNueva.isBlank()) {
                    errorPass = "Ingresa tu contraseña actual y la nueva."
                } else if (passNueva != passConfirmar) {
                    errorPass = "Las contraseñas no coinciden."
                } else {
                    mostrandoDialogoCambiarPass = false
                    mensajeConfirmacion = "Contraseña cambiada exitosamente."
                }
            }) { Text("Actualizar") }
        },
        dismissButton = {
            TextButton(onClick = { mostrandoDialogoCambiarPass = false }) { Text("Cancelar") }
        }
        )
    }
}

@Composable
private fun FilaOpcionPerfil(titulo: String, subtitulo: String, alPulsar: () -> Unit) {
    Row(
    modifier = Modifier
    .fillMaxWidth()
    .clickable(onClick = alPulsar)
    .padding(horizontal = 16.dp, vertical = 14.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(titulo, fontWeight = FontWeight.Medium)
            Text(subtitulo, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Text("›", fontSize = 20.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Preview(showBackground = true)
@Composable
fun ProfileScreenPreview() {
    AtelierTheme { ProfileScreen() }
}
