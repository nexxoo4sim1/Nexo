package com.example.damandroid.presentation.applyverification.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.clickable
import androidx.compose.animation.core.*
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Upload
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.ExperimentalMaterial3Api

import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Divider

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.launch
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Brush
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.damandroid.presentation.applyverification.model.ApplyVerificationUiState
import com.example.damandroid.presentation.applyverification.viewmodel.ApplyVerificationViewModel
import com.example.damandroid.ui.theme.AppThemeColors
import com.example.damandroid.ui.theme.LocalThemeController
import com.example.damandroid.ui.theme.rememberAppThemeColors
import com.example.damandroid.api.CoachVerificationAIResponse
import com.example.damandroid.api.LocationRepository
import com.example.damandroid.api.CityLocation
import kotlinx.coroutines.delay

private enum class LegacyUserType {
    COACH_TRAINER,
    CLUB_OWNER
}

private fun LegacyUserType.displayLabel(): String = when (this) {
    LegacyUserType.COACH_TRAINER -> "Coach / Trainer"
    LegacyUserType.CLUB_OWNER -> "Club Owner"
}

private fun LegacyUserType.keywordMatchers(): List<String> = when (this) {
    LegacyUserType.COACH_TRAINER -> listOf("coach", "trainer")
    LegacyUserType.CLUB_OWNER -> listOf("club", "owner")
}

private fun LegacyUserType.resolveOption(options: List<String>?): String {
    val keywords = keywordMatchers()
    val match = options?.firstOrNull { option ->
        val normalized = option.lowercase()
        keywords.any { keyword -> normalized.contains(keyword) }
    }
    return match ?: displayLabel()
}

private fun mapToLegacyUserType(value: String?): LegacyUserType? {
    val normalized = value?.lowercase()?.trim().orEmpty()
    return when {
        normalized.contains("club") || normalized.contains("owner") -> LegacyUserType.CLUB_OWNER
        normalized.contains("coach") || normalized.contains("trainer") -> LegacyUserType.COACH_TRAINER
        normalized.isBlank() -> null
        else -> null
    }
}

