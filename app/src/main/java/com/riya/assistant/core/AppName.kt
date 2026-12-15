package com.riya.assistant.core

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/**
 * The assistant's name as typed in Settings. Every screen, notification, pop-up and spoken sentence reads it from here,
 * so changing the name once changes it everywhere. It is Compose state, so open screens update the moment it changes.
 */
object AppName {
    var current: String by mutableStateOf("Meghana")
        private set

    fun set(name: String) {
        val n = name.trim().ifBlank { "Meghana" }
        if (n != current) current = n
    }
}
