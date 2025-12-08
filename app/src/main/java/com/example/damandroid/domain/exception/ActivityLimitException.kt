package com.example.damandroid.domain.exception

/**
 * Exception levée quand la limite d'activités mensuelle est atteinte
 */
class ActivityLimitException(
    message: String,
    val isLimitReached: Boolean = true
) : Exception(message)

