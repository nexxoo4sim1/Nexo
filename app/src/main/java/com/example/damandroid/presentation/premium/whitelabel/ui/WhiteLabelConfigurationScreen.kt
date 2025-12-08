package com.example.damandroid.presentation.premium.whitelabel.ui

import androidx.compose.animation.core.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.platform.LocalContext
import coil.compose.SubcomposeAsyncImage
import coil.compose.SubcomposeAsyncImageContent
import com.example.damandroid.presentation.premium.whitelabel.viewmodel.WhiteLabelViewModel
import com.example.damandroid.ui.theme.rememberAppThemeColors
import com.example.damandroid.util.stringResource

@Composable
fun WhiteLabelConfigurationRoute(
    viewModel: WhiteLabelViewModel,
    onBack: () -> Unit,
    onUploadLogo: () -> Unit,
    onPickColor: (String) -> Unit, // "primary", "secondary", "accent"
    onPreview: () -> Unit,
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.uiState.collectAsState()
    val context = LocalContext.current
    WhiteLabelConfigurationScreen(
        uiState = uiState,
        onBack = onBack,
        onUploadLogo = onUploadLogo,
        onPickColor = onPickColor,
        onPreview = onPreview,
        onSave = { logoUrl, primaryColor, secondaryColor, accentColor, fontFamily, companyName, companyEmail, hideNexo, footerText ->
            viewModel.createOrUpdateWhiteLabel(
                logoUrl = logoUrl,
                primaryColor = primaryColor,
                secondaryColor = secondaryColor,
                accentColor = accentColor,
                fontFamily = fontFamily,
                companyName = companyName,
                companyEmail = companyEmail,
                hideNexoBranding = hideNexo,
                footerText = footerText,
                context = context
            )
        },
        onToggle = { enabled ->
            viewModel.toggleWhiteLabel(enabled)
        },
        onClearError = { viewModel.clearError() },
        onClearSuccess = { viewModel.clearSuccess() },
        modifier = modifier
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WhiteLabelConfigurationScreen(
    uiState: com.example.damandroid.presentation.premium.whitelabel.model.WhiteLabelUiState,
    onBack: () -> Unit,
    onUploadLogo: () -> Unit,
    onPickColor: (String) -> Unit,
    onPreview: () -> Unit,
    onSave: (
        logoUrl: String?,
        primaryColor: String?,
        secondaryColor: String?,
        accentColor: String?,
        fontFamily: String?,
        companyName: String?,
        companyEmail: String?,
        hideNexo: Boolean?,
        footerText: String?
    ) -> Unit,
    onToggle: (Boolean) -> Unit,
    onClearError: () -> Unit,
    onClearSuccess: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = rememberAppThemeColors(isDarkMode = false)
    val isDark = colors.isDark
    
    // États locaux pour les champs - utiliser les valeurs draft ou les valeurs sauvegardées
    var logoUrl by remember { 
        mutableStateOf(uiState.draftLogoUrl ?: uiState.whiteLabel?.logoUrl ?: "") 
    }
    var primaryColor by remember { 
        mutableStateOf(uiState.draftPrimaryColor ?: uiState.whiteLabel?.primaryColor ?: "#1A1A2E") 
    }
    var secondaryColor by remember { 
        mutableStateOf(uiState.draftSecondaryColor ?: uiState.whiteLabel?.secondaryColor ?: "#FFFFFF") 
    }
    var accentColor by remember { 
        mutableStateOf(uiState.draftAccentColor ?: uiState.whiteLabel?.accentColor ?: "#FFD700") 
    }
    var fontFamily by remember { mutableStateOf(uiState.whiteLabel?.fontFamily ?: "Roboto") }
    var companyName by remember { mutableStateOf(uiState.whiteLabel?.companyName ?: "") }
    var companyEmail by remember { mutableStateOf(uiState.whiteLabel?.companyEmail ?: "") }
    var hideNexoBranding by remember { mutableStateOf(uiState.whiteLabel?.hideNexoBranding ?: false) }
    var footerText by remember { mutableStateOf(uiState.whiteLabel?.footerText ?: "") }
    
    // Mettre à jour les valeurs quand whiteLabel change OU quand les valeurs draft changent
    LaunchedEffect(uiState.whiteLabel, uiState.draftLogoUrl, uiState.draftPrimaryColor, uiState.draftSecondaryColor, uiState.draftAccentColor) {
        // Utiliser les valeurs draft en priorité, sinon les valeurs sauvegardées
        logoUrl = uiState.draftLogoUrl ?: uiState.whiteLabel?.logoUrl ?: ""
        primaryColor = uiState.draftPrimaryColor ?: uiState.whiteLabel?.primaryColor ?: "#1A1A2E"
        secondaryColor = uiState.draftSecondaryColor ?: uiState.whiteLabel?.secondaryColor ?: "#FFFFFF"
        accentColor = uiState.draftAccentColor ?: uiState.whiteLabel?.accentColor ?: "#FFD700"
        
        // Toujours mettre à jour depuis whiteLabel pour les autres champs
        uiState.whiteLabel?.let {
            fontFamily = it.fontFamily ?: "Roboto"
            companyName = it.companyName ?: ""
            companyEmail = it.companyEmail ?: ""
            hideNexoBranding = it.hideNexoBranding
            footerText = it.footerText ?: ""
        } ?: run {
            // Si whiteLabel est null, réinitialiser aux valeurs par défaut
            fontFamily = "Roboto"
            companyName = ""
            companyEmail = ""
            hideNexoBranding = false
            footerText = ""
        }
    }
    
    Scaffold(
        topBar = {
            // Header avec gradient animé
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(64.dp)
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(
                                colors.accentPurple,
                                colors.accentPink,
                                colors.accentBlue
                            )
                        )
                    )
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    IconButton(onClick = onBack) {
                        Icon(
                            Icons.Default.ArrowBack,
                            contentDescription = "Back",
                            tint = Color.White
                        )
                    }
                    Text(
                        "White Label Solution",
                        fontWeight = FontWeight.Bold,
                        fontSize = 20.sp,
                        color = Color.White,
                        letterSpacing = 0.5.sp
                    )
                }
            }
        }
    ) { paddingValues ->
        Box(
            modifier = modifier
                .fillMaxSize()
                .background(colors.backgroundGradient)
        ) {
            // Orbs flottants animés en arrière-plan
            FloatingWhiteLabelOrbs(colors)
            
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(24.dp)
            ) {
                // Prévisualisation premium avec animations
                PremiumPreviewCard(
                    logoUrl = logoUrl,
                    companyName = companyName,
                    primaryColor = primaryColor,
                    secondaryColor = secondaryColor,
                    accentColor = accentColor,
                    colors = colors
                )
                
                // Section 1: Logo - Design Premium
                PremiumConfigurationSection(
                    title = "1. Logo",
                    icon = Icons.Default.Image,
                    colors = colors,
                    number = 1
                ) {
                    if (logoUrl.isNotEmpty()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(20.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            // Afficher l'image du logo sélectionné
                            Box {
                                // Effet de glow
                                Box(
                                    modifier = Modifier
                                        .size(100.dp)
                                        .clip(RoundedCornerShape(18.dp))
                                        .background(
                                            Brush.linearGradient(
                                                listOf(
                                                    colors.accentPurple.copy(alpha = 0.25f),
                                                    colors.accentPink.copy(alpha = 0.25f),
                                                    colors.accentBlue.copy(alpha = 0.2f)
                                                )
                                            )
                                        )
                                        .blur(8.dp)
                                        .offset(x = 2.dp, y = 2.dp)
                                )
                                // Container pour l'image
                                Box(
                                    modifier = Modifier
                                        .size(100.dp)
                                        .clip(RoundedCornerShape(18.dp))
                                        .background(
                                            Brush.linearGradient(
                                                listOf(
                                                    colors.accentPurple.copy(alpha = 0.2f),
                                                    colors.accentPink.copy(alpha = 0.2f)
                                                )
                                            )
                                        )
                                        .border(
                                            3.dp,
                                            colors.accentPurple.copy(alpha = 0.4f),
                                            RoundedCornerShape(18.dp)
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    // Afficher l'image réelle
                                    SubcomposeAsyncImage(
                                        model = logoUrl,
                                        contentDescription = "Logo",
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .clip(RoundedCornerShape(12.dp)),
                                        contentScale = ContentScale.Fit,
                                        loading = {
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxSize()
                                                    .background(Color.Gray.copy(alpha = 0.2f), RoundedCornerShape(12.dp)),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                CircularProgressIndicator(
                                                    modifier = Modifier.size(24.dp),
                                                    color = colors.accentPurple,
                                                    strokeWidth = 2.dp
                                                )
                                            }
                                        },
                                        error = {
                                            // Fallback si l'image ne charge pas
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxSize()
                                                    .background(Color.Gray.copy(alpha = 0.1f), RoundedCornerShape(12.dp)),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(
                                                    Icons.Default.Image,
                                                    contentDescription = "Logo",
                                                    tint = colors.accentPurple.copy(alpha = 0.6f),
                                                    modifier = Modifier.size(48.dp)
                                                )
                                            }
                                        },
                                        success = {
                                            SubcomposeAsyncImageContent()
                                        }
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.weight(1f))
                            PremiumButton(
                                text = stringResource(com.example.damandroid.R.string.change),
                                onClick = onUploadLogo,
                                colors = colors,
                                icon = Icons.Default.Edit
                            )
                        }
                    } else {
                        PremiumButton(
                            text = stringResource(com.example.damandroid.R.string.upload_logo),
                            onClick = onUploadLogo,
                            colors = colors,
                            icon = Icons.Default.Add,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        stringResource(com.example.damandroid.R.string.file_formats),
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.secondaryText,
                        fontSize = 12.sp
                    )
                }
                
                // Section 2: Couleurs - Design Premium
                PremiumConfigurationSection(
                    title = "2. ${stringResource(com.example.damandroid.R.string.colors)}",
                    icon = Icons.Default.Palette,
                    colors = colors,
                    number = 2
                ) {
                    EnhancedColorPickerRow(
                        label = stringResource(com.example.damandroid.R.string.primary_color),
                        color = primaryColor,
                        colors = colors,
                        onColorClick = { onPickColor("primary") }
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    EnhancedColorPickerRow(
                        label = stringResource(com.example.damandroid.R.string.secondary_color),
                        color = secondaryColor,
                        colors = colors,
                        onColorClick = { onPickColor("secondary") }
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    EnhancedColorPickerRow(
                        label = stringResource(com.example.damandroid.R.string.accent_color),
                        color = accentColor,
                        colors = colors,
                        onColorClick = { onPickColor("accent") }
                    )
                }
                
                // Section 3: Police - Design Premium
                PremiumConfigurationSection(
                    title = "3. Police",
                    icon = Icons.Default.TextFields,
                    colors = colors,
                    number = 3
                ) {
                    var expanded by remember { mutableStateOf(false) }
                    val fonts = listOf("Roboto", "Inter", "Open Sans", "Montserrat", "Poppins")
                    
                    ExposedDropdownMenuBox(
                        expanded = expanded,
                        onExpandedChange = { expanded = it }
                    ) {
                        OutlinedTextField(
                            value = fontFamily,
                            onValueChange = {},
                            readOnly = true,
                            label = { Text(stringResource(com.example.damandroid.R.string.select_font)) },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .menuAnchor(),
                            shape = RoundedCornerShape(12.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = colors.accentPurple,
                                unfocusedBorderColor = colors.outline.copy(alpha = 0.5f),
                                focusedLabelColor = colors.accentPurple,
                                unfocusedLabelColor = colors.secondaryText
                            )
                        )
                        ExposedDropdownMenu(
                            expanded = expanded,
                            onDismissRequest = { expanded = false }
                        ) {
                            fonts.forEach { font ->
                                DropdownMenuItem(
                                    text = { Text(font, color = colors.primaryText) },
                                    onClick = {
                                        fontFamily = font
                                        expanded = false
                                    }
                                )
                            }
                        }
                    }
                }
                
                // Section 4: Informations - Design Premium
                PremiumConfigurationSection(
                    title = "4. Informations",
                    icon = Icons.Default.Info,
                    colors = colors,
                    number = 4
                ) {
                    OutlinedTextField(
                        value = companyName,
                        onValueChange = { companyName = it },
                        label = { Text(stringResource(com.example.damandroid.R.string.company_name)) },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = colors.accentPurple,
                            unfocusedBorderColor = colors.outline.copy(alpha = 0.5f),
                            focusedLabelColor = colors.accentPurple,
                            unfocusedLabelColor = colors.secondaryText
                        )
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    OutlinedTextField(
                        value = companyEmail,
                        onValueChange = { companyEmail = it },
                        label = { Text(stringResource(com.example.damandroid.R.string.contact_email)) },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = colors.accentPurple,
                            unfocusedBorderColor = colors.outline.copy(alpha = 0.5f),
                            focusedLabelColor = colors.accentPurple,
                            unfocusedLabelColor = colors.secondaryText
                        )
                    )
                }
                
                // Section 5: Options - Design Premium
                PremiumConfigurationSection(
                    title = "5. Options",
                    icon = Icons.Default.Settings,
                    colors = colors,
                    number = 5
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            "Masquer \"Nexo Sports\"",
                            color = colors.primaryText,
                            fontSize = 15.sp
                        )
                        Switch(
                            checked = hideNexoBranding,
                            onCheckedChange = { hideNexoBranding = it },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = Color.White,
                                checkedTrackColor = colors.accentPurple,
                                uncheckedThumbColor = Color.White,
                                uncheckedTrackColor = colors.outline.copy(alpha = 0.5f)
                            )
                        )
                    }
                    Spacer(modifier = Modifier.height(16.dp))
                    OutlinedTextField(
                        value = footerText,
                        onValueChange = { footerText = it },
                        label = { Text(stringResource(com.example.damandroid.R.string.footer_text)) },
                        modifier = Modifier.fillMaxWidth(),
                        maxLines = 2,
                        shape = RoundedCornerShape(12.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = colors.accentPurple,
                            unfocusedBorderColor = colors.outline.copy(alpha = 0.5f),
                            focusedLabelColor = colors.accentPurple,
                            unfocusedLabelColor = colors.secondaryText
                        )
                    )
                }
                
                // Boutons d'action premium avec glow
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    PremiumOutlinedButton(
                        text = stringResource(com.example.damandroid.R.string.preview),
                        onClick = onPreview,
                        colors = colors,
                        icon = Icons.Default.Visibility,
                        modifier = Modifier.weight(1f)
                    )
                    PremiumGradientButton(
                        text = stringResource(com.example.damandroid.R.string.save_button),
                        onClick = {
                            val finalLogoUrl = uiState.draftLogoUrl ?: logoUrl.takeIf { it.isNotEmpty() }
                            val finalPrimaryColor = uiState.draftPrimaryColor ?: primaryColor
                            val finalSecondaryColor = uiState.draftSecondaryColor ?: secondaryColor
                            val finalAccentColor = uiState.draftAccentColor ?: accentColor
                            val finalFontFamily = uiState.draftFontFamily ?: fontFamily
                            
                            onSave(
                                finalLogoUrl,
                                finalPrimaryColor,
                                finalSecondaryColor,
                                finalAccentColor,
                                finalFontFamily,
                                companyName.takeIf { it.isNotEmpty() },
                                companyEmail.takeIf { it.isNotEmpty() },
                                hideNexoBranding,
                                footerText.takeIf { it.isNotEmpty() }
                            )
                        },
                        enabled = !uiState.isLoading,
                        isLoading = uiState.isLoading,
                        colors = colors,
                        modifier = Modifier.weight(1f)
                    )
                }
                
                // Toggle White Label Premium
                if (uiState.whiteLabel != null) {
                    PremiumToggleCard(
                        enabled = uiState.whiteLabel.enabled,
                        onToggle = { onToggle(it) },
                        colors = colors
                    )
                }
                
                Spacer(modifier = Modifier.height(20.dp))
            }
        }
    }
    
    // AlertDialog pour erreurs
    uiState.error?.let { error ->
        AlertDialog(
            onDismissRequest = onClearError,
            title = { Text(stringResource(com.example.damandroid.R.string.error_title), fontWeight = FontWeight.Bold) },
            text = { Text(error) },
            confirmButton = {
                TextButton(onClick = onClearError) {
                    Text(stringResource(com.example.damandroid.R.string.ok), color = colors.accentPurple)
                }
            },
            shape = RoundedCornerShape(16.dp)
        )
    }
    
    // AlertDialog pour succès
    uiState.success?.let { success ->
        AlertDialog(
            onDismissRequest = onClearSuccess,
            title = { Text(stringResource(com.example.damandroid.R.string.success_title), fontWeight = FontWeight.Bold) },
            text = { Text(success) },
            confirmButton = {
                TextButton(onClick = onClearSuccess) {
                    Text(stringResource(com.example.damandroid.R.string.ok), color = colors.accentPurple)
                }
            },
            shape = RoundedCornerShape(16.dp)
        )
    }
}

