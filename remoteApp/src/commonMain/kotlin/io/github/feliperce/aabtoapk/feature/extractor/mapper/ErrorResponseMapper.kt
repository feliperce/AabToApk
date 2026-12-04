package io.github.feliperce.aabtoapk.feature.extractor.mapper

import io.github.feliperce.aabtoapk.data.remote.response.ErrorResponse
import ui.handler.DefaultErrorMsg
import ui.handler.DefaultErrorType

fun ErrorResponse.toErrorMsg() =
    DefaultErrorMsg(
        type = DefaultErrorType.GENERIC,
        detail = message.ifBlank { null },
        code = code
    )