@Composable
fun ApplyVerificationRoute(
    viewModel: ApplyVerificationViewModel,
    onBack: (() -> Unit)? = null,
    onNavigateToCoachVerified: ((String, Double, List<String>) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.uiState.collectAsState()
    val verificationResult by viewModel.verificationResult.collectAsState()
    val isAlreadyVerified by viewModel.isAlreadyVerified.collectAsState()
    val themeController = LocalThemeController.current
    val theme = rememberAppThemeColors(themeController.isDarkMode)
    
    // État pour forcer l'affichage du formulaire même si vérifié
    var forceShowForm by remember { mutableStateOf(false) }
    
    // Recharger les données de vérification quand on arrive sur la page
    LaunchedEffect(Unit) {
        viewModel.checkIfAlreadyVerified()
    }
    
    // Stocker la valeur dans une variable locale pour éviter les problèmes de smart cast
    val verificationData = isAlreadyVerified
    
    // Si l'utilisateur est déjà vérifié et qu'on ne force pas le formulaire, afficher l'écran "Compte déjà vérifié"
    if (verificationData != null && !forceShowForm) {
        AlreadyVerifiedScreen(
            coachName = verificationData.coachName,
            confidenceScore = verificationData.confidenceScore,
            verificationReasons = verificationData.verificationReasons,
            onBack = onBack,
            onEditData = { 
                forceShowForm = true
                // Charger les données existantes quand l'utilisateur veut modifier
                viewModel.loadExistingData()
            },
            modifier = modifier
        )
        return
    }
    
    // Charger les données existantes si on force l'affichage du formulaire
    LaunchedEffect(forceShowForm) {
        if (forceShowForm && verificationData != null) {
            viewModel.loadExistingData()
        }
    }
    
    // Naviguer vers la page "Coach Verified" si la vérification a réussi
    LaunchedEffect(verificationResult) {
        verificationResult?.let { result ->
            if (result.isCoach) {
                // Afficher directement la page "Coach Vérifié!" après une vérification réussie
                // Recharger les données de vérification pour mettre à jour l'affichage
                viewModel.checkIfAlreadyVerified()
                // Réinitialiser forceShowForm après un délai pour que si on revient, on voie "Compte Déjà Vérifié"
                kotlinx.coroutines.delay(500)
                forceShowForm = false
                // Afficher directement la page "Coach Vérifié!"
                onNavigateToCoachVerified?.invoke(
                    uiState.fullName.ifBlank { "Coach" },
                    result.confidenceScore,
                    result.verificationReasons
                )
            }
        }
    }
    
    // Recharger les données quand isAlreadyVerified change (après une mise à jour)
    LaunchedEffect(isAlreadyVerified) {
        if (isAlreadyVerified != null && !forceShowForm) {
            // Les données ont été mises à jour, l'écran se mettra à jour automatiquement
            android.util.Log.d("ApplyVerificationRoute", "Verification data updated, screen will refresh")
        }
    }
    
    // Afficher l'alerte si la vérification a échoué
    verificationResult?.let { result ->
        if (!result.isCoach) {
            CoachVerificationFailedAlert(
                verificationResult = result,
                onDismiss = {
                    viewModel.dismissVerificationResult()
                },
                onRetry = {
                    viewModel.dismissVerificationResult()
                    // L'utilisateur peut modifier les données et réessayer
                },
                theme = theme
            )
        }
    }
    
    ApplyVerificationScreen(
        state = uiState,
        onBack = onBack,
        onSubmit = viewModel::submit,
        onDismissResult = viewModel::onDismissResult,
        onUserTypeSelected = viewModel::onUserTypeSelected,
        onFullNameChanged = viewModel::onFullNameChanged,
        onEmailChanged = viewModel::onEmailChanged,
        onAboutChanged = viewModel::onAboutChanged,
        onSpecializationChanged = viewModel::onSpecializationChanged,
        onClubNameChanged = viewModel::onClubNameChanged,
        onSportFocusChanged = viewModel::onSportFocusChanged,
        onYearsOfExperienceSelected = viewModel::onYearsOfExperienceSelected,
        onCertificationsChanged = viewModel::onCertificationsChanged,
        onLocationChanged = viewModel::onLocationChanged,
        onWebsiteChanged = viewModel::onWebsiteChanged,
        onDocumentsChanged = viewModel::onDocumentsChanged,
        modifier = modifier
    )
}

@Composable
fun ApplyVerificationScreen(
    state: ApplyVerificationUiState,
    onBack: (() -> Unit)?,
    onSubmit: () -> Unit,
    onDismissResult: () -> Unit,
    onUserTypeSelected: (String) -> Unit,
    onFullNameChanged: (String) -> Unit,
    onEmailChanged: (String) -> Unit,
    onAboutChanged: (String) -> Unit,
    onSpecializationChanged: (String) -> Unit,
    onClubNameChanged: (String) -> Unit,
    onSportFocusChanged: (String) -> Unit,
    onYearsOfExperienceSelected: (String) -> Unit,
    onCertificationsChanged: (String) -> Unit,
    onLocationChanged: (String) -> Unit,
    onWebsiteChanged: (String) -> Unit,
    onDocumentsChanged: (List<String>) -> Unit,
    modifier: Modifier = Modifier
) {
    when {
        state.isLoading -> LoadingState(modifier)
        state.error != null -> ErrorState(state.error, modifier)
        else -> LegacyApplyVerificationContent(
            state = state,
            onBack = onBack,
            onSubmit = onSubmit,
            onDismissResult = onDismissResult,
            onUserTypeSelected = onUserTypeSelected,
            onFullNameChanged = onFullNameChanged,
            onEmailChanged = onEmailChanged,
            onAboutChanged = onAboutChanged,
            onSpecializationChanged = onSpecializationChanged,
            onClubNameChanged = onClubNameChanged,
            onSportFocusChanged = onSportFocusChanged,
            onYearsOfExperienceSelected = onYearsOfExperienceSelected,
            onCertificationsChanged = onCertificationsChanged,
            onLocationChanged = onLocationChanged,
            onWebsiteChanged = onWebsiteChanged,
            onDocumentsChanged = onDocumentsChanged,
            modifier = modifier
        )
    }
}

@Composable
private fun LoadingState(modifier: Modifier = Modifier) {
    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        androidx.compose.material3.CircularProgressIndicator()
    }
}