@Composable
private fun FloatingWhiteLabelOrbs(colors: com.example.damandroid.ui.theme.AppThemeColors) {
    val purple = colors.accentPurple
    val pink = colors.accentPink
    val blue = colors.accentBlue
    val glassSurface = colors.glassSurface

    Box(modifier = Modifier.fillMaxSize()) {
        // Orb 1 - Purple (top-left)
        val transition1 = rememberInfiniteTransition(label = "wl-orb1")
        val pulse1 by transition1.animateFloat(
            initialValue = 0.35f,
            targetValue = 0.18f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 3200, easing = LinearEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "wl-pulse1"
        )

        Box(
            modifier = Modifier
                .offset(x = 40.dp, y = 100.dp)
                .size(140.dp)
                .clip(CircleShape)
                .background(
                    Brush.radialGradient(
                        listOf(
                            purple.copy(alpha = pulse1),
                            glassSurface.copy(alpha = pulse1 * 0.6f),
                            Color.Transparent
                        )
                    )
                )
                .blur(56.dp)
        )

        // Orb 2 - Pink (bottom-right)
        val transition2 = rememberInfiniteTransition(label = "wl-orb2")
        val pulse2 by transition2.animateFloat(
            initialValue = 0.3f,
            targetValue = 0.15f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 3200, delayMillis = 800, easing = LinearEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "wl-pulse2"
        )

        Box(
            modifier = Modifier
                .offset(x = (-50).dp, y = (-40).dp)
                .size(160.dp)
                .clip(CircleShape)
                .background(
                    Brush.radialGradient(
                        listOf(
                            pink.copy(alpha = pulse2),
                            glassSurface.copy(alpha = pulse2 * 0.55f),
                            Color.Transparent
                        )
                    )
                )
                .blur(56.dp)
                .align(Alignment.BottomEnd)
        )

        // Orb 3 - Blue (center)
        val transition3 = rememberInfiniteTransition(label = "wl-orb3")
        val pulse3 by transition3.animateFloat(
            initialValue = 0.28f,
            targetValue = 0.14f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 3200, delayMillis = 1600, easing = LinearEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "wl-pulse3"
        )

        Box(
            modifier = Modifier
                .size(120.dp)
                .clip(CircleShape)
                .background(
                    Brush.radialGradient(
                        listOf(
                            blue.copy(alpha = pulse3),
                            glassSurface.copy(alpha = pulse3 * 0.6f),
                            Color.Transparent
                        )
                    )
                )
                .blur(48.dp)
                .align(Alignment.Center)
        )
    }
}

