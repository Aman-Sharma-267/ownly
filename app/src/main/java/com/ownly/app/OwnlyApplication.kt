package com.ownly.app

import android.app.Application
import com.ownly.app.data.repo.AuthRepository
import com.ownly.app.data.repo.ProductRepository

/** Holds the app-wide singletons (manual, dependency-light DI). */
class OwnlyApplication : Application() {
    val authRepository: AuthRepository by lazy { AuthRepository() }
    val productRepository: ProductRepository by lazy { ProductRepository() }
}
