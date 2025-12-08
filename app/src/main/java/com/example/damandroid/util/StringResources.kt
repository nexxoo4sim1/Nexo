package com.example.damandroid.util

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext

/**
 * Extension pour faciliter l'accès aux strings traduits
 * Utilise automatiquement la langue sélectionnée par l'utilisateur
 */
object StringResources {
    
    /**
     * Récupère une string traduite depuis le contexte
     * @param context Le contexte Android
     * @param resId L'ID de la ressource string
     * @return La string traduite dans la langue sélectionnée
     */
    fun getString(context: Context, resId: Int): String {
        return context.resources.getString(resId)
    }
    
    /**
     * Récupère une string traduite avec formatage
     * @param context Le contexte Android
     * @param resId L'ID de la ressource string
     * @param formatArgs Les arguments de formatage
     * @return La string traduite et formatée
     */
    fun getString(context: Context, resId: Int, vararg formatArgs: Any): String {
        return context.resources.getString(resId, *formatArgs)
    }
}

/**
 * Extension pour Context - Facilite l'accès aux strings traduits
 */
fun Context.getString(resId: Int): String {
    return StringResources.getString(this, resId)
}

fun Context.getString(resId: Int, vararg formatArgs: Any): String {
    return StringResources.getString(this, resId, *formatArgs)
}

/**
 * Composable helper pour obtenir les strings traduites dans Compose
 * Utilise automatiquement LocalContext avec la bonne locale
 */
@Composable
fun stringResource(resId: Int): String {
    val context = LocalContext.current
    return context.getString(resId)
}

@Composable
fun stringResource(resId: Int, vararg formatArgs: Any): String {
    val context = LocalContext.current
    return context.getString(resId, *formatArgs)
}