@Composable
private fun PremiumPreviewCard(
    logoUrl: String,
    companyName: String,
    primaryColor: String,
    secondaryColor: String,
    accentColor: String,
    colors: com.example.damandroid.ui.theme.AppThemeColors
) {
    val isDark = colors.isDark
    
    // Animation pour le scale de la carte
    val infiniteTransition = rememberInfiniteTransition(label = "preview-card")
    val scale by infiniteTransition.animateFloat(
        initialValue = 1.0f,
        targetValue = 1.02f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3000, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "preview-scale"
    )
    
    // Gradients multi-couleurs pour un effet premium
    val cardGlow = Brush.linearGradient(
        colors = listOf(
            colors.accentPurple.copy(alpha = if (isDark) 0.4f else 0.2f),
            colors.accentPink.copy(alpha = if (isDark) 0.35f else 0.18f),
            colors.accentBlue.copy(alpha = if (isDark) 0.3f else 0.15f)
        )
    )
    
    val cardSurface = if (isDark) colors.glassSurface.copy(alpha = 0.85f) else Color.White.copy(alpha = 0.92f)
    val cardBorder = if (isDark) colors.glassBorder.copy(alpha = 0.9f) else Color.White.copy(alpha = 0.9f)
    
    Box {
        // Triple glow effect pour plus de profondeur
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(240.dp)
                .clip(RoundedCornerShape(28.dp))
                .background(cardGlow)
                .blur(20.dp)
                .offset(x = 3.dp, y = 3.dp)
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(240.dp)
                .clip(RoundedCornerShape(28.dp))
                .background(cardGlow)
                .blur(16.dp)
                .offset(x = 2.dp, y = 2.dp)
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(240.dp)
                .clip(RoundedCornerShape(28.dp))
                .background(cardGlow)
                .blur(12.dp)
                .offset(x = 1.dp, y = 1.dp)
        )
        
        // Carte principale avec animation
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .scale(scale),
            shape = RoundedCornerShape(28.dp),
            colors = CardDefaults.cardColors(containerColor = cardSurface),
            border = BorderStroke(3.dp, cardBorder),
            elevation = CardDefaults.cardElevation(defaultElevation = 12.dp)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color.White.copy(alpha = 0.4f),
                                Color.Transparent
                            )
                        ),
                        RoundedCornerShape(28.dp)
                    )
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(28.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(20.dp)
                ) {
                    // Badge "Preview"
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = colors.accentPurple.copy(alpha = 0.15f),
                        border = BorderStroke(1.5.dp, colors.accentPurple.copy(alpha = 0.3f))
                    ) {
                        Text(
                            "✨ Prévisualisation",
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = colors.accentPurple,
                            letterSpacing = 0.5.sp
                        )
                    }
                    
                    if (logoUrl.isNotEmpty() || companyName.isNotEmpty()) {
                        // Logo avec effet premium
                        Box(
                            modifier = Modifier
                                .size(120.dp)
                                .clip(RoundedCornerShape(20.dp))
                                .background(
                                    Brush.linearGradient(
                                        listOf(
                                            colors.accentPurple.copy(alpha = 0.25f),
                                            colors.accentPink.copy(alpha = 0.25f),
                                            colors.accentBlue.copy(alpha = 0.2f)
                                        )
                                    )
                                )
                                .border(
                                    3.dp,
                                    colors.accentPurple.copy(alpha = 0.4f),
                                    RoundedCornerShape(20.dp)
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                Icons.Default.Image,
                                contentDescription = "Logo",
                                tint = colors.accentPurple,
                                modifier = Modifier.size(56.dp)
                            )
                        }
                    }
                    
                    if (companyName.isNotEmpty()) {
                        Text(
                            companyName,
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = colors.primaryText,
                            letterSpacing = 0.5.sp
                        )
                    }
                    
                    // Palette de couleurs avec design premium
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        PremiumColorBox(primaryColor, "Primaire", colors)
                        PremiumColorBox(secondaryColor, "Secondaire", colors)
                        PremiumColorBox(accentColor, "Accent", colors)
                    }
                }
            }
        }
    }
}

