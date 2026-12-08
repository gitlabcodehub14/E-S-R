package com.example.server.model

data class CombatAbility(
    val id: String,
    val name: String,
    val description: String,
    val cooldownSeconds: Float,
    val adrenalineCost: Int,
    val damage: Int,
    var remainingCooldown: Float = 0f
)
