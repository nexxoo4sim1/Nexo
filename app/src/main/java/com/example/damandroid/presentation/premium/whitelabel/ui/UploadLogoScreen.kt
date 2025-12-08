package com.example.damandroid.presentation.premium.whitelabel.ui

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.SubcomposeAsyncImage
import coil.compose.SubcomposeAsyncImageContent
import com.example.damandroid.ui.theme.rememberAppThemeColors
import com.example.damandroid.util.stringResource
import java.io.File

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UploadLogoScreen(
    currentLogoUrl: String? = null,
    onLogoSelected: (String) -> Unit, // URL du logo uploadé
    onBack: () -> Unit,
    isLoading: Boolean = false, // Indicateur de chargement pour l'upload
    modifier: Modifier = Modifier
) {
    val colors = rememberAppThemeColors(isDarkMode = false)
    val context = LocalContext.current
    
    // État pour stocker l'URI de l'image sélectionnée
    var selectedImageUri by remember { mutableStateOf<Uri?>(null) }
    var tempPhotoFile by remember { mutableStateOf<File?>(null) }
    
    // Launcher pour sélectionner une image depuis la galerie
    val galleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        uri?.let {
            selectedImageUri = it
            // Appeler le callback avec l'URI pour traitement ultérieur
            onLogoSelected(it.toString())
        }
    }
    
    // Launcher pour prendre une photo avec la caméra
    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success ->
        if (success && tempPhotoFile != null) {
            val uri = Uri.fromFile(tempPhotoFile)
            selectedImageUri = uri
            // Appeler le callback avec l'URI pour traitement ultérieur
            onLogoSelected(uri.toString())
        }
    }
    
    // Fonction pour créer un fichier temporaire pour la photo
    fun createImageFile(): File? {
        return try {
            val imageFileName = "LOGO_${System.currentTimeMillis()}.jpg"
            File(context.cacheDir, imageFileName).apply {
                parentFile?.mkdirs()
            }
        } catch (e: Exception) {
            null
        }
    }
    
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(com.example.damandroid.R.string.upload_logo)) },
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
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Zone de drop/upload
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(300.dp)
                    .clickable(
                        enabled = !isLoading,
                        onClick = {
                            // Ouvrir la galerie par défaut si on clique sur la zone
                            if (!isLoading) {
                                galleryLauncher.launch("image/*")
                            }
                        }
                    ),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(
                    containerColor = if (selectedImageUri == null && (currentLogoUrl == null || currentLogoUrl.isEmpty())) {
                        Color.White.copy(alpha = 0.5f)
                    } else {
                        Color.White
                    }
                ),
                elevation = CardDefaults.cardElevation(
                    defaultElevation = if (selectedImageUri != null || (currentLogoUrl != null && currentLogoUrl.isNotEmpty())) 4.dp else 2.dp
                )
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    when {
                        // Afficher l'image sélectionnée en priorité
                        selectedImageUri != null -> {
                            SubcomposeAsyncImage(
                                model = selectedImageUri,
                                contentDescription = "Logo sélectionné",
                                modifier = Modifier
                                    .size(150.dp)
                                    .clip(RoundedCornerShape(8.dp)),
                                contentScale = ContentScale.Crop,
                                loading = {
                                    Box(
                                        modifier = Modifier
                                            .size(150.dp)
                                            .background(Color.Gray.copy(alpha = 0.2f), RoundedCornerShape(8.dp)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(24.dp),
                                            color = Color.Gray
                                        )
                                    }
                                },
                                error = {
                                    Box(
                                        modifier = Modifier
                                            .size(150.dp)
                                            .background(Color.Gray.copy(alpha = 0.2f), RoundedCornerShape(8.dp)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            Icons.Default.Image,
                                            contentDescription = "Logo",
                                            modifier = Modifier.size(48.dp),
                                            tint = Color.Gray
                                        )
                                    }
                                },
                                success = {
                                    SubcomposeAsyncImageContent()
                                }
                            )
                            Spacer(modifier = Modifier.height(16.dp))
                            Text(
                                "Logo sélectionné",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Medium
                            )
                        }
                        // Afficher le logo actuel si disponible
                        currentLogoUrl != null && currentLogoUrl.isNotEmpty() -> {
                            SubcomposeAsyncImage(
                                model = currentLogoUrl,
                                contentDescription = "Logo actuel",
                                modifier = Modifier
                                    .size(150.dp)
                                    .clip(RoundedCornerShape(8.dp)),
                                contentScale = ContentScale.Crop,
                                loading = {
                                    Box(
                                        modifier = Modifier
                                            .size(150.dp)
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
                                            .size(150.dp)
                                            .background(Color.Gray.copy(alpha = 0.2f), RoundedCornerShape(8.dp))
                                    ) {
                                        Icon(
                                            Icons.Default.Image,
                                            contentDescription = "Logo",
                                            modifier = Modifier
                                                .align(Alignment.Center)
                                                .size(80.dp),
                                            tint = Color.Gray
                                        )
                                    }
                                },
                                success = {
                                    SubcomposeAsyncImageContent()
                                }
                            )
                            Spacer(modifier = Modifier.height(16.dp))
                            Text(
                                "Logo actuel",
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                        // Zone vide pour sélectionner
                        else -> {
                            Icon(
                                Icons.Default.Image,
                                contentDescription = null,
                                modifier = Modifier.size(80.dp),
                                tint = Color.Gray
                            )
                            Spacer(modifier = Modifier.height(16.dp))
                            Text(
                                "Glissez votre logo ici",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                "ou cliquez pour sélectionner",
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.secondaryText
                            )
                        }
                    }
                }
            }
            
            // Informations sur les formats
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        "Formats acceptés",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        "PNG, JPG, SVG, WebP",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Text(
                        "Taille max : 5 MB",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Text(
                        "Taille recommandée : 512x512 pixels minimum",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.secondaryText
                    )
                }
            }
            
            // Boutons d'action
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedButton(
                    onClick = {
                        // Ouvrir la galerie
                        galleryLauncher.launch("image/*")
                    },
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Default.PhotoLibrary, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Galerie")
                }
                
                OutlinedButton(
                    onClick = {
                        // Prendre une photo
                        val photoFile = createImageFile()
                        if (photoFile != null) {
                            tempPhotoFile = photoFile
                            val uri = Uri.fromFile(photoFile)
                            cameraLauncher.launch(uri)
                        }
                    },
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Default.CameraAlt, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(stringResource(com.example.damandroid.R.string.photo))
                }
            }
            
            // Boutons de confirmation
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
                        // Confirmer l'upload
                        // L'URI a déjà été passé à onLogoSelected lors de la sélection
                        // Ce bouton confirme juste le choix
                        if (selectedImageUri != null) {
                            onLogoSelected(selectedImageUri.toString())
                        } else if (currentLogoUrl != null) {
                            onLogoSelected(currentLogoUrl)
                        }
                    },
                    modifier = Modifier.weight(1f),
                    enabled = (selectedImageUri != null || currentLogoUrl != null) && !isLoading
                ) {
                    if (isLoading) {
                        Row(
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                color = Color.White,
                                strokeWidth = 2.dp
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(stringResource(com.example.damandroid.R.string.uploading))
                        }
                    } else {
                        Text(stringResource(com.example.damandroid.R.string.confirm))
                    }
                }
            }
        }
    }
}