@Composable
private fun PremiumColorBox(colorHex: String, label: String, colors: com.example.damandroid.ui.theme.AppThemeColors) {
    val colorValue = try {
        Color(android.graphics.Color.parseColor(colorHex))
    } catch (e: Exception) {
        Color.Gray
    }
    
    // Animation pour chaque couleur
    val infiniteTransition = rememberInfiniteTransition(label = "color-$label")
    val scale by infiniteTransition.animateFloat(
        initialValue = 1.0f,
        targetValue = 1.08f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2000, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "color-scale-$label"
    )
    
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Box(
            modifier = Modifier
                .size(64.dp)
                .scale(scale)
                .clip(RoundedCornerShape(16.dp))
                .background(colorValue)
                .border(
                    4.dp,
                    if (colorValue == Color.White || colorValue == Color(0xFFFFFFFF)) {
                        colors.outline.copy(alpha = 0.4f)
                    } else {
                        Color.White.copy(alpha = 0.5f)
                    },
                    RoundedCornerShape(16.dp)
                )
        )
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                label,
                style = MaterialTheme.typography.bodySmall,
                fontSize = 12.sp,
                color = colors.primaryText,
                fontWeight = FontWeight.Bold
            )
            Text(
                colorHex.uppercase(),
                style = MaterialTheme.typography.bodySmall,
                fontSize = 10.sp,
                color = colors.mutedText,
                fontWeight = FontWeight.Medium
            )
        }
    }
}

