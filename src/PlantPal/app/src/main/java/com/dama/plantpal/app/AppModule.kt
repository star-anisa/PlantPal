package com.dama.plantpal.app

import com.dama.plantpal.api.PlantApiService
import com.dama.plantpal.api.PlantApiServicesInterface
import org.koin.dsl.module

val appModule = module {
    single<PlantApiServicesInterface> { PlantApiService() }
}