@Composable
private fun ErrorState(message: String, modifier: Modifier = Modifier) {
    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Text(text = message, textAlign = TextAlign.Center)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun LegacyApplyVerificationContent(
    state: ApplyVerificationUiState,
    onBack: (() -> Unit)?,
    onSubmit: () -> Unit,
    onDismissResult: () -> Unit,
    onUserTypeSelected: (String) -> Unit,
    onFullNameChanged: (String) -> Unit,
    onEmailChanged: (String) -> Unit,
    onAboutChanged: (String) -> Unit,
    onSpecializationChanged: (String) -> Unit,
    onClubNameChanged: (String) -> Unit,
    onSportFocusChanged: (String) -> Unit,
    onYearsOfExperienceSelected: (String) -> Unit,
    onCertificationsChanged: (String) -> Unit,
    onLocationChanged: (String) -> Unit,
    onWebsiteChanged: (String) -> Unit,
    onDocumentsChanged: (List<String>) -> Unit,
    modifier: Modifier = Modifier
) {
    val themeController = LocalThemeController.current
    val theme = rememberAppThemeColors(themeController.isDarkMode)
    val yearsOptions = remember { (1..50).map { "$it years" } }

    var yearsExpanded by remember { mutableStateOf(false) }
    val selectedUserType = remember { mutableStateOf(mapToLegacyUserType(state.selectedUserType) ?: LegacyUserType.COACH_TRAINER) }

    LaunchedEffect(state.selectedUserType) {
        mapToLegacyUserType(state.selectedUserType)?.let { selectedUserType.value = it }
    }

    val defaultsInitialized = remember { mutableStateOf(false) }
    LaunchedEffect(state.isLoading, state.formOptions) {
        if (!defaultsInitialized.value && !state.isLoading) {
            val initialType = mapToLegacyUserType(state.selectedUserType) ?: LegacyUserType.COACH_TRAINER
            val resolved = initialType.resolveOption(state.formOptions?.userTypes)
            if (state.selectedUserType.isBlank()) {
                selectedUserType.value = initialType
                onUserTypeSelected(resolved)
            }
            if (state.fullName.isBlank()) onFullNameChanged("John Smith")
            if (state.specialization.isBlank()) onSpecializationChanged("Running, Fitness")
            if (state.clubName.isBlank()) onClubNameChanged("SportHub LA")
            if (state.sportFocus.isBlank()) onSportFocusChanged("Tennis, Swimming")
            defaultsInitialized.value = true
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(theme.backgroundGradient)
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 100.dp)
        ) {
            item {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color.Transparent),
                    color = theme.glassSurface,
                    shape = RoundedCornerShape(bottomStart = 24.dp, bottomEnd = 24.dp),
                    shadowElevation = 1.dp
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .windowInsetsPadding(WindowInsets.statusBars)
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = { onBack?.invoke() },
                            modifier = Modifier.size(40.dp),
                            enabled = onBack != null
                        ) {
                            Icon(
                                imageVector = Icons.Default.ArrowBack,
                                contentDescription = "Back",
                                tint = theme.primaryText,
                                modifier = Modifier.size(20.dp)
                            )
                        }

                        Text(
                            text = "Apply for Verification",
                            fontSize = 17.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = theme.primaryText
                        )

                        Spacer(modifier = Modifier.size(40.dp))
                    }
                }
            }

            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 20.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Text(
                        text = "I am a *",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium,
                        color = theme.secondaryText
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        val userTypeOptions = state.formOptions?.userTypes
                        UserTypeButton(
                            type = LegacyUserType.COACH_TRAINER,
                            isSelected = selectedUserType.value == LegacyUserType.COACH_TRAINER,
                            theme = theme,
                            modifier = Modifier.weight(1f)
                        ) {
                            selectedUserType.value = LegacyUserType.COACH_TRAINER
                            onUserTypeSelected(LegacyUserType.COACH_TRAINER.resolveOption(userTypeOptions))
                        }
                        UserTypeButton(
                            type = LegacyUserType.CLUB_OWNER,
                            isSelected = selectedUserType.value == LegacyUserType.CLUB_OWNER,
                            theme = theme,
                            modifier = Modifier.weight(1f)
                        ) {
                            selectedUserType.value = LegacyUserType.CLUB_OWNER
                            onUserTypeSelected(LegacyUserType.CLUB_OWNER.resolveOption(userTypeOptions))
                        }
                    }

                    OutlinedTextField(
                        value = state.fullName,
                        onValueChange = onFullNameChanged,
                        label = { Text("Full Name *", color = theme.secondaryText) },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        colors = legacyTextFieldColors(theme)
                    )

                    OutlinedTextField(
                        value = state.email,
                        onValueChange = onEmailChanged,
                        label = { Text("Email *", color = theme.secondaryText) },
                        placeholder = { Text("your.email@example.com") },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        colors = legacyTextFieldColors(theme),
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Email
                        )
                    )

                    OutlinedTextField(
                        value = state.about,
                        onValueChange = onAboutChanged,
                        label = { Text("About *") },
                        placeholder = { Text("Tell us about your coaching experience and philosophy...") },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(120.dp),
                        shape = RoundedCornerShape(12.dp),
                        minLines = 4,
                        colors = legacyTextFieldColors(theme)
                    )

                    if (selectedUserType.value == LegacyUserType.COACH_TRAINER) {
                        OutlinedTextField(
                            value = state.specialization,
                            onValueChange = onSpecializationChanged,
                            label = { Text("Specialization *") },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            colors = legacyTextFieldColors(theme)
                        )
                    } else {
                        OutlinedTextField(
                            value = state.clubName,
                            onValueChange = onClubNameChanged,
                            label = { Text("Club Name *") },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            colors = legacyTextFieldColors(theme)
                        )

                        OutlinedTextField(
                            value = state.sportFocus,
                            onValueChange = onSportFocusChanged,
                            label = { Text("Sport Focus *") },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            colors = legacyTextFieldColors(theme)
                        )
                    }

                    ExposedDropdownMenuBox(
                        expanded = yearsExpanded,
                        onExpandedChange = { yearsExpanded = !yearsExpanded }
                    ) {
                        OutlinedTextField(
                            value = state.yearsOfExperience,
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("Years of Experience *", color = theme.secondaryText) },
                            placeholder = { Text("Select years", color = theme.mutedText) },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = yearsExpanded) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .menuAnchor(),
                            shape = RoundedCornerShape(12.dp),
                            colors = legacyTextFieldColors(theme)
                        )
                        ExposedDropdownMenu(
                            expanded = yearsExpanded,
                            onDismissRequest = { yearsExpanded = false }
                        ) {
                            yearsOptions.forEach { option ->
                                DropdownMenuItem(
                                    text = { Text(option) },
                                    onClick = {
                                        yearsExpanded = false
                                        onYearsOfExperienceSelected(option)
                                    }
                                )
                            }
                        }
                    }

                    OutlinedTextField(
                        value = state.certifications,
                        onValueChange = onCertificationsChanged,
                        label = { Text("Certifications / License *") },
                        placeholder = {
                            Text(
                                if (selectedUserType.value == LegacyUserType.COACH_TRAINER) "NASM CPT, ACE, etc."
                                else "Business License Number"
                            )
                        },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        colors = legacyTextFieldColors(theme)
                    )

                    LocationAutocompleteField(
                        value = state.location,
                        onValueChange = onLocationChanged,
                        label = "Location *",
                        placeholder = "City, State",
                        modifier = Modifier.fillMaxWidth(),
                        theme = theme
                    )

                    OutlinedTextField(
                        value = state.website,
                        onValueChange = onWebsiteChanged,
                        label = { Text("Website / Social Media") },
                        placeholder = { Text("https://...") },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        colors = legacyTextFieldColors(theme)
                    )

                    DocumentUploadSection(
                        documents = state.documents,
                        onDocumentsChanged = onDocumentsChanged,
                        theme = theme
                    )

                    Button(
                        onClick = onSubmit,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .padding(top = 8.dp),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = theme.accentPurple)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Description,
                            contentDescription = null,
                            tint = theme.iconOnAccent,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.size(8.dp))
                        Text(
                            text = "Submit Application",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = theme.iconOnAccent
                        )
                    }

                    Text(
                        text = "By submitting, you agree to our verification process and terms of service.",
                        fontSize = 11.sp,
                        color = theme.mutedText,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 8.dp)
                    )
                }
            }
        }
    }

    if (state.submissionResult != null) {
        onDismissResult()
    }
}

