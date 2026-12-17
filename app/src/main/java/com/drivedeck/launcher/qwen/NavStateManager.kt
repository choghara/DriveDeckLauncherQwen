package com.drivedeck.launcher.qwen

object NavStateManager {
    var instruction: String = "No active navigation"
    var details: String = "Tap to open maps"
    private val listeners = mutableListOf<(String, String) -> Unit>()

    fun update(newInstruction: String, newDetails: String) {
        instruction = newInstruction
        details = newDetails
        listeners.toList().forEach { it(instruction, details) }
    }

    fun addListener(listener: (String, String) -> Unit) {
        listeners.add(listener)
        listener(instruction, details)
    }

    fun removeListener(listener: (String, String) -> Unit) {
        listeners.remove(listener)
    }
}
