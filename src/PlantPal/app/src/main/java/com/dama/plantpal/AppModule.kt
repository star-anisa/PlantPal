package com.dama.plantpal

import org.koin.dsl.module

val appModule = module {
    single<PlantApiServicesInterface> { PlantApiService() }
}