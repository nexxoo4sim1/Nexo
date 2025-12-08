package com.example.damandroid.presentation.premium.whitelabel.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.damandroid.ui.theme.rememberAppThemeColors
import com.example.damandroid.util.stringResource

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ColorPickerScreen(
    currentColor: String,
    colorType: String, // "primary", "secondary", "accent"
    onColorSelected: (String) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = rememberAppThemeColors(isDarkMode = false)
    var selectedColor by remember { mutableStateOf(currentColor) }
    var hexInput by remember { mutableStateOf(currentColor) }
    
    // Couleurs prédéfinies
    val predefinedColors = listOf(
        "#1A1A2E", "#E63946", "#2A9D8F", "#FFD700",
        "#0066CC", "#8B4513", "#FF6347", "#32CD32",
        "#9932CC", "#FF1493", "#00CED1", "#FF8C00"
    )
    
    val colorTypeLabel = when (colorType) {
        "primary" -> stringResource(com.example.damandroid.R.string.color_primary)
        "secondary" -> stringResource(com.example.damandroid.R.string.color_secondary)
        "accent" -> stringResource(com.example.damandroid.R.string.color_accent)
        else -> stringResource(com.example.damandroid.R.string.primary_color)
    }
    
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(com.example.damandroid.R.string.choose_color, colorTypeLabel)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Back")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = colors.accentPurple,
                    titleContentColor = Color.White
                )
            )
        }
    ) { paddingValues ->
        Column(
            modifier = modifier
                .fillMaxSize()
                .padding(paddingValues)
                .background(colors.backgroundGradient)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(24.dp)
        ) {
            // Aperçu de la couleur
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(150.dp)
                        .background(
                            try {
                                // Utiliser hexInput si valide, sinon selectedColor
                                val colorToPreview = if (hexInput.matches(Regex("^#[0-9A-Fa-f]{6}$"))) {
                                    hexInput
                                } else {
                                    selectedColor
                                }
                                Color(android.graphics.Color.parseColor(colorToPreview))
                            } catch (e: Exception) {
                                Color.Gray
                            }
                        )
                ) {
                    Text(
                        stringResource(com.example.damandroid.R.string.preview_text),
                        modifier = Modifier.align(Alignment.Center),
                        style = MaterialTheme.typography.titleLarge,
                        color = Color.White
                    )
                }
            }
            
            // Champ code hexadécimal
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        "Code Hexadécimal",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    OutlinedTextField(
                        value = hexInput,
                        onValueChange = { newValue ->
                            // Filtrer pour n'accepter que les caractères hexadécimaux et #
                            val filtered = newValue.filter { it.isLetterOrDigit() || it == '#' }
                            
                            // S'assurer qu'il y a un # au début
                            val withHash = if (filtered.startsWith("#")) filtered else "#$filtered"
                            
                            // Limiter à 7 caractères (# + 6 hex)
                            val limited = if (withHash.length > 7) withHash.take(7) else withHash
                            
                            hexInput = limited.uppercase()
                            
                            // Mettre à jour selectedColor si le format est valide (6 caractères hex après #)
                            if (limited.matches(Regex("^#[0-9A-Fa-f]{6}$"))) {
                                selectedColor = limited.uppercase()
                            }
                        },
                        placeholder = { Text("#RRGGBB") },
                        modifier = Modifier.fillMaxWidth(),
                        enabled = true,
                        leadingIcon = {
                            Box(
                                modifier = Modifier
                                    .size(32.dp)
                                    .background(
                                        try {
                                            // Essayer d'utiliser hexInput si selectedColor n'est pas valide
                                            val colorToShow = if (hexInput.matches(Regex("^#[0-9A-Fa-f]{6}$"))) {
                                                hexInput
                                            } else {
                                                selectedColor
                                            }
                                            Color(android.graphics.Color.parseColor(colorToShow))
                                        } catch (e: Exception) {
                                            Color.Gray
                                        },
                                        RoundedCornerShape(8.dp)
                                    )
                            )
                        }
                    )
                }
            }
            
            // Couleurs prédéfinies
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        "Couleurs Recommandées",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        predefinedColors.take(4).forEach { color ->
                            ColorBox(
                                color = color,
                                isSelected = selectedColor.equals(color, ignoreCase = true),
                                onClick = {
                                    selectedColor = color
                                    hexInput = color
                                }
                            )
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        predefinedColors.drop(4).take(4).forEach { color ->
                            ColorBox(
                                color = color,
                                isSelected = selectedColor.equals(color, ignoreCase = true),
                                onClick = {
                                    selectedColor = color
                                    hexInput = color
                                }
                            )
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        predefinedColors.drop(8).forEach { color ->
                            ColorBox(
                                color = color,
                                isSelected = selectedColor.equals(color, ignoreCase = true),
                                onClick = {
                                    selectedColor = color
                                    hexInput = color
                                }
                            )
                        }
                    }
                }
            }
            
            // Boutons
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedButton(
                    onClick = onBack,
                    modifier = Modifier.weight(1f)
                ) {
                    Text(stringResource(com.example.damandroid.R.string.cancel))
                }
                
                Button(
                    onClick = {
                        // Utiliser hexInput si valide, sinon selectedColor
                        val colorToConfirm = if (hexInput.matches(Regex("^#[0-9A-Fa-f]{6}$"))) {
                            hexInput.uppercase()
                        } else {
                            selectedColor
                        }
                        onColorSelected(colorToConfirm)
                    },
                    modifier = Modifier.weight(1f),
                    enabled = hexInput.matches(Regex("^#[0-9A-Fa-f]{6}$")) || selectedColor.matches(Regex("^#[0-9A-Fa-f]{6}$"))
                ) {
                    Text(stringResource(com.example.damandroid.R.string.confirm))
                }
            }
        }
    }
}

@Composable
private fun ColorBox(
    color: String,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .size(60.dp)
            .clickable(onClick = onClick)
            .background(
                try {
                    Color(android.graphics.Color.parseColor(color))
                } catch (e: Exception) {
                    Color.Gray
                },
                RoundedCornerShape(12.dp)
            )
            .then(
                if (isSelected) {
                    Modifier
                        .border(
                            3.dp,
                            Color.White,
                            RoundedCornerShape(12.dp)
                        )
                } else {
                    Modifier
                }
            ),
        contentAlignment = Alignment.Center
    ) {
        if (isSelected) {
            Icon(
                Icons.Default.Check,
                contentDescription = null,
                tint = Color.White
            )
        }
    }
}

