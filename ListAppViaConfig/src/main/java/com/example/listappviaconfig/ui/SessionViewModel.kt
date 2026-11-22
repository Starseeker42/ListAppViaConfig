package com.example.listappviaconfig.ui

import androidx.lifecycle.ViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

class SessionViewModel : ViewModel() {

    private val _benutzer = MutableStateFlow<String?>(null)
    private val _token = MutableStateFlow<String?>(null)

    val benutzer = _benutzer.asStateFlow()
    val token = _token.asStateFlow()
    fun anmelden(benutzer: String, token: String) {
        _token.value = token
        _benutzer.value = benutzer
    }

    fun abmelden() {
        _benutzer.value = null
        _token.value = null
    }
}

class AuthActionException(message: String) : Exception(message)