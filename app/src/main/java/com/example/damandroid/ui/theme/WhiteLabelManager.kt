package com.example.damandroid.ui.theme

import android.util.Log
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import com.example.damandroid.api.WhiteLabelResponseDto
import com.example.damandroid.presentation.premium.whitelabel.viewmodel.WhiteLabelViewModel

/**
 * Gestionnaire global pour White Label Solution
 * Gère le chargement et l'application de White Label dans toute l'application
 */
object WhiteLabelManager {
    private var whiteLabelConfig: WhiteLabelResponseDto? = null
    private var isLoaded: Boolean = false
    
    /**
     * Met à jour la configuration White Label
     */
    fun updateConfig(config: WhiteLabelResponseDto?) {
        whiteLabelConfig = config
        isLoaded = true
        Log.d("WhiteLabelManager", "Config updated: enabled=${config?.enabled}, companyName=${config?.companyName}")
    }
    
    /**
     * Obtient la configuration White Label actuelle
     */
    fun getConfig(): WhiteLabelResponseDto? = whiteLabelConfig
    
    /**
     * Vérifie si White Label est activé
     */
    fun isEnabled(): Boolean = whiteLabelConfig?.enabled == true
    
    /**
     * Obtient la couleur primaire (White Label ou par défaut)
     */
    fun getPrimaryColor(defaultColor: Color): Color {
        return if (isEnabled() && whiteLabelConfig?.primaryColor != null) {
            try {
                Color(android.graphics.Color.parseColor(whiteLabelConfig!!.primaryColor))
            } catch (e: Exception) {
                defaultColor
            }
        } else {
            defaultColor
        }
    }
    
    /**
     * Obtient la couleur secondaire (White Label ou par défaut)
     */
    fun getSecondaryColor(defaultColor: Color): Color {
        return if (isEnabled() && whiteLabelConfig?.secondaryColor != null) {
            try {
                Color(android.graphics.Color.parseColor(whiteLabelConfig!!.secondaryColor))
            } catch (e: Exception) {
                defaultColor
            }
        } else {
            defaultColor
        }
    }
    
    /**
     * Obtient la couleur accent (White Label ou par défaut)
     */
    fun getAccentColor(defaultColor: Color): Color {
        return if (isEnabled() && whiteLabelConfig?.accentColor != null) {
            try {
                Color(android.graphics.Color.parseColor(whiteLabelConfig!!.accentColor))
            } catch (e: Exception) {
                defaultColor
            }
        } else {
            defaultColor
        }
    }
    
    /**
     * Obtient l'URL du logo (White Label ou null)
     */
    fun getLogoUrl(): String? = if (isEnabled()) whiteLabelConfig?.logoUrl else null
    
    /**
     * Obtient le nom de l'entreprise (White Label ou par défaut)
     */
    fun getCompanyName(defaultName: String = "NEXO"): String {
        return if (isEnabled() && !whiteLabelConfig?.companyName.isNullOrBlank()) {
            whiteLabelConfig!!.companyName ?: defaultName
        } else {
            defaultName
        }
    }
    
    /**
     * Obtient la police (White Label ou par défaut)
     */
    fun getFontFamily(defaultFont: String = "Roboto"): String {
        return if (isEnabled() && !whiteLabelConfig?.fontFamily.isNullOrBlank()) {
            whiteLabelConfig!!.fontFamily ?: defaultFont
        } else {
            defaultFont
        }
    }
    
    /**
     * Vérifie si "Nexo Sports" doit être masqué
     */
    fun shouldHideNexoBranding(): Boolean {
        return isEnabled() && (whiteLabelConfig?.hideNexoBranding == true)
    }
    
    /**
     * Obtient le texte du footer (White Label ou null)
     */
    fun getFooterText(): String? = if (isEnabled()) whiteLabelConfig?.footerText else null
    
    /**
     * Réinitialise la configuration (pour tests ou déconnexion)
     */
    fun reset() {
        whiteLabelConfig = null
        isLoaded = false
        Log.d("WhiteLabelManager", "Config reset")
    }
}

/**
 * Composable pour charger et écouter les changements de White Label
 */
@Composable
fun rememberWhiteLabelConfig(viewModel: WhiteLabelViewModel? = null): WhiteLabelResponseDto? {
    var config by remember { mutableStateOf<WhiteLabelResponseDto?>(null) }
    
    if (viewModel != null) {
        val uiState by viewModel.uiState.collectAsState()
        
        DisposableEffect(uiState.whiteLabel) {
            val currentConfig = uiState.whiteLabel
            if (currentConfig != null && currentConfig.enabled) {
                config = currentConfig
                WhiteLabelManager.updateConfig(currentConfig)
                Log.d("WhiteLabelManager", "White Label config loaded in composable: ${currentConfig.companyName}")
            } else if (currentConfig == null || !currentConfig.enabled) {
                config = null
                WhiteLabelManager.updateConfig(null)
            }
            
            onDispose { }
        }
    } else {
        // Si pas de ViewModel, utiliser la config déjà chargée
        config = WhiteLabelManager.getConfig()
    }
    
    return config
}

