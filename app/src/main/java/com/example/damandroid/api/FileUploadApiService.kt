package com.example.damandroid.api

import okhttp3.MultipartBody
import retrofit2.Response
import retrofit2.http.Header
import retrofit2.http.Multipart
import retrofit2.http.POST
import retrofit2.http.Part

/**
 * Service API pour uploader des fichiers (images, PDFs)
 */
interface FileUploadApiService {
    
    /**
     * Upload un fichier (image ou PDF)
     * POST /files/upload
     * 
     * @param file Le fichier à uploader (MultipartBody.Part)
     * @return L'URL du fichier uploadé
     */
    @Multipart
    @POST("files/upload")
    suspend fun uploadFile(
        @Header("Authorization") bearerToken: String,
        @Part file: MultipartBody.Part
    ): Response<FileUploadResponse>
}

/**
 * Réponse de l'upload de fichier
 */
data class FileUploadResponse(
    val url: String,
    val fileName: String,
    val fileType: String,
    val fileSize: Long
)

