package com.tecsup.atelier.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.tecsup.atelier.data.repository.AtelierRepository
import com.tecsup.atelier.data.repository.AtelierRepositoryImpl
import com.tecsup.atelier.data.repository.AuthRepository
import com.tecsup.atelier.data.repository.AuthRepositoryImpl
import com.tecsup.atelier.data.repository.IaRepository
import com.tecsup.atelier.data.repository.IaRepositoryImpl

class AtelierViewModelFactory(
private val atelierRepository: AtelierRepository = AtelierRepositoryImpl(),
private val authRepository: AuthRepository = AuthRepositoryImpl(),
private val iaRepository: IaRepository = IaRepositoryImpl(com.tecsup.atelier.data.network.ClienteApiIa.servicio)
) : ViewModelProvider.Factory {

    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        return when {
            modelClass.isAssignableFrom(HomeViewModel::class.java) -> {
                HomeViewModel(atelierRepository) as T
            }
            modelClass.isAssignableFrom(DetalleProductoViewModel::class.java) -> {
                DetalleProductoViewModel(atelierRepository) as T
            }
            modelClass.isAssignableFrom(CarritoViewModel::class.java) -> {
                CarritoViewModel(atelierRepository) as T
            }
            modelClass.isAssignableFrom(OrdersViewModel::class.java) -> {
                OrdersViewModel() as T
            }
            modelClass.isAssignableFrom(ProfileViewModel::class.java) -> {
                ProfileViewModel(authRepository) as T
            }
            modelClass.isAssignableFrom(LoginViewModel::class.java) -> {
                LoginViewModel(authRepository) as T
            }
            modelClass.isAssignableFrom(AsistenteIaViewModel::class.java) -> {
                AsistenteIaViewModel(iaRepository) as T
            }
            else -> throw IllegalArgumentException("ViewModel desconocido: ${modelClass.name}")
        }
    }
}
