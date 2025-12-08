package com.example.damandroid.domain.usecase

import android.net.Uri
import android.content.Context
import com.example.damandroid.api.FileUploadApiService
import com.example.damandroid.api.FileUploadResponse
import com.example.damandroid.auth.UserSession
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.RequestBody.Companion.asRequestBody
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.File
import java.io.FileOutputStream
import java.io.InputStream

/**
 * Use case pour uploader un document de vérification (image ou PDF)
 */
class UploadVerificationDocument(
    private val apiService: FileUploadApiService
) {
    
    /**
     * Upload un document depuis une URI
     * 
     * @param uri L'URI du fichier à uploader
     * @param context Le contexte Android
     * @return L'URL du fichier uploadé ou une erreur
     */
    suspend operator fun invoke(
        uri: Uri,
        context: Context
    ): Result<String> {
        return try {
            val token = UserSession.token ?: return Result.failure(
                Exception("Token d'authentification manquant")
            )
            
            // Lire le fichier depuis l'URI
            val inputStream: InputStream? = context.contentResolver.openInputStream(uri)
            if (inputStream == null) {
                return Result.failure(Exception("Impossible de lire le fichier"))
            }
            
            // Créer un fichier temporaire
            val mimeType = context.contentResolver.getType(uri) ?: "application/octet-stream"
            val extension = when {
                mimeType.contains("image") -> if (mimeType.contains("png")) "png" else "jpg"
                mimeType.contains("pdf") -> "pdf"
                else -> "bin"
            }
            
            val tempFile = File(context.cacheDir, "upload_${System.currentTimeMillis()}.$extension")
            FileOutputStream(tempFile).use { output ->
                inputStream.copyTo(output)
            }
            
            // Créer le MultipartBody.Part
            val requestFile = tempFile.asRequestBody(mimeType.toMediaType())
            val body = MultipartBody.Part.createFormData("file", tempFile.name, requestFile)
            
            // Uploader le fichier
            val response = apiService.uploadFile("Bearer $token", body)
            
            // Nettoyer le fichier temporaire
            tempFile.delete()
            
            if (response.isSuccessful && response.body() != null) {
                Result.success(response.body()!!.url)
            } else {
                Result.failure(
                    Exception("Erreur upload: ${response.code()} - ${response.message()}")
                )
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}

