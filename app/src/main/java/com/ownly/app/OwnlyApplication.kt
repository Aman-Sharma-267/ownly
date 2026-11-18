package com.ownly.app

import android.app.Application
import com.google.firebase.Firebase
import com.google.firebase.appcheck.appCheck
import com.google.firebase.appcheck.debug.DebugAppCheckProviderFactory
import com.google.firebase.initialize
import com.ownly.app.data.ai.CaseSummaryGenerator
import com.ownly.app.data.ai.InvoiceParser
import com.ownly.app.data.ai.SellerMessageParser
import com.ownly.app.data.ocr.InvoiceTextReader
import com.ownly.app.data.repo.AuthRepository
import com.ownly.app.data.repo.CaseRepository
import com.ownly.app.data.repo.ProductRepository
import com.ownly.app.reminders.ReminderScheduler

/** Holds the app-wide singletons (manual, dependency-light DI). */
class OwnlyApplication : Application() {

    val authRepository: AuthRepository by lazy { AuthRepository() }
    val productRepository: ProductRepository by lazy { ProductRepository() }
    val caseRepository: CaseRepository by lazy { CaseRepository() }
    val invoiceTextReader: InvoiceTextReader by lazy { InvoiceTextReader() }
    val invoiceParser: InvoiceParser by lazy { InvoiceParser() }
    val sellerMessageParser: SellerMessageParser by lazy { SellerMessageParser() }
    val caseSummaryGenerator: CaseSummaryGenerator by lazy { CaseSummaryGenerator() }

    override fun onCreate() {
        super.onCreate()

        // Firebase AI Logic enforces App Check. In debug builds use the debug
        // provider and register its token in the Firebase console (App Check tab).
        if (BuildConfig.DEBUG) {
            runCatching {
                Firebase.initialize(this)
                Firebase.appCheck.installAppCheckProviderFactory(
                    DebugAppCheckProviderFactory.getInstance(),
                )
            }
        }

        ReminderScheduler.schedule(this)
    }
}
