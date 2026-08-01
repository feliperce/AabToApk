package io.github.feliperce.aabtoapk.feature.extractor.repository

import io.github.feliperce.aabtoapk.data.remote.Resource
import io.github.feliperce.aabtoapk.data.remote.response.ErrorResponse
import io.github.feliperce.aabtoapk.data.remote.response.ExtractorResponse
import io.github.feliperce.aabtoapk.feature.extractor.data.remote.ExtractorApi
import io.github.feliperce.aabtoapk.feature.extractor.mapper.toExtractorResponseDto
import io.github.feliperce.aabtoapk.feature.extractor.model.AabFileDto
import io.github.feliperce.aabtoapk.feature.extractor.model.ExtractorResponseDto
import io.github.feliperce.aabtoapk.feature.extractor.model.KeystoreDto
import io.ktor.client.call.*
import io.ktor.http.*
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.onCompletion
import kotlinx.coroutines.flow.onStart

class ExtractorRepository(
    private val extractorApi: ExtractorApi
) {

    suspend fun uploadAndExtract(
        keystoreDto: KeystoreDto,
        aabFileDto: AabFileDto
    ) = flow<Resource<ExtractorResponseDto, ErrorResponse>> {
        val response = extractorApi.uploadAndExtract(
            keystoreDto = keystoreDto,
            aabFileDto = aabFileDto
        )

        if (response.status == HttpStatusCode.OK) {
            val extractorResponse = response.body() as ExtractorResponse
            emit(Resource.Success(data = extractorResponse.toExtractorResponseDto()))
        } else {
            val errorResponse = response.body() as ErrorResponse
            emit(Resource.Error(error = errorResponse))
        }
    }.onStart {
        emit(Resource.Loading(isLoading = true))
    }.onCompletion {
        emit(Resource.Loading(isLoading = false))
    }.catch { cause ->
        println(cause.toString())
        emit(
            Resource.Error(
                error = ErrorResponse(
                    code = 500,
                    message = cause.message ?: "Unknown error"
                )
            )
        )
        emit(Resource.Loading(isLoading = false))
    }
}
