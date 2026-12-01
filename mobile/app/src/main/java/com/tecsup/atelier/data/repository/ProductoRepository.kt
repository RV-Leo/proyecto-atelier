package com.tecsup.atelier.data.repository

import com.tecsup.atelier.data.remote.api.SupabaseClientProvider
import com.tecsup.atelier.data.remote.dto.CategoriaSupabaseDto
import com.tecsup.atelier.data.remote.dto.ProductoSupabaseDto
import com.tecsup.atelier.model.Categoria
import com.tecsup.atelier.model.Producto
import io.github.jan.supabase.postgrest.from
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.coroutines.withContext

interface ProductoRepository {
    fun obtenerProductos(): Flow<List<Producto>>
    fun obtenerCategorias(): Flow<List<Categoria>>
    fun obtenerProductoPorId(id: String): Flow<Producto?>
}

class ProductoRepositoryImpl : ProductoRepository {
    override fun obtenerProductos(): Flow<List<Producto>> = flow {
        val productos = withContext(Dispatchers.IO) {
            val client = SupabaseClientProvider.client
            val categorias = client.from("catalogo_categoria")
            .select()
            .decodeList<CategoriaSupabaseDto>()
            val categoriasPorId = categorias.associateBy { it.id.jsonPrimitive.content }
            client.from("catalogo_producto")
            .select()
            .decodeList<ProductoSupabaseDto>()
            .asSequence()
            .map { it.aProducto(categoriasPorId) }
            .toList()
        }
        emit(productos)
    }

    override fun obtenerCategorias(): Flow<List<Categoria>> = flow {
        val categorias = withContext(Dispatchers.IO) {
            SupabaseClientProvider.client
            .from("catalogo_categoria")
            .select()
            .decodeList<CategoriaSupabaseDto>()
            .map(CategoriaSupabaseDto::aCategoria)
        }
        emit(listOf(Categoria("all", "Todas")) + categorias)
    }

    override fun obtenerProductoPorId(id: String): Flow<Producto?> = flow {
        emit(obtenerProductos().first().firstOrNull { it.id == id })
    }
}