@Composable
private fun PremiumButton(
    text: String,
    onClick: () -> Unit,
    colors: com.example.damandroid.ui.theme.AppThemeColors,
    icon: ImageVector? = null,
    modifier: Modifier = Modifier
) {
    Box(modifier = modifier) {
        // Glow effect
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(
                    Brush.horizontalGradient(
                        listOf(
                            colors.accentPurple.copy(alpha = 0.4f),
                            colors.accentPink.copy(alpha = 0.35f)
                        )
                    )
                )
                .blur(12.dp)
                .offset(x = 2.dp, y = 2.dp)
        )
        
        Button(
            onClick = onClick,
            modifier = Modifier.fillMaxWidth(),
            colors = ButtonDefaults.buttonColors(
                containerColor = Color.Transparent
            ),
            contentPadding = PaddingValues(0.dp),
            shape = RoundedCornerShape(16.dp)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp)
                    .background(
                        Brush.horizontalGradient(
                            listOf(colors.accentPurple, colors.accentPink)
                        ),
                        RoundedCornerShape(16.dp)
                    )
                    .padding(horizontal = 20.dp),
                contentAlignment = Alignment.Center
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    icon?.let {
                        Icon(
                            it,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Text(
                        text,
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp,
                        letterSpacing = 0.5.sp
                    )
                }
            }
        }
    }
}

