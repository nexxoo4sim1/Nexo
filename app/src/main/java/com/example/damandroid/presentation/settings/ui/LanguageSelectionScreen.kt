package com.example.damandroid.presentation.settings.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.damandroid.util.LocaleManager
import com.example.damandroid.ui.theme.LocalThemeController
import com.example.damandroid.ui.theme.rememberAppThemeColors

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LanguageSelectionScreen(
    onBack: () -> Unit,
    onLanguageChanged: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val themeController = LocalThemeController.current
    val appColors = rememberAppThemeColors(themeController.isDarkMode)
    
    val currentLanguage = remember { LocaleManager.getSavedLanguage(context) }
    var selectedLanguage by remember { mutableStateOf(currentLanguage) }
    var showRestartDialog by remember { mutableStateOf(false) }
    var showLanguageConfirmDialog by remember { mutableStateOf(false) }
    var pendingLanguage by remember { mutableStateOf<String?>(null) }
    
    Scaffold(
        topBar = {
            TopAppBar(
                title = { 
                    Text(
                        text = context.resources.getString(com.example.damandroid.R.string.language_settings),
                        color = Color.White
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            Icons.Default.ArrowBack,
                            contentDescription = context.resources.getString(com.example.damandroid.R.string.back),
                            tint = Color.White
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color(0xFF1A1A2E)
                )
            )
        }
    ) { paddingValues ->
        Box(
            modifier = modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = if (themeController.isDarkMode) {
                            listOf(
                                Color(0xFF1A1A2E),
                                Color(0xFF16213E)
                            )
                        } else {
                            listOf(
                                Color(0xFFF5F3FF),
                                Color(0xFFFDF4FF)
                            )
                        }
                    )
                )
                .padding(paddingValues)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Header
                Text(
                    text = context.resources.getString(com.example.damandroid.R.string.select_language),
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = appColors.primaryText,
                    modifier = Modifier.padding(bottom = 8.dp)
                )
                
                // Language Options
                LocaleManager.getSupportedLanguages().forEach { language ->
                    LanguageOptionCard(
                        language = language,
                        isSelected = selectedLanguage == language,
                        onClick = {
                            // Si c'est déjà la langue sélectionnée, ne rien faire
                            if (selectedLanguage == language) return@LanguageOptionCard
                            
                            // Afficher le popup de confirmation
                            pendingLanguage = language
                            showLanguageConfirmDialog = true
                        },
                        appColors = appColors
                    )
                }
            }
        }
    }
    
    // Dialog de confirmation pour changer la langue
    if (showLanguageConfirmDialog && pendingLanguage != null) {
        val languageName = LocaleManager.getLanguageDisplayName(pendingLanguage!!)
        AlertDialog(
            onDismissRequest = { 
                showLanguageConfirmDialog = false
                pendingLanguage = null
            },
            title = {
                Text(
                    text = context.resources.getString(com.example.damandroid.R.string.select_language),
                    color = appColors.primaryText,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = context.resources.getString(com.example.damandroid.R.string.change_language_to, languageName),
                        color = appColors.secondaryText,
                        fontSize = 16.sp
                    )
                    Text(
                        text = context.resources.getString(com.example.damandroid.R.string.restart_required),
                        color = appColors.mutedText,
                        fontSize = 14.sp
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        // Changer la langue
                        selectedLanguage = pendingLanguage!!
                        LocaleManager.saveLanguage(context, pendingLanguage!!)
                        LocaleManager.updateAppLocale(context, pendingLanguage!!)
                        showLanguageConfirmDialog = false
                        pendingLanguage = null
                        showRestartDialog = true
                    }
                ) {
                    Text(
                        text = context.resources.getString(com.example.damandroid.R.string.confirm),
                        color = appColors.accentPurple,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        showLanguageConfirmDialog = false
                        pendingLanguage = null
                    }
                ) {
                    Text(
                        text = context.resources.getString(com.example.damandroid.R.string.cancel),
                        color = appColors.secondaryText
                    )
                }
            },
            containerColor = appColors.cardSurface,
            titleContentColor = appColors.primaryText,
            textContentColor = appColors.secondaryText,
            shape = RoundedCornerShape(24.dp)
        )
    }
    
    // Dialog pour redémarrer l'application
    if (showRestartDialog) {
        AlertDialog(
            onDismissRequest = { showRestartDialog = false },
            title = {
                Text(
                    text = context.resources.getString(com.example.damandroid.R.string.language_changed),
                    color = appColors.primaryText,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Text(
                    text = context.resources.getString(com.example.damandroid.R.string.restart_required),
                    color = appColors.secondaryText
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showRestartDialog = false
                        onLanguageChanged()
                    }
                ) {
                    Text(
                        text = context.resources.getString(com.example.damandroid.R.string.ok),
                        color = appColors.accentPurple,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            },
            containerColor = appColors.cardSurface,
            titleContentColor = appColors.primaryText,
            textContentColor = appColors.secondaryText,
            shape = RoundedCornerShape(24.dp)
        )
    }
}

@Composable
private fun LanguageOptionCard(
    language: String,
    isSelected: Boolean,
    onClick: () -> Unit,
    appColors: com.example.damandroid.ui.theme.AppThemeColors
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (isSelected) {
                appColors.accentPurple.copy(alpha = 0.2f)
            } else {
                appColors.cardSurface
            }
        ),
        border = if (isSelected) {
            androidx.compose.foundation.BorderStroke(
                2.dp,
                appColors.accentPurple
            )
        } else {
            null
        }
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier.weight(1f)
            ) {
                Text(
                    text = LocaleManager.getLanguageDisplayName(language),
                    fontSize = 18.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = appColors.primaryText
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = LocaleManager.getLanguageNativeName(language),
                    fontSize = 16.sp,
                    color = appColors.secondaryText
                )
            }
            
            if (isSelected) {
                Icon(
                    imageVector = Icons.Default.Check,
                    contentDescription = "Selected",
                    tint = appColors.accentPurple,
                    modifier = Modifier.size(24.dp)
                )
            }
        }
    }
}

