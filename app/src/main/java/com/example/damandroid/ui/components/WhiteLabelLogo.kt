package com.example.damandroid.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Image
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.rememberAsyncImagePainter
import com.example.damandroid.ui.theme.WhiteLabelManager

/**
 * Composable pour afficher le logo White Label ou le logo par défaut
 */
@Composable
fun WhiteLabelLogo(
    defaultLogoResId: Int,
    modifier: Modifier = Modifier,
    size: Dp = 80.dp,
    contentDescription: String = "App Logo"
) {
    val whiteLabelLogoUrl = WhiteLabelManager.getLogoUrl()
    
    Box(
        modifier = modifier.size(size),
        contentAlignment = Alignment.Center
    ) {
        if (!whiteLabelLogoUrl.isNullOrBlank()) {
            // Afficher le logo White Label depuis l'URL
            var loadError by remember { mutableStateOf(false) }
            
            if (!loadError) {
                Image(
                    painter = rememberAsyncImagePainter(
                        model = whiteLabelLogoUrl,
                        onError = { loadError = true },
                        onSuccess = { loadError = false }
                    ),
                    contentDescription = contentDescription,
                    modifier = Modifier.size(size),
                    contentScale = ContentScale.Fit
                )
            } else {
                // Fallback au logo par défaut en cas d'erreur
                Image(
                    painter = androidx.compose.ui.res.painterResource(id = defaultLogoResId),
                    contentDescription = contentDescription,
                    modifier = Modifier.size(size),
                    contentScale = ContentScale.Fit
                )
            }
        } else {
            // Afficher le logo par défaut
            Image(
                painter = androidx.compose.ui.res.painterResource(id = defaultLogoResId),
                contentDescription = contentDescription,
                modifier = Modifier.size(size),
                contentScale = ContentScale.Fit
            )
        }
    }
}

