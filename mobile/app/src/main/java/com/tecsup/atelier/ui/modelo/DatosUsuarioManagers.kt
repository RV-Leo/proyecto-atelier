package com.tecsup.atelier.ui.modelo

import android.content.Context
import android.content.SharedPreferences
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import com.tecsup.atelier.model.DireccionEnvio
import com.tecsup.atelier.model.MetodoPago
import com.tecsup.atelier.model.Producto
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.util.UUID

private const val PREFS_DATOS = "atelier_datos_usuario"

/** Lista persistida en SharedPreferences como JSON (mismo enfoque que PedidosManager). */
private class ListaPersistente<T>(private val clave: String, private val tipo: java.lang.reflect.Type) {
    private val gson = Gson()
    private val estado = MutableStateFlow<List<T>>(emptyList())
    private var prefs: SharedPreferences? = null
    val flujo: StateFlow<List<T>> = estado.asStateFlow()

    fun inicializar(context: Context) {
        synchronized(this) {
            if (prefs != null) return
            prefs = context.applicationContext.getSharedPreferences(PREFS_DATOS, Context.MODE_PRIVATE)
            estado.value = runCatching { prefs?.getString(clave, null)?.let { gson.fromJson<List<T>>(it, tipo) } }
                .getOrNull().orEmpty()
        }
    }

    fun actualizar(transformar: (List<T>) -> List<T>) {
        estado.update(transformar)
        prefs?.edit()?.putString(clave, gson.toJson(estado.value, tipo))?.apply()
    }
}

object FavoritosManager {
    private val lista = ListaPersistente<Producto>("favoritos", object : TypeToken<List<Producto>>() {}.type)
    val favoritos: StateFlow<List<Producto>> = lista.flujo

    fun inicializar(context: Context) = lista.inicializar(context)
    fun esFavorito(idProducto: String): Boolean = favoritos.value.any { it.id == idProducto }

    /** Devuelve true si tras la llamada el producto quedó como favorito. */
    fun alternar(producto: Producto): Boolean {
        val eraFavorito = esFavorito(producto.id)
        lista.actualizar { actual ->
            if (eraFavorito) actual.filterNot { it.id == producto.id } else listOf(producto) + actual
        }
        return !eraFavorito
    }

    fun quitar(idProducto: String) = lista.actualizar { l -> l.filterNot { it.id == idProducto } }
}

object DireccionesManager {
    private val lista = ListaPersistente<DireccionEnvio>("direcciones", object : TypeToken<List<DireccionEnvio>>() {}.type)
    val direcciones: StateFlow<List<DireccionEnvio>> = lista.flujo

    fun inicializar(context: Context) = lista.inicializar(context)
    fun principal(): DireccionEnvio? = direcciones.value.firstOrNull { it.esPrincipal } ?: direcciones.value.firstOrNull()

    /** Crea (id vacío) o actualiza. La primera dirección siempre queda como principal. Devuelve el id. */
    fun guardar(direccion: DireccionEnvio): String {
        val id = direccion.id.ifBlank { UUID.randomUUID().toString() }
        lista.actualizar { actual ->
            val nueva = direccion.copy(id = id, esPrincipal = direccion.esPrincipal || actual.none { it.id != id })
            val sinEsta = actual.filterNot { it.id == id }
            val base = if (nueva.esPrincipal) sinEsta.map { it.copy(esPrincipal = false) } else sinEsta
            (base + nueva).sortedBy { !it.esPrincipal }
        }
        return id
    }

    fun eliminar(id: String) = lista.actualizar { actual ->
        val resto = actual.filterNot { it.id == id }
        if (resto.isNotEmpty() && resto.none { it.esPrincipal }) {
            resto.mapIndexed { i, d -> if (i == 0) d.copy(esPrincipal = true) else d }
        } else resto
    }

    fun hacerPrincipal(id: String) = lista.actualizar { actual ->
        actual.map { it.copy(esPrincipal = it.id == id) }.sortedBy { !it.esPrincipal }
    }
}

object MetodosPagoManager {
    private val lista = ListaPersistente<MetodoPago>("metodos_pago", object : TypeToken<List<MetodoPago>>() {}.type)
    val metodos: StateFlow<List<MetodoPago>> = lista.flujo

    fun inicializar(context: Context) = lista.inicializar(context)

    /** Métodos guardados + contraentrega, que siempre está disponible. */
    fun disponibles(): List<MetodoPago> = metodos.value + MetodoPago.CONTRAENTREGA
    fun predeterminado(): MetodoPago =
        metodos.value.firstOrNull { it.esPrincipal } ?: metodos.value.firstOrNull() ?: MetodoPago.CONTRAENTREGA

    fun guardar(metodo: MetodoPago): String {
        val id = metodo.id.ifBlank { UUID.randomUUID().toString() }
        lista.actualizar { actual ->
            val nuevo = metodo.copy(id = id, esPrincipal = metodo.esPrincipal || actual.none { it.id != id })
            val sinEste = actual.filterNot { it.id == id }
            val base = if (nuevo.esPrincipal) sinEste.map { it.copy(esPrincipal = false) } else sinEste
            (base + nuevo).sortedBy { !it.esPrincipal }
        }
        return id
    }

    fun eliminar(id: String) = lista.actualizar { actual ->
        val resto = actual.filterNot { it.id == id }
        if (resto.isNotEmpty() && resto.none { it.esPrincipal }) {
            resto.mapIndexed { i, m -> if (i == 0) m.copy(esPrincipal = true) else m }
        } else resto
    }

    fun hacerPrincipal(id: String) = lista.actualizar { actual ->
        actual.map { it.copy(esPrincipal = it.id == id) }.sortedBy { !it.esPrincipal }
    }
}
