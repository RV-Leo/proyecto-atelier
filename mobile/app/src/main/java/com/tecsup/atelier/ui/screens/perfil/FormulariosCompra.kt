package com.tecsup.atelier.ui.screens.perfil

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tecsup.atelier.model.DireccionEnvio
import com.tecsup.atelier.model.MetodoPago
import com.tecsup.atelier.model.TipoPago
import com.tecsup.atelier.model.ValidadorCompra

/** Muestra MM/AA a partir de los dígitos sin mover el cursor. */
private val TransformacionVencimiento = VisualTransformation { texto ->
    val d = texto.text
    val mostrado = if (d.length > 2) d.take(2) + "/" + d.drop(2) else d
    val mapa = object : OffsetMapping {
        override fun originalToTransformed(offset: Int) = if (offset > 2) offset + 1 else offset
        override fun transformedToOriginal(offset: Int) = if (offset > 3) offset - 1 else minOf(offset, d.length)
    }
    TransformedText(AnnotatedString(mostrado), mapa)
}

@Composable
private fun CampoTexto(
    valor: String,
    alCambiar: (String) -> Unit,
    etiqueta: String,
    error: String? = null,
    teclado: KeyboardType = KeyboardType.Text,
    unaLinea: Boolean = true,
    transformacion: VisualTransformation = VisualTransformation.None
) {
    OutlinedTextField(
        value = valor,
        onValueChange = alCambiar,
        label = { Text(etiqueta) },
        singleLine = unaLinea,
        visualTransformation = transformacion,
        isError = error != null,
        supportingText = error?.let { { Text(it) } },
        keyboardOptions = KeyboardOptions(keyboardType = teclado),
        modifier = Modifier.fillMaxWidth()
    )
}

/** Formulario para crear o editar una dirección de envío. */
@Composable
fun DialogoDireccion(
    inicial: DireccionEnvio?,
    nombreSugerido: String = "",
    alGuardar: (DireccionEnvio) -> Unit,
    alCancelar: () -> Unit
) {
    var alias by remember { mutableStateOf(inicial?.alias ?: "Casa") }
    var destinatario by remember { mutableStateOf(inicial?.destinatario ?: nombreSugerido) }
    var telefono by remember { mutableStateOf(inicial?.telefono.orEmpty()) }
    var direccion by remember { mutableStateOf(inicial?.direccion.orEmpty()) }
    var distrito by remember { mutableStateOf(inicial?.distrito.orEmpty()) }
    var ciudad by remember { mutableStateOf(inicial?.ciudad ?: "Lima") }
    var referencia by remember { mutableStateOf(inicial?.referencia.orEmpty()) }
    var principal by remember { mutableStateOf(inicial?.esPrincipal ?: false) }
    var intentoGuardar by remember { mutableStateOf(false) }

    val errDestinatario = if (destinatario.isBlank()) "Indica quién recibe el pedido" else null
    val errTelefono = if (!ValidadorCompra.celularPeruValido(telefono)) "Celular de 9 dígitos (empieza con 9)" else null
    val errDireccion = if (direccion.trim().length < 5) "Ingresa calle y número" else null
    val errDistrito = if (distrito.isBlank()) "Ingresa el distrito" else null
    val errCiudad = if (ciudad.isBlank()) "Ingresa la ciudad" else null
    val valido = listOf(errDestinatario, errTelefono, errDireccion, errDistrito, errCiudad).all { it == null }

    AlertDialog(
        onDismissRequest = alCancelar,
        title = { Text(if (inicial == null) "Nueva dirección" else "Editar dirección") },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier.verticalScroll(rememberScrollState())
            ) {
                CampoTexto(alias, { alias = it }, "Nombre (Casa, Oficina…)")
                CampoTexto(destinatario, { destinatario = it }, "Quién recibe", if (intentoGuardar) errDestinatario else null)
                CampoTexto(telefono, { telefono = ValidadorCompra.soloDigitos(it).take(9) }, "Celular", if (intentoGuardar) errTelefono else null, KeyboardType.Phone)
                CampoTexto(direccion, { direccion = it }, "Dirección (calle y número)", if (intentoGuardar) errDireccion else null)
                CampoTexto(distrito, { distrito = it }, "Distrito", if (intentoGuardar) errDistrito else null)
                CampoTexto(ciudad, { ciudad = it }, "Ciudad", if (intentoGuardar) errCiudad else null)
                CampoTexto(referencia, { referencia = it }, "Referencia (opcional)")
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = principal, onCheckedChange = { principal = it })
                    Text("Usar como dirección principal", fontSize = 13.sp)
                }
            }
        },
        confirmButton = {
            Button(onClick = {
                intentoGuardar = true
                if (valido) {
                    alGuardar(
                        DireccionEnvio(
                            id = inicial?.id.orEmpty(),
                            alias = alias.trim().ifBlank { "Dirección" },
                            destinatario = destinatario.trim(),
                            telefono = telefono,
                            direccion = direccion.trim(),
                            distrito = distrito.trim(),
                            ciudad = ciudad.trim(),
                            referencia = referencia.trim(),
                            esPrincipal = principal
                        )
                    )
                }
            }) { Text("Guardar") }
        },
        dismissButton = { TextButton(onClick = alCancelar) { Text("Cancelar") } }
    )
}

