package com.example.damandroid.data.local

import android.content.Context
import android.content.SharedPreferences
import android.util.Base64

/**
 * Store pour persister l'état de la reconnaissance faciale et les données faciales
 */
class FaceRecognitionStore(context: Context) {
    private val prefs: SharedPreferences = context.getSharedPreferences(
        "face_recognition_prefs",
        Context.MODE_PRIVATE
    )

    companion object {
        private const val KEY_IS_ENABLED = "face_recognition_enabled"
        private const val KEY_FACE_DATA = "face_data_encoded"
        private const val KEY_FACE_REGISTERED = "face_registered"
    }

    /**
     * Active ou désactive la reconnaissance faciale
     */
    fun setFaceRecognitionEnabled(enabled: Boolean) {
        prefs.edit().apply {
            putBoolean(KEY_IS_ENABLED, enabled)
            apply()
        }
    }

    /**
     * Vérifie si la reconnaissance faciale est activée
     */
    fun isFaceRecognitionEnabled(): Boolean {
        return prefs.getBoolean(KEY_IS_ENABLED, false)
    }

    /**
     * Sauvegarde les données faciales encodées
     */
    fun saveFaceData(faceData: ByteArray) {
        val encoded = Base64.encodeToString(faceData, Base64.DEFAULT)
        prefs.edit().apply {
            putString(KEY_FACE_DATA, encoded)
            putBoolean(KEY_FACE_REGISTERED, true)
            apply()
        }
    }

    /**
     * Récupère les données faciales encodées
     */
    fun getFaceData(): ByteArray? {
        val encoded = prefs.getString(KEY_FACE_DATA, null) ?: return null
        return try {
            Base64.decode(encoded, Base64.DEFAULT)
        } catch (e: Exception) {
            null
        }
    }

    /**
     * Vérifie si un visage est enregistré
     */
    fun isFaceRegistered(): Boolean {
        return prefs.getBoolean(KEY_FACE_REGISTERED, false)
    }

    /**
     * Supprime les données faciales enregistrées
     */
    fun clearFaceData() {
        prefs.edit().apply {
            remove(KEY_FACE_DATA)
            putBoolean(KEY_FACE_REGISTERED, false)
            apply()
        }
    }

    /**
     * Réinitialise complètement la reconnaissance faciale
     */
    fun reset() {
        prefs.edit().apply {
            putBoolean(KEY_IS_ENABLED, false)
            remove(KEY_FACE_DATA)
            putBoolean(KEY_FACE_REGISTERED, false)
            apply()
        }
    }
}