@Composable
private fun PremiumGradientButton(
    text: String,
    onClick: () -> Unit,
    enabled: Boolean,
    isLoading: Boolean,
    colors: com.example.damandroid.ui.theme.AppThemeColors,
    modifier: Modifier = Modifier
) {
    Box(modifier = modifier) {
        // Glow effect
        if (enabled) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(
                        Brush.horizontalGradient(
                            listOf(
                                colors.accentPurple.copy(alpha = 0.5f),
                                colors.accentPink.copy(alpha = 0.45f)
                            )
                        )
                    )
                    .blur(14.dp)
                    .offset(x = 2.dp, y = 2.dp)
            )
        }
        
        Button(
            onClick = onClick,
            enabled = enabled,
            modifier = Modifier.fillMaxWidth(),
            colors = ButtonDefaults.buttonColors(
                containerColor = Color.Transparent,
                disabledContainerColor = Color.Transparent
            ),
            contentPadding = PaddingValues(0.dp),
            shape = RoundedCornerShape(18.dp)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp)
                    .background(
                        if (enabled) {
                            Brush.horizontalGradient(
                                listOf(colors.accentPurple, colors.accentPink, colors.accentBlue)
                            )
                        } else {
                            Brush.horizontalGradient(
                                listOf(
                                    colors.accentPurple.copy(alpha = 0.6f),
                                    colors.accentPink.copy(alpha = 0.6f)
                                )
                            )
                        },
                        RoundedCornerShape(18.dp)
                    )
                    .padding(horizontal = 20.dp),
                contentAlignment = Alignment.Center
            ) {
                if (isLoading) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(24.dp),
                        color = Color.White,
                        strokeWidth = 3.dp
                    )
                } else {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            Icons.Default.Check,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(22.dp)
                        )
                        Text(
                            text,
                            color = Color.White,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 16.sp,
                            letterSpacing = 0.5.sp
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PremiumOutlinedButton(
    text: String,
    onClick: () -> Unit,
    colors: com.example.damandroid.ui.theme.AppThemeColors,
    icon: ImageVector? = null,
    modifier: Modifier = Modifier
) {
    OutlinedButton(
        onClick = onClick,
        modifier = modifier,
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(2.5.dp, colors.accentPurple),
        contentPadding = PaddingValues(vertical = 16.dp)
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            icon?.let {
                Icon(
                    it,
                    contentDescription = null,
                    tint = colors.accentPurple,
                    modifier = Modifier.size(20.dp)
                )
            }
            Text(
                text,
                color = colors.accentPurple,
                fontWeight = FontWeight.Bold,
                fontSize = 15.sp,
                letterSpacing = 0.3.sp
            )
        }
    }
}