/** Formulario para agregar una tarjeta o una cuenta Yape/Plin. No se guarda el número completo ni el CVV. */
@Composable
fun DialogoMetodoPago(
    nombreSugerido: String = "",
    alGuardar: (MetodoPago) -> Unit,
    alCancelar: () -> Unit
) {
    var tipo by remember { mutableStateOf(TipoPago.TARJETA) }
    var numero by remember { mutableStateOf("") }
    var titular by remember { mutableStateOf(nombreSugerido) }
    var venceDigitos by remember { mutableStateOf("") }
    val vence = if (venceDigitos.length > 2) venceDigitos.take(2) + "/" + venceDigitos.drop(2) else venceDigitos
    var celular by remember { mutableStateOf("") }
    var principal by remember { mutableStateOf(false) }
    var intentoGuardar by remember { mutableStateOf(false) }

    val errNumero = if (!ValidadorCompra.luhnValido(numero)) "Número de tarjeta no válido" else null
    val errTitular = if (titular.isBlank()) "Ingresa el nombre del titular" else null
    val errVence = if (!ValidadorCompra.vencimientoValido(vence)) "Usa MM/AA y una fecha vigente" else null
    val errCelular = if (!ValidadorCompra.celularPeruValido(celular)) "Celular de 9 dígitos (empieza con 9)" else null
    val valido = if (tipo == TipoPago.TARJETA) listOf(errNumero, errTitular, errVence).all { it == null } else errCelular == null

    AlertDialog(
        onDismissRequest = alCancelar,
        title = { Text("Nuevo método de pago") },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier.verticalScroll(rememberScrollState())
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(selected = tipo == TipoPago.TARJETA, onClick = { tipo = TipoPago.TARJETA }, label = { Text("Tarjeta") })
                    FilterChip(selected = tipo == TipoPago.YAPE_PLIN, onClick = { tipo = TipoPago.YAPE_PLIN }, label = { Text("Yape / Plin") })
                }
                if (tipo == TipoPago.TARJETA) {
                    CampoTexto(numero, { numero = ValidadorCompra.soloDigitos(it).take(19) }, "Número de tarjeta", if (intentoGuardar) errNumero else null, KeyboardType.Number)
                    CampoTexto(titular, { titular = it }, "Titular", if (intentoGuardar) errTitular else null)
                    CampoTexto(
                        venceDigitos,
                        { venceDigitos = ValidadorCompra.soloDigitos(it).take(4) },
                        "Vence (MM/AA)", if (intentoGuardar) errVence else null, KeyboardType.Number,
                        transformacion = TransformacionVencimiento
                    )
                    Text(
                        "Solo guardamos la marca y los últimos 4 dígitos. Nunca almacenamos el número completo ni el CVV.",
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    CampoTexto(celular, { celular = ValidadorCompra.soloDigitos(it).take(9) }, "Celular de Yape / Plin", if (intentoGuardar) errCelular else null, KeyboardType.Phone)
                }
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 4.dp)) {
                    Checkbox(checked = principal, onCheckedChange = { principal = it })
                    Text("Usar como método principal", fontSize = 13.sp)
                }
            }
        },
        confirmButton = {
            Button(onClick = {
                intentoGuardar = true
                if (!valido) return@Button
                val metodo = if (tipo == TipoPago.TARJETA) {
                    val marca = ValidadorCompra.marcaTarjeta(numero)
                    MetodoPago(
                        id = "",
                        tipo = TipoPago.TARJETA,
                        titulo = marca,
                        detalle = "$marca •••• ${numero.takeLast(4)}",
                        titular = titular.trim(),
                        vence = vence,
                        esPrincipal = principal
                    )
                } else {
                    MetodoPago(
                        id = "",
                        tipo = TipoPago.YAPE_PLIN,
                        titulo = "Yape / Plin",
                        detalle = "Celular ••• ••• ${celular.takeLast(3)}",
                        esPrincipal = principal
                    )
                }
                alGuardar(metodo)
            }) { Text("Guardar") }
        },
        dismissButton = { TextButton(onClick = alCancelar) { Text("Cancelar") } }
    )
}
