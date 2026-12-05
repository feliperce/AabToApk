package io.github.feliperce.aabtoapk.feature.extractor.di

import io.github.feliperce.aabtoapk.feature.extractor.viewmodel.ExtractorViewModel
import org.koin.dsl.module

val extractorModule = module {
    factory { ExtractorViewModel() }
}