@Composable
private fun PremiumToggleCard(
    enabled: Boolean,
    onToggle: (Boolean) -> Unit,
    colors: com.example.damandroid.ui.theme.AppThemeColors
) {
    val isDark = colors.isDark
    val toggleGradient = if (enabled) {
        Brush.horizontalGradient(
            listOf(
                colors.accentPurple.copy(alpha = 0.2f),
                colors.accentPink.copy(alpha = 0.18f),
                colors.accentBlue.copy(alpha = 0.15f)
            )
        )
    } else {
        Brush.linearGradient(
            listOf(
                Color.Gray.copy(alpha = 0.1f),
                Color.Gray.copy(alpha = 0.08f)
            )
        )
    }
    
    Box {
        // Glow effect
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(24.dp))
                .background(toggleGradient)
                .blur(12.dp)
                .offset(x = 2.dp, y = 2.dp)
        )
        
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(
                containerColor = if (isDark) colors.glassSurface.copy(alpha = 0.85f) else Color.White.copy(alpha = 0.95f)
            ),
            border = BorderStroke(
                3.dp,
                if (enabled) colors.accentPurple.copy(alpha = 0.5f) else colors.outline.copy(alpha = 0.3f)
            ),
            elevation = CardDefaults.cardElevation(defaultElevation = 8.dp)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color.White.copy(alpha = 0.3f),
                                Color.Transparent
                            )
                        ),
                        RoundedCornerShape(24.dp)
                    )
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(24.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                Icons.Default.AutoAwesome,
                                contentDescription = null,
                                tint = if (enabled) colors.accentPurple else colors.mutedText,
                                modifier = Modifier.size(24.dp)
                            )
                            Text(
                                "Activer White Label",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.ExtraBold,
                                color = colors.primaryText,
                                letterSpacing = 0.3.sp
                            )
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            "Activez votre configuration personnalisée",
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.secondaryText,
                            fontSize = 13.sp
                        )
                    }
                    
                    Spacer(modifier = Modifier.width(16.dp))
                    
                    Switch(
                        checked = enabled,
                        onCheckedChange = onToggle,
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Color.White,
                            checkedTrackColor = colors.accentPurple,
                            uncheckedThumbColor = Color.White,
                            uncheckedTrackColor = colors.outline.copy(alpha = 0.5f)
                        ),
                        modifier = Modifier.scale(1.2f)
                    )
                }
            }
        }
    }
}

