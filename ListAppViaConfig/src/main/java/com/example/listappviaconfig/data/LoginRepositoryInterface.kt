package com.example.listappviaconfig.data

interface LoginRepositoryInterface {
    suspend fun login(benutzer: String, kennwort: String ): LoginResult
    suspend fun register(benutzer: String, kennwort: String ): Boolean
}