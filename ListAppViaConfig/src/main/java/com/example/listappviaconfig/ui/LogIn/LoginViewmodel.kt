package com.example.listappviaconfig.ui.LogIn

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.listappviaconfig.data.DataClasses.LoginUiState
import com.example.listappviaconfig.data.ListRepositoryInterface
import com.example.listappviaconfig.data.LoginRepositoryInterface
import com.example.listappviaconfig.ui.AuthActionException
import com.example.listappviaconfig.ui.SessionViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class LoginViewmodel(
    private val repositoryInterface: LoginRepositoryInterface,
    val sessionViewModel: SessionViewModel
) : ViewModel() {

    private val _uiState = MutableStateFlow(LoginUiState())
    val uiState = _uiState.asStateFlow()

    fun login(
        benutzer: String,
        kennwort: String,
        onLoggedIn: () -> Unit
    ) {
        if (_uiState.value.isLoading) return

        _uiState.value = LoginUiState(isLoading = true)

        viewModelScope.launch {
            try {
                val result = repositoryInterface.login(benutzer, kennwort)

                if (!result.angemeldet) {
                    throw AuthActionException(
                        "Benutzername oder Kennwort falsch."
                    )
                }

                if (result.token.isBlank()) {
                    throw AuthActionException(
                        "Die API hat kein gültiges Anmeldetoken geliefert."
                    )
                }

                sessionViewModel.anmelden(
                    benutzer = result.benutzer,
                    token = result.token
                )

                _uiState.value = LoginUiState()
                onLoggedIn()

            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                _uiState.value = LoginUiState(
                    errorMessage = if (error is AuthActionException) {
                        error.message
                    } else {
                        "Anmeldung fehlgeschlagen."
                    }
                )
            }
        }
    }

    companion object {
        fun factory(
            repositoryInterface: LoginRepositoryInterface,
            sessionViewModel: SessionViewModel
        ) = viewModelFactory {
            initializer {
                LoginViewmodel(repositoryInterface, sessionViewModel)
            }
        }
    }
}