@Composable
private fun PremiumConfigurationSection(
    title: String,
    icon: ImageVector,
    colors: com.example.damandroid.ui.theme.AppThemeColors,
    number: Int,
    content: @Composable ColumnScope.() -> Unit
) {
    val isDark = colors.isDark
    
    // Gradient pour chaque section
    val sectionGradient = when (number) {
        1 -> Brush.linearGradient(listOf(colors.accentPurple.copy(alpha = 0.15f), colors.accentPink.copy(alpha = 0.1f)))
        2 -> Brush.linearGradient(listOf(colors.accentPink.copy(alpha = 0.15f), colors.accentBlue.copy(alpha = 0.1f)))
        3 -> Brush.linearGradient(listOf(colors.accentBlue.copy(alpha = 0.15f), colors.accentPurple.copy(alpha = 0.1f)))
        4 -> Brush.linearGradient(listOf(colors.accentPurple.copy(alpha = 0.15f), colors.accentTeal.copy(alpha = 0.1f)))
        else -> Brush.linearGradient(listOf(colors.accentPink.copy(alpha = 0.15f), colors.accentPurple.copy(alpha = 0.1f)))
    }
    
    val cardSurface = if (isDark) colors.glassSurface.copy(alpha = 0.8f) else Color.White.copy(alpha = 0.95f)
    val cardBorder = if (isDark) colors.glassBorder.copy(alpha = 0.8f) else Color.White.copy(alpha = 0.9f)
    
    Box {
        // Glow effect pour chaque carte
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(24.dp))
                .background(sectionGradient)
                .blur(16.dp)
                .offset(x = 2.dp, y = 2.dp)
        )
        
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = cardSurface),
            border = BorderStroke(2.5.dp, cardBorder),
            elevation = CardDefaults.cardElevation(defaultElevation = 8.dp)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color.White.copy(alpha = 0.3f),
                                Color.Transparent
                            )
                        ),
                        RoundedCornerShape(24.dp)
                    )
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(24.dp),
                    verticalArrangement = Arrangement.spacedBy(20.dp)
                ) {
                    // Header avec badge numéro
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        // Badge numéro avec gradient
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.size(36.dp),
                            color = Color.Transparent
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(
                                        Brush.linearGradient(
                                            colors = listOf(
                                                colors.accentPurple,
                                                colors.accentPink
                                            )
                                        ),
                                        RoundedCornerShape(12.dp)
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    "$number",
                                    color = Color.White,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 16.sp
                                )
                            }
                        }
                        
                        Icon(
                            icon,
                            contentDescription = null,
                            tint = colors.accentPurple,
                            modifier = Modifier.size(28.dp)
                        )
                        
                        Text(
                            title,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.ExtraBold,
                            color = colors.primaryText,
                            letterSpacing = 0.3.sp
                        )
                    }
                    
                    // Contenu
                    content()
                }
            }
        }
    }
}

@Composable
private fun EnhancedColorPickerRow(
    label: String,
    color: String,
    colors: com.example.damandroid.ui.theme.AppThemeColors,
    onColorClick: () -> Unit
) {
    val colorValue = try {
        Color(android.graphics.Color.parseColor(color))
    } catch (e: Exception) {
        Color.Gray
    }
    
    // Animation pour la couleur
    val infiniteTransition = rememberInfiniteTransition(label = "color-row-$label")
    val scale by infiniteTransition.animateFloat(
        initialValue = 1.0f,
        targetValue = 1.05f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1500, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "color-row-scale-$label"
    )
    
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onColorClick),
        shape = RoundedCornerShape(16.dp),
        color = Color.Transparent
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    label,
                    color = colors.primaryText,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold
                )
            }
            
            Row(
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Cercle de couleur avec animation et glow
                Box {
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(colorValue.copy(alpha = 0.5f))
                            .blur(8.dp)
                            .offset(x = 2.dp, y = 2.dp)
                    )
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .scale(scale)
                            .clip(CircleShape)
                            .background(colorValue)
                            .border(
                                3.dp,
                                if (colorValue == Color.White || colorValue == Color(0xFFFFFFFF)) {
                                    colors.outline.copy(alpha = 0.4f)
                                } else {
                                    Color.White.copy(alpha = 0.5f)
                                },
                                CircleShape
                            )
                    )
                }
                
                Text(
                    color.uppercase(),
                    fontSize = 14.sp,
                    color = colors.secondaryText,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.sp
                )
                
                IconButton(
                    onClick = onColorClick,
                    modifier = Modifier.size(44.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = colors.accentPurple.copy(alpha = 0.15f),
                        border = BorderStroke(1.5.dp, colors.accentPurple.copy(alpha = 0.3f))
                    ) {
                        Icon(
                            Icons.Default.Edit,
                            contentDescription = "Changer couleur",
                            tint = colors.accentPurple,
                            modifier = Modifier
                                .size(44.dp)
                                .padding(10.dp)
                        )
                    }
                }
            }
        }
    }
}

