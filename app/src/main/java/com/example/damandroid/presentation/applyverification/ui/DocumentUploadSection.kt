package com.example.damandroid.presentation.applyverification.ui

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Upload
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.damandroid.domain.usecase.UploadVerificationDocument
import com.example.damandroid.api.RetrofitClient
import com.example.damandroid.ui.theme.AppThemeColors
import kotlinx.coroutines.launch

@Composable
fun DocumentUploadSection(
    documents: List<String>,
    onDocumentsChanged: (List<String>) -> Unit,
    theme: AppThemeColors,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    var isUploading by remember { mutableStateOf(false) }
    var uploadError by remember { mutableStateOf<String?>(null) }
    
    val uploadDocument = remember {
        UploadVerificationDocument(RetrofitClient.fileUploadApiService)
    }
    
    // File picker pour images et PDFs
    val filePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        uri?.let {
            isUploading = true
            uploadError = null
            
            coroutineScope.launch {
                uploadDocument(it, context)
                    .onSuccess { url ->
                        onDocumentsChanged(documents + url)
                        isUploading = false
                    }
                    .onFailure { error ->
                        uploadError = error.message
                        isUploading = false
                    }
            }
        }
    }
    
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = "Upload Verification Documents *",
            fontSize = 14.sp,
            fontWeight = FontWeight.Medium,
            color = theme.secondaryText
        )
        
        // Zone d'upload
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .height(140.dp)
                .clickable(enabled = !isUploading) {
                    filePickerLauncher.launch("*/*") // Permet de sélectionner tous les types de fichiers
                },
            shape = RoundedCornerShape(16.dp),
            color = theme.subtleSurface,
            border = BorderStroke(2.dp, theme.glassBorder)
        ) {
            Column(
                modifier = Modifier.fillMaxSize(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                if (isUploading) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(40.dp),
                        color = theme.accentPink
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "Upload en cours...",
                        fontSize = 13.sp,
                        color = theme.primaryText
                    )
                } else {
                    Icon(
                        imageVector = Icons.Default.Upload,
                        contentDescription = null,
                        tint = theme.accentPink,
                        modifier = Modifier.size(40.dp)
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "Upload ID, Certifications, or Business License",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                        color = theme.primaryText,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "PDF, JPG, or PNG (max 5MB)",
                        fontSize = 11.sp,
                        color = theme.mutedText,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
        
        // Afficher l'erreur d'upload si présente
        uploadError?.let { error ->
            Text(
                text = "Erreur: $error",
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.error,
                modifier = Modifier.padding(horizontal = 4.dp)
            )
        }
        
        // Liste des documents uploadés
        if (documents.isNotEmpty()) {
            LazyRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(documents) { docUrl ->
                    DocumentChip(
                        url = docUrl,
                        onRemove = {
                            onDocumentsChanged(documents - docUrl)
                        },
                        theme = theme
                    )
                }
            }
        }
    }
}

@Composable
fun DocumentChip(
    url: String,
    onRemove: () -> Unit,
    theme: AppThemeColors,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(
            containerColor = theme.subtleSurface
        ),
        border = BorderStroke(1.dp, theme.glassBorder)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = url.take(30) + if (url.length > 30) "..." else "",
                fontSize = 12.sp,
                color = theme.primaryText,
                maxLines = 1
            )
            IconButton(
                onClick = onRemove,
                modifier = Modifier.size(20.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = "Supprimer",
                    modifier = Modifier.size(16.dp),
                    tint = theme.mutedText
                )
            }
        }
    }
}

