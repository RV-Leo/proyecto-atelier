package com.tecsup.atelier.ui.screens.auth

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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tecsup.atelier.R
import com.tecsup.atelier.ui.theme.AtelierTheme

private enum class ModoAuth(val titulo: String) {
    Login("Iniciar Sesión"),
    Register("Registrarse")
}

@Composable
fun LoginScreen(
    alIniciarSesionExitosoAdmin: () -> Unit = {},
    alIniciarSesionExitosoCliente: () -> Unit = {}
) {
    var modoAuth by remember { mutableStateOf(ModoAuth.Login) }

    // Campos Iniciar Sesión
    var usuarioLogin by remember { mutableStateOf("") }
    var passwordLogin by remember { mutableStateOf("") }
    var contrasenaVisibleLogin by remember { mutableStateOf(false) }

    // Campos Registrarse (Sign Up)
    var nombreRegister by remember { mutableStateOf("") }
    var emailRegister by remember { mutableStateOf("") }
    var passwordRegister by remember { mutableStateOf("") }
    var confirmPasswordRegister by remember { mutableStateOf("") }
    var contrasenaVisibleRegister by remember { mutableStateOf(false) }

    var mensajeError by remember { mutableStateOf<String?>(null) }
    var mensajeExito by remember { mutableStateOf<String?>(null) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(Color(0xFF141416), Color(0xFF1B1B1F), Color(0xFF0F0F11))
                )
            )
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // 1. Cabecera Editorial Atelier
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.padding(top = 16.dp)
            ) {
                Text(
                    text = "A T E L I E R",
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Black,
                    letterSpacing = 4.sp,
                    color = Color.White
                )

                Spacer(modifier = Modifier.height(4.dp))

                Surface(
                    color = Color(0xFFC5A059),
                    shape = RoundedCornerShape(4.dp)
                ) {
                    Text(
                        text = "HAUTE COUTURE PERU",
                        fontSize = 8.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.Black,
                        letterSpacing = 1.5.sp,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            // 2. Tarjeta Principal de Formulario (Login / Register)
            Card(
                shape = RoundedCornerShape(26.dp),
                colors = CardDefaults.cardColors(containerColor = Color(0xFF1F1F24)),
                elevation = CardDefaults.cardElevation(defaultElevation = 8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    // Pestañas de Cambio Modo
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(Color(0xFF141416))
                            .padding(4.dp)
                    ) {
                        ModoAuth.entries.forEach { modo ->
                            val seleccionado = modoAuth == modo
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = if (seleccionado) Color(0xFFC5A059) else Color.Transparent,
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable {
                                        modoAuth = modo
                                        mensajeError = null
                                        mensajeExito = null
                                    }
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier.padding(vertical = 10.dp)
                                ) {
                                    Text(
                                        text = modo.titulo,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (seleccionado) Color.Black else Color.White.copy(alpha = 0.7f)
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(20.dp))

                    if (modoAuth == ModoAuth.Login) {
                        // =====================================================
                        // FORMULARIO: INICIAR SESIÓN (LOGIN)
                        // =====================================================
                        Text(
                            text = "Bienvenido a Atelier",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                        Text(
                            text = "Ingresa tus credenciales para continuar",
                            fontSize = 12.sp,
                            color = Color.White.copy(alpha = 0.6f)
                        )

                        Spacer(modifier = Modifier.height(16.dp))

                        // Campo Usuario / Email
                        OutlinedTextField(
                            value = usuarioLogin,
                            onValueChange = {
                                usuarioLogin = it
                                mensajeError = null
                            },
                            label = { Text("Usuario / Correo", color = Color.White.copy(alpha = 0.7f)) },
                            placeholder = { Text("Ej: ADMIN123 o cliente@atelier.com", color = Color.White.copy(alpha = 0.4f)) },
                            singleLine = true,
                            colors = camposTextoColores(),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        )

                        Spacer(modifier = Modifier.height(12.dp))

                        // Campo Contraseña
                        OutlinedTextField(
                            value = passwordLogin,
                            onValueChange = {
                                passwordLogin = it
                                mensajeError = null
                            },
                            label = { Text("Contraseña", color = Color.White.copy(alpha = 0.7f)) },
                            placeholder = { Text("Ej: admin123", color = Color.White.copy(alpha = 0.4f)) },
                            singleLine = true,
                            visualTransformation = if (contrasenaVisibleLogin) VisualTransformation.None else PasswordVisualTransformation(),
                            trailingIcon = {
                                TextButton(onClick = { contrasenaVisibleLogin = !contrasenaVisibleLogin }) {
                                    Text(
                                        if (contrasenaVisibleLogin) "Ocultar" else "Ver",
                                        fontSize = 11.sp,
                                        color = Color(0xFFC5A059),
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            },
                            colors = camposTextoColores(),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        )

                        Spacer(modifier = Modifier.height(10.dp))

                        // Indicador de Credenciales de Prueba Admin
                        Surface(
                            color = Color(0xFFC5A059).copy(alpha = 0.15f),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(10.dp)) {
                                Text(
                                    text = "💡 Credenciales de Prueba Administrador:",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFFC5A059)
                                )
                                Text(
                                    text = "Usuario: ADMIN123 · Contraseña: admin123",
                                    fontSize = 11.sp,
                                    color = Color.White.copy(alpha = 0.9f)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(18.dp))

                        // Botón Entrar
                        Button(
                            onClick = {
                                val userTrim = usuarioLogin.trim()
                                val passTrim = passwordLogin.trim()

                                if (userTrim.isEmpty() || passTrim.isEmpty()) {
                                    mensajeError = "Por favor ingresa usuario y contraseña."
                                    return@Button
                                }

                                // Validación Admin: ADMIN123 / admin123 (insensible a mayúsculas en usuario)
                                if (userTrim.equals("ADMIN123", ignoreCase = true) && passTrim == "admin123") {
                                    alIniciarSesionExitosoAdmin()
                                } else {
                                    // Validación Cliente
                                    alIniciarSesionExitosoCliente()
                                }
                            },
                            shape = RoundedCornerShape(16.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color(0xFFC5A059),
                                contentColor = Color.Black
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                        ) {
                            Text(
                                text = "INICIAR SESIÓN ➔",
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp,
                                letterSpacing = 1.sp
                            )
                        }
                    } else {
                        // =====================================================
                        // FORMULARIO: REGISTRARSE (SIGN UP)
                        // =====================================================
                        Text(
                            text = "Crear Cuenta de Cliente",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                        Text(
                            text = "Únete a la experiencia de moda Atelier",
                            fontSize = 12.sp,
                            color = Color.White.copy(alpha = 0.6f)
                        )

                        Spacer(modifier = Modifier.height(16.dp))

                        OutlinedTextField(
                            value = nombreRegister,
                            onValueChange = { nombreRegister = it; mensajeError = null },
                            label = { Text("Nombre Completo", color = Color.White.copy(alpha = 0.7f)) },
                            singleLine = true,
                            colors = camposTextoColores(),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        )

                        Spacer(modifier = Modifier.height(10.dp))

                        OutlinedTextField(
                            value = emailRegister,
                            onValueChange = { emailRegister = it; mensajeError = null },
                            label = { Text("Correo Electrónico", color = Color.White.copy(alpha = 0.7f)) },
                            singleLine = true,
                            colors = camposTextoColores(),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        )

                        Spacer(modifier = Modifier.height(10.dp))

                        OutlinedTextField(
                            value = passwordRegister,
                            onValueChange = { passwordRegister = it; mensajeError = null },
                            label = { Text("Contraseña", color = Color.White.copy(alpha = 0.7f)) },
                            singleLine = true,
                            visualTransformation = if (contrasenaVisibleRegister) VisualTransformation.None else PasswordVisualTransformation(),
                            trailingIcon = {
                                TextButton(onClick = { contrasenaVisibleRegister = !contrasenaVisibleRegister }) {
                                    Text(
                                        if (contrasenaVisibleRegister) "Ocultar" else "Ver",
                                        fontSize = 11.sp,
                                        color = Color(0xFFC5A059),
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            },
                            colors = camposTextoColores(),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        )

                        Spacer(modifier = Modifier.height(10.dp))

                        OutlinedTextField(
                            value = confirmPasswordRegister,
                            onValueChange = { confirmPasswordRegister = it; mensajeError = null },
                            label = { Text("Confirmar Contraseña", color = Color.White.copy(alpha = 0.7f)) },
                            singleLine = true,
                            visualTransformation = PasswordVisualTransformation(),
                            colors = camposTextoColores(),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        )

                        Spacer(modifier = Modifier.height(18.dp))

                        Button(
                            onClick = {
                                if (nombreRegister.isBlank() || emailRegister.isBlank() || passwordRegister.isBlank()) {
                                    mensajeError = "Completa todos los campos para registrarte."
                                } else if (passwordRegister != confirmPasswordRegister) {
                                    mensajeError = "Las contraseñas no coinciden."
                                } else {
                                    alIniciarSesionExitosoCliente()
                                }
                            },
                            shape = RoundedCornerShape(16.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color(0xFFC5A059),
                                contentColor = Color.Black
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                        ) {
                            Text(
                                text = "CREAR CUENTA E INGRESAR ➔",
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp,
                                letterSpacing = 1.sp
                            )
                        }
                    }

                    // Mensaje de Error
                    mensajeError?.let { err ->
                        Spacer(modifier = Modifier.height(12.dp))
                        Surface(
                            color = MaterialTheme.colorScheme.errorContainer,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = err,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                fontSize = 12.sp,
                                modifier = Modifier.padding(10.dp),
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            // 3. Opción de Ingreso Rápido como Invitado
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = "Explorar Boutique como Cliente Invitado",
                    fontSize = 12.sp,
                    color = Color(0xFFC5A059),
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier
                        .clickable(onClick = alIniciarSesionExitosoCliente)
                        .padding(8.dp)
                )

                Spacer(modifier = Modifier.height(4.dp))

                Text(
                    text = "🇵🇪 100% ALGODÓN PIMA PERUANO DE HAUTE COUTURE",
                    fontSize = 9.sp,
                    color = Color.White.copy(alpha = 0.4f),
                    letterSpacing = 1.sp
                )
            }
        }
    }
}

@Composable
private fun camposTextoColores() = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = Color(0xFFC5A059),
    unfocusedBorderColor = Color(0xFF33333A),
    focusedTextColor = Color.White,
    unfocusedTextColor = Color.White,
    cursorColor = Color(0xFFC5A059)
)

@Preview(showBackground = true)
@Composable
fun LoginScreenPreview() {
    AtelierTheme {
        LoginScreen()
    }
}
