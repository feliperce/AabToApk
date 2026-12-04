package io.github.feliperce.aabtoapk.feature.extractor.repository

import io.github.feliperce.aabtoapk.data.remote.Resource
import io.github.feliperce.aabtoapk.data.remote.response.ErrorResponse
import io.github.feliperce.aabtoapk.data.remote.response.ExtractorResponse
import io.github.feliperce.aabtoapk.feature.extractor.data.remote.ExtractorApi
import io.github.feliperce.aabtoapk.feature.extractor.mapper.toExtractorResponseDto
import io.github.feliperce.aabtoapk.feature.extractor.model.AabFileDto
import io.github.feliperce.aabtoapk.feature.extractor.model.ExtractorResponseDto
import io.github.feliperce.aabtoapk.feature.extractor.model.KeystoreDto
import io.ktor.client.call.body
import io.ktor.client.plugins.ResponseException
import io.ktor.http.HttpStatusCode
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.onCompletion
import kotlinx.coroutines.flow.onStart

class ExtractorRepository(
    private val extractorApi: ExtractorApi
) {

    suspend fun uploadAndExtract(
        keystoreDto: KeystoreDto,
        aabFileDto: AabFileDto,
        onProgress: (bytesSent: Long, totalBytes: Long?) -> Unit = { _, _ -> }
    ) = flow<Resource<ExtractorResponseDto, ErrorResponse>> {
        val response = extractorApi.uploadAndExtract(
            keystoreDto = keystoreDto,
            aabFileDto = aabFileDto,
            onProgress = onProgress
        )

        if (response.status == HttpStatusCode.OK) {
            val extractorResponse = response.body<ExtractorResponse>()
            emit(Resource.Success(data = extractorResponse.toExtractorResponseDto()))
        } else {
            val errorResponse = runCatching { response.body<ErrorResponse>() }.getOrElse {
                ErrorResponse(
                    code = response.status.value,
                    message = "HTTP ${response.status.value} ${response.status.description}"
                )
            }
            emit(Resource.Error(error = errorResponse))
        }
    }.onStart {
        emit(Resource.Loading(isLoading = true))
    }.onCompletion {
        emit(Resource.Loading(isLoading = false))
    }.catch { cause ->
        if (cause is CancellationException) throw cause
        val error = if (cause is ResponseException) {
            runCatching { cause.response.body<ErrorResponse>() }.getOrElse {
                ErrorResponse(
                    code = cause.response.status.value,
                    message = "HTTP ${cause.response.status.value} ${cause.response.status.description}"
                )
            }
        } else {
            ErrorResponse(
                code = 500,
                message = cause.message ?: "Unknown error"
            )
        }
        emit(Resource.Error(error = error))
        emit(Resource.Loading(isLoading = false))
    }
}
