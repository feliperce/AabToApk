package io.github.feliperce.aabtoapk.feature.extractor.data.remote

import io.github.feliperce.aabtoapk.data.remote.ServerConstants
import io.github.feliperce.aabtoapk.feature.extractor.model.AabFileDto
import io.github.feliperce.aabtoapk.feature.extractor.model.KeystoreDto
import io.ktor.client.HttpClient
import io.ktor.client.plugins.onUpload
import io.ktor.client.request.forms.formData
import io.ktor.client.request.forms.submitFormWithBinaryData
import io.ktor.client.request.header
import io.ktor.client.statement.HttpResponse
import io.ktor.http.Headers
import io.ktor.http.HttpHeaders

class ExtractorApi(
    private val client: HttpClient,
    private val baseUrl: String = ServerConstants.PROXY_BASE_URL
) {
    suspend fun uploadAndExtract(
        keystoreDto: KeystoreDto,
        aabFileDto: AabFileDto,
        onProgress: (bytesSent: Long, totalBytes: Long?) -> Unit = { _, _ -> }
    ): HttpResponse {
        return client.submitFormWithBinaryData(
            url = "$baseUrl/uploadAab",
            formData = formData {
                if (!keystoreDto.isDebugKeystore) {
                    append("alias", keystoreDto.alias)
                    append("keystorePassword", keystoreDto.password)
                    append("keyPassword", keystoreDto.keyPassword)
                    append("keystore", keystoreDto.keystoreByteArray, Headers.build {
                        append(HttpHeaders.ContentDisposition, "filename=\"${keystoreDto.keystoreFileName}\"")
                    })
                }
                append("extractorOption", aabFileDto.extractorOption.id)
                append("aab", aabFileDto.aabByteArray, Headers.build {
                    append(HttpHeaders.ContentDisposition, "filename=\"${aabFileDto.fileName}\"")
                })
            }
        ) {
            header(HttpHeaders.Authorization, "Bearer test_token")
            onUpload { bytesSentTotal, contentLength ->
                onProgress(bytesSentTotal, contentLength)
            }
        }
    }
}