@Composable
private fun UserTypeButton(
    type: LegacyUserType,
    isSelected: Boolean,
    theme: AppThemeColors,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        modifier = modifier.height(100.dp),
        shape = RoundedCornerShape(16.dp),
        color = if (isSelected) theme.subtleSurface else theme.glassSurface,
        border = BorderStroke(
            width = if (isSelected) 2.dp else 1.dp,
            color = if (isSelected) theme.accentBlue else theme.glassBorder
        ),
        shadowElevation = if (isSelected) 4.dp else 1.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = if (type == LegacyUserType.COACH_TRAINER) "🏆" else "🏢",
                fontSize = 32.sp
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = type.displayLabel(),
                fontSize = 13.sp,
                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                color = theme.primaryText
            )
        }
    }
}

/**
 * Écran affiché quand l'utilisateur ouvre la page de vérification mais est déjà vérifié
 */
@Composable
fun AlreadyVerifiedScreen(
    coachName: String,
    confidenceScore: Double,
    verificationReasons: List<String>,
    onBack: (() -> Unit)?,
    onEditData: () -> Unit,
    modifier: Modifier = Modifier
) {
    val themeController = LocalThemeController.current
    val theme = rememberAppThemeColors(themeController.isDarkMode)
    
    // Animation pour l'icône de vérification
    val infiniteTransition = rememberInfiniteTransition(label = "verification")
    val scale by infiniteTransition.animateFloat(
        initialValue = 1f,
        targetValue = 1.1f,
        animationSpec = infiniteRepeatable(
            animation = tween(1000, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "scale"
    )
    
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFF10B981), // Green
                        Color(0xFF059669), // Darker Green
                        Color(0xFF047857)  // Dark Green
                    )
                )
            )
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Header avec bouton retour
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (onBack != null) {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.Default.ArrowBack,
                            contentDescription = "Retour",
                            tint = Color.White
                        )
                    }
                } else {
                    Spacer(modifier = Modifier.size(48.dp))
                }
                Spacer(modifier = Modifier.weight(1f))
            }
            
            // Contenu scrollable
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(24.dp)
            ) {
                Spacer(modifier = Modifier.height(32.dp))
                
                // Icône de vérification animée
                Box(
                    modifier = Modifier
                        .size(120.dp)
                        .scale(scale)
                        .clip(CircleShape)
                        .background(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    Color.White.copy(alpha = 0.3f),
                                    Color.White.copy(alpha = 0.1f)
                                )
                            )
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Verified,
                        contentDescription = null,
                        modifier = Modifier.size(80.dp),
                        tint = Color.White
                    )
                }
                
                // Titre principal
                Text(
                    text = "Compte Déjà Vérifié",
                    fontSize = 32.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    textAlign = TextAlign.Center
                )
                
                // Message
                Text(
                    text = "Félicitations $coachName !\nVotre compte est déjà vérifié comme coach.",
                    fontSize = 18.sp,
                    color = Color.White.copy(alpha = 0.9f),
                    textAlign = TextAlign.Center,
                    lineHeight = 24.sp
                )
                
                Spacer(modifier = Modifier.height(16.dp))
                
                // Card avec les détails de vérification
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    color = Color.White.copy(alpha = 0.15f)
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        // Score de confiance
                        Column {
                            Text(
                                text = "Score de Confiance",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = Color.White.copy(alpha = 0.8f)
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            LinearProgressIndicator(
                                progress = { confidenceScore.toFloat() },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(8.dp)
                                    .clip(RoundedCornerShape(4.dp)),
                                color = Color.White,
                                trackColor = Color.White.copy(alpha = 0.3f)
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "${(confidenceScore * 100).toInt()}%",
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                        }
                        
                        // Raisons de vérification
                        if (verificationReasons.isNotEmpty()) {
                            Column {
                                Text(
                                    text = "Raisons de Vérification",
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = Color.White.copy(alpha = 0.8f)
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                verificationReasons.forEach { reason ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = 4.dp),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.CheckCircle,
                                            contentDescription = null,
                                            modifier = Modifier.size(20.dp),
                                            tint = Color.White
                                        )
                                        Text(
                                            text = reason,
                                            fontSize = 14.sp,
                                            color = Color.White.copy(alpha = 0.9f),
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
                
                Spacer(modifier = Modifier.height(32.dp))
            }
            
            // Boutons d'action
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Bouton modifier mes données
                OutlinedButton(
                    onClick = onEditData,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp),
                    colors = ButtonDefaults.outlinedButtonColors(
                        contentColor = Color.White
                    ),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(2.dp, Color.White.copy(alpha = 0.7f))
                ) {
                    Icon(
                        imageVector = Icons.Default.Description,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Modifier mes données",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                
                // Bouton continuer
                Button(
                    onClick = { onBack?.invoke() },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color.White,
                        contentColor = Color(0xFF059669)
                    ),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text(
                        text = "Continuer",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }
}

@Composable
private fun legacyTextFieldColors(theme: AppThemeColors) = OutlinedTextFieldDefaults.colors(
    focusedContainerColor = theme.glassSurface,
    unfocusedContainerColor = theme.glassSurface,
    focusedBorderColor = theme.accentPurple,
    unfocusedBorderColor = theme.glassBorder,
    unfocusedTextColor = theme.primaryText,
    focusedTextColor = theme.primaryText,
    cursorColor = theme.primaryText,
    unfocusedLabelColor = theme.secondaryText,
    focusedLabelColor = theme.primaryText
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun LocationAutocompleteField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    placeholder: String,
    modifier: Modifier = Modifier,
    theme: AppThemeColors
) {
    var expanded by remember { mutableStateOf(false) }
    var suggestions by remember { mutableStateOf<List<CityLocation>>(emptyList()) }
    var isLoading by remember { mutableStateOf(false) }
    val locationRepository = remember { LocationRepository() }
    val coroutineScope = rememberCoroutineScope()
    
    // Rechercher des suggestions quand la valeur change
    LaunchedEffect(value) {
        if (value.length >= 2) {
            isLoading = true
            delay(300) // Debounce pour éviter trop de requêtes
            coroutineScope.launch {
                try {
                    val results = locationRepository.searchCities(value)
                    suggestions = results
                    expanded = results.isNotEmpty()
                    isLoading = false
                } catch (e: Exception) {
                    android.util.Log.e("LocationAutocomplete", "Error searching cities: ${e.message}")
                    suggestions = emptyList()
                    expanded = false
                    isLoading = false
                }
            }
        } else {
            suggestions = emptyList()
            expanded = false
            isLoading = false
        }
    }
    
    Column(modifier = modifier) {
        OutlinedTextField(
            value = value,
            onValueChange = { newValue ->
                onValueChange(newValue)
                if (newValue.length >= 2) {
                    expanded = true
                } else {
                    expanded = false
                }
            },
            label = { Text(label, color = theme.secondaryText) },
            placeholder = { Text(placeholder) },
            trailingIcon = {
                if (isLoading) {
                    androidx.compose.material3.CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        color = theme.accentPurple
                    )
                }
            },
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp),
            colors = legacyTextFieldColors(theme)
        )
        
        // Dropdown avec suggestions
        if (expanded && suggestions.isNotEmpty()) {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 200.dp),
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = theme.glassSurface),
                elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                ) {
                    suggestions.forEach { city ->
                        androidx.compose.material3.Divider(color = theme.glassBorder)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    onValueChange(city.getDisplayName())
                                    expanded = false
                                }
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = city.getDisplayName(),
                                fontSize = 14.sp,
                                color = theme.primaryText
                            )
                        }
                    }
                }
            }
        }
    }
}

