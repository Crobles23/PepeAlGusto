package com.example.pepe_al_gusto.domain.model

// Permite mostrar al usuario el motivo por el que se rechaza una operación.
class ValidacionException(mensaje: String) : Exception(mensaje)
