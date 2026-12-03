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
import io.ktor.client.request.forms.*
import io.ktor.client.statement.*
import io.ktor.client.call.body
import io.ktor.http.*
import io.ktor.serialization.kotlinx.json.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.withContext
import io.ktor.client.plugins.defaultRequest
import kotlinx.serialization.json.Json
import java.io.File
import java.net.URL
import io.github.feliperce.aabtoapk.data.remote.response.ExtractorResponse
import io.ktor.client.plugins.onUpload

class AndroidNativeExtractor(
    private val context: Context,
    private val httpClient: HttpClient
) : NativeExtractor {

    @OptIn(io.ktor.utils.io.InternalAPI::class)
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

                val extractorOptionId = if (formData.selectedExtractOption.data.toString() == "UNIVERSAL_APK") "apk" else "apks"
                
                val keystoreFile = File(formData.keystore.path)
                val isDebugKeystore = !keystoreFile.exists()

                val response = httpClient.submitFormWithBinaryData(
                    url = io.github.feliperce.aabtoapk.data.remote.ServerConstants.PROXY_BASE_URL + "/uploadAab",
                    formData = formData {
                        if (!isDebugKeystore) {
                            append("alias", formData.keystore.keyAlias)
                            append("keystorePassword", formData.keystore.password)
                            append("keyPassword", formData.keystore.keyPassword)
                            append("keystore", keystoreFile.readBytes(), Headers.build {
                                append(HttpHeaders.ContentDisposition, "filename=\"${keystoreFile.name}\"")
                            })
                        }
                        append("extractorOption", extractorOptionId)
                        append("aab", aabFile, Headers.build {
                            append(HttpHeaders.ContentDisposition, "filename=\"${aabFile.name}\"")
                        })
                    }
                ) {
                    header(HttpHeaders.Authorization, "Bearer test_token")
                }

                if (response.status == HttpStatusCode.OK) {
                    val data = response.body<ExtractorResponse>()
                    if (data.downloadUrl != null) {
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
                } else {
                    withContext(Dispatchers.Main) {
                        onFailure(ErrorMsg(type = ErrorType.AAB_EXTRACT_FAILURE))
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
        deviceId: String?,
        onSuccess: () -> Unit,
        onFailure: (ErrorMsg) -> Unit
    ) {
        installApk(apksPath, settingsData, deviceId, onSuccess, onFailure)
    }

    override suspend fun installApk(
        apkPath: String,
        settingsData: SettingsData,
        deviceId: String?,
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
