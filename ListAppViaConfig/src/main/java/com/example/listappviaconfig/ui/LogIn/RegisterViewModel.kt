package com.example.listappviaconfig.ui.LogIn

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.listappviaconfig.data.DataClasses.RegisterUiState
import com.example.listappviaconfig.data.LoginRepositoryInterface
import com.example.listappviaconfig.ui.AuthActionException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch


class RegisterViewModel(
    private val repositoryInterface: LoginRepositoryInterface,
) : ViewModel() {

    private val _uiState = MutableStateFlow(RegisterUiState())
    val uiState = _uiState.asStateFlow()

    fun register(
        benutzer: String,
        kennwort: String,
        onRegistered: () -> Unit
    ) {
        if (_uiState.value.isLoading) return

        _uiState.value = RegisterUiState(isLoading = true)

        viewModelScope.launch {
            try {

                val erfolgreich = repositoryInterface.register(benutzer, kennwort)

                if (!erfolgreich) {
                    throw AuthActionException(
                        "Registrierung fehlgeschlagen."
                    )
                }

                _uiState.value = RegisterUiState()
                onRegistered()
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                _uiState.value = RegisterUiState(
                    errorMessage = if (error is AuthActionException) {
                        error.message
                    } else {
                        "Registrierung fehlgeschlagen."
                    }
                )
            }
        }
    }

    companion object {
        fun factory(
            repositoryInterface: LoginRepositoryInterface,
        ) = viewModelFactory {
            initializer {
                RegisterViewModel(repositoryInterface)
            }
        }
    }
}