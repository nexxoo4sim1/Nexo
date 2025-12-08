package com.example.damandroid.presentation.premium.whitelabel.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.SubcomposeAsyncImage
import coil.compose.SubcomposeAsyncImageContent
import com.example.damandroid.presentation.premium.whitelabel.viewmodel.WhiteLabelViewModel
import com.example.damandroid.ui.theme.rememberAppThemeColors

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WhiteLabelPreviewScreen(
    viewModel: WhiteLabelViewModel,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.uiState.collectAsState()
    val colors = rememberAppThemeColors(isDarkMode = false)
    
    // Récupérer les valeurs actuelles (draft ou sauvegardées)
    val logoUrl = viewModel.getCurrentLogoUrl()
    val primaryColor = viewModel.getCurrentColor("primary")
    val secondaryColor = viewModel.getCurrentColor("secondary")
    val accentColor = viewModel.getCurrentColor("accent")
    val companyName = uiState.whiteLabel?.companyName ?: "Votre Entreprise"
    
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Preview White Label") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Back")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = try {
                        Color(android.graphics.Color.parseColor(primaryColor))
                    } catch (e: Exception) {
                        colors.accentPurple
                    },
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
            verticalArrangement = Arrangement.spacedBy(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Aperçu du logo
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Text(
                        "Logo",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    
                    if (logoUrl != null && logoUrl.isNotEmpty()) {
                        SubcomposeAsyncImage(
                            model = logoUrl,
                            contentDescription = "Logo",
                            modifier = Modifier
                                .size(200.dp)
                                .padding(16.dp),
                            contentScale = ContentScale.Fit,
                            loading = {
                                Box(
                                    modifier = Modifier
                                        .size(200.dp)
                                        .background(Color.Gray.copy(alpha = 0.2f), RoundedCornerShape(8.dp)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(40.dp),
                                        color = Color.Gray
                                    )
                                }
                            },
                            error = {
                                Box(
                                    modifier = Modifier
                                        .size(200.dp)
                                        .background(Color.Gray.copy(alpha = 0.2f), RoundedCornerShape(8.dp)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        "Logo non disponible",
                                        color = Color.Gray,
                                        fontSize = 14.sp
                                    )
                                }
                            },
                            success = {
                                SubcomposeAsyncImageContent()
                            }
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .size(200.dp)
                                .background(Color.Gray.copy(alpha = 0.2f), RoundedCornerShape(8.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                "Aucun logo sélectionné",
                                color = Color.Gray,
                                fontSize = 14.sp
                            )
                        }
                    }
                }
            }
            
            // Aperçu des couleurs
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(24.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Text(
                        "Couleurs",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    
                    // Couleur Primaire
                    ColorPreviewItem(
                        label = "Couleur Primaire",
                        color = primaryColor
                    )
                    
                    // Couleur Secondaire
                    ColorPreviewItem(
                        label = "Couleur Secondaire",
                        color = secondaryColor
                    )
                    
                    // Couleur Accent
                    ColorPreviewItem(
                        label = "Couleur Accent",
                        color = accentColor
                    )
                }
            }
            
            // Aperçu de l'application avec les couleurs
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(24.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Text(
                        "Aperçu Application",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    
                    // Simuler un écran d'application
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(400.dp)
                            .background(
                                try {
                                    Color(android.graphics.Color.parseColor(primaryColor))
                                } catch (e: Exception) {
                                    colors.accentPurple
                                },
                                RoundedCornerShape(12.dp)
                            )
                            .padding(16.dp)
                    ) {
                        Column(
                            modifier = Modifier.fillMaxSize(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            // Logo en haut
                            if (logoUrl != null && logoUrl.isNotEmpty()) {
                                SubcomposeAsyncImage(
                                    model = logoUrl,
                                    contentDescription = "Logo",
                                    modifier = Modifier.size(80.dp),
                                    contentScale = ContentScale.Fit,
                                    loading = {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(40.dp),
                                            color = Color.White
                                        )
                                    },
                                    error = {
                                        Box(
                                            modifier = Modifier
                                                .size(80.dp)
                                                .background(Color.White.copy(alpha = 0.2f), RoundedCornerShape(8.dp)),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text("Logo", color = Color.White, fontSize = 12.sp)
                                        }
                                    },
                                    success = {
                                        SubcomposeAsyncImageContent()
                                    }
                                )
                            }
                            
                            Spacer(modifier = Modifier.height(16.dp))
                            
                            // Nom de l'entreprise
                            Text(
                                companyName,
                                color = Color.White,
                                fontSize = 24.sp,
                                fontWeight = FontWeight.Bold
                            )
                            
                            Spacer(modifier = Modifier.height(24.dp))
                            
                            // Boutons avec couleur accent
                            Button(
                                onClick = { },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp),
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = try {
                                        Color(android.graphics.Color.parseColor(accentColor))
                                    } catch (e: Exception) {
                                        Color(0xFFFFD700)
                                    }
                                )
                            ) {
                                Text("Bouton Principal", color = Color.White, fontWeight = FontWeight.Bold)
                            }
                            
                            OutlinedButton(
                                onClick = { },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp),
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(
                                    2.dp,
                                    try {
                                        Color(android.graphics.Color.parseColor(secondaryColor))
                                    } catch (e: Exception) {
                                        Color.White
                                    }
                                ),
                                colors = ButtonDefaults.outlinedButtonColors(
                                    contentColor = Color.White
                                )
                            ) {
                                Text("Bouton Secondaire", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
            
            // Bouton Retour
            Button(
                onClick = onBack,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = try {
                        Color(android.graphics.Color.parseColor(primaryColor))
                    } catch (e: Exception) {
                        colors.accentPurple
                    }
                )
            ) {
                Text("Retour", color = Color.White, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun ColorPreviewItem(
    label: String,
    color: String,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            label,
            style = MaterialTheme.typography.bodyLarge,
            fontWeight = FontWeight.Medium
        )
        
        Row(
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .background(
                        try {
                            Color(android.graphics.Color.parseColor(color))
                        } catch (e: Exception) {
                            Color.Gray
                        },
                        RoundedCornerShape(8.dp)
                    )
            )
            Text(
                color,
                style = MaterialTheme.typography.bodyMedium,
                color = Color.Gray
            )
        }
    }
}

