package shared.di

import data.local.db.ExtractorDatabase
import data.local.db.getRoomDatabase
import feature.extractor.viewmodel.ExtractorViewModel
import feature.extractor.AndroidNativeExtractor
import feature.extractor.NativeExtractor
import feature.nav.viewmodel.NavViewModel
import feature.settings.viewmodel.SettingsViewModel
import org.koin.androidx.viewmodel.dsl.viewModel
import org.koin.core.module.Module
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.module
import shared.data.dataStore
import shared.data.getDatabaseBuilder

import io.ktor.serialization.kotlinx.json.*

actual class PlatformModule {
    actual val module: Module = module {
        single { dataStore(get()) }
        single { getRoomDatabase(getDatabaseBuilder(get())) }

        single {
            val db = get<ExtractorDatabase>()
            db.extractorDao()
        }

        single {
            val db = get<ExtractorDatabase>()
            db.extractionHistoryDao()
        }

        single<io.ktor.client.HttpClient> { 
            io.ktor.client.HttpClient(io.ktor.client.engine.okhttp.OkHttp) {
                install(io.ktor.client.plugins.contentnegotiation.ContentNegotiation) {
                    json(kotlinx.serialization.json.Json { ignoreUnknownKeys = true })
                }
            }
        }
        single<NativeExtractor> { AndroidNativeExtractor(get(), get()) }

        viewModelOf(::ExtractorViewModel)
        viewModelOf(::SettingsViewModel)
        viewModelOf(::NavViewModel)
    }
}
