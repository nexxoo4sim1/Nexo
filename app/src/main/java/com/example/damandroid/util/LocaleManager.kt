package com.example.damandroid.util

import android.annotation.SuppressLint
import android.content.Context
import android.content.SharedPreferences
import android.content.res.Configuration
import android.content.res.Resources
import android.os.Build
import java.util.Locale

/**
 * Gestionnaire de langue pour l'application
 * Supporte : Français, Anglais, Arabe
 */
object LocaleManager {
    private const val PREFS_NAME = "locale_prefs"
    private const val KEY_LANGUAGE = "selected_language"
    
    // Langues supportées
    const val LANGUAGE_FRENCH = "fr"
    const val LANGUAGE_ENGLISH = "en"
    const val LANGUAGE_ARABIC = "ar"
    
    /**
     * Récupère la langue sauvegardée ou retourne la langue par défaut
     */
    fun getSavedLanguage(context: Context): String {
        val prefs: SharedPreferences = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return prefs.getString(KEY_LANGUAGE, LANGUAGE_FRENCH) ?: LANGUAGE_FRENCH
    }
    
    /**
     * Sauvegarde la langue sélectionnée
     */
    fun saveLanguage(context: Context, language: String) {
        val prefs: SharedPreferences = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putString(KEY_LANGUAGE, language).apply()
        // Mettre à jour la locale par défaut immédiatement
        val locale = Locale(language)
        Locale.setDefault(locale)
    }
    
    /**
     * Applique la locale à un contexte
     */
    fun setLocale(context: Context, language: String): Context {
        saveLanguage(context, language)
        return updateResources(context, language)
    }
    
    /**
     * Met à jour les ressources avec la nouvelle locale
     */
    private fun updateResources(context: Context, language: String): Context {
        val locale = Locale(language)
        Locale.setDefault(locale)
        
        val resources: Resources = context.resources
        val configuration: Configuration = resources.configuration
        
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            configuration.setLocale(locale)
            configuration.setLayoutDirection(locale)
            return context.createConfigurationContext(configuration)
        } else {
            @Suppress("DEPRECATION")
            configuration.locale = locale
            @Suppress("DEPRECATION")
            configuration.setLayoutDirection(locale)
            @Suppress("DEPRECATION")
            resources.updateConfiguration(configuration, resources.displayMetrics)
            return context
        }
    }
    
    /**
     * Met à jour la configuration de l'application avec la nouvelle locale
     * Cette méthode doit être appelée après le changement de langue pour appliquer
     * la nouvelle locale à toute l'application
     */
    @SuppressLint("NewApi")
    fun updateAppLocale(context: Context, language: String) {
        val locale = Locale(language)
        Locale.setDefault(locale)
        
        val resources = context.resources
        val configuration = resources.configuration
        
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            configuration.setLocale(locale)
            configuration.setLayoutDirection(locale)
        } else {
            @Suppress("DEPRECATION")
            configuration.locale = locale
            @Suppress("DEPRECATION")
            configuration.setLayoutDirection(locale)
            @Suppress("DEPRECATION")
            resources.updateConfiguration(configuration, resources.displayMetrics)
        }
    }
    
    /**
     * Récupère le nom de la langue en français
     */
    fun getLanguageDisplayName(language: String): String {
        return when (language) {
            LANGUAGE_FRENCH -> "Français"
            LANGUAGE_ENGLISH -> "English"
            LANGUAGE_ARABIC -> "العربية"
            else -> "Français"
        }
    }
    
    /**
     * Récupère le nom de la langue dans sa propre langue
     */
    fun getLanguageNativeName(language: String): String {
        return when (language) {
            LANGUAGE_FRENCH -> "Français"
            LANGUAGE_ENGLISH -> "English"
            LANGUAGE_ARABIC -> "العربية"
            else -> "Français"
        }
    }
    
    /**
     * Liste des langues supportées
     */
    fun getSupportedLanguages(): List<String> {
        return listOf(LANGUAGE_FRENCH, LANGUAGE_ENGLISH, LANGUAGE_ARABIC)
    }
}

