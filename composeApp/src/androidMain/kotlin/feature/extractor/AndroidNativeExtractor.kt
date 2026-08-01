package feature.extractor

import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import feature.extractor.model.ExtractorFormData
import shared.settings.SettingsData
import io.github.feliperce.aabtoapk.feature.extractor.data.remote.ExtractorApi
import io.github.feliperce.aabtoapk.feature.extractor.model.AabFileDto
import io.github.feliperce.aabtoapk.feature.extractor.repository.ExtractorRepository
import io.github.feliperce.aabtoapk.utils.extractor.ErrorMsg
import io.github.feliperce.aabtoapk.utils.extractor.ErrorType
import io.github.feliperce.aabtoapk.data.remote.Resource
import io.ktor.client.*
import io.ktor.client.engine.okhttp.*
import io.ktor.client.plugins.contentnegotiation.*
import io.ktor.client.request.*
import io.ktor.http.*
import io.ktor.serialization.kotlinx.json.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.withContext
import io.ktor.client.plugins.defaultRequest
import kotlinx.serialization.json.Json
import java.io.File
import java.net.URL

class AndroidNativeExtractor(private val context: Context) : NativeExtractor {

    private val httpClient = HttpClient(OkHttp) {
        install(ContentNegotiation) {
            json(Json { ignoreUnknownKeys = true })
        }
    }
    private val extractorApi = ExtractorApi(httpClient, "http://10.0.2.2:8081")
    private val extractorRepository = ExtractorRepository(extractorApi)

    override suspend fun extractAab(
        formData: ExtractorFormData,
        onSuccess: (String) -> Unit,
        onFailure: (ErrorMsg) -> Unit
    ) {
        withContext(Dispatchers.IO) {
            try {
                val aabFile = File(formData.aabPath)
                if (!aabFile.exists()) {
                    withContext(Dispatchers.Main) {
                        onFailure(ErrorMsg(type = ErrorType.AAB_EXTRACT_FAILURE))
                    }
                    return@withContext
                }

                val aabByteArray = aabFile.readBytes()
                val aabFileDto = AabFileDto(
                    aabByteArray = aabByteArray,
                    fileName = aabFile.name,
                    fileSize = aabFile.length(),
                    extractorOption = if (formData.selectedExtractOption.data.toString() == "UNIVERSAL_APK") {
                        io.github.feliperce.aabtoapk.feature.extractor.model.ExtractorOption.APK
                    } else {
                        io.github.feliperce.aabtoapk.feature.extractor.model.ExtractorOption.APKS
                    }
                )
                
                val keystoreFile = File(formData.keystoreDto.path)
                val sharedKeystoreDto = if (keystoreFile.exists()) {
                    io.github.feliperce.aabtoapk.feature.extractor.model.KeystoreDto(
                        isDebugKeystore = false,
                        keystoreByteArray = keystoreFile.readBytes(),
                        keystoreFileName = keystoreFile.name,
                        password = formData.keystoreDto.password,
                        alias = formData.keystoreDto.keyAlias,
                        keyPassword = formData.keystoreDto.keyPassword
                    )
                } else {
                    io.github.feliperce.aabtoapk.feature.extractor.model.KeystoreDto(
                        isDebugKeystore = true,
                        password = formData.keystoreDto.password,
                        alias = formData.keystoreDto.keyAlias,
                        keyPassword = formData.keystoreDto.keyPassword
                    )
                }

                extractorRepository.uploadAndExtract(sharedKeystoreDto, aabFileDto).collect { resource ->
                    when (resource) {
                        is Resource.Success -> {
                            val data = resource.data
                            if (data != null && data.downloadUrl != null) {
                                val fixedDownloadUrl = data.downloadUrl.replace("https://localhost", "http://10.0.2.2:8081")
                                
                                val apkFile = File(context.cacheDir, data.fileName)
                                
                                java.net.URL(fixedDownloadUrl).openStream().use { input ->
                                    apkFile.outputStream().use { output ->
                                        input.copyTo(output)
                                    }
                                }
                                withContext(Dispatchers.Main) {
                                    onSuccess(apkFile.absolutePath)
                                }
                            } else {
                                withContext(Dispatchers.Main) {
                                    onFailure(ErrorMsg(type = ErrorType.AAB_EXTRACT_FAILURE))
                                }
                            }
                        }
                        is Resource.Error -> {
                            val errMsg = resource.error?.message ?: "Unknown error"
                            withContext(Dispatchers.Main) {
                                onFailure(ErrorMsg(type = ErrorType.AAB_EXTRACT_FAILURE))
                            }
                        }
                        is Resource.Loading -> {
                        }
                    }
                }
            } catch (e: Exception) {
                e.printStackTrace()
                withContext(Dispatchers.Main) {
                    onFailure(ErrorMsg(type = ErrorType.AAB_EXTRACT_FAILURE))
                }
            }
        }
    }

    override suspend fun installApks(
        apksPath: String,
        settingsData: SettingsData,
        onSuccess: () -> Unit,
        onFailure: (ErrorMsg) -> Unit
    ) {
        installApk(apksPath, settingsData, onSuccess, onFailure)
    }

    override suspend fun installApk(
        apkPath: String,
        settingsData: SettingsData,
        onSuccess: () -> Unit,
        onFailure: (ErrorMsg) -> Unit
    ) {
        withContext(Dispatchers.Main) {
            try {
                val file = File(apkPath)
                val uri = FileProvider.getUriForFile(
                    context,
                    "${context.packageName}.fileprovider",
                    file
                )
                val intent = Intent(Intent.ACTION_VIEW).apply {
                    setDataAndType(uri, "application/vnd.android.package-archive")
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
                context.startActivity(intent)
                onSuccess()
            } catch (e: Exception) {
                e.printStackTrace()
                onFailure(ErrorMsg(type = ErrorType.INSTALL_APK_ERROR))
            }
        }
    